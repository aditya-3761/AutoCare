
import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  Gauge,
  LogOut,
  Wrench,
  RefreshCw,
  Car,
  CalendarDays,
  Clock3,
  ClipboardList,
  CheckCircle2,
  AlertCircle,
  PlayCircle,
  Plus,
  Save,
} from "lucide-react";

import api from "../api/axiosInstance";

export default function MechanicDashboard() {
  const navigate = useNavigate();

  const [user, setUser] = useState({});
  const [jobs, setJobs] = useState([]);
  const [records, setRecords] = useState([]);
  const [loading, setLoading] = useState(true);
  const [savingId, setSavingId] = useState(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [filter, setFilter] = useState("ALL");

  const [forms, setForms] = useState({});
  const [parts, setParts] = useState([]);
  const [partSelections, setPartSelections] = useState({});
  const [usingPartId, setUsingPartId] = useState(null);

// Additional Work Request States
  const [additionalWork, setAdditionalWork] = useState([]);
  const [additionalForms, setAdditionalForms] = useState({});
  const [submittingAdditionalId, setSubmittingAdditionalId] = useState(null);

  const logout = () => {
    localStorage.removeItem("autocare_token");
    localStorage.removeItem("autocare_user");
    navigate("/login", { replace: true });
  };

  const showError = (err, fallback) =>
    err.response?.data?.message ||
    err.response?.data?.detail ||
    err.response?.data?.error ||
    fallback;

  const loadData = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      setUser(JSON.parse(localStorage.getItem("autocare_user") || "{}"));
    } catch {
      setUser({});
    }

    try {
      const [jobsResponse, recordsResponse, partsResponse, additionalResponse] = await Promise.all([
        api.get("/appointments/mechanic/my-jobs"),
        api.get("/service-records/my-records"),
        api.get("/parts"),
        api.get("/service-records/my-additional-work"),
      ]);

      setJobs(Array.isArray(jobsResponse.data) ? jobsResponse.data : []);
      setRecords(Array.isArray(recordsResponse.data) ? recordsResponse.data : []);
      setParts(Array.isArray(partsResponse.data) ? partsResponse.data.filter((part) => part.active !== false) : []);
      setAdditionalWork(Array.isArray(additionalResponse.data) ? additionalResponse.data : []);
      setForms({});
    } catch (err) {
      setError(showError(err, "Unable to load your mechanic workspace."));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const getRecordForAppointment = (appointmentId) =>
    records.find(
      (record) =>
        Number(record.appointment?.appointmentId) === Number(appointmentId)
    );

  const getForm = (record) =>
    forms[record.recordId] || {
      inspectionDetails: record.inspectionDetails || "",
      workDescription: record.workDescription || "",
      laborCost: record.laborCost ?? "",
    };

  const updateForm = (recordId, field, value) => {
    setForms((previous) => ({
      ...previous,
      [recordId]: {
        ...(previous[recordId] || {}),
        [field]: value,
      },
    }));
  };

  const createServiceRecord = async (job) => {
    const appointmentId = job.appointmentId;

    if (!window.confirm(`Create a service record for appointment #${appointmentId}?`)) {
      return;
    }

    setSavingId(appointmentId);
    setError("");
    setNotice("");

    try {
      await api.post("/service-records", {
        appointment: { appointmentId },
        inspectionDetails: "",
        workDescription: "",
        laborCost: 0,
      });

      setNotice(`Service record created for appointment #${appointmentId}.`);
      await loadData();
    } catch (err) {
      setError(showError(err, "Unable to create the service record."));
    } finally {
      setSavingId(null);
    }
  };

  const saveRecordDetails = async (record) => {
    const form = getForm(record);

    if (!form.inspectionDetails.trim() || !form.workDescription.trim()) {
      setError("Enter both inspection details and work description.");
      return;
    }

    const laborCost = Number(form.laborCost);

    if (!Number.isFinite(laborCost) || laborCost < 0) {
      setError("Enter a valid non-negative labor cost.");
      return;
    }

    setSavingId(record.recordId);
    setError("");
    setNotice("");

    try {
      await api.put(`/service-records/${record.recordId}`, {
        inspectionDetails: form.inspectionDetails,
        workDescription: form.workDescription,
        laborCost,
      });

      setNotice(`Service record #${record.recordId} updated.`);
      await loadData();
    } catch (err) {
      setError(showError(err, "Unable to save service record details."));
    } finally {
      setSavingId(null);
    }
  };

  const updateRecordStatus = async (record, newStatus) => {
    const form = getForm(record);
    const message =
      newStatus === "IN_PROGRESS"
        ? "Save the service details and start this job?"
        : "Save the service details and complete this job? The backend will generate an invoice automatically.";

    if (!window.confirm(message)) return;

    if (!form.inspectionDetails.trim() || !form.workDescription.trim()) {
      setError("Enter both inspection details and work description before changing the status.");
      return;
    }

    const laborCost = Number(form.laborCost);
    if (!Number.isFinite(laborCost) || laborCost < 0) {
      setError("Enter a valid non-negative labor cost before changing the status.");
      return;
    }

    setSavingId(record.recordId);
    setError("");
    setNotice("");

    try {
      // Persist the latest form values first so the backend transitions
      // the record using the current inspection, work description and cost.
      await api.put(`/service-records/${record.recordId}`, {
        inspectionDetails: form.inspectionDetails.trim(),
        workDescription: form.workDescription.trim(),
        laborCost,
      });

      await api.patch(`/service-records/${record.recordId}/status`, null, {
        params: { status: newStatus },
      });

      setNotice(
        newStatus === "IN_PROGRESS"
          ? `Service record #${record.recordId} saved and started.`
          : `Service record #${record.recordId} completed. The backend automatically generated its invoice.`
      );

      await loadData();
    } catch (err) {
      setError(showError(err, "Unable to save details or update service status."));
    } finally {
      setSavingId(null);
    }
  };

  const updatePartSelection = (recordId, field, value) => {
    setPartSelections((previous) => ({
      ...previous,
      [recordId]: {
        partId: previous[recordId]?.partId || "",
        quantity: previous[recordId]?.quantity || "1",
        [field]: value,
      },
    }));
  };

  const usePartForRecord = async (record) => {
    const selection = partSelections[record.recordId] || {};
    const partId = Number(selection.partId);
    const quantity = Number(selection.quantity);

    if (record.status !== "IN_PROGRESS") {
      setError("Spare parts can only be used on an IN_PROGRESS service record.");
      return;
    }
    if (!Number.isInteger(partId) || partId <= 0) {
      setError("Please select a spare part.");
      return;
    }
    if (!Number.isInteger(quantity) || quantity <= 0) {
      setError("Enter a valid quantity greater than zero.");
      return;
    }

    const selectedPart = parts.find((part) => Number(part.partId ?? part.id) === partId);
    const partName = selectedPart?.partName || selectedPart?.name || `Part #${partId}`;
    if (!window.confirm(`Use ${quantity} unit(s) of ${partName} for service record #${record.recordId}? Stock will be deducted.`)) {
      return;
    }

    setUsingPartId(record.recordId);
    setError("");
    setNotice("");

    try {
      await api.post(`/parts/service-records/${record.recordId}/use`, null, {
        params: { partId, quantity },
      });
      setNotice(`${partName} (${quantity}) added to service record #${record.recordId}. Inventory stock has been updated.`);
      setPartSelections((previous) => ({
        ...previous,
        [record.recordId]: { partId: "", quantity: "1" },
      }));
      await loadData();
    } catch (err) {
      setError(showError(err, "Unable to use this spare part. Check stock and service record status."));
    } finally {
      setUsingPartId(null);
    }
  };

  const updateAdditionalForm = (recordId, fieldName, value) => {
    setAdditionalForms((previous) => ({
      ...previous,
      [recordId]: {
        workType: previous[recordId]?.workType || "REPAIR",
        title: previous[recordId]?.title || "",
        description: previous[recordId]?.description || "",
        amount: previous[recordId]?.amount || "",
        [fieldName]: value,
      },
    }));
  };

  const submitAdditionalWork = async (record) => {
    const form = additionalForms[record.recordId] || {};
    if (!form.title?.trim()) {
      setError("Enter a repair or replacement title.");
      return;
    }
    const amount = Number(form.amount);
    if (!Number.isFinite(amount) || amount < 0) {
      setError("Enter a valid estimated amount.");
      return;
    }

    setSubmittingAdditionalId(record.recordId);
    setError("");
    setNotice("");
    try {
      await api.post(`/service-records/${record.recordId}/additional-work`, {
        workType: form.workType || "REPAIR",
        title: form.title.trim(),
        description: form.description || "",
        amount,
      });
      setNotice("Additional work request sent to the customer for approval.");
      setAdditionalForms((previous) => ({
        ...previous,
        [record.recordId]: { workType: "REPAIR", title: "", description: "", amount: "" },
      }));
      await loadData();
    } catch (err) {
      setError(showError(err, "Unable to send the additional work request."));
    } finally {
      setSubmittingAdditionalId(null);
    }
  };

  const completeAdditionalWork = async (request) => {
    if (!window.confirm("Mark this approved additional work as completed?")) return;
    setSubmittingAdditionalId(request.serviceRecord?.recordId || request.requestId);
    setError("");
    setNotice("");
    try {
      await api.patch(`/service-records/additional-work/${request.requestId}/complete`);
      setNotice("Approved additional work marked as completed.");
      await loadData();
    } catch (err) {
      setError(showError(err, "Unable to complete additional work."));
    } finally {
      setSubmittingAdditionalId(null);
    }
  };

  const filteredJobs = jobs.filter((job) => {
    const record = getRecordForAppointment(job.appointmentId);

    if (filter === "ALL") return true;
    if (filter === "COMPLETED") return record?.status === "COMPLETED";
    if (filter === "ACTIVE") {
      return (
        job.status === "CONFIRMED" ||
        job.status === "IN_PROGRESS" ||
        record?.status === "PENDING" ||
        record?.status === "IN_PROGRESS"
      );
    }

    return job.status === filter;
  });

  const completedCount = records.filter(
    (record) => record.status === "COMPLETED"
  ).length;

  const activeCount = records.filter(
    (record) =>
      record.status === "PENDING" || record.status === "IN_PROGRESS"
  ).length;

  const confirmedWithoutRecord = jobs.filter(
    (job) =>
      job.status === "CONFIRMED" &&
      !getRecordForAppointment(job.appointmentId)
  ).length;

  const money = (value) =>
    `₹${Number(value || 0).toLocaleString("en-IN", {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })}`;

  const formatDate = (value) => {
    if (!value) return "—";

    const date = new Date(`${value}T00:00:00`);

    return Number.isNaN(date.getTime())
      ? value
      : date.toLocaleDateString("en-IN", {
          day: "numeric",
          month: "short",
          year: "numeric",
        });
  };

  const statusStyle = (status) => {
    const styles = {
      REQUESTED: ["#92400e", "#fef3c7"],
      CONFIRMED: ["#1d4ed8", "#dbeafe"],
      IN_PROGRESS: ["#6d28d9", "#ede9fe"],
      PENDING: ["#92400e", "#fef3c7"],
      COMPLETED: ["#15803d", "#dcfce7"],
      CANCELLED: ["#b91c1c", "#fee2e2"],
      REJECTED: ["#b91c1c", "#fee2e2"],
    };

    return styles[status] || ["#475569", "#f1f5f9"];
  };

  const badge = (status) => {
    const [color, background] = statusStyle(status);

    return (
      <span style={{
        color,
        background,
        borderRadius: 20,
        padding: "6px 10px",
        fontSize: 11,
        fontWeight: 800,
        whiteSpace: "nowrap",
      }}>
        {(status || "UNKNOWN").replaceAll("_", " ")}
      </span>
    );
  };

  const panel = {
    background: "#fff",
    border: "1px solid #e5eaf1",
    borderRadius: 14,
    padding: 20,
    marginBottom: 16,
  };

  const inputStyle = {
    width: "100%",
    boxSizing: "border-box",
    padding: "11px 12px",
    border: "1px solid #dbe2ec",
    borderRadius: 8,
    fontSize: 13,
    color: "#172033",
    background: "#fff",
  };

  const primaryButton = {
    border: 0,
    borderRadius: 8,
    padding: "10px 14px",
    background: "#2563eb",
    color: "#fff",
    fontWeight: 700,
    cursor: "pointer",
    fontSize: 12,
  };

  const field = (label, value, onChange, type = "text") => (
    <label style={{
      display: "grid",
      gap: 7,
      fontSize: 12,
      fontWeight: 700,
      color: "#475569",
    }}>
      {label}
      <input
        type={type}
        value={value}
        onChange={onChange}
        style={inputStyle}
        min={type === "number" ? "0" : undefined}
        step={type === "number" ? "0.01" : undefined}
      />
    </label>
  );

  const getCustomerName = (job) =>
    job.customer?.name ||
    job.customer?.fullName ||
    job.customer?.customerName ||
    "Customer";

  const getVehicleName = (job) =>
    [
      job.vehicle?.brand || job.vehicle?.make,
      job.vehicle?.model,
    ].filter(Boolean).join(" ") ||
    job.vehicle?.registrationNumber ||
    "Vehicle details unavailable";

  const getServiceName = (job) =>
    job.service?.serviceName ||
    job.service?.name ||
    "Service";

  return (
    <div style={{
      minHeight: "100vh",
      background: "#f4f7fb",
      color: "#172033",
    }}>
      <header style={{
        background: "#fff",
        borderBottom: "1px solid #e5eaf1",
        padding: "14px 5%",
        display: "flex",
        justifyContent: "space-between",
        alignItems: "center",
        gap: 12,
        flexWrap: "wrap",
      }}>
        <div style={{ display: "flex", alignItems: "center", gap: 11 }}>
          <span style={{
            width: 42,
            height: 42,
            borderRadius: 11,
            background: "#2563eb",
            color: "#fff",
            display: "grid",
            placeItems: "center",
          }}>
            <Gauge size={23} />
          </span>
          <span>
            <b style={{ fontSize: 20 }}>AutoCare</b>
            <small style={{
              display: "block",
              color: "#64748b",
              fontSize: 9,
              letterSpacing: 1,
            }}>
              MECHANIC WORKSPACE
            </small>
          </span>
        </div>

        <div style={{ display: "flex", alignItems: "center", gap: 13 }}>
          <b style={{ fontSize: 13 }}>
            <Wrench size={15} style={{ verticalAlign: "middle" }} />{" "}
            {user.fullName || "Mechanic"}
          </b>
          <button className="portal-logout" onClick={logout}>
            <LogOut size={15} /> Sign out
          </button>
        </div>
      </header>

      <main style={{
        maxWidth: 1250,
        margin: "auto",
        padding: "28px clamp(14px,4vw,36px)",
      }}>
        <section style={{
          background: "linear-gradient(115deg,#1d4ed8,#4338ca)",
          color: "#fff",
          borderRadius: 16,
          padding: "25px clamp(18px,3vw,30px)",
          marginBottom: 20,
        }}>
          <div style={{ fontSize: 10, letterSpacing: 1.5, fontWeight: 800 }}>
            MECHANIC DASHBOARD
          </div>
          <h1 style={{ margin: "9px 0", fontSize: 27 }}>
            Welcome, {user.fullName || "Mechanic"}!
          </h1>
          <p style={{ margin: 0, fontSize: 13, opacity: 0.9 }}>
            Manage assigned jobs, record workshop work and complete service records.
          </p>
        </section>

        <div style={{
          display: "grid",
          gridTemplateColumns: "repeat(auto-fit,minmax(170px,1fr))",
          gap: 14,
          marginBottom: 20,
        }}>
          {[
            ["Assigned Appointments", jobs.length, ClipboardList, "#2563eb"],
            ["Active Service Records", activeCount, Wrench, "#7c3aed"],
            ["Completed Services", completedCount, CheckCircle2, "#16a34a"],
            ["Awaiting Service Record", confirmedWithoutRecord, Clock3, "#d97706"],
          ].map(([label, value, Icon, color]) => (
            <div key={label} style={panel}>
              <Icon size={23} color={color} />
              <div style={{ fontSize: 27, fontWeight: 800, marginTop: 10 }}>
                {value}
              </div>
              <div style={{ color: "#64748b", fontSize: 12, marginTop: 4 }}>
                {label}
              </div>
            </div>
          ))}
        </div>

        <div style={{
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          gap: 12,
          flexWrap: "wrap",
          marginBottom: 15,
        }}>
          <div>
            <h2 style={{ margin: 0 }}>My Assigned Jobs</h2>
            <p style={{ margin: "5px 0 0", color: "#64748b", fontSize: 12 }}>
              Appointments assigned to your mechanic account.
            </p>
          </div>

          <button
            style={{ ...primaryButton, background: "#fff", color: "#2563eb", border: "1px solid #dbeafe" }}
            onClick={loadData}
            disabled={loading}
          >
            <RefreshCw size={14} style={{ verticalAlign: "middle" }} /> Refresh
          </button>
        </div>

        {error && (
          <div style={{
            padding: 13,
            background: "#fee2e2",
            color: "#991b1b",
            borderRadius: 9,
            marginBottom: 15,
            fontSize: 13,
          }}>
            <AlertCircle size={15} style={{ verticalAlign: "middle" }} /> {error}
          </div>
        )}

        {notice && (
          <div style={{
            padding: 13,
            background: "#dcfce7",
            color: "#166534",
            borderRadius: 9,
            marginBottom: 15,
            fontSize: 13,
          }}>
            <CheckCircle2 size={15} style={{ verticalAlign: "middle" }} /> {notice}
          </div>
        )}

        <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 15 }}>
          {["ALL", "ACTIVE", "COMPLETED"].map((item) => (
            <button
              key={item}
              onClick={() => setFilter(item)}
              style={{
                ...primaryButton,
                background: filter === item ? "#2563eb" : "#fff",
                color: filter === item ? "#fff" : "#475569",
                border: "1px solid #dbe2ec",
              }}
            >
              {item}
            </button>
          ))}
        </div>

        {loading ? (
          <section style={{ ...panel, textAlign: "center", padding: 40 }}>
            <RefreshCw size={24} />
            <p>Loading assigned appointments...</p>
          </section>
        ) : filteredJobs.length === 0 ? (
          <section style={{ ...panel, textAlign: "center", padding: 40 }}>
            <ClipboardList size={38} color="#94a3b8" />
            <h3>No appointments found</h3>
            <p style={{ color: "#64748b", fontSize: 13 }}>
              Assigned appointments will appear here.
            </p>
          </section>
        ) : (
          <div style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit,minmax(290px,1fr))",
            gap: 16,
          }}>
            {filteredJobs.map((job) => {
              const record = getRecordForAppointment(job.appointmentId);
              const form = record ? getForm(record) : null;
              const busy = savingId === (record?.recordId || job.appointmentId);

              return (
                <article key={job.appointmentId} style={panel}>
                  <div style={{
                    display: "flex",
                    justifyContent: "space-between",
                    gap: 10,
                    alignItems: "center",
                    flexWrap: "wrap",
                  }}>
                    <b>Appointment #{job.appointmentId}</b>
                    {badge(record?.status || job.status)}
                  </div>

                  <div style={{
                    display: "grid",
                    gap: 11,
                    margin: "17px 0",
                    fontSize: 13,
                  }}>
                    <div>
                      <b>Customer</b>
                      <div style={{ color: "#64748b", marginTop: 4 }}>
                        {getCustomerName(job)}
                      </div>
                    </div>
                    <div>
                      <b>Vehicle</b>
                      <div style={{ color: "#64748b", marginTop: 4 }}>
                        <Car size={14} style={{ verticalAlign: "middle" }} />{" "}
                        {getVehicleName(job)}
                      </div>
                      <div style={{ color: "#64748b", fontSize: 12 }}>
                        {job.vehicle?.registrationNumber || ""}
                      </div>
                    </div>
                    <div>
                      <b>Service</b>
                      <div style={{ color: "#64748b", marginTop: 4 }}>
                        {getServiceName(job)}
                      </div>
                    </div>
                    <div style={{ color: "#64748b", fontSize: 12 }}>
                      <CalendarDays size={14} style={{ verticalAlign: "middle" }} />{" "}
                      {formatDate(job.appointmentDate)}{" "}
                      <Clock3 size={14} style={{ verticalAlign: "middle", marginLeft: 8 }} />{" "}
                      {job.appointmentTime || "—"}
                    </div>
                    {job.problemDescription && (
                      <div style={{
                        background: "#f8fafc",
                        padding: 10,
                        borderRadius: 8,
                        color: "#475569",
                        fontSize: 12,
                      }}>
                        <b>Customer problem:</b> {job.problemDescription}
                      </div>
                    )}
                  </div>

                  {!record && job.status === "CONFIRMED" && (
                    <button
                      style={{ ...primaryButton, width: "100%" }}
                      disabled={busy}
                      onClick={() => createServiceRecord(job)}
                    >
                      <Plus size={14} style={{ verticalAlign: "middle" }} />{" "}
                      {busy ? "Creating..." : "Create Service Record"}
                    </button>
                  )}

                  {record && (
                    <div style={{
                      borderTop: "1px solid #e5eaf1",
                      paddingTop: 15,
                      marginTop: 12,
                    }}>
                      <div style={{
                        display: "flex",
                        justifyContent: "space-between",
                        gap: 8,
                        alignItems: "center",
                        marginBottom: 12,
                      }}>
                        <b>Service Record #{record.recordId}</b>
                        {badge(record.status)}
                      </div>

                      {record.status !== "COMPLETED" ? (
                        <div style={{ display: "grid", gap: 12 }}>
                          {field(
                            "Inspection Details",
                            form.inspectionDetails,
                            (event) => updateForm(record.recordId, "inspectionDetails", event.target.value)
                          )}
                          <label style={{
                            display: "grid",
                            gap: 7,
                            fontSize: 12,
                            fontWeight: 700,
                            color: "#475569",
                          }}>
                            Work Description
                            <textarea
                              rows={3}
                              style={{ ...inputStyle, resize: "vertical" }}
                              value={form.workDescription}
                              onChange={(event) => updateForm(record.recordId, "workDescription", event.target.value)}
                            />
                          </label>
                          {field(
                            "Labor Cost (₹)",
                            form.laborCost,
                            (event) => updateForm(record.recordId, "laborCost", event.target.value),
                            "number"
                          )}

                          <button
                            style={{ ...primaryButton, background: "#475569" }}
                            disabled={busy}
                            onClick={() => saveRecordDetails(record)}
                          >
                            <Save size={14} style={{ verticalAlign: "middle" }} /> Save Service Details
                          </button>

                          {record.status === "IN_PROGRESS" && (
                            <section style={{
                              border: "1px solid #e9d5ff",
                              background: "#faf5ff",
                              borderRadius: 10,
                              padding: 13,
                              display: "grid",
                              gap: 10,
                            }}>
                              <b style={{ fontSize: 13 }}>Additional Repair / Replacement</b>
                              <p style={{ margin: 0, color: "#64748b", fontSize: 11 }}>
                                Send the customer a request. You can perform the work only after approval.
                              </p>
                              <select
                                value={additionalForms[record.recordId]?.workType || "REPAIR"}
                                onChange={(event) => updateAdditionalForm(record.recordId, "workType", event.target.value)}
                                style={inputStyle}
                              >
                                <option value="REPAIR">Additional Repair</option>
                                <option value="REPLACEMENT">Part Replacement</option>
                              </select>
                              <input
                                value={additionalForms[record.recordId]?.title || ""}
                                onChange={(event) => updateAdditionalForm(record.recordId, "title", event.target.value)}
                                placeholder="Repair / replacement title"
                                style={inputStyle}
                              />
                              <textarea
                                rows={2}
                                value={additionalForms[record.recordId]?.description || ""}
                                onChange={(event) => updateAdditionalForm(record.recordId, "description", event.target.value)}
                                placeholder="Explain why this work is required"
                                style={{ ...inputStyle, resize: "vertical" }}
                              />
                              <input
                                type="number"
                                min="0"
                                step="0.01"
                                value={additionalForms[record.recordId]?.amount || ""}
                                onChange={(event) => updateAdditionalForm(record.recordId, "amount", event.target.value)}
                                placeholder="Estimated amount (₹)"
                                style={inputStyle}
                              />
                              <button
                                style={{ ...primaryButton, background: "#7c3aed" }}
                                disabled={submittingAdditionalId === record.recordId || busy}
                                onClick={() => submitAdditionalWork(record)}
                              >
                                {submittingAdditionalId === record.recordId ? "Sending..." : "Send for Customer Approval"}
                              </button>
                              <div style={{ display: "grid", gap: 8 }}>
                                {additionalWork
                                  .filter((item) => Number(item.serviceRecord?.recordId) === Number(record.recordId))
                                  .map((item) => (
                                    <div key={item.requestId} style={{
                                      background: "#fff", border: "1px solid #e9d5ff",
                                      borderRadius: 8, padding: 10, fontSize: 12,
                                    }}>
                                      <div style={{ display: "flex", justifyContent: "space-between", gap: 8, flexWrap: "wrap" }}>
                                        <b>{item.title}</b>
                                        <b style={{ color: item.status === "REJECTED" ? "#b91c1c" : item.status === "COMPLETED" ? "#15803d" : "#7c3aed" }}>
                                          {item.status}
                                        </b>
                                      </div>
                                      <div style={{ color: "#64748b", marginTop: 4 }}>
                                        {item.workType} · {money(item.amount)}
                                      </div>
                                      {item.description && <p style={{ margin: "5px 0 0", color: "#64748b" }}>{item.description}</p>}
                                      {item.status === "APPROVED" && (
                                        <button
                                          style={{ ...primaryButton, background: "#16a34a", marginTop: 8 }}
                                          disabled={submittingAdditionalId === record.recordId}
                                          onClick={() => completeAdditionalWork(item)}
                                        >
                                          Mark Additional Work Completed
                                        </button>
                                      )}
                                    </div>
                                  ))}
                              </div>
                            </section>
                          )}

                          {record.status === "IN_PROGRESS" && (
                            <section style={{
                              border: "1px solid #dbeafe",
                              background: "#f8fbff",
                              borderRadius: 10,
                              padding: 13,
                              display: "grid",
                              gap: 10,
                            }}>
                              <b style={{ fontSize: 13 }}>Spare Parts Used</b>
                              <p style={{ margin: 0, color: "#64748b", fontSize: 11 }}>
                                Select a part and quantity. Stock is deducted automatically after submission.
                              </p>
                              {parts.length === 0 ? (
                                <p style={{ margin: 0, color: "#b45309", fontSize: 12 }}>
                                  No active spare parts are currently available.
                                </p>
                              ) : (
                                <>
                                  <label style={{ display: "grid", gap: 6, fontSize: 12, fontWeight: 700, color: "#475569" }}>
                                    Select Part
                                    <select
                                      value={partSelections[record.recordId]?.partId || ""}
                                      onChange={(event) => updatePartSelection(record.recordId, "partId", event.target.value)}
                                      style={inputStyle}
                                    >
                                      <option value="">Choose a spare part</option>
                                      {parts.map((part) => {
                                        const id = part.partId ?? part.id;
                                        const name = part.partName || part.name || `Part #${id}`;
                                        const stock = part.quantityInStock ?? part.stockQuantity ?? part.quantity ?? "—";
                                        return (
                                          <option key={id} value={id} disabled={Number(stock) <= 0}>
                                            {name} · Stock: {stock}
                                          </option>
                                        );
                                      })}
                                    </select>
                                  </label>
                                  <label style={{ display: "grid", gap: 6, fontSize: 12, fontWeight: 700, color: "#475569" }}>
                                    Quantity
                                    <input
                                      type="number"
                                      min="1"
                                      step="1"
                                      value={partSelections[record.recordId]?.quantity || "1"}
                                      onChange={(event) => updatePartSelection(record.recordId, "quantity", event.target.value)}
                                      style={inputStyle}
                                    />
                                  </label>
                                  <button
                                    style={{ ...primaryButton, background: "#0f766e" }}
                                    disabled={usingPartId === record.recordId || busy}
                                    onClick={() => usePartForRecord(record)}
                                  >
                                    {usingPartId === record.recordId ? "Adding Part..." : "Add Part to Service"}
                                  </button>
                                </>
                              )}
                            </section>
                          )}

                          {record.status === "PENDING" && (
                            <button
                              style={{ ...primaryButton, background: "#7c3aed" }}
                              disabled={busy}
                              onClick={() => updateRecordStatus(record, "IN_PROGRESS")}
                            >
                              <PlayCircle size={14} style={{ verticalAlign: "middle" }} /> Start Work
                            </button>
                          )}

                          {record.status === "IN_PROGRESS" && (
                            <button
                              style={{ ...primaryButton, background: "#16a34a" }}
                              disabled={busy}
                              onClick={() => updateRecordStatus(record, "COMPLETED")}
                            >
                              <CheckCircle2 size={14} style={{ verticalAlign: "middle" }} /> Complete Service
                            </button>
                          )}
                        </div>
                      ) : (
                        <div style={{
                          background: "#dcfce7",
                          color: "#166534",
                          padding: 12,
                          borderRadius: 8,
                          fontSize: 12,
                        }}>
                          <CheckCircle2 size={15} style={{ verticalAlign: "middle" }} />{" "}
                          Service completed. Labor cost: {money(record.laborCost)}
                          <p style={{ margin: "7px 0 0" }}>
                            The backend automatically generates the invoice when the record is completed.
                          </p>
                        </div>
                      )}
                    </div>
                  )}

                  {!record && job.status !== "CONFIRMED" && (
                    <div style={{
                      background: "#f8fafc",
                      color: "#64748b",
                      borderRadius: 8,
                      padding: 11,
                      fontSize: 12,
                    }}>
                      A service record can be created after Admin confirms this appointment.
                    </div>
                  )}
                </article>
              );
            })}
          </div>
        )}

        <footer style={{
          textAlign: "center",
          color: "#94a3b8",
          fontSize: 11,
          padding: "25px 0",
        }}>
          AutoCare Workshop Management System · Mechanic Portal
        </footer>
      </main>
    </div>
  );
}
