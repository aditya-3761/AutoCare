import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldCheck, UserRound, Wrench, ArrowRight, Gauge, LockKeyhole, Eye, EyeOff, CheckCircle2 } from 'lucide-react';
import api from '../api/axiosInstance';

const roles = [
  { id: 'ADMIN', title: 'Administrator', detail: 'Workshop control centre', icon: ShieldCheck },
  { id: 'CUSTOMER', title: 'Customer', detail: 'Bookings and vehicle care', icon: UserRound },
  { id: 'MECHANIC', title: 'Mechanic', detail: 'Assigned workshop jobs', icon: Wrench },
];

export default function AuthPage() {
  const [role, setRole] = useState('ADMIN');
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ fullName: '', email: '', password: '', pin: '' });
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const navigate = useNavigate();

  const update = (e) => setForm({ ...form, [e.target.name]: e.target.value });
  const chooseRole = (next) => { setRole(next); setMode('login'); setError(''); };

  const saveSession = (data) => {
    if (!data?.token || !Array.isArray(data.roles)) throw new Error('The server returned an incomplete login response.');
    const expected = role;
    if (!data.roles.includes(expected)) throw new Error(`This account does not have ${expected} access. Choose the correct portal.`);
    localStorage.setItem('autocare_token', data.token);
    localStorage.setItem('autocare_user', JSON.stringify({ userId: data.userId, fullName: data.fullName, email: data.email, roles: data.roles }));
    navigate(expected === 'ADMIN' ? '/' : '/portal', { replace: true });
  };

  const submit = async (e) => {
    e.preventDefault(); setError(''); setLoading(true);
    try {
      let response;
      if (role === 'ADMIN') {
        if (!/^\d{4}$/.test(form.pin)) throw new Error('Enter your 4-digit admin PIN.');
        response = await api.post('/auth/admin-login', { pin: form.pin });
      } else if (mode === 'register') {
        if (role !== 'CUSTOMER') throw new Error('Mechanic registration is currently managed by the administrator.');
        response = await api.post('/auth/register', { fullName: form.fullName.trim(), email: form.email.trim(), password: form.password });
      } else {
        response = await api.post('/auth/login', { email: form.email.trim(), password: form.password });
      }
      saveSession(response.data);
    } catch (err) {
      localStorage.removeItem('autocare_token');
      localStorage.removeItem('autocare_user');
      const serverMessage = err.response?.data?.message || err.response?.data?.detail;
      setError(serverMessage || err.message || 'Unable to sign in. Check your details and try again.');
    } finally { setLoading(false); }
  };

  return (
    <div className="auth-page">
      <div className="auth-glow auth-glow-one"/><div className="auth-glow auth-glow-two"/>
      <header className="auth-top"><div className="auth-brand"><span className="auth-brand-icon"><Gauge size={22}/></span><span><b>AutoCare</b><small>WORKSHOP MANAGEMENT</small></span></div><span className="auth-top-note"><LockKeyhole size={14}/> Secure access portal</span></header>
      <main className="auth-main">
        <section className="auth-intro"><div className="auth-kicker">SMARTER WORKSHOP. BETTER CARE.</div><h1>Your vehicle deserves<br/><em>expert attention.</em></h1><p>One place to manage workshop operations, vehicle services and customer care.</p><div className="auth-proof"><span><CheckCircle2 size={16}/> Service management</span><span><CheckCircle2 size={16}/> Secure role-based access</span></div><div className="auth-art"><div className="auth-art-ring ring-a"/><div className="auth-art-ring ring-b"/><div className="auth-car"> <Wrench size={34}/><span>CARE IN EVERY DETAIL</span></div><div className="auth-art-dot dot-a"/><div className="auth-art-dot dot-b"/></div></section>
        <section className="auth-card">
          <div className="auth-card-heading"><div className="auth-card-icon"><LockKeyhole size={19}/></div><div><h2>Welcome to AutoCare</h2><p>Select your portal to continue</p></div></div>
          <div className="role-grid">{roles.map(({id,title,detail,icon:Icon})=><button type="button" key={id} className={`role-option ${role===id?'selected':''}`} onClick={()=>chooseRole(id)}><Icon size={19}/><b>{title}</b><small>{detail}</small></button>)}</div>
          <div className="auth-form-title"><div><h3>{role==='ADMIN'?'Administrator access':role==='CUSTOMER'?'Customer access':'Mechanic access'}</h3><p>{role==='ADMIN'?'Enter your secure 4-digit PIN':mode==='register'?'Create your customer account':'Sign in with your registered account'}</p></div>{role==='ADMIN'&&<span className="secure-tag">SECURE</span>}</div>
          {role==='CUSTOMER'&&<div className="auth-tabs"><button type="button" className={mode==='login'?'active':''} onClick={()=>{setMode('login');setError('')}}>Sign in</button><button type="button" className={mode==='register'?'active':''} onClick={()=>{setMode('register');setError('')}}>Create account</button></div>}
          {role==='MECHANIC'&&<div className="auth-info"><Wrench size={16}/><span>Mechanic accounts are created or approved by the workshop administrator. Use your registered email and password to sign in.</span></div>}
          <form onSubmit={submit} className="auth-form">
            {role==='ADMIN'?<label>ADMIN PIN<div className="auth-input pin-input"><LockKeyhole size={17}/><input name="pin" type="password" inputMode="numeric" autoComplete="one-time-code" maxLength={4} pattern="[0-9]{4}" placeholder="••••" value={form.pin} onChange={update} required/><span>4 DIGITS</span></div></label>:<>
              {mode==='register'&&<label>FULL NAME<div className="auth-input"><UserRound size={17}/><input name="fullName" placeholder="Enter your full name" value={form.fullName} onChange={update} required/></div></label>}
              <label>EMAIL ADDRESS<div className="auth-input"><UserRound size={17}/><input name="email" type="email" placeholder="you@example.com" value={form.email} onChange={update} required/></div></label>
              <label>PASSWORD<div className="auth-input"><LockKeyhole size={17}/><input name="password" type={showPassword?'text':'password'} placeholder={mode==='register'?'At least 8 characters':'Enter your password'} minLength={mode==='register'?8:1} value={form.password} onChange={update} required/><button type="button" className="show-password" onClick={()=>setShowPassword(!showPassword)} aria-label="Toggle password visibility">{showPassword?<EyeOff size={16}/>:<Eye size={16}/>}</button></div></label>
            </>}
            {error&&<div className="auth-error" role="alert">{error}</div>}
            <button className="auth-submit" type="submit" disabled={loading}>{loading?'Please wait…':role==='ADMIN'?'Enter admin portal':mode==='register'?'Create customer account':'Sign in'}<ArrowRight size={17}/></button>
          </form>
          <div className="auth-card-foot"><LockKeyhole size={13}/> Your account is protected by AutoCare authentication.</div>
        </section>
      </main>
      <footer className="auth-footer"><span>© {new Date().getFullYear()} AutoCare Workshop Management</span><span>Built for reliable vehicle care</span></footer>
    </div>
  );
}
