import { useEffect, useMemo, useState } from 'react';
import { Search, RefreshCw, Plus, X, Wrench, Car, ClipboardList, CheckCircle2, AlertCircle } from 'lucide-react';
import api from '../api/axiosInstance';
import '../styles/management-pages.css';

export const listFrom = (data) => Array.isArray(data) ? data : Array.isArray(data?.content) ? data.content : Array.isArray(data?.data) ? data.data : [];
export const errorMessage = (err, fallback) => err.response?.data?.message || err.response?.data?.error || fallback;
export const money = (value) => value == null ? '—' : `₹${Number(value).toLocaleString('en-IN')}`;
export const dateText = (value) => value ? new Date(value).toLocaleDateString('en-IN', {day:'2-digit', month:'short', year:'numeric'}) : '—';

export function Notice({error, success}) {
  return <>{error && <div className="mg-alert error"><AlertCircle size={16}/>{error}</div>}{success && <div className="mg-alert success"><CheckCircle2 size={16}/>{success}</div>}</>;
}
export function PageHeader({eyebrow, title, description, onRefresh, onAdd, addLabel='Add New'}) {
  return <div className="page-heading mg-heading"><div><div className="eyebrow">{eyebrow}</div><h1>{title}</h1><p>{description}</p></div><div className="mg-heading-actions"><button className="button secondary" onClick={onRefresh}><RefreshCw size={15}/>Refresh</button>{onAdd && <button className="mg-primary" onClick={onAdd}><Plus size={16}/>{addLabel}</button>}</div></div>;
}
export function SearchBar({value,onChange,placeholder}) {
  return <div className="table-search mg-search"><Search size={16}/><input value={value} onChange={e=>onChange(e.target.value)} placeholder={placeholder}/></div>;
}
export function Modal({title,onClose,children}) {
  return <div className="mg-overlay" onMouseDown={e=>{if(e.target===e.currentTarget)onClose();}}><section className="mg-modal"><div className="mg-modal-head"><div><span className="eyebrow">WORKSHOP MANAGEMENT</span><h2>{title}</h2></div><button className="mg-close" onClick={onClose}><X size={18}/></button></div>{children}</section></div>;
}
export function Stat({icon:Icon,label,value,caption}) {
  return <div className="stat-card mg-stat"><div className="stat-icon"><Icon size={20}/></div><div className="stat-copy"><span>{label}</span><strong>{value}</strong><small>{caption}</small></div></div>;
}
export function Empty({icon:Icon,title,description}) {
  return <div className="empty-state"><Icon size={30}/><b>{title}</b><span>{description}</span></div>;
}
