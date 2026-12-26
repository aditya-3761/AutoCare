import { useEffect,useMemo,useState } from "react";
import {Users,Plus,Search,RefreshCw,Pencil,Trash2,Mail,Phone,MapPin,Car,CalendarDays,Eye,X,AlertCircle,CheckCircle2} from "lucide-react";
import api from "../api/axiosInstance";
import "../styles/people-management.css";

const blank={name:"",email:"",phone:"",address:""};
const list=data=>Array.isArray(data)?data:Array.isArray(data?.content)?data.content:[];
const errText=(e,fallback)=>e.response?.data?.message||e.response?.data?.detail||e.response?.data?.error||e.message||fallback;

export default function Customers(){
 const [customers,setCustomers]=useState([]),[vehicles,setVehicles]=useState([]),[appointments,setAppointments]=useState([]);
 const [loading,setLoading]=useState(true),[saving,setSaving]=useState(false),[search,setSearch]=useState(""),[modal,setModal]=useState(""),[selected,setSelected]=useState(null),[form,setForm]=useState(blank);
 const [notice,setNotice]=useState({type:"",message:""}),[error,setError]=useState("");
 const load=async()=>{
  setLoading(true);setError("");
  try{
   const [c,v,a]=await Promise.all([
    api.get("/customers"),
    api.get("/vehicles").catch(()=>({data:[]})),
    api.get("/appointments").catch(()=>({data:[]})),
   ]);
   setCustomers(list(c.data));setVehicles(list(v.data));setAppointments(list(a.data));
  }catch(e){setError(errText(e,"Unable to load customer records."));}
  finally{setLoading(false);}
 };
 useEffect(()=>{load();},[]);
 const filtered=useMemo(()=>customers.filter(c=>[c.name,c.email,c.phone,c.address,c.customerId].join(" ").toLowerCase().includes(search.toLowerCase())),[customers,search]);
 const vehicleCount=id=>vehicles.filter(v=>Number(v.customer?.customerId)===Number(id)).length;
 const appointmentCount=id=>appointments.filter(a=>Number(a.customer?.customerId)===Number(id)).length;
 const openAdd=()=>{setSelected(null);setForm({...blank});setError("");setModal("form");};
 const openEdit=c=>{setSelected(c);setForm({name:c.name||"",email:c.email||"",phone:c.phone||"",address:c.address||""});setError("");setModal("form");};
 const save=async e=>{
  e.preventDefault();setSaving(true);setError("");
  try{
   const payload={name:form.name.trim(),email:form.email.trim(),phone:form.phone.trim(),address:form.address.trim()};
   if(selected)await api.put(`/customers/${selected.customerId}`,payload);else await api.post("/customers",payload);
   setNotice({type:"success",message:selected?"Customer details updated.":"Customer added successfully."});
   setModal("");await load();
  }catch(e){setError(errText(e,"Unable to save customer."));}
  finally{setSaving(false);}
 };
 const remove=async c=>{
  if(!window.confirm(`Delete customer ${c.name}? This may fail if vehicles or appointments are linked.`))return;
  setError("");
  try{await api.delete(`/customers/${c.customerId}`);setNotice({type:"success",message:"Customer deleted successfully."});await load();}
  catch(e){setError(errText(e,"Unable to delete customer. Remove or reassign linked records first."));}
 };
 const view=c=>{setSelected(c);setModal("details");};
 return <div className="page people-page">
  <div className="page-heading people-heading"><div><div className="eyebrow">CUSTOMER RELATIONSHIPS</div><h1>Customers</h1><p>Manage customer profiles, contact information and workshop activity.</p></div>
   <div className="people-actions"><button className="button secondary" onClick={load} disabled={loading}><RefreshCw size={15}/> Refresh</button><button className="people-primary" onClick={openAdd}><Plus size={16}/> Add Customer</button></div>
  </div>
  {notice.message&&<div className={`people-alert ${notice.type}`}><CheckCircle2 size={16}/>{notice.message}</div>}
  {error&&<div className="people-alert error"><AlertCircle size={16}/>{error}</div>}
  <div className="people-stats">
   <div className="people-stat"><span className="people-stat-icon"><Users/></span><div><small>Total Customers</small><strong>{customers.length}</strong><em>Registered profiles</em></div></div>
   <div className="people-stat"><span className="people-stat-icon blue"><Car/></span><div><small>Registered Vehicles</small><strong>{vehicles.length}</strong><em>Linked to customers</em></div></div>
   <div className="people-stat"><span className="people-stat-icon amber"><CalendarDays/></span><div><small>Total Appointments</small><strong>{appointments.length}</strong><em>Workshop bookings</em></div></div>
   <div className="people-stat"><span className="people-stat-icon green"><CheckCircle2/></span><div><small>Customers With Vehicles</small><strong>{customers.filter(c=>vehicleCount(c.customerId)>0).length}</strong><em>Vehicle owners</em></div></div>
  </div>
  <section className="panel people-panel">
   <div className="people-toolbar"><div className="people-result"><Users size={17}/><b>{filtered.length}</b><span>customers</span></div>
    <div className="people-tools"><div className="people-search"><Search size={16}/><input value={search} onChange={e=>setSearch(e.target.value)} placeholder="Search name, email, phone or address..."/></div></div>
   </div>
   {loading?<div className="loading-state">Loading customers...</div>:filtered.length===0?<div className="people-empty"><Users size={30}/><b>No customers found</b><span>Add a customer or change your search.</span><button className="people-primary" onClick={openAdd}><Plus size={15}/> Add Customer</button></div>:
   <div className="people-customer-grid">{filtered.map(c=><article className="customer-card" key={c.customerId}>
    <div className="customer-card-top"><div className="customer-avatar">{(c.name||"C").slice(0,1).toUpperCase()}</div><div><div className="customer-id">CUSTOMER #{c.customerId}</div><h3>{c.name||"Unnamed customer"}</h3></div><button className="customer-view" title="View customer details" onClick={()=>view(c)}><Eye size={16}/></button></div>
    <div className="customer-contact"><span><Mail size={14}/>{c.email||"No email provided"}</span><span><Phone size={14}/>{c.phone||"No phone provided"}</span><span><MapPin size={14}/>{c.address||"No address provided"}</span></div>
    <div className="customer-metrics"><div><Car size={16}/><strong>{vehicleCount(c.customerId)}</strong><small>Vehicles</small></div><div><CalendarDays size={16}/><strong>{appointmentCount(c.customerId)}</strong><small>Appointments</small></div></div>
    <div className="customer-actions"><button className="people-outline" onClick={()=>openEdit(c)}><Pencil size={14}/> Edit Profile</button><button className="people-danger" onClick={()=>remove(c)}><Trash2 size={14}/> Delete</button></div>
   </article>)}</div>}
   <div className="endpoint-note">Customer administration · Profile, vehicle and appointment counts are combined from the admin APIs.</div>
  </section>
  {modal==="form"&&<div className="people-overlay" onMouseDown={e=>e.target===e.currentTarget&&!saving&&setModal("")}><section className="people-modal compact">
   <div className="people-modal-head"><div><div className="eyebrow">CUSTOMER PROFILE</div><h2>{selected?"Edit Customer":"Add New Customer"}</h2><p>Enter the customer's contact details.</p></div><button className="people-close" onClick={()=>setModal("")}><X/></button></div>
   <form className="people-form single" onSubmit={save}>
    <label>Full name<input required value={form.name} onChange={e=>setForm({...form,name:e.target.value})}/></label>
    <label>Email address<input required type="email" value={form.email} onChange={e=>setForm({...form,email:e.target.value})}/></label>
    <label>Phone number<input type="tel" value={form.phone} onChange={e=>setForm({...form,phone:e.target.value})}/></label>
    <label>Address<textarea rows="3" value={form.address} onChange={e=>setForm({...form,address:e.target.value})}/></label>
    {error&&<div className="people-alert error">{error}</div>}
    <div className="people-form-actions"><button type="button" className="people-outline" onClick={()=>setModal("")}>Cancel</button><button className="people-primary" disabled={saving}>{saving?"Saving...":selected?"Save Changes":"Create Customer"}</button></div>
   </form>
  </section></div>}
  {modal==="details"&&selected&&<div className="people-overlay" onMouseDown={e=>e.target===e.currentTarget&&setModal("")}><section className="people-modal compact">
   <div className="people-modal-head"><div><div className="eyebrow">CUSTOMER OVERVIEW</div><h2>{selected.name}</h2><p>Customer #{selected.customerId}</p></div><button className="people-close" onClick={()=>setModal("")}><X/></button></div>
   <div className="customer-detail-list"><div><Mail size={16}/><span>{selected.email||"—"}</span></div><div><Phone size={16}/><span>{selected.phone||"—"}</span></div><div><MapPin size={16}/><span>{selected.address||"—"}</span></div></div>
   <div className="customer-detail-summary"><div><strong>{vehicleCount(selected.customerId)}</strong><small>Linked vehicles</small></div><div><strong>{appointmentCount(selected.customerId)}</strong><small>Appointments</small></div></div>
   <div className="people-form-actions"><button className="people-outline" onClick={()=>setModal("")}>Close</button><button className="people-primary" onClick={()=>openEdit(selected)}><Pencil size={14}/> Edit Profile</button></div>
  </section></div>}
 </div>;
}
