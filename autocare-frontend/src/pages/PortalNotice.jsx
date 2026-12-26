import MechanicDashboard from "./MechanicDashboard";
import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  Gauge,
  LogOut,
  Wrench,
  UserRound,
  Clock3,
  RefreshCw,
  Car,
  CalendarDays,
  CheckCircle2,
  PlayCircle,
  ClipboardList,
  AlertCircle,
  LayoutDashboard,
  User,
  Plus,
  FileText,
  CreditCard,
  Save,
  Wallet,
  CalendarCheck,
  Fuel,
  X,
} from "lucide-react";

import api from "../api/axiosInstance";


function CustomerDashboard({ user, logout }) {
  const [activeTab, setActiveTab] = useState("dashboard");
  const [profile, setProfile] = useState({});
  const [vehicles, setVehicles] = useState([]);
  const [services, setServices] = useState([]);
  const [appointments, setAppointments] = useState([]);
  const [history, setHistory] = useState([]);
  const [invoices, setInvoices] = useState([]);
  const [additionalWork, setAdditionalWork] = useState([]);
  const [paymentHistory, setPaymentHistory] = useState([]);
  const [selectedPaymentInvoice, setSelectedPaymentInvoice] = useState("");
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [profileForm, setProfileForm] = useState({
    name: "", phone: "", address: "",
  });
  const [vehicleForm, setVehicleForm] = useState({
    registrationNumber: "", brand: "", model: "",
    manufacturingYear: "", fuelType: "PETROL",
    color: "", currentMileage: "",
  });
  const [bookingForm, setBookingForm] = useState({
    vehicleId: "", serviceId: "", appointmentDate: "",
    appointmentTime: "", problemDescription: "",
  });
  const [paymentForm, setPaymentForm] = useState({
    invoiceId: "", amount: "", paymentMethod: "UPI",
  });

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
          day: "numeric", month: "short", year: "numeric",
        });
  };

  const showError = (err, fallback) => {
    setError(
      err.response?.data?.message ||
      err.response?.data?.detail ||
      err.response?.data?.error ||
      fallback
    );
  };

  const loadData = async () => {
    setLoading(true);
    setError("");

    const endpoints = [
      "/customers/my-profile",
      "/vehicles/my-vehicles",
      "/services/available",
      "/appointments/my-appointments",
      "/service-records/my-history",
      "/invoices/my-invoices",
      "/service-records/my-additional-work",
    ];

    const results = await Promise.allSettled(
      endpoints.map((endpoint) => api.get(endpoint))
    );

    const valueAt = (index) =>
      results[index].status === "fulfilled"
        ? results[index].value.data
        : null;

    const customer = valueAt(0);
    const vehicleList = valueAt(1);
    const serviceList = valueAt(2);
    const appointmentList = valueAt(3);
    const historyList = valueAt(4);
    const invoiceList = valueAt(5);
    const additionalWorkList = valueAt(6);

    if (customer) {
      setProfile(customer);
      setProfileForm({
        name: customer.name || "",
        phone: customer.phone || "",
        address: customer.address || "",
      });
    }

    setVehicles(Array.isArray(vehicleList) ? vehicleList : []);
    setServices(Array.isArray(serviceList) ? serviceList : []);
    setAppointments(Array.isArray(appointmentList) ? appointmentList : []);
    setHistory(Array.isArray(historyList) ? historyList : []);
    setInvoices(Array.isArray(invoiceList) ? invoiceList : []);
    setAdditionalWork(Array.isArray(additionalWorkList) ? additionalWorkList : []);

    const failed = results
      .map((result, index) => result.status === "rejected" ? endpoints[index] : null)
      .filter(Boolean);

    if (failed.length === endpoints.length) {
      setError("Unable to load customer data. Check your login and backend connection.");
    } else if (failed.length > 0) {
      setError(`Some sections could not be loaded: ${failed.join(", ")}`);
    }

    setLoading(false);
  };

  useEffect(() => {
    loadData();
  }, []);

  const refresh = async () => {
    setNotice("");
    await loadData();
    setNotice("Dashboard refreshed.");
  };

  const saveProfile = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const response = await api.put("/customers/my-profile", profileForm);
      setProfile(response.data);
      setNotice("Profile updated successfully.");
    } catch (err) {
      showError(err, "Unable to update profile.");
    } finally {
      setSaving(false);
    }
  };

  const addVehicle = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const payload = {
        ...vehicleForm,
        registrationNumber: vehicleForm.registrationNumber.trim().toUpperCase(),
        manufacturingYear: Number(vehicleForm.manufacturingYear),
        currentMileage: vehicleForm.currentMileage === ""
          ? 0 : Number(vehicleForm.currentMileage),
      };
      await api.post("/vehicles", payload);
      setVehicleForm({
        registrationNumber: "", brand: "", model: "",
        manufacturingYear: "", fuelType: "PETROL",
        color: "", currentMileage: "",
      });
      setNotice("Vehicle registered successfully.");
      await loadData();
      setActiveTab("vehicles");
    } catch (err) {
      showError(err, "Unable to register vehicle.");
    } finally {
      setSaving(false);
    }
  };

  const bookAppointment = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const payload = {
        vehicle: { vehicleId: Number(bookingForm.vehicleId) },
        service: { serviceId: Number(bookingForm.serviceId) },
        appointmentDate: bookingForm.appointmentDate,
        appointmentTime: bookingForm.appointmentTime,
        problemDescription: bookingForm.problemDescription,
      };
      await api.post("/appointments/my", payload);
      setBookingForm({
        vehicleId: "", serviceId: "", appointmentDate: "",
        appointmentTime: "", problemDescription: "",
      });
      setNotice("Appointment request submitted. Await Admin confirmation.");
      await loadData();
      setActiveTab("appointments");
    } catch (err) {
      showError(err, "Unable to book appointment.");
    } finally {
      setSaving(false);
    }
  };

  const cancelAppointment = async (appointmentId) => {
    if (!window.confirm("Cancel this appointment?")) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      await api.patch(`/appointments/${appointmentId}/customer-cancel`);
      setNotice("Appointment cancelled successfully.");
      await loadData();
    } catch (err) {
      showError(err, "Unable to cancel appointment.");
    } finally {
      setSaving(false);
    }
  };

  const getOutstanding = async (invoice) => {
    try {
      const response = await api.get(
        `/payments/my-invoice/${invoice.invoiceId}/outstanding`
      );
      return Number(response.data || 0);
    } catch {
      // Until the outstanding-balance endpoint responds, use invoice total.
      // The backend still validates the submitted amount.
      return Number(invoice.totalAmount || 0);
    }
  };

  const chooseInvoiceForPayment = async (invoice) => {
    setSaving(true);
    setError("");
    try {
      const outstanding = await getOutstanding(invoice);
      setPaymentForm({
        invoiceId: String(invoice.invoiceId),
        amount: outstanding.toFixed(2),
        paymentMethod: "UPI",
      });
      setActiveTab("payments");
    } finally {
      setSaving(false);
    }
  };

  const makePayment = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError("");
    setNotice("");
    try {
      const response = await api.post(
        `/payments/my-invoice/${paymentForm.invoiceId}`,
        {
          amount: Number(paymentForm.amount),
          paymentMethod: paymentForm.paymentMethod,
        }
      );
      setNotice(
        `Simulated payment successful. Transaction reference: ${
          response.data?.transactionReference || "Generated"
        }`
      );
      setPaymentForm({
        invoiceId: "", amount: "", paymentMethod: "UPI",
      });
      await loadData();
      setActiveTab("payments");
    } catch (err) {
      showError(err, "Payment could not be processed.");
    } finally {
      setSaving(false);
    }
  };

  const loadPaymentHistory = async (invoiceId) => {
    setSaving(true);
    setError("");
    setSelectedPaymentInvoice(String(invoiceId));
    try {
      const response = await api.get(
        `/payments/my-invoice/${invoiceId}`
      );
      setPaymentHistory(Array.isArray(response.data) ? response.data : []);
    } catch (err) {
      showError(err, "Unable to load payment history.");
      setPaymentHistory([]);
    } finally {
      setSaving(false);
    }
  };

  const statusColors = {
    REQUESTED: ["#92400e", "#fef3c7"],
    CONFIRMED: ["#1d4ed8", "#dbeafe"],
    IN_PROGRESS: ["#6d28d9", "#ede9fe"],
    COMPLETED: ["#15803d", "#dcfce7"],
    CANCELLED: ["#b91c1c", "#fee2e2"],
    REJECTED: ["#b91c1c", "#fee2e2"],
    ISSUED: ["#1d4ed8", "#dbeafe"],
    PARTIAL: ["#92400e", "#fef3c7"],
    PAID: ["#15803d", "#dcfce7"],
    SUCCESS: ["#15803d", "#dcfce7"],
    PENDING: ["#92400e", "#fef3c7"],
    APPROVED: ["#15803d", "#dcfce7"],
  };

  const badge = (status) => {
    const [color, background] = statusColors[status] || ["#475569", "#f1f5f9"];
    return (
      <span style={{
        color, background, borderRadius: 20, padding: "6px 10px",
        fontSize: 11, fontWeight: 800, whiteSpace: "nowrap",
      }}>
        {(status || "UNKNOWN").replaceAll("_", " ")}
      </span>
    );
  };

  const panel = {
    background: "#fff",
    border: "1px solid #e5eaf1",
    borderRadius: 14,
    padding: 22,
    marginBottom: 18,
  };

  const inputStyle = {
    width: "100%", boxSizing: "border-box", padding: "11px 12px",
    border: "1px solid #dbe2ec", borderRadius: 8, fontSize: 13,
    background: "#fff", color: "#172033",
  };

  const primaryButton = {
    border: 0, borderRadius: 8, padding: "11px 15px",
    background: "#2563eb", color: "#fff", fontWeight: 700,
    cursor: "pointer", fontSize: 13,
  };

  const field = (label, value, onChange, type = "text", required = true) => (
    <label style={{
      display: "grid", gap: 7, fontSize: 12, fontWeight: 700,
      color: "#475569",
    }}>
      {label}
      <input
        type={type}
        value={value}
        onChange={onChange}
        required={required}
        min={type === "number" ? "0" : undefined}
        style={inputStyle}
      />
    </label>
  );

  const activeAppointments = appointments.filter((appointment) =>
    ["REQUESTED", "CONFIRMED", "IN_PROGRESS"].includes(appointment.status)
  );

  const navItems = [
    { id: "dashboard", label: "Overview", icon: LayoutDashboard },
    { id: "profile", label: "My Profile", icon: User },
    { id: "vehicles", label: "My Vehicles", icon: Car },
    { id: "book", label: "Book a Service", icon: Wrench },
    { id: "appointments", label: "Appointments", icon: CalendarDays },
    { id: "history", label: "Service History", icon: ClipboardList },
    { id: "invoices", label: "My Invoices", icon: FileText },
    { id: "payments", label: "Payments", icon: CreditCard },
  ];

  const statCards = [
    { label: "Registered Vehicles", value: vehicles.length, icon: Car, color: "#2563eb" },
    { label: "Active Appointments", value: activeAppointments.length, icon: CalendarCheck, color: "#7c3aed" },
    { label: "Service Records", value: history.length, icon: ClipboardList, color: "#16a34a" },
    { label: "Invoices", value: invoices.length, icon: FileText, color: "#d97706" },
  ];

  const renderDashboard = () => (
    <>
      <section style={{
        background: "linear-gradient(115deg,#1d4ed8,#4338ca)",
        borderRadius: 16, padding: "28px clamp(18px,3vw,32px)",
        color: "#fff", marginBottom: 20,
      }}>
        <div style={{ fontSize: 10, letterSpacing: 1.5, fontWeight: 800 }}>
          CUSTOMER WORKSPACE
        </div>
        <h1 style={{ fontSize: 28, margin: "10px 0" }}>
          Welcome back, {profile.name || user.fullName || "Customer"}!
        </h1>
        <p style={{ margin: 0, fontSize: 13, opacity: 0.9 }}>
          Manage your vehicles, book services and keep track of every visit.
        </p>
        <button
          style={{ ...primaryButton, background: "#fff", color: "#1d4ed8", marginTop: 18 }}
          onClick={() => setActiveTab("book")}
        >
          <Plus size={15} style={{ verticalAlign: "middle" }} /> Book a Service
        </button>
      </section>

      <div style={{
        display: "grid",
        gridTemplateColumns: "repeat(auto-fit,minmax(170px,1fr))",
        gap: 14, marginBottom: 20,
      }}>
        {statCards.map((item) => {
          const Icon = item.icon;
          return (
            <div key={item.label} style={panel}>
              <Icon size={23} color={item.color} />
              <div style={{ fontSize: 27, fontWeight: 800, marginTop: 12 }}>
                {item.value}
              </div>
              <div style={{ fontSize: 12, color: "#64748b", marginTop: 4 }}>
                {item.label}
              </div>
            </div>
          );
        })}
      </div>

      <section style={panel}>
        <div style={{
          display: "flex", justifyContent: "space-between",
          alignItems: "center", gap: 10, flexWrap: "wrap",
        }}>
          <h3 style={{ margin: 0 }}>Recent Appointments</h3>
          <button
            onClick={() => setActiveTab("appointments")}
            style={{ ...primaryButton, background: "#eff6ff", color: "#2563eb" }}
          >
            View All
          </button>
        </div>
        {appointments.length === 0 ? (
          <p style={{ color: "#64748b", fontSize: 13 }}>
            No appointments yet. Book your first service.
          </p>
        ) : appointments.slice(0, 5).map((appointment) => (
          <div key={appointment.appointmentId} style={{
            display: "flex", justifyContent: "space-between",
            alignItems: "center", gap: 12, flexWrap: "wrap",
            padding: "14px 0", borderBottom: "1px solid #edf0f5",
          }}>
            <div>
              <b>Appointment #{appointment.appointmentId}</b>
              <div style={{ color: "#64748b", fontSize: 12, marginTop: 4 }}>
                {appointment.service?.serviceName || "Service"} · {formatDate(appointment.appointmentDate)}
              </div>
            </div>
            {badge(appointment.status)}
          </div>
        ))}
      </section>
    </>
  );

  const renderProfile = () => (
    <section style={panel}>
      <h2 style={{ marginTop: 0 }}>My Profile</h2>
      <p style={{ color: "#64748b", fontSize: 13 }}>
        Update your contact information. Your login email is read-only here.
      </p>
      <form onSubmit={saveProfile} style={{
        display: "grid", gap: 15, maxWidth: 600,
      }}>
        {field("Full Name", profileForm.name,
          (event) => setProfileForm({ ...profileForm, name: event.target.value }))}
        {field("Email Address", profile.email || user.email || "",
          () => {}, "email", false)}
        {field("Phone Number", profileForm.phone,
          (event) => setProfileForm({ ...profileForm, phone: event.target.value }))}
        <label style={{ display: "grid", gap: 7, fontSize: 12, fontWeight: 700, color: "#475569" }}>
          Address
          <textarea
            value={profileForm.address}
            onChange={(event) => setProfileForm({ ...profileForm, address: event.target.value })}
            rows={3}
            style={{ ...inputStyle, resize: "vertical" }}
          />
        </label>
        <div>
          <button style={primaryButton} disabled={saving}>
            <Save size={14} style={{ verticalAlign: "middle" }} /> {saving ? "Saving..." : "Save Changes"}
          </button>
        </div>
      </form>
    </section>
  );

  const renderVehicles = () => (
    <>
      <section style={panel}>
        <h2 style={{ marginTop: 0 }}>Register a Vehicle</h2>
        <form onSubmit={addVehicle}>
          <div style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit,minmax(190px,1fr))",
            gap: 14,
          }}>
            {field("Registration Number", vehicleForm.registrationNumber,
              (event) => setVehicleForm({ ...vehicleForm, registrationNumber: event.target.value.toUpperCase() }))}
            {field("Brand", vehicleForm.brand,
              (event) => setVehicleForm({ ...vehicleForm, brand: event.target.value }))}
            {field("Model", vehicleForm.model,
              (event) => setVehicleForm({ ...vehicleForm, model: event.target.value }))}
            {field("Manufacturing Year", vehicleForm.manufacturingYear,
              (event) => setVehicleForm({ ...vehicleForm, manufacturingYear: event.target.value }), "number")}
            {field("Color", vehicleForm.color,
              (event) => setVehicleForm({ ...vehicleForm, color: event.target.value }))}
            {field("Current Mileage (km)", vehicleForm.currentMileage,
              (event) => setVehicleForm({ ...vehicleForm, currentMileage: event.target.value }), "number", false)}
            <label style={{ display: "grid", gap: 7, fontSize: 12, fontWeight: 700, color: "#475569" }}>
              Fuel Type
              <select
                value={vehicleForm.fuelType}
                onChange={(event) => setVehicleForm({ ...vehicleForm, fuelType: event.target.value })}
                style={inputStyle}
              >
                {["PETROL", "DIESEL", "CNG", "ELECTRIC", "HYBRID"].map((fuel) =>
                  <option key={fuel} value={fuel}>{fuel}</option>
                )}
              </select>
            </label>
          </div>
          <button style={{ ...primaryButton, marginTop: 17 }} disabled={saving}>
            <Plus size={15} style={{ verticalAlign: "middle" }} /> {saving ? "Adding..." : "Add Vehicle"}
          </button>
        </form>
      </section>

      <div style={{
        display: "grid", gridTemplateColumns: "repeat(auto-fit,minmax(230px,1fr))",
        gap: 14,
      }}>
        {vehicles.map((vehicle) => (
          <article key={vehicle.vehicleId} style={panel}>
            <Car size={27} color="#2563eb" />
            <h3 style={{ marginBottom: 5 }}>
              {vehicle.brand} {vehicle.model}
            </h3>
            <b style={{ color: "#2563eb", fontSize: 13 }}>
              {vehicle.registrationNumber}
            </b>
            <p style={{ color: "#64748b", fontSize: 12, lineHeight: 1.8 }}>
              Year: {vehicle.manufacturingYear || "—"}<br />
              Fuel: {vehicle.fuelType || "—"}<br />
              Color: {vehicle.color || "—"}<br />
              Mileage: {vehicle.currentMileage ?? "—"} km
            </p>
          </article>
        ))}
      </div>
      {vehicles.length === 0 && (
        <div style={panel}>
          <p style={{ color: "#64748b", margin: 0 }}>
            No vehicles registered yet. Add your first vehicle above.
          </p>
        </div>
      )}
    </>
  );

  const renderBooking = () => (
    <section style={panel}>
      <h2 style={{ marginTop: 0 }}>Book a Service</h2>
      <p style={{ color: "#64748b", fontSize: 13 }}>
        Choose one of your vehicles and an available workshop service.
      </p>
      <form onSubmit={bookAppointment} style={{
        display: "grid", gap: 15, maxWidth: 650,
      }}>
        <label style={{ display: "grid", gap: 7, fontSize: 12, fontWeight: 700, color: "#475569" }}>
          Select Vehicle
          <select
            required value={bookingForm.vehicleId}
            onChange={(event) => setBookingForm({ ...bookingForm, vehicleId: event.target.value })}
            style={inputStyle}
          >
            <option value="">Choose a vehicle</option>
            {vehicles.map((vehicle) => (
              <option key={vehicle.vehicleId} value={vehicle.vehicleId}>
                {vehicle.brand} {vehicle.model} — {vehicle.registrationNumber}
              </option>
            ))}
          </select>
        </label>
        <label style={{ display: "grid", gap: 7, fontSize: 12, fontWeight: 700, color: "#475569" }}>
          Select Service
          <select
            required value={bookingForm.serviceId}
            onChange={(event) => setBookingForm({ ...bookingForm, serviceId: event.target.value })}
            style={inputStyle}
          >
            <option value="">Choose a service</option>
            {services.map((service) => (
              <option key={service.serviceId} value={service.serviceId}>
                {service.serviceName} — {money(service.estimatedCost)}
              </option>
            ))}
          </select>
        </label>
        {field("Appointment Date", bookingForm.appointmentDate,
          (event) => setBookingForm({ ...bookingForm, appointmentDate: event.target.value }), "date")}
        {field("Appointment Time", bookingForm.appointmentTime,
          (event) => setBookingForm({ ...bookingForm, appointmentTime: event.target.value }), "time")}
        <label style={{ display: "grid", gap: 7, fontSize: 12, fontWeight: 700, color: "#475569" }}>
          Problem Description
          <textarea
            required rows={4} style={{ ...inputStyle, resize: "vertical" }}
            value={bookingForm.problemDescription}
            onChange={(event) => setBookingForm({ ...bookingForm, problemDescription: event.target.value })}
            placeholder="Describe the issue or service required..."
          />
        </label>
        <div>
          <button
            style={primaryButton}
            disabled={saving || vehicles.length === 0 || services.length === 0}
          >
            {saving ? "Submitting..." : "Submit Appointment Request"}
          </button>
        </div>
        {vehicles.length === 0 && (
          <p style={{ color: "#b45309", fontSize: 12 }}>
            Register a vehicle before booking a service.
          </p>
        )}
        {services.length === 0 && (
          <p style={{ color: "#b45309", fontSize: 12 }}>
            No active services are currently available.
          </p>
        )}
      </form>
    </section>
  );

  const renderAppointments = () => (
    <section style={panel}>
      <h2 style={{ marginTop: 0 }}>My Appointments</h2>
      {appointments.length === 0 ? (
        <p style={{ color: "#64748b" }}>You have no appointments yet.</p>
      ) : appointments.map((appointment) => (
        <article key={appointment.appointmentId} style={{
          border: "1px solid #e5eaf1", borderRadius: 10,
          padding: 16, marginTop: 12,
        }}>
          <div style={{
            display: "flex", justifyContent: "space-between",
            gap: 10, flexWrap: "wrap",
          }}>
            <b>Appointment #{appointment.appointmentId}</b>
            {badge(appointment.status)}
          </div>
          <div style={{ color: "#64748b", fontSize: 12, lineHeight: 1.9, margin: "10px 0" }}>
            <div>Vehicle: {appointment.vehicle?.brand || ""} {appointment.vehicle?.model || ""} ({appointment.vehicle?.registrationNumber || "—"})</div>
            <div>Service: {appointment.service?.serviceName || "—"}</div>
            <div>Date: {formatDate(appointment.appointmentDate)} · Time: {appointment.appointmentTime || "—"}</div>
            <div>Problem: {appointment.problemDescription || "—"}</div>
          </div>
          {["REQUESTED", "CONFIRMED"].includes(appointment.status) && (
            <button
              style={{ ...primaryButton, background: "#dc2626" }}
              disabled={saving}
              onClick={() => cancelAppointment(appointment.appointmentId)}
            >
              Cancel Appointment
            </button>
          )}
        </article>
      ))}
    </section>
  );

  const respondToAdditionalWork = async (requestId, decision) => {
    const label = decision === "APPROVED" ? "approve" : "reject";
    if (!window.confirm(`Are you sure you want to ${label} this additional work?`)) return;
    setSaving(true);
    setError("");
    setNotice("");
    try {
      await api.patch(`/service-records/additional-work/${requestId}/decision`, { decision });
      setNotice(`Additional work ${decision.toLowerCase()} successfully.`);
      await loadData();
    } catch (err) {
      showError(err, "Unable to submit your decision.");
    } finally {
      setSaving(false);
    }
  };

  const renderHistory = () => (
    <section style={panel}>
      <h2 style={{ marginTop: 0 }}>Service History</h2>

      <section style={{
        border: "1px solid #e9d5ff", background: "#faf5ff",
        borderRadius: 11, padding: 14, margin: "12px 0 20px",
      }}>
        <h3 style={{ margin: "0 0 10px", fontSize: 15 }}>Repair / Replacement Approvals</h3>
        {additionalWork.length === 0 ? (
          <p style={{ margin: 0, color: "#64748b", fontSize: 12 }}>
            No additional repair or replacement requests from the mechanic.
          </p>
        ) : additionalWork.map((item) => (
          <article key={item.requestId} style={{
            background: "#fff", border: "1px solid #e9d5ff",
            borderRadius: 9, padding: 12, marginTop: 9,
          }}>
            <div style={{
              display: "flex", justifyContent: "space-between",
              alignItems: "center", gap: 8, flexWrap: "wrap",
            }}>
              <b>{item.title}</b>
              {badge(item.status)}
            </div>
            <div style={{ color: "#64748b", fontSize: 12, marginTop: 5 }}>
              {item.workType === "REPLACEMENT" ? "Part replacement" : "Additional repair"}
              {" · "}Service Record #{item.serviceRecord?.recordId || "—"}
            </div>
            {item.description && (
              <p style={{ color: "#475569", fontSize: 12, margin: "8px 0" }}>{item.description}</p>
            )}
            <b style={{ display: "block", margin: "8px 0", fontSize: 14 }}>
              Estimated charge: {money(item.amount)}
            </b>
            {item.status === "PENDING" && (
              <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                <button
                  style={{ ...primaryButton, background: "#16a34a" }}
                  disabled={saving}
                  onClick={() => respondToAdditionalWork(item.requestId, "APPROVED")}
                >
                  Approve Work
                </button>
                <button
                  style={{ ...primaryButton, background: "#dc2626" }}
                  disabled={saving}
                  onClick={() => respondToAdditionalWork(item.requestId, "REJECTED")}
                >
                  Reject
                </button>
              </div>
            )}
            {item.status === "APPROVED" && (
              <p style={{ color: "#166534", fontSize: 12, marginBottom: 0 }}>
                Approved. The mechanic can now perform this work.
              </p>
            )}
            {item.status === "COMPLETED" && (
              <p style={{ color: "#166534", fontSize: 12, marginBottom: 0 }}>
                Completed. This charge will be included in your final invoice.
              </p>
            )}
          </article>
        ))}
      </section>

      {history.length === 0 ? (
        <p style={{ color: "#64748b" }}>
          Your service records will appear here after workshop work is recorded.
        </p>
      ) : history.map((record) => (
        <article key={record.recordId} style={{
          padding: "15px 0", borderBottom: "1px solid #edf0f5",
        }}>
          <div style={{
            display: "flex", justifyContent: "space-between",
            alignItems: "center", gap: 10, flexWrap: "wrap",
          }}>
            <b>Service Record #{record.recordId}</b>
            {badge(record.status)}
          </div>
          <p style={{ color: "#64748b", fontSize: 13 }}>
            {record.workDescription || record.inspectionDetails || "Service details not provided"}
          </p>
          <div style={{ color: "#64748b", fontSize: 12 }}>
            Start: {formatDate(record.startDate)} · Completed: {formatDate(record.completionDate)}
          </div>
          <b style={{ display: "block", marginTop: 8 }}>
            Labor Cost: {money(record.laborCost)}
          </b>
        </article>
      ))}
    </section>
  );

  const renderInvoices = () => (
    <section style={panel}>
      <h2 style={{ marginTop: 0 }}>My Invoices</h2>
      {invoices.length === 0 ? (
        <p style={{ color: "#64748b" }}>No invoices have been generated for your services yet.</p>
      ) : invoices.map((invoice) => (
        <article key={invoice.invoiceId} style={{
          border: "1px solid #e5eaf1", borderRadius: 10,
          padding: 17, marginTop: 12,
        }}>
          <div style={{
            display: "flex", justifyContent: "space-between",
            gap: 10, flexWrap: "wrap",
          }}>
            <div>
              <b>{invoice.invoiceNumber}</b>
              <div style={{ color: "#64748b", fontSize: 11, marginTop: 5 }}>
                Invoice date: {formatDate(invoice.invoiceDate)} · Due: {formatDate(invoice.dueDate)}
              </div>
            </div>
            {badge(invoice.status)}
          </div>
          <div style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit,minmax(110px,1fr))",
            gap: 12, margin: "17px 0",
          }}>
            {[
              ["Labor", invoice.laborAmount],
              ["Parts", invoice.partsAmount],
              ["Discount", invoice.discountAmount],
              ["Tax", invoice.taxAmount],
              ["Total", invoice.totalAmount],
            ].map(([label, amount]) => (
              <div key={label}>
                <div style={{ color: "#64748b", fontSize: 11 }}>{label}</div>
                <b style={{ display: "block", marginTop: 5 }}>{money(amount)}</b>
              </div>
            ))}
          </div>
          {invoice.status !== "PAID" && (
            <button
              style={primaryButton}
              disabled={saving}
              onClick={() => chooseInvoiceForPayment(invoice)}
            >
              <Wallet size={14} style={{ verticalAlign: "middle" }} /> Pay Invoice
            </button>
          )}
        </article>
      ))}
    </section>
  );

  const renderPayments = () => (
    <>
      <section style={panel}>
        <h2 style={{ marginTop: 0 }}>Make a Payment</h2>
        <p style={{ color: "#64748b", fontSize: 13 }}>
          This project uses simulated payments. No real bank or card is charged.
        </p>
        <form onSubmit={makePayment} style={{
          display: "grid", gap: 14, maxWidth: 550,
        }}>
          <label style={{ display: "grid", gap: 7, fontSize: 12, fontWeight: 700, color: "#475569" }}>
            Select Invoice
            <select
              required style={inputStyle}
              value={paymentForm.invoiceId}
              onChange={async (event) => {
                const invoice = invoices.find(
                  (item) => String(item.invoiceId) === event.target.value
                );
                if (!invoice) {
                  setPaymentForm({ ...paymentForm, invoiceId: "", amount: "" });
                  return;
                }
                setSaving(true);
                try {
                  const outstanding = await getOutstanding(invoice);
                  setPaymentForm({
                    invoiceId: String(invoice.invoiceId),
                    amount: outstanding.toFixed(2),
                    paymentMethod: paymentForm.paymentMethod,
                  });
                } finally {
                  setSaving(false);
                }
              }}
            >
              <option value="">Choose an unpaid invoice</option>
              {invoices.filter((invoice) => invoice.status !== "PAID").map((invoice) => (
                <option key={invoice.invoiceId} value={invoice.invoiceId}>
                  {invoice.invoiceNumber} — {money(invoice.totalAmount)}
                </option>
              ))}
            </select>
          </label>
          {field("Payment Amount", paymentForm.amount,
            (event) => setPaymentForm({ ...paymentForm, amount: event.target.value }), "number")}
          <label style={{ display: "grid", gap: 7, fontSize: 12, fontWeight: 700, color: "#475569" }}>
            Payment Method
            <select
              style={inputStyle}
              value={paymentForm.paymentMethod}
              onChange={(event) => setPaymentForm({ ...paymentForm, paymentMethod: event.target.value })}
            >
              {["UPI", "CARD", "CASH", "BANK_TRANSFER"].map((method) =>
                <option key={method} value={method}>{method.replace("_", " ")}</option>
              )}
            </select>
          </label>
          <div>
            <button style={primaryButton} disabled={saving || !paymentForm.invoiceId}>
              {saving ? "Processing..." : "Process Dummy Payment"}
            </button>
          </div>
        </form>
      </section>

      <section style={panel}>
        <h3 style={{ marginTop: 0 }}>Payment History</h3>
        <label style={{ display: "grid", gap: 7, maxWidth: 500, fontSize: 12, fontWeight: 700, color: "#475569" }}>
          Select invoice to view transactions
          <select
            style={inputStyle}
            value={selectedPaymentInvoice}
            onChange={(event) => {
              if (event.target.value) loadPaymentHistory(event.target.value);
              else {
                setSelectedPaymentInvoice("");
                setPaymentHistory([]);
              }
            }}
          >
            <option value="">Choose invoice</option>
            {invoices.map((invoice) => (
              <option key={invoice.invoiceId} value={invoice.invoiceId}>
                {invoice.invoiceNumber}
              </option>
            ))}
          </select>
        </label>
        {paymentHistory.length === 0 ? (
          <p style={{ color: "#64748b", fontSize: 13 }}>
            {selectedPaymentInvoice ? "No payment records found for this invoice." : "Choose an invoice to view its payment history."}
          </p>
        ) : paymentHistory.map((payment) => (
          <div key={payment.paymentId} style={{
            padding: "14px 0", borderBottom: "1px solid #edf0f5",
          }}>
            <div style={{
              display: "flex", justifyContent: "space-between",
              gap: 10, flexWrap: "wrap",
            }}>
              <b>{payment.transactionReference || `Payment #${payment.paymentId}`}</b>
              {badge(payment.status)}
            </div>
            <div style={{ color: "#64748b", fontSize: 12, marginTop: 6 }}>
              {money(payment.amount)} · {payment.paymentMethod} · {payment.paymentDate || "Date unavailable"}
            </div>
          </div>
        ))}
      </section>
    </>
  );

  const renderContent = () => {
    switch (activeTab) {
      case "profile": return renderProfile();
      case "vehicles": return renderVehicles();
      case "book": return renderBooking();
      case "appointments": return renderAppointments();
      case "history": return renderHistory();
      case "invoices": return renderInvoices();
      case "payments": return renderPayments();
      default: return renderDashboard();
    }
  };

  return (
    <div style={{
      minHeight: "100vh", background: "#f4f7fb", color: "#172033",
    }}>
      <header style={{
        background: "#fff", borderBottom: "1px solid #e5eaf1",
        padding: "13px 4%", display: "flex",
        justifyContent: "space-between", alignItems: "center",
        gap: 12, flexWrap: "wrap",
      }}>
        <div style={{ display: "flex", alignItems: "center", gap: 11 }}>
          <span style={{
            width: 42, height: 42, borderRadius: 11,
            background: "#2563eb", color: "#fff",
            display: "grid", placeItems: "center",
          }}>
            <Gauge size={23} />
          </span>
          <span>
            <b style={{ fontSize: 20 }}>AutoCare</b>
            <small style={{
              display: "block", color: "#64748b",
              fontSize: 9, letterSpacing: 1,
            }}>CUSTOMER WORKSPACE</small>
          </span>
        </div>
        <div style={{ display: "flex", alignItems: "center", gap: 13 }}>
          <span style={{ fontSize: 13, fontWeight: 700 }}>
            <UserRound size={15} style={{ verticalAlign: "middle" }} />{" "}
            {profile.name || user.fullName || "Customer"}
          </span>
          <button className="portal-logout" onClick={logout}>
            <LogOut size={15} /> Sign out
          </button>
        </div>
      </header>

      <div className="customer-portal-layout" style={{
        display: "grid", gridTemplateColumns: "235px minmax(0,1fr)",
        maxWidth: 1500, minHeight: "calc(100vh - 70px)", margin: "0 auto",
      }}>
        <aside className="customer-portal-sidebar" style={{
          background: "#fff", borderRight: "1px solid #e5eaf1",
          padding: 14,
        }}>
          <div style={{
            color: "#94a3b8", fontSize: 10, fontWeight: 800,
            letterSpacing: 1, padding: "12px 10px",
          }}>CUSTOMER MENU</div>
          {navItems.map((item) => {
            const Icon = item.icon;
            const active = activeTab === item.id;
            return (
              <button
                key={item.id}
                onClick={() => {
                  setActiveTab(item.id);
                  setError("");
                  setNotice("");
                }}
                style={{
                  width: "100%", display: "flex", alignItems: "center",
                  gap: 10, padding: "12px 10px", marginBottom: 4,
                  border: 0, borderRadius: 8, textAlign: "left",
                  cursor: "pointer", fontSize: 12,
                  fontWeight: active ? 800 : 600,
                  background: active ? "#eff6ff" : "transparent",
                  color: active ? "#2563eb" : "#475569",
                }}
              >
                <Icon size={17} /> {item.label}
              </button>
            );
          })}
        </aside>

        <main style={{ minWidth: 0, padding: "27px clamp(14px,3vw,34px)" }}>
          <div style={{
            display: "flex", justifyContent: "space-between",
            alignItems: "center", gap: 12, flexWrap: "wrap",
            marginBottom: 20,
          }}>
            <div>
              <h2 style={{ margin: 0 }}>
                {navItems.find((item) => item.id === activeTab)?.label}
              </h2>
              <p style={{ color: "#64748b", fontSize: 12, margin: "5px 0 0" }}>
                Manage your AutoCare account and workshop services.
              </p>
            </div>
            <button
              onClick={refresh}
              disabled={loading}
              style={{
                ...primaryButton, background: "#fff",
                color: "#2563eb", border: "1px solid #dbeafe",
              }}
            >
              <RefreshCw size={14} style={{ verticalAlign: "middle" }} /> Refresh
            </button>
          </div>

          {error && (
            <div style={{
              padding: 13, background: "#fee2e2", color: "#991b1b",
              borderRadius: 9, marginBottom: 15, fontSize: 13,
            }}>
              <AlertCircle size={15} style={{ verticalAlign: "middle" }} /> {error}
            </div>
          )}
          {notice && (
            <div style={{
              padding: 13, background: "#dcfce7", color: "#166534",
              borderRadius: 9, marginBottom: 15, fontSize: 13,
            }}>
              <CheckCircle2 size={15} style={{ verticalAlign: "middle" }} /> {notice}
            </div>
          )}

          {loading ? (
            <section style={{ ...panel, textAlign: "center", padding: 45 }}>
              <RefreshCw size={24} />
              <p>Loading your customer workspace...</p>
            </section>
          ) : renderContent()}
          <div style={{
            textAlign: "center", color: "#94a3b8",
            fontSize: 11, padding: "20px 0",
          }}>
            AutoCare Workshop Management System · Customer Portal
          </div>
        </main>
      </div>

      <style>{`
        @media (max-width: 760px) {
          .customer-portal-layout {
            grid-template-columns: 1fr !important;
          }
          .customer-portal-sidebar {
            border-right: 0 !important;
            border-bottom: 1px solid #e5eaf1;
            display: grid;
            grid-template-columns: repeat(2,minmax(0,1fr));
            gap: 4px;
          }
          .customer-portal-sidebar > div:first-child {
            grid-column: 1 / -1;
          }
        }
      `}</style>
    </div>
  );
}


export default function PortalNotice() {
  const navigate = useNavigate();

  let user = {};
  try {
    user = JSON.parse(localStorage.getItem("autocare_user") || "{}");
  } catch {
    user = {};
  }

  const logout = () => {
    localStorage.removeItem("autocare_token");
    localStorage.removeItem("autocare_user");
    navigate("/login", { replace: true });
  };

  if (user.roles?.includes("CUSTOMER")) {
    return <CustomerDashboard user={user} logout={logout} />;
  }

  if (user.roles?.includes("MECHANIC")) {
    return <MechanicDashboard />;
  }

  return (
    <div className="portal-notice-page">
      <main className="portal-notice-card">
        <AlertCircle size={32} />
        <h1>Access denied</h1>
        <p>
          Your account does not have a customer or mechanic role.
          Please sign in with an authorized account.
        </p>
        <button className="auth-submit" onClick={logout}>
          Back to sign in
        </button>
      </main>
    </div>
  );
}
