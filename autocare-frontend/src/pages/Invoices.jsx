
import { useCallback, useEffect, useMemo, useState } from "react";
import {
  FileText, Download, Search, RefreshCw, Plus, CreditCard,
  Eye, X, CheckCircle2, Clock3, IndianRupee, AlertCircle
} from "lucide-react";
import jsPDF from "jspdf";
import autoTable from "jspdf-autotable";
import api from "../api/axiosInstance";
import "../styles/invoices.css";

const money = (value) =>
  `₹${Number(value || 0).toLocaleString("en-IN", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;

const unwrap = (data) => {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  return [];
};

const getId = (invoice) =>
  invoice?.invoiceId ?? invoice?.id;

const getRecord = (invoice) => invoice?.serviceRecord || {};
const getAppointment = (invoice) => getRecord(invoice)?.appointment || {};
const getCustomer = (invoice) => getAppointment(invoice)?.customer || {};
const getVehicle = (invoice) => getAppointment(invoice)?.vehicle || {};
const getMechanic = (invoice) => getRecord(invoice)?.mechanic || {};
const getService = (invoice) => getAppointment(invoice)?.service || {};

const displayName = (value) => {
  if (!value) return "—";
  if (typeof value === "string") return value;
  return value.name || value.serviceName || value.title || "—";
};

const getInvoiceStatus = (invoice, paidAmount = 0) => {
  const backendStatus = String(invoice?.status || "").toUpperCase();
  const total = Number(invoice?.totalAmount || 0);

  if (backendStatus === "PAID" || (total > 0 && paidAmount >= total - 0.01)) {
    return "PAID";
  }
  if (backendStatus === "PARTIAL" || paidAmount > 0) return "PARTIAL";
  return "UNPAID";
};

export default function Invoices() {
  const [invoices, setInvoices] = useState([]);
  const [completedRecords, setCompletedRecords] = useState([]);
  const [paymentsByInvoice, setPaymentsByInvoice] = useState({});
  const [outstandingByInvoice, setOutstandingByInvoice] = useState({});
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");

  const [selectedInvoice, setSelectedInvoice] = useState(null);
  const [showGenerate, setShowGenerate] = useState(false);
  const [showPayment, setShowPayment] = useState(false);

  const [selectedRecordId, setSelectedRecordId] = useState("");
  const [discount, setDiscount] = useState("0");

  const [paymentAmount, setPaymentAmount] = useState("");
  const [paymentMethod, setPaymentMethod] = useState("UPI");

  const loadInvoices = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const response = await api.get("/invoices");
      setInvoices(unwrap(response.data));
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load invoices.");
    } finally {
      setLoading(false);
    }
  }, []);

  const loadCompletedRecords = useCallback(async () => {
    try {
      const response = await api.get("/service-records");
      const records = unwrap(response.data);
      setCompletedRecords(
        records.filter((record) =>
          String(record.status || "").toUpperCase() === "COMPLETED"
        )
      );
    } catch {
      setCompletedRecords([]);
    }
  }, []);

  const loadInvoicePaymentData = useCallback(async (invoiceId) => {
    if (!invoiceId) return;

    try {
      const [paymentsResponse, outstandingResponse] = await Promise.allSettled([
        api.get(`/payments/invoice/${invoiceId}`),
        api.get(`/payments/invoice/${invoiceId}/outstanding`),
      ]);

      if (paymentsResponse.status === "fulfilled") {
        setPaymentsByInvoice((previous) => ({
          ...previous,
          [invoiceId]: unwrap(paymentsResponse.value.data),
        }));
      }

      if (outstandingResponse.status === "fulfilled") {
        const data = outstandingResponse.value.data;
        const amount =
          typeof data === "number"
            ? data
            : Number(
                data?.outstandingAmount ??
                data?.outstandingBalance ??
                data?.balance ??
                data?.amount ??
                data
              );
        if (Number.isFinite(amount)) {
          setOutstandingByInvoice((previous) => ({
            ...previous,
            [invoiceId]: amount,
          }));
        }
      }
    } catch {
      // Invoice details remain available even if payment history is unavailable.
    }
  }, []);

  useEffect(() => {
    loadInvoices();
    loadCompletedRecords();
  }, [loadInvoices, loadCompletedRecords]);

  const enrichedInvoices = useMemo(() => {
    return invoices.map((invoice) => {
      const id = getId(invoice);
      const payments = paymentsByInvoice[id] || [];
      const paid = payments
        .filter((payment) =>
          String(payment.status || "SUCCESS").toUpperCase() === "SUCCESS"
        )
        .reduce((sum, payment) => sum + Number(payment.amount || 0), 0);

      const total = Number(invoice.totalAmount || 0);
      const outstanding =
        outstandingByInvoice[id] !== undefined
          ? outstandingByInvoice[id]
          : Math.max(total - paid, 0);

      return {
        ...invoice,
        _paid: paid,
        _outstanding: Math.max(outstanding, 0),
        _status: getInvoiceStatus(invoice, paid),
      };
    });
  }, [invoices, paymentsByInvoice, outstandingByInvoice]);

  const filteredInvoices = useMemo(() => {
    const query = search.trim().toLowerCase();

    return enrichedInvoices.filter((invoice) => {
      const customer = getCustomer(invoice);
      const vehicle = getVehicle(invoice);
      const matchesSearch =
        !query ||
        String(invoice.invoiceNumber || "").toLowerCase().includes(query) ||
        String(customer.name || "").toLowerCase().includes(query) ||
        String(customer.email || "").toLowerCase().includes(query) ||
        String(vehicle.registrationNumber || "").toLowerCase().includes(query);

      const matchesStatus =
        statusFilter === "ALL" || invoice._status === statusFilter;

      return matchesSearch && matchesStatus;
    });
  }, [enrichedInvoices, search, statusFilter]);

  const totals = useMemo(() => ({
    count: invoices.length,
    paid: enrichedInvoices.filter((item) => item._status === "PAID").length,
    partial: enrichedInvoices.filter((item) => item._status === "PARTIAL").length,
    unpaid: enrichedInvoices.filter((item) => item._status === "UNPAID").length,
    revenue: enrichedInvoices.reduce((sum, item) => sum + item._paid, 0),
  }), [invoices, enrichedInvoices]);

  const openInvoice = async (invoice) => {
    setSelectedInvoice(invoice);
    await loadInvoicePaymentData(getId(invoice));
  };

  const refreshAll = async () => {
    await Promise.all([loadInvoices(), loadCompletedRecords()]);
  };

  const generateInvoice = async (event) => {
    event.preventDefault();
    if (!selectedRecordId) {
      setError("Please select a completed service record.");
      return;
    }

    setSaving(true);
    setError("");
    setSuccess("");

    try {
      await api.post(
        `/invoices/generate/${selectedRecordId}`,
        null,
        { params: { discount: Number(discount || 0) } }
      );

      setShowGenerate(false);
      setSelectedRecordId("");
      setDiscount("0");
      setSuccess("Invoice generated successfully.");
      await refreshAll();
    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        "Invoice generation failed. Check that the service record is completed and does not already have an invoice."
      );
    } finally {
      setSaving(false);
    }
  };

  const submitPayment = async (event) => {
    event.preventDefault();
    if (!selectedInvoice) return;

    const amount = Number(paymentAmount);
    if (!amount || amount <= 0) {
      setError("Enter a valid payment amount.");
      return;
    }

    setSaving(true);
    setError("");
    setSuccess("");

    try {
      await api.post(`/payments/invoice/${getId(selectedInvoice)}`, {
        amount,
        paymentMethod,
      });

      setShowPayment(false);
      setPaymentAmount("");
      setSuccess("Payment recorded successfully.");

      await loadInvoices();
      await loadInvoicePaymentData(getId(selectedInvoice));
    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        "Unable to record payment. Check the amount and outstanding balance."
      );
    } finally {
      setSaving(false);
    }
  };

  const downloadPdf = async (invoice) => {
    const invoiceId = getId(invoice);

    // Fetch fresh payment information for an accurate receipt/invoice balance.
    let payments = paymentsByInvoice[invoiceId] || [];
    let outstanding = outstandingByInvoice[invoiceId];
    try {
      const [paymentsResponse, outstandingResponse] = await Promise.all([
        api.get(`/payments/invoice/${invoiceId}`),
        api.get(`/payments/invoice/${invoiceId}/outstanding`),
      ]);
      payments = unwrap(paymentsResponse.data);
      const data = outstandingResponse.data;
      const parsedOutstanding = typeof data === "number"
        ? data
        : Number(data?.outstandingAmount ?? data?.outstandingBalance ?? data?.balance ?? data?.amount ?? data);
      if (Number.isFinite(parsedOutstanding)) outstanding = parsedOutstanding;
      setPaymentsByInvoice((previous) => ({ ...previous, [invoiceId]: payments }));
      if (Number.isFinite(parsedOutstanding)) {
        setOutstandingByInvoice((previous) => ({ ...previous, [invoiceId]: parsedOutstanding }));
      }
    } catch {
      // Use the payment information already loaded on screen if a refresh fails.
    }

    const paid = payments
      .filter((payment) => String(payment.status || "SUCCESS").toUpperCase() === "SUCCESS")
      .reduce((sum, payment) => sum + Number(payment.amount || 0), 0);
    const total = Number(invoice.totalAmount || 0);
    const balance = outstanding !== undefined ? Math.max(Number(outstanding) || 0, 0) : Math.max(total - paid, 0);
    const status = getInvoiceStatus(invoice, paid);
    const record = getRecord(invoice);
    const appointment = getAppointment(invoice);
    const customer = getCustomer(invoice);
    const vehicle = getVehicle(invoice);
    const mechanic = getMechanic(invoice);
    const service = getService(invoice);
    const pageWidth = 210;
    const pageHeight = 297;
    const doc = new jsPDF({ orientation: "portrait", unit: "mm", format: "a4" });
    const left = 10;
    const right = 200;
    const width = right - left;
    const ink = [30, 41, 59];
    const teal = [0, 125, 125];
    const pale = [239, 247, 247];
    const grey = [100, 116, 139];
    const line = [55, 65, 81];

    const text = (value, x, y, size = 7.2, style = "normal", color = ink, options = {}) => {
      doc.setFont("helvetica", style);
      doc.setFontSize(size);
      doc.setTextColor(...color);
      doc.text(String(value ?? "—"), x, y, options);
    };
    const box = (x, y, w, h, fill = false) => {
      doc.setDrawColor(...line);
      doc.setLineWidth(0.25);
      if (fill) {
        doc.setFillColor(...pale);
        doc.rect(x, y, w, h, "FD");
      } else doc.rect(x, y, w, h);
    };
    const wrapped = (value, x, y, maxWidth, size = 7, maxLines = 2) => {
      doc.setFont("helvetica", "normal");
      doc.setFontSize(size);
      doc.setTextColor(...ink);
      const lines = doc.splitTextToSize(String(value || "—"), maxWidth).slice(0, maxLines);
      doc.text(lines, x, y);
    };
    const dateOnly = (value) => {
      if (!value) return "—";
      const date = new Date(value);
      return Number.isNaN(date.getTime()) ? String(value).slice(0, 10) : date.toLocaleDateString("en-IN");
    };
    const currentMileage = Number(vehicle.currentMileage || 0);
    const nextMileage = currentMileage + 5000;
    const serviceName = displayName(service);
    const vehicleName = [vehicle.brand, vehicle.model].filter(Boolean).join(" ") || "—";
    const invoiceNo = invoice.invoiceNumber || `INV-${invoiceId}`;
    const items = Array.isArray(record.items) ? record.items : (Array.isArray(record.serviceRecordItems) ? record.serviceRecordItems : []);

    // Header / service-centre identity.
    doc.setFillColor(...ink);
    doc.rect(0, 0, pageWidth, 29, "F");
    text("AUTOCARE", left + 2, 11, 17, "bold", [255, 255, 255]);
    text("VEHICLE SERVICE & MAINTENANCE CENTRE", left + 2, 17, 7, "bold", [220, 231, 240]);
    text("SERVICE TAX INVOICE", right - 2, 11, 11, "bold", [255, 255, 255], { align: "right" });
    text("ORIGINAL FOR CUSTOMER", right - 2, 19, 6.5, "bold", [220, 231, 240], { align: "right" });

    // Invoice metadata strip.
    box(left, 29, width, 12, true);
    text(`INVOICE NO.  ${invoiceNo}`, left + 3, 36.5, 8.5, "bold");
    text(`DATE  ${dateOnly(invoice.invoiceDate)}`, 112, 36.5, 7.5, "bold");
    text(`DUE  ${dateOnly(invoice.dueDate)}`, right - 3, 36.5, 7.5, "bold", ink, { align: "right" });

    // Customer and vehicle panels.
    const panelY = 41;
    const panelH = 37;
    const mid = left + width / 2;
    box(left, panelY, width / 2, panelH);
    box(mid, panelY, width / 2, panelH);
    doc.setFillColor(...teal);
    doc.rect(left, panelY, width / 2, 6, "F");
    doc.rect(mid, panelY, width / 2, 6, "F");
    text("CUSTOMER DETAILS", left + 3, panelY + 4.2, 7, "bold", [255, 255, 255]);
    text("VEHICLE DETAILS", mid + 3, panelY + 4.2, 7, "bold", [255, 255, 255]);
    text(`Name: ${customer.name || "—"}`, left + 3, panelY + 12, 7.2, "bold");
    text(`Phone: ${customer.phone || "—"}`, left + 3, panelY + 18, 7);
    text(`Email: ${customer.email || "—"}`, left + 3, panelY + 24, 6.6);
    wrapped(`Address: ${customer.address || "—"}`, left + 3, panelY + 30, 87, 6.2, 1);
    text(`Registration: ${vehicle.registrationNumber || "—"}`, mid + 3, panelY + 12, 7.2, "bold");
    text(`Vehicle: ${vehicleName}`, mid + 3, panelY + 18, 7);
    text(`Year / Fuel: ${vehicle.manufacturingYear || "—"} / ${vehicle.fuelType || "—"}`, mid + 3, panelY + 24, 6.6);
    text(`Current Mileage: ${currentMileage || "—"} km`, mid + 3, panelY + 30, 6.6);

    // Service and mechanic information.
    const infoY = panelY + panelH;
    box(left, infoY, width, 28);
    doc.setFillColor(245, 247, 249);
    doc.rect(left, infoY, width, 6, "F");
    text("SERVICE & WORKSHOP INFORMATION", left + 3, infoY + 4.2, 7, "bold");
    text(`Service: ${serviceName}`, left + 3, infoY + 12, 7);
    text(`Mechanic: ${mechanic.name || "—"}`, 105, infoY + 12, 7);
    wrapped(`Work: ${record.workDescription || "—"}`, left + 3, infoY + 19, 112, 6.5, 1);
    text(`Completed: ${dateOnly(record.completionDate)}`, right - 3, infoY + 19, 6.5, "normal", ink, { align: "right" });

    // Itemised service lines and financial summary, kept compact for one page.
    const tableY = infoY + 28;
    const rows = [];
    rows.push(["1", serviceName, "SERVICE", "1", money(invoice.laborAmount)]);
    if (items.length) {
      items.slice(0, 5).forEach((item, index) => {
        const part = item.part || item.inventoryPart || {};
        rows.push([
          String(index + 2),
          item.partName || part.name || item.name || "Spare part",
          item.hsnCode || part.hsnCode || "—",
          String(item.quantity ?? 1),
          money(item.totalPrice ?? item.lineTotal ?? item.price ?? 0),
        ]);
      });
    } else if (Number(invoice.partsAmount || 0) > 0) {
      rows.push(["2", "Spare parts / materials (summary)", "—", "—", money(invoice.partsAmount)]);
    }
    autoTable(doc, {
      startY: tableY,
      head: [["SR.", "DESCRIPTION OF SERVICE / PARTS", "HSN / SAC", "QTY", "AMOUNT (INR)"]],
      body: rows,
      theme: "grid",
      margin: { left, right: 10 },
      tableWidth: width,
      styles: { font: "helvetica", fontSize: 6.6, cellPadding: 2, textColor: ink, lineColor: [100, 116, 139], lineWidth: 0.18, minCellHeight: 6, overflow: "linebreak" },
      headStyles: { fillColor: teal, textColor: [255, 255, 255], fontStyle: "bold", fontSize: 6.4 },
      columnStyles: { 0: { cellWidth: 10, halign: "center" }, 1: { cellWidth: 83 }, 2: { cellWidth: 25, halign: "center" }, 3: { cellWidth: 15, halign: "center" }, 4: { cellWidth: 57, halign: "right" } },
    });

    let y = doc.lastAutoTable.finalY;
    // Totals box aligned to the right, plus payment status.
    const totalsY = y;
    const totalsH = 34;
    box(left, totalsY, width, totalsH);
    const labelX = 127;
    const valueX = right - 3;
    text("Labour Amount", labelX, totalsY + 6, 7);
    text(money(invoice.laborAmount), valueX, totalsY + 6, 7, "normal", ink, { align: "right" });
    text("Parts Amount", labelX, totalsY + 12, 7);
    text(money(invoice.partsAmount), valueX, totalsY + 12, 7, "normal", ink, { align: "right" });
    text("Discount", labelX, totalsY + 18, 7);
    text(`- ${money(invoice.discountAmount)}`, valueX, totalsY + 18, 7, "normal", ink, { align: "right" });
    text("Tax", labelX, totalsY + 24, 7);
    text(money(invoice.taxAmount), valueX, totalsY + 24, 7, "normal", ink, { align: "right" });
    doc.setFillColor(...pale);
    doc.rect(labelX - 3, totalsY + 26, right - labelX + 3, 8, "F");
    text("INVOICE TOTAL", labelX, totalsY + 32, 8, "bold");
    text(money(total), valueX, totalsY + 32, 8, "bold", ink, { align: "right" });

    // Payment summary strip.
    y = totalsY + totalsH;
    box(left, y, width, 13, true);
    text(`AMOUNT PAID: ${money(paid)}`, left + 3, y + 8, 7.2, "bold");
    text(`BALANCE DUE: ${money(balance)}`, 91, y + 8, 7.2, "bold");
    const statusColor = status === "PAID" ? [22, 128, 75] : status === "PARTIAL" ? [161, 103, 8] : [185, 65, 65];
    text(`STATUS: ${status}`, right - 3, y + 8, 7.2, "bold", statusColor, { align: "right" });

    // Next service reminder and sign-off area.
    y += 13;
    box(left, y, width, 16);
    text("NEXT SERVICE REMINDER", left + 3, y + 5.5, 6.7, "bold", teal);
    text(`Recommended after ${nextMileage.toLocaleString("en-IN")} km (5,000 km from current recorded mileage).`, left + 3, y + 11.5, 7);

    y += 16;
    const signH = 34;
    box(left, y, width, signH);
    const signMid = left + width / 2;
    doc.line(signMid, y, signMid, y + signH);
    text("CUSTOMER ACKNOWLEDGEMENT", left + 3, y + 5, 6.5, "bold");
    text("AUTOCARE SERVICE CENTRE", signMid + 3, y + 5, 6.5, "bold");
    text("Customer signature", left + 3, y + 28, 6, "normal", grey);
    text("Auto-generated sample signature", right - 3, y + 14, 7, "italic", ink, { align: "right" });
    text("SAMPLE STAMP — NOT AN OFFICIAL SEAL", right - 3, y + 22, 5.8, "bold", teal, { align: "right" });
    text("System-generated invoice. Sample signature and stamp are illustrative only.", left, y + signH + 5, 5.8, "normal", grey);
    text("Thank you for choosing AutoCare.", left, y + signH + 10, 7, "bold", ink);

    // Defensive single-page guarantee: all authored content is intentionally compact.
    if (doc.getNumberOfPages() > 1) {
      while (doc.getNumberOfPages() > 1) doc.deletePage(doc.getNumberOfPages());
    }
    doc.save(`${invoiceNo}.pdf`);
  };

  const getPaidAmount = (invoice) => {
    const id = getId(invoice);
    const payments = paymentsByInvoice[id] || [];
    return payments
      .filter((payment) =>
        String(payment.status || "SUCCESS").toUpperCase() === "SUCCESS"
      )
      .reduce((sum, payment) => sum + Number(payment.amount || 0), 0);
  };

  return (
    <div className="invoices-page">
      <div className="invoice-heading">
        <div>
          <span className="invoice-eyebrow">BILLING MANAGEMENT</span>
          <h1>Invoices</h1>
          <p>Generate service invoices, record payments and download customer bills.</p>
        </div>
        <div className="invoice-heading-actions">
          <button className="invoice-btn invoice-btn-light" onClick={refreshAll}>
            <RefreshCw size={16} /> Refresh
          </button>
          <button className="invoice-btn invoice-btn-primary" onClick={() => setShowGenerate(true)}>
            <Plus size={17} /> Generate Invoice
          </button>
        </div>
      </div>

      {error && (
        <div className="invoice-alert invoice-alert-error">
          <AlertCircle size={17} /> {error}
          <button onClick={() => setError("")}><X size={16} /></button>
        </div>
      )}
      {success && (
        <div className="invoice-alert invoice-alert-success">
          <CheckCircle2 size={17} /> {success}
          <button onClick={() => setSuccess("")}><X size={16} /></button>
        </div>
      )}

      <div className="invoice-stats">
        <div className="invoice-stat">
          <span className="invoice-stat-icon"><FileText size={19} /></span>
          <div><small>Total Invoices</small><strong>{totals.count}</strong></div>
        </div>
        <div className="invoice-stat">
          <span className="invoice-stat-icon paid"><CheckCircle2 size={19} /></span>
          <div><small>Paid</small><strong>{totals.paid}</strong></div>
        </div>
        <div className="invoice-stat">
          <span className="invoice-stat-icon partial"><Clock3 size={19} /></span>
          <div><small>Partial</small><strong>{totals.partial}</strong></div>
        </div>
        <div className="invoice-stat">
          <span className="invoice-stat-icon unpaid"><AlertCircle size={19} /></span>
          <div><small>Unpaid</small><strong>{totals.unpaid}</strong></div>
        </div>
        <div className="invoice-stat">
          <span className="invoice-stat-icon revenue"><IndianRupee size={19} /></span>
          <div><small>Collected Amount</small><strong>{money(totals.revenue)}</strong></div>
        </div>
      </div>

      <div className="invoice-toolbar">
        <div className="invoice-search">
          <Search size={17} />
          <input
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search invoice, customer or vehicle..."
          />
        </div>
        <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
          <option value="ALL">All Statuses</option>
          <option value="PAID">Paid</option>
          <option value="PARTIAL">Partial</option>
          <option value="UNPAID">Unpaid</option>
        </select>
      </div>

      <div className="invoice-table-wrap">
        <table className="invoice-table">
          <thead>
            <tr>
              <th>Invoice</th>
              <th>Customer</th>
              <th>Vehicle</th>
              <th>Date</th>
              <th>Total</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr><td colSpan="7" className="invoice-empty">Loading invoices...</td></tr>
            ) : filteredInvoices.length === 0 ? (
              <tr>
                <td colSpan="7" className="invoice-empty">
                  <FileText size={30} />
                  <strong>No invoices found</strong>
                  <span>Generate an invoice from a completed service record.</span>
                </td>
              </tr>
            ) : filteredInvoices.map((invoice) => (
              <tr key={getId(invoice)}>
                <td>
                  <strong>{invoice.invoiceNumber || `INV-${getId(invoice)}`}</strong>
                  <small>#{getId(invoice)}</small>
                </td>
                <td>
                  <strong>{getCustomer(invoice).name || "—"}</strong>
                  <small>{getCustomer(invoice).phone || getCustomer(invoice).email || ""}</small>
                </td>
                <td>
                  <strong>{getVehicle(invoice).registrationNumber || "—"}</strong>
                  <small>{[getVehicle(invoice).brand, getVehicle(invoice).model].filter(Boolean).join(" ")}</small>
                </td>
                <td>{invoice.invoiceDate || "—"}</td>
                <td><strong>{money(invoice.totalAmount)}</strong></td>
                <td><span className={`invoice-status ${invoice._status.toLowerCase()}`}>{invoice._status}</span></td>
                <td>
                  <div className="invoice-row-actions">
                    <button title="View invoice" onClick={() => openInvoice(invoice)}><Eye size={16} /></button>
                    <button title="Download PDF" onClick={() => downloadPdf(invoice)}><Download size={16} /></button>
                    {invoice._status !== "PAID" && (
                      <button title="Record payment" onClick={() => {
                        setSelectedInvoice(invoice);
                        setPaymentAmount(String(invoice._outstanding || ""));
                        setShowPayment(true);
                      }}><CreditCard size={16} /></button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {showGenerate && (
        <div className="invoice-modal-backdrop" onMouseDown={(event) => {
          if (event.target === event.currentTarget) setShowGenerate(false);
        }}>
          <div className="invoice-modal">
            <div className="invoice-modal-header">
              <div><h2>Generate Invoice</h2><p>Select a completed service record.</p></div>
              <button onClick={() => setShowGenerate(false)}><X /></button>
            </div>
            <form onSubmit={generateInvoice}>
              <label>Completed Service Record</label>
              <select required value={selectedRecordId} onChange={(event) => setSelectedRecordId(event.target.value)}>
                <option value="">Select service record</option>
                {completedRecords.map((record) => {
                  const appointment = record.appointment || {};
                  const customer = appointment.customer || {};
                  const vehicle = appointment.vehicle || {};
                  return (
                    <option key={record.recordId} value={record.recordId}>
                      Record #{record.recordId} — {customer.name || "Customer"} — {vehicle.registrationNumber || "Vehicle"}
                    </option>
                  );
                })}
              </select>
              {completedRecords.length === 0 && (
                <p className="invoice-hint">No completed service records were found. Complete a service record first.</p>
              )}
              <label>Discount Amount (₹)</label>
              <input type="number" min="0" step="0.01" value={discount} onChange={(event) => setDiscount(event.target.value)} />
              <div className="invoice-modal-actions">
                <button type="button" className="invoice-btn invoice-btn-light" onClick={() => setShowGenerate(false)}>Cancel</button>
                <button type="submit" className="invoice-btn invoice-btn-primary" disabled={saving || completedRecords.length === 0}>
                  {saving ? "Generating..." : "Generate Invoice"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {showPayment && selectedInvoice && (
        <div className="invoice-modal-backdrop" onMouseDown={(event) => {
          if (event.target === event.currentTarget) setShowPayment(false);
        }}>
          <div className="invoice-modal">
            <div className="invoice-modal-header">
              <div><h2>Record Payment</h2><p>{selectedInvoice.invoiceNumber || `Invoice #${getId(selectedInvoice)}`}</p></div>
              <button onClick={() => setShowPayment(false)}><X /></button>
            </div>
            <form onSubmit={submitPayment}>
              <div className="invoice-payment-summary">
                <span>Invoice Total</span><strong>{money(selectedInvoice.totalAmount)}</strong>
              </div>
              <label>Payment Amount (₹)</label>
              <input type="number" min="0.01" step="0.01" required value={paymentAmount} onChange={(event) => setPaymentAmount(event.target.value)} />
              <label>Payment Method</label>
              <select value={paymentMethod} onChange={(event) => setPaymentMethod(event.target.value)}>
                <option value="CASH">Cash</option>
                <option value="UPI">UPI</option>
                <option value="CARD">Card</option>
                <option value="BANK_TRANSFER">Bank Transfer</option>
              </select>
              <p className="invoice-hint">The backend will update the invoice to PARTIAL or PAID based on the remaining balance.</p>
              <div className="invoice-modal-actions">
                <button type="button" className="invoice-btn invoice-btn-light" onClick={() => setShowPayment(false)}>Cancel</button>
                <button type="submit" className="invoice-btn invoice-btn-primary" disabled={saving}>{saving ? "Saving..." : "Save Payment"}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {selectedInvoice && !showPayment && (
        <div className="invoice-modal-backdrop" onMouseDown={(event) => {
          if (event.target === event.currentTarget) setSelectedInvoice(null);
        }}>
          <div className="invoice-modal invoice-detail-modal">
            <div className="invoice-modal-header">
              <div><h2>Invoice Details</h2><p>{selectedInvoice.invoiceNumber || `Invoice #${getId(selectedInvoice)}`}</p></div>
              <button onClick={() => setSelectedInvoice(null)}><X /></button>
            </div>
            <div className="invoice-detail-grid">
              <div><small>Customer</small><strong>{getCustomer(selectedInvoice).name || "—"}</strong></div>
              <div><small>Phone</small><strong>{getCustomer(selectedInvoice).phone || "—"}</strong></div>
              <div><small>Vehicle</small><strong>{getVehicle(selectedInvoice).registrationNumber || "—"}</strong></div>
              <div><small>Mechanic</small><strong>{getMechanic(selectedInvoice).name || "—"}</strong></div>
              <div><small>Service</small><strong>{displayName(getService(selectedInvoice))}</strong></div>
              <div><small>Invoice Date</small><strong>{selectedInvoice.invoiceDate || "—"}</strong></div>
            </div>
            <div className="invoice-detail-amounts">
              <div><span>Labour</span><strong>{money(selectedInvoice.laborAmount)}</strong></div>
              <div><span>Parts</span><strong>{money(selectedInvoice.partsAmount)}</strong></div>
              <div><span>Discount</span><strong>{money(selectedInvoice.discountAmount)}</strong></div>
              <div><span>Tax</span><strong>{money(selectedInvoice.taxAmount)}</strong></div>
              <div className="grand"><span>Total</span><strong>{money(selectedInvoice.totalAmount)}</strong></div>
              <div><span>Paid (loaded payment history)</span><strong>{money(getPaidAmount(selectedInvoice))}</strong></div>
              <div><span>Outstanding</span><strong>{money(outstandingByInvoice[getId(selectedInvoice)] ?? Math.max(Number(selectedInvoice.totalAmount || 0) - getPaidAmount(selectedInvoice), 0))}</strong></div>
            </div>
            <div className="invoice-modal-actions">
              <button className="invoice-btn invoice-btn-light" onClick={() => downloadPdf(selectedInvoice)}><Download size={16} /> Download PDF</button>
              {getInvoiceStatus(selectedInvoice, getPaidAmount(selectedInvoice)) !== "PAID" && (
                <button className="invoice-btn invoice-btn-primary" onClick={() => {
                  setPaymentAmount(String(outstandingByInvoice[getId(selectedInvoice)] ?? Math.max(Number(selectedInvoice.totalAmount || 0) - getPaidAmount(selectedInvoice), 0)));
                  setShowPayment(true);
                }}><CreditCard size={16} /> Record Payment</button>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
