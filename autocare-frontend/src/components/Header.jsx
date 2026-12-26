
import { useState, useEffect, useRef } from 'react';
import {
  ChevronDown,
  LogOut,
  ShieldCheck,
  UserRound,
  Mail,
} from 'lucide-react';

import { useNavigate } from 'react-router-dom';

export default function Header() {
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);
  const menuRef = useRef(null);

  const [profile, setProfile] = useState({
    fullName: 'Administrator',
    email: 'admin@autocare.com',
    roles: ['ADMIN'],
  });

  useEffect(() => {
    const loadProfile = () => {
      try {
        const savedUser = localStorage.getItem('autocare_user');

        if (savedUser) {
          const parsedUser = JSON.parse(savedUser);

          setProfile({
            fullName: parsedUser.fullName || 'Administrator',
            email: parsedUser.email || '',
            roles: Array.isArray(parsedUser.roles)
              ? parsedUser.roles
              : ['ADMIN'],
          });
        }
      } catch {
        setProfile({
          fullName: 'Administrator',
          email: '',
          roles: ['ADMIN'],
        });
      }
    };

    loadProfile();
    window.addEventListener('storage', loadProfile);

    return () => {
      window.removeEventListener('storage', loadProfile);
    };
  }, []);

  useEffect(() => {
    const handleOutsideClick = (event) => {
      if (
        menuRef.current &&
        !menuRef.current.contains(event.target)
      ) {
        setMenuOpen(false);
      }
    };

    document.addEventListener('mousedown', handleOutsideClick);

    return () => {
      document.removeEventListener('mousedown', handleOutsideClick);
    };
  }, []);

  const logout = () => {
    localStorage.removeItem('autocare_token');
    localStorage.removeItem('autocare_user');

    setMenuOpen(false);
    navigate('/login', { replace: true });
  };

  const user = profile.fullName || 'Administrator';
  const role = profile.roles.join(', ') || 'ADMIN';

  return (
    <header className="topbar">
      <div className="topbar-title">
        <div>
          <span className="eyebrow">AUTOCARE WORKSPACE</span>
          <h2>Workshop Management</h2>
        </div>
      </div>

      <div className="top-actions">
        <div className="profile-wrapper" ref={menuRef}>
          <button
            type="button"
            className="profile-button"
            onClick={() => setMenuOpen((previous) => !previous)}
            aria-expanded={menuOpen}
            aria-label="Open profile menu"
          >
            <div className="avatar">
              {user.charAt(0).toUpperCase()}
            </div>

            <div className="user-text">
              <b>{user}</b>
              <small>Admin workspace</small>
            </div>

            <ChevronDown
              size={16}
              className={menuOpen ? 'rotate-icon' : ''}
            />
          </button>

          {menuOpen && (
            <div className="profile-dropdown">
              <div className="profile-info">
                <div className="profile-dropdown-avatar">
                  <UserRound size={20} />
                </div>

                <div className="profile-details">
                  <b>{user}</b>

                  <small>
                    <Mail size={12} />
                    {profile.email || 'No email available'}
                  </small>

                  <small>
                    <ShieldCheck size={12} />
                    {role}
                  </small>
                </div>
              </div>

              <div className="dropdown-divider" />

              <button
                type="button"
                className="dropdown-logout"
                onClick={logout}
              >
                <LogOut size={17} />
                Sign out of AutoCare
              </button>
            </div>
          )}
        </div>

        <button
          type="button"
          className="logout-button"
          onClick={logout}
          title="Logout"
        >
          <LogOut size={17} />
          Logout
        </button>
      </div>
    </header>
  );
}
