
import { useCallback, useEffect, useMemo, useState } from "react";
import {
  CreditCard, IndianRupee, CheckCircle2, Search, RefreshCw,
  Eye, X, Receipt, CalendarDays, Hash, Wallet, AlertCircle
} from "lucide-react";
import api from "../api/axiosInstance";
import "../styles/payments.css";

const unwrap = (data) => {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  return [];
};

const money = (value) =>
  `₹${Number(value || 0).toLocaleString("en-IN", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;

const dateText = (value) => {
  if (!value) return "—";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  return date.toLocaleString("en-IN", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
};

const getInvoice = (payment) => payment?.invoice || {};
const getRecord = (payment) => getInvoice(payment)?.serviceRecord || {};
const getAppointment = (payment) => getRecord(payment)?.appointment || {};
const getCustomer = (payment) => getAppointment(payment)?.customer || {};
const getVehicle = (payment) => getAppointment(payment)?.vehicle || {};

const methodLabel = (method) => {
  const labels = {
    UPI: "UPI",
    CASH: "Cash",
    CARD: "Card",
    BANK_TRANSFER: "Bank Transfer",
  };
  return labels[String(method || "").toUpperCase()] || method || "—";
};

export default function Payments() {
  const [payments, setPayments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");
  const [methodFilter, setMethodFilter] = useState("ALL");
  const [selectedPayment, setSelectedPayment] = useState(null);

  const loadPayments = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const response = await api.get("/payments");
      setPayments(unwrap(response.data));
    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        "Unable to load payment records."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadPayments();
  }, [loadPayments]);

  const summary = useMemo(() => {
    const successful = payments.filter(
      (payment) => String(payment.status || "").toUpperCase() === "SUCCESS"
    );

    const totalCollected = successful.reduce(
      (sum, payment) => sum + Number(payment.amount || 0),
      0
    );

    const upi = successful.filter(
      (payment) => String(payment.paymentMethod).toUpperCase() === "UPI"
    ).length;

    const cash = successful.filter(
      (payment) => String(payment.paymentMethod).toUpperCase() === "CASH"
    ).length;

    return {
      total: payments.length,
      successful: successful.length,
      totalCollected,
      upi,
      cash,
    };
  }, [payments]);

  const filteredPayments = useMemo(() => {
    const query = search.trim().toLowerCase();

    return payments.filter((payment) => {
      const invoice = getInvoice(payment);
      const customer = getCustomer(payment);
      const vehicle = getVehicle(payment);

      const searchable = [
        payment.paymentId,
        payment.transactionReference,
        payment.paymentMethod,
        payment.status,
        invoice.invoiceNumber,
        customer.name,
        customer.email,
        customer.phone,
        vehicle.registrationNumber,
      ].filter(Boolean).join(" ").toLowerCase();

      const matchesSearch = !query || searchable.includes(query);
      const matchesStatus =
        statusFilter === "ALL" ||
        String(payment.status || "").toUpperCase() === statusFilter;
      const matchesMethod =
        methodFilter === "ALL" ||
        String(payment.paymentMethod || "").toUpperCase() === methodFilter;

      return matchesSearch && matchesStatus && matchesMethod;
    });
  }, [payments, search, statusFilter, methodFilter]);

  const openDetails = (payment) => setSelectedPayment(payment);

  return (
    <div className="payments-page">
      <div className="payments-heading">
        <div>
          <span className="payments-eyebrow">WORKSHOP FINANCE</span>
          <h1>Payments</h1>
          <p>Track customer collections and transaction history.</p>
        </div>

        <button className="payments-refresh" onClick={loadPayments} disabled={loading}>
          <RefreshCw size={16} className={loading ? "payments-spin" : ""} />
          Refresh
        </button>
      </div>

      {error && (
        <div className="payments-alert">
          <AlertCircle size={17} />
          <span>{error}</span>
          <button onClick={() => setError("")}><X size={16} /></button>
        </div>
      )}

      <div className="payments-summary">
        <div className="payments-summary-card">
          <div className="payments-summary-icon collected"><IndianRupee size={20} /></div>
          <div>
            <span>Total Collected</span>
            <strong>{money(summary.totalCollected)}</strong>
            <small>Successful payments only</small>
          </div>
        </div>

        <div className="payments-summary-card">
          <div className="payments-summary-icon transactions"><Receipt size={20} /></div>
          <div>
            <span>Total Transactions</span>
            <strong>{summary.total}</strong>
            <small>All recorded payment entries</small>
          </div>
        </div>

        <div className="payments-summary-card">
          <div className="payments-summary-icon successful"><CheckCircle2 size={20} /></div>
          <div>
            <span>Successful</span>
            <strong>{summary.successful}</strong>
            <small>Confirmed transactions</small>
          </div>
        </div>

        <div className="payments-summary-card">
          <div className="payments-summary-icon upi"><Wallet size={20} /></div>
          <div>
            <span>UPI Payments</span>
            <strong>{summary.upi}</strong>
            <small>{summary.cash} cash transactions</small>
          </div>
        </div>
      </div>

      <div className="payments-panel">
        <div className="payments-panel-top">
          <div>
            <h2>Transaction History</h2>
            <p>{filteredPayments.length} of {payments.length} records</p>
          </div>
          <div className="payments-filters">
            <div className="payments-search">
              <Search size={17} />
              <input
                value={search}
                onChange={(event) => setSearch(event.target.value)}
                placeholder="Search customer, invoice or reference..."
              />
            </div>

            <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}>
              <option value="ALL">All Statuses</option>
              <option value="SUCCESS">Success</option>
              <option value="FAILED">Failed</option>
              <option value="PENDING">Pending</option>
            </select>

            <select value={methodFilter} onChange={(event) => setMethodFilter(event.target.value)}>
              <option value="ALL">All Methods</option>
              <option value="UPI">UPI</option>
              <option value="CASH">Cash</option>
              <option value="CARD">Card</option>
              <option value="BANK_TRANSFER">Bank Transfer</option>
            </select>
          </div>
        </div>

        <div className="payments-table-scroll">
          <table className="payments-table">
            <thead>
              <tr>
                <th>Transaction</th>
                <th>Customer</th>
                <th>Invoice</th>
                <th>Payment Date</th>
                <th>Method</th>
                <th>Amount</th>
                <th>Status</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr><td colSpan="8" className="payments-empty">Loading transactions...</td></tr>
              ) : filteredPayments.length === 0 ? (
                <tr>
                  <td colSpan="8" className="payments-empty">
                    <CreditCard size={30} />
                    <strong>No payment records found</strong>
                    <span>Try changing your search or filters.</span>
                  </td>
                </tr>
              ) : (
                filteredPayments.map((payment) => {
                  const invoice = getInvoice(payment);
                  const customer = getCustomer(payment);
                  const status = String(payment.status || "UNKNOWN").toUpperCase();

                  return (
                    <tr key={payment.paymentId}>
                      <td>
                        <strong>PAY-{payment.paymentId}</strong>
                        <small>{payment.transactionReference || "No reference"}</small>
                      </td>
                      <td>
                        <strong>{customer.name || "Customer details unavailable"}</strong>
                        <small>{customer.phone || customer.email || "—"}</small>
                      </td>
                      <td>
                        <strong>{invoice.invoiceNumber || (invoice.invoiceId ? `INV-${invoice.invoiceId}` : "—")}</strong>
                        <small>Invoice #{invoice.invoiceId || "—"}</small>
                      </td>
                      <td>{dateText(payment.paymentDate)}</td>
                      <td>
                        <span className={`payment-method ${String(payment.paymentMethod || "").toLowerCase()}`}>
                          {methodLabel(payment.paymentMethod)}
                        </span>
                      </td>
                      <td className="payment-amount">{money(payment.amount)}</td>
                      <td>
                        <span className={`payment-status ${status.toLowerCase()}`}>
                          {status}
                        </span>
                      </td>
                      <td>
                        <button
                          className="payment-view-button"
                          title="View payment details"
                          onClick={() => openDetails(payment)}
                        >
                          <Eye size={16} /> View
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>

        <div className="payments-panel-footer">
          <span><span className="payments-live-dot" /> Data from AutoCare payment records</span>
          <span>Endpoint: <code>/api/payments</code></span>
        </div>
      </div>

      {selectedPayment && (
        <div className="payments-modal-backdrop" onMouseDown={(event) => {
          if (event.target === event.currentTarget) setSelectedPayment(null);
        }}>
          <div className="payments-modal">
            <div className="payments-modal-heading">
              <div>
                <span>TRANSACTION DETAILS</span>
                <h2>PAY-{selectedPayment.paymentId}</h2>
              </div>
              <button onClick={() => setSelectedPayment(null)}><X size={19} /></button>
            </div>

            <div className="payments-detail-total">
              <span>Payment Amount</span>
              <strong>{money(selectedPayment.amount)}</strong>
              <span className={`payment-status ${String(selectedPayment.status || "").toLowerCase()}`}>
                {String(selectedPayment.status || "UNKNOWN").toUpperCase()}
              </span>
            </div>

            <div className="payments-detail-section">
              <h3><Receipt size={16} /> Transaction Information</h3>
              <div className="payments-detail-grid">
                <div><small>Payment ID</small><strong>{selectedPayment.paymentId ?? "—"}</strong></div>
                <div><small>Transaction Reference</small><strong>{selectedPayment.transactionReference || "—"}</strong></div>
                <div><small>Payment Method</small><strong>{methodLabel(selectedPayment.paymentMethod)}</strong></div>
                <div><small>Payment Date</small><strong>{dateText(selectedPayment.paymentDate)}</strong></div>
              </div>
            </div>

            <div className="payments-detail-section">
              <h3><CreditCard size={16} /> Invoice Information</h3>
              <div className="payments-detail-grid">
                <div><small>Invoice Number</small><strong>{getInvoice(selectedPayment).invoiceNumber || "—"}</strong></div>
                <div><small>Invoice Total</small><strong>{money(getInvoice(selectedPayment).totalAmount)}</strong></div>
                <div><small>Invoice Status</small><strong>{getInvoice(selectedPayment).status || "—"}</strong></div>
                <div><small>Invoice Date</small><strong>{dateText(getInvoice(selectedPayment).invoiceDate)}</strong></div>
              </div>
            </div>

            <div className="payments-detail-section">
              <h3><CalendarDays size={16} /> Customer & Vehicle</h3>
              <div className="payments-detail-grid">
                <div><small>Customer</small><strong>{getCustomer(selectedPayment).name || "—"}</strong></div>
                <div><small>Phone</small><strong>{getCustomer(selectedPayment).phone || "—"}</strong></div>
                <div><small>Email</small><strong>{getCustomer(selectedPayment).email || "—"}</strong></div>
                <div><small>Vehicle Registration</small><strong>{getVehicle(selectedPayment).registrationNumber || "—"}</strong></div>
              </div>
            </div>

            <div className="payments-modal-actions">
              <button className="payments-close-button" onClick={() => setSelectedPayment(null)}>Close</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
