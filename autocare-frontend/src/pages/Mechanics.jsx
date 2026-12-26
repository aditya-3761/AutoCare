import { useEffect, useMemo, useState } from "react";
import {
  Wrench, Plus, Search, RefreshCw, Pencil, Power, UserRound,
  Phone, Mail, ShieldCheck, Clock3, Users, CheckCircle2, X,
  KeyRound, Filter, AlertCircle
} from "lucide-react";
import api from "../api/axiosInstance";
import "../styles/people-management.css";

const emptyForm = {
  name: "", email: "", phone: "", specialization: "",
  available: true, password: "", confirmPassword: ""
};

const list = data => Array.isArray(data) ? data : Array.isArray(data?.content) ? data.content : [];
const errText = (e, fallback) =>
  e.response?.data?.message || e.response?.data?.detail ||
  e.response?.data?.error || e.message || fallback;

export default function Mechanics() {
  const [mechanics, setMechanics] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [search, setSearch] = useState("");
  const [filter, setFilter] = useState("ALL");
  const [specialization, setSpecialization] = useState("ALL");
  const [modal, setModal] = useState("");
  const [selected, setSelected] = useState(null);
  const [form, setForm] = useState(emptyForm);
  const [accountForm, setAccountForm] = useState({password:"",confirmPassword:""});
  const [notice, setNotice] = useState({type:"",message:""});
  const [error, setError] = useState("");

  const load = async () => {
    setLoading(true);
    setError("");
    try {
      const response = await api.get("/mechanics");
      setMechanics(list(response.data));
    } catch (e) {
      setError(errText(e, "Unable to load mechanics."));
    } finally { setLoading(false); }
  };

  useEffect(() => { load(); }, []);

  const active = mechanics.filter(m => m.active !== false);
  const available = active.filter(m => m.available);
  const busy = active.filter(m => !m.available);
  const inactive = mechanics.filter(m => m.active === false);
  const specialties = useMemo(
    () => [...new Set(mechanics.map(m => m.specialization).filter(Boolean))],
    [mechanics]
  );

  const filtered = useMemo(() => mechanics.filter(m => {
    const q = search.toLowerCase();
    const matches = [m.name,m.email,m.phone,m.specialization]
      .some(v => String(v || "").toLowerCase().includes(q));
    const status = filter === "ALL" ||
      (filter === "AVAILABLE" && m.active !== false && m.available) ||
      (filter === "BUSY" && m.active !== false && !m.available) ||
      (filter === "INACTIVE" && m.active === false);
    return matches && status &&
      (specialization === "ALL" || m.specialization === specialization);
  }), [mechanics,search,filter,specialization]);

  const openAdd = () => {
    setSelected(null); setForm({...emptyForm}); setError(""); setNotice({type:"",message:""}); setModal("form");
  };
  const openEdit = m => {
    setSelected(m);
    setForm({
      name:m.name || "", email:m.email || "", phone:m.phone || "",
      specialization:m.specialization || "", available:!!m.available,
      password:"", confirmPassword:""
    });
    setError(""); setModal("form");
  };
  const save = async e => {
    e.preventDefault(); setSaving(true); setError(""); setNotice({type:"",message:""});
    try {
      if (selected) {
        await api.put(`/mechanics/${selected.mechanicId}`, {
          name:form.name.trim(), email:form.email.trim(),
          phone:form.phone.trim(), specialization:form.specialization.trim()
        });
        if (Boolean(selected.available) !== Boolean(form.available)) {
          await api.patch(`/mechanics/${selected.mechanicId}/availability`, null,
            {params:{available:form.available}});
        }
        setNotice({type:"success",message:"Mechanic profile updated successfully."});
      } else {
        if (form.password.length < 8) throw new Error("Password must contain at least 8 characters.");
        if (form.password !== form.confirmPassword) throw new Error("Passwords do not match.");
        await api.post("/mechanics", {
          name:form.name.trim(), email:form.email.trim(), phone:form.phone.trim(),
          specialization:form.specialization.trim(), available:form.available,
          password:form.password, confirmPassword:form.confirmPassword
        });
        setNotice({type:"success",message:"Mechanic and login account created successfully."});
      }
      setModal(""); await load();
    } catch(e) { setError(errText(e,"Unable to save mechanic.")); }
    finally { setSaving(false); }
  };

  const toggleAvailability = async m => {
    try {
      await api.patch(`/mechanics/${m.mechanicId}/availability`, null,
        {params:{available:!m.available}});
      setNotice({type:"success",message:`${m.name} marked ${m.available ? "busy" : "available"}.`});
      await load();
    } catch(e) { setError(errText(e,"Unable to update availability.")); }
  };

  const toggleActive = async m => {
    const action = m.active === false ? "reactivate" : "deactivate";
    if (!window.confirm(`Are you sure you want to ${action} ${m.name}?`)) return;
    try {
      await api.patch(`/mechanics/${m.mechanicId}/${action}`);
      setNotice({type:"success",message:`${m.name} ${action}d successfully.`});
      await load();
    } catch(e) { setError(errText(e,`Unable to ${action} mechanic.`)); }
  };

  const openAccount = m => {
    setSelected(m); setAccountForm({password:"",confirmPassword:""});
    setError(""); setModal("account");
  };
  const createAccount = async e => {
    e.preventDefault(); setSaving(true); setError("");
    if (accountForm.password.length < 8) { setError("Password must contain at least 8 characters."); setSaving(false); return; }
    if (accountForm.password !== accountForm.confirmPassword) { setError("Passwords do not match."); setSaving(false); return; }
    try {
      await api.post(`/mechanics/${selected.mechanicId}/account`, accountForm);
      setNotice({type:"success",message:`Login account created for ${selected.name}.`});
      setModal(""); await load();
    } catch(e) { setError(errText(e,"Unable to create mechanic login.")); }
    finally { setSaving(false); }
  };

  return <div className="page people-page">
    <div className="page-heading people-heading">
      <div><div className="eyebrow">WORKSHOP OPERATIONS</div><h1>Mechanics</h1>
        <p>Manage your workshop team, login access and daily availability.</p></div>
      <div className="people-actions">
        <button className="button secondary" onClick={load} disabled={loading}><RefreshCw size={15}/> Refresh</button>
        <button className="people-primary" onClick={openAdd}><Plus size={16}/> Add Mechanic</button>
      </div>
    </div>

    {notice.message && <div className={`people-alert ${notice.type}`}><CheckCircle2 size={16}/>{notice.message}</div>}
    {error && <div className="people-alert error"><AlertCircle size={16}/>{error}</div>}

    <div className="people-stats">
      <div className="people-stat"><span className="people-stat-icon"><Users/></span><div><small>Total Mechanics</small><strong>{mechanics.length}</strong><em>All registered staff</em></div></div>
      <div className="people-stat"><span className="people-stat-icon green"><CheckCircle2/></span><div><small>Available</small><strong>{available.length}</strong><em>Ready for assignments</em></div></div>
      <div className="people-stat"><span className="people-stat-icon amber"><Clock3/></span><div><small>Busy</small><strong>{busy.length}</strong><em>Currently unavailable</em></div></div>
      <div className="people-stat"><span className="people-stat-icon red"><Power/></span><div><small>Inactive</small><strong>{inactive.length}</strong><em>Deactivated accounts</em></div></div>
    </div>

    <section className="panel people-panel">
      <div className="people-toolbar">
        <div className="people-result"><Wrench size={17}/><b>{filtered.length}</b><span>mechanics</span></div>
        <div className="people-tools">
          <div className="people-search"><Search size={16}/><input value={search} onChange={e=>setSearch(e.target.value)} placeholder="Search name, email, phone..."/></div>
          <select value={filter} onChange={e=>setFilter(e.target.value)}><option value="ALL">All statuses</option><option value="AVAILABLE">Available</option><option value="BUSY">Busy</option><option value="INACTIVE">Inactive</option></select>
          <select value={specialization} onChange={e=>setSpecialization(e.target.value)}><option value="ALL">All specializations</option>{specialties.map(s=><option key={s}>{s}</option>)}</select>
        </div>
      </div>
      {loading ? <div className="loading-state">Loading mechanics...</div> :
      filtered.length === 0 ? <div className="people-empty"><Wrench size={30}/><b>No mechanics found</b><span>Try another filter or add a mechanic to your team.</span><button className="people-primary" onClick={openAdd}><Plus size={15}/> Add Mechanic</button></div> :
      <div className="people-card-grid">{filtered.map(m=><article className="mechanic-card" key={m.mechanicId}>
        <div className="mechanic-card-top"><div className="mechanic-avatar">{(m.name||"M").slice(0,1).toUpperCase()}</div>
          <div className="mechanic-badges"><span className={`people-pill ${m.active===false?"inactive":"active"}`}>{m.active===false?"Inactive":"Active"}</span>
            {m.active!==false && <span className={`people-pill ${m.available?"available":"busy"}`}>{m.available?"Available":"Busy"}</span>}</div>
        </div>
        <div className="mechanic-id">MECHANIC #{m.mechanicId}</div><h3>{m.name}</h3>
        <div className="mechanic-specialty">{m.specialization || "General Technician"}</div>
        <div className="mechanic-contact"><span><Mail size={14}/>{m.email || "No email"}</span><span><Phone size={14}/>{m.phone || "No phone"}</span></div>
        <div className="mechanic-login"><ShieldCheck size={15}/><span>Login account</span><b className={m.loginAccountCreated?"yes":"no"}>{m.loginAccountCreated?"Created":"Not created"}</b></div>
        <div className="mechanic-card-actions">
          <button className="people-outline" onClick={()=>openEdit(m)}><Pencil size={14}/> Edit profile</button>
          {m.loginAccountCreated ? <span className="login-created"><CheckCircle2 size={14}/> Login ready</span> :
            <button className="people-outline" disabled={m.active===false} onClick={()=>openAccount(m)}><KeyRound size={14}/> Create login</button>}
          {m.active!==false && <button className="people-outline" onClick={()=>toggleAvailability(m)}><Clock3 size={14}/>{m.available?"Mark Busy":"Mark Available"}</button>}
          <button className={m.active===false?"people-outline":"people-danger"} onClick={()=>toggleActive(m)}><Power size={14}/>{m.active===false?"Reactivate":"Deactivate"}</button>
        </div>
      </article>)}</div>}
      <div className="endpoint-note">Admin controls · Permanent deletion is disabled by your backend; deactivate/reactivate preserves mechanic history and login linkage.</div>
    </section>

    {modal==="form" && <div className="people-overlay" onMouseDown={e=>e.target===e.currentTarget&&!saving&&setModal("")}><section className="people-modal">
      <div className="people-modal-head"><div><div className="eyebrow">TEAM MANAGEMENT</div><h2>{selected?"Update Mechanic":"Add New Mechanic"}</h2><p>{selected?"Edit staff profile and availability.":"A mechanic login is created with the profile."}</p></div><button className="people-close" onClick={()=>setModal("")}><X/></button></div>
      <form className="people-form" onSubmit={save}>
        <label>Full name<input required value={form.name} onChange={e=>setForm({...form,name:e.target.value})}/></label>
        <label>Email address<input required type="email" value={form.email} onChange={e=>setForm({...form,email:e.target.value})}/></label>
        <label>Phone number<input required type="tel" value={form.phone} onChange={e=>setForm({...form,phone:e.target.value})}/></label>
        <label>Specialization<input value={form.specialization} onChange={e=>setForm({...form,specialization:e.target.value})} placeholder="Engine repair, brakes..."/></label>
        {!selected && <><div className="people-form-section">Mechanic login credentials</div>
          <label>Password<input required type="password" minLength="8" autoComplete="new-password" value={form.password} onChange={e=>setForm({...form,password:e.target.value})}/></label>
          <label>Confirm password<input required type="password" minLength="8" autoComplete="new-password" value={form.confirmPassword} onChange={e=>setForm({...form,confirmPassword:e.target.value})}/></label></>}
        <label className="people-checkbox"><input type="checkbox" checked={form.available} onChange={e=>setForm({...form,available:e.target.checked})}/> Mechanic is currently available</label>
        {error&&<div className="people-alert error">{error}</div>}
        <div className="people-form-actions"><button type="button" className="people-outline" onClick={()=>setModal("")}>Cancel</button><button className="people-primary" disabled={saving}>{saving?"Saving...":selected?"Save Changes":"Create Mechanic"}</button></div>
      </form>
    </section></div>}

    {modal==="account" && <div className="people-overlay" onMouseDown={e=>e.target===e.currentTarget&&!saving&&setModal("")}><section className="people-modal compact">
      <div className="people-modal-head"><div><div className="eyebrow">LOGIN ACCESS</div><h2>Create Mechanic Login</h2><p>{selected?.name} · {selected?.email}</p></div><button className="people-close" onClick={()=>setModal("")}><X/></button></div>
      <form className="people-form single" onSubmit={createAccount}>
        <label>Password<input required type="password" minLength="8" autoComplete="new-password" value={accountForm.password} onChange={e=>setAccountForm({...accountForm,password:e.target.value})}/></label>
        <label>Confirm password<input required type="password" minLength="8" autoComplete="new-password" value={accountForm.confirmPassword} onChange={e=>setAccountForm({...accountForm,confirmPassword:e.target.value})}/></label>
        {error&&<div className="people-alert error">{error}</div>}
        <div className="people-form-actions"><button type="button" className="people-outline" onClick={()=>setModal("")}>Cancel</button><button className="people-primary" disabled={saving}>{saving?"Creating...":"Create Login"}</button></div>
      </form>
    </section></div>}
  </div>;
}
