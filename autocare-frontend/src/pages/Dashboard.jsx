import { useCallback, useEffect, useState } from "react";
import {
  RefreshCw,
  Package,
  Boxes,
  IndianRupee,
  Receipt,
  AlertTriangle,
  ArrowDownToLine,
  ArrowUpFromLine,
  ClipboardList,
} from "lucide-react";
import {
  getDashboardSummary,
  getLowStockReport,
  getOutOfStockReport,
  getOutstandingInvoices,
  getRecentPayments,
  getRecentInventoryTransactions,
} from "../api/dashboardApi";
import StatCard from "../components/StatCard";

const money = (value) =>
  value == null ? "—" : `₹${Number(value).toLocaleString("en-IN", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;

const getArray = (response) => {
  const value = response?.data;
  if (Array.isArray(value)) return value;
  if (Array.isArray(value?.content)) return value.content;
  if (Array.isArray(value?.data)) return value.data;
  return [];
};

const display = (value) => {
  if (value == null || value === "") return "—";
  if (typeof value === "object") return value.name || value.partName || JSON.stringify(value);
  return String(value);
};

const date = (value) => {
  if (!value) return "—";
  const parsed = new Date(value);
  return Number.isNaN(parsed.getTime())
    ? String(value)
    : parsed.toLocaleString("en-IN", {
        dateStyle: "medium",
        timeStyle: "short",
      });
};

function ReportTable({ title, rows, columns, emptyText }) {
  return (
    <section className="panel" style={{ minWidth: 0 }}>
      <div className="panel-head">
        <div>
          <h3>{title}</h3>
          <p>{rows.length} record(s)</p>
        </div>
      </div>
      {rows.length === 0 ? (
        <div className="empty-state" style={{ padding: 22 }}>
          {emptyText}
        </div>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                {columns.map((column) => (
                  <th key={column.key}>{column.label}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {rows.slice(0, 8).map((row, index) => (
                <tr key={row.id || row.invoiceId || row.paymentId || row.transactionId || index}>
                  {columns.map((column) => (
                    <td key={column.key}>
                      {column.render
                        ? column.render(row[column.key], row)
                        : display(row[column.key])}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

export default function Dashboard() {
  const [report, setReport] = useState({});
  const [lowStock, setLowStock] = useState([]);
  const [outOfStock, setOutOfStock] = useState([]);
  const [outstanding, setOutstanding] = useState([]);
  const [payments, setPayments] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [updated, setUpdated] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    setError("");

    const requests = await Promise.allSettled([
      getDashboardSummary(),
      getLowStockReport(),
      getOutOfStockReport(),
      getOutstandingInvoices(),
      getRecentPayments(),
      getRecentInventoryTransactions(),
    ]);

    const setters = [
      (response) => setReport(response.data || {}),
      (response) => setLowStock(getArray(response)),
      (response) => setOutOfStock(getArray(response)),
      (response) => setOutstanding(getArray(response)),
      (response) => setPayments(getArray(response)),
      (response) => setTransactions(getArray(response)),
    ];

    requests.forEach((result, index) => {
      if (result.status === "fulfilled") setters[index](result.value);
    });

    const failures = requests.filter((result) => result.status === "rejected");
    if (failures.length === requests.length) {
      setError("Dashboard reports could not be loaded. Check the backend, admin login and API URL.");
    } else if (failures.length > 0) {
      setError(`${failures.length} report section(s) could not be loaded. Other available sections are displayed.`);
    }

    setUpdated(new Date().toLocaleTimeString("en-IN"));
    setLoading(false);
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const stats = [
    ["Parts in catalogue", report.totalParts, `${report.activeParts ?? "—"} active parts`, Package, "blue"],
    ["Total stock units", report.totalStockUnits, "Units currently recorded", Boxes, "purple"],
    ["Inventory purchase value", money(report.inventoryPurchaseValue), "Value of current stock", IndianRupee, "green"],
    ["Total revenue", money(report.totalRevenue), "Successful payments", IndianRupee, "green"],
    ["Outstanding balance", money(report.outstandingBalance), "Amount still due", Receipt, "orange"],
    ["Total invoices", report.totalInvoices, `${report.paidInvoices ?? 0} paid · ${report.partialInvoices ?? 0} partial · ${report.unpaidInvoices ?? 0} unpaid`, ClipboardList, "blue"],
    ["Low-stock parts", report.lowStockCount, "At or below reorder level", AlertTriangle, "orange"],
    ["Out-of-stock parts", report.outOfStockCount, "Active parts with zero stock", AlertTriangle, "red"],
    ["Stock received", report.stockInQuantity, "Total stock-in quantity", ArrowDownToLine, "green"],
    ["Stock issued", report.stockOutQuantity, "Total stock-out quantity", ArrowUpFromLine, "purple"],
    ["Inventory transactions", report.totalInventoryTransactions, "Recorded stock movements", ClipboardList, "blue"],
    ["Total invoice value", money(report.totalInvoiceValue), "Value of generated invoices", Receipt, "purple"],
  ];

  return (
    <div className="page">
      <div className="page-heading">
        <div>
          <div className="eyebrow">WORKSHOP REPORTS</div>
          <h1>Dashboard</h1>
          <p>Inventory, invoices, payments and workshop stock movement.</p>
        </div>
        <button className="button secondary" onClick={load} disabled={loading}>
          <RefreshCw size={15} /> {loading ? "Refreshing…" : "Refresh data"}
        </button>
      </div>

      {error && <div className="notice warning">{error}</div>}

      <div className="section-title">
        <h2>Business at a glance</h2>
        <small>{loading ? "Loading live reports…" : `Updated ${updated}`}</small>
      </div>

      <section className="stats-grid">
        {stats.map(([label, value, caption, Icon, tone]) => (
          <StatCard
            key={label}
            label={label}
            value={value ?? "—"}
            caption={caption}
            icon={Icon}
            tone={tone}
          />
        ))}
      </section>

      <section
        className="chart-grid"
        style={{ gridTemplateColumns: "repeat(auto-fit,minmax(min(100%,420px),1fr))" }}
      >
        <ReportTable
          title="Outstanding invoices"
          rows={outstanding}
          emptyText="No outstanding invoices."
          columns={[
            { key: "invoiceNumber", label: "Invoice" },
            { key: "totalAmount", label: "Total", render: money },
            { key: "paidAmount", label: "Paid", render: money },
            { key: "outstandingAmount", label: "Due", render: money },
            { key: "status", label: "Status" },
          ]}
        />
        <ReportTable
          title="Low-stock parts"
          rows={lowStock}
          emptyText="No low-stock parts."
          columns={[
            { key: "partId", label: "ID" },
            { key: "partName", label: "Part" },
            { key: "quantityInStock", label: "In stock" },
            { key: "reorderLevel", label: "Reorder level" },
          ]}
        />
        <ReportTable
          title="Out-of-stock parts"
          rows={outOfStock}
          emptyText="No out-of-stock parts."
          columns={[
            { key: "partId", label: "ID" },
            { key: "partName", label: "Part" },
            { key: "quantityInStock", label: "In stock" },
            { key: "category", label: "Category" },
          ]}
        />
        <ReportTable
          title="Recent successful payments"
          rows={payments}
          emptyText="No successful payments recorded."
          columns={[
            { key: "paymentId", label: "Payment ID" },
            { key: "amount", label: "Amount", render: money },
            { key: "paymentMethod", label: "Method" },
            { key: "paymentDate", label: "Date", render: date },
          ]}
        />
        <ReportTable
          title="Recent inventory transactions"
          rows={transactions}
          emptyText="No inventory transactions recorded."
          columns={[
            { key: "transactionId", label: "Transaction ID" },
            { key: "transactionType", label: "Type" },
            { key: "quantity", label: "Quantity" },
            { key: "createdAt", label: "Date", render: date },
          ]}
        />
      </section>

      <div className="footnote">
        AutoCare Workshop Management · Values are returned by the Spring Boot reporting APIs.
        Customer, vehicle, appointment and mechanic totals are not included in this report.
      </div>
    </div>
  );
}
