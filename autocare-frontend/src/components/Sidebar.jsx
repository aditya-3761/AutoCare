
import { NavLink } from 'react-router-dom';

import {
  LayoutDashboard,
  Users,
  CarFront,
  Wrench,
  CalendarDays,
  ClipboardList,
  Package,
  FileText,
  CreditCard,
  Gauge,
  Settings,
  ChartNoAxesCombined,
} from 'lucide-react';

const groups = [
  {
    label: 'WORKSPACE',
    items: [
      ['Dashboard', '/', LayoutDashboard],
      ['Customers', '/customers', Users],
      ['Vehicles', '/vehicles', CarFront],
      ['Services', '/services', Wrench],
      ['Appointments', '/appointments', CalendarDays],
      ['Mechanics', '/mechanics', Users],
      ['Service Records', '/service-records', ClipboardList],
    ],
  },
  {
    label: 'OPERATIONS',
    items: [
      ['Inventory', '/inventory', Package],
      ['Invoices', '/invoices', FileText],
      ['Payments', '/payments', CreditCard],
    ],
  },
];

export default function Sidebar() {
  return (
    <aside className="sidebar">
      <div className="brand">
        <div className="brand-mark">
          <Gauge size={23} />
        </div>

        <div>
          <b>AutoCare</b>
          <small>WORKSHOP MANAGEMENT</small>
        </div>
      </div>

      <nav className="nav-scroll">
        {groups.map((group) => (
          <section className="nav-group" key={group.label}>
            <div className="nav-label">
              {group.label}
            </div>

            {group.items.map(([label, path, Icon]) => (
              <NavLink
                key={path}
                to={path}
                end={path === '/'}
                className={({ isActive }) =>
                  `nav-link ${isActive ? 'active' : ''}`
                }
              >
                <Icon size={18} />
                <span>{label}</span>
              </NavLink>
            ))}
          </section>
        ))}
      </nav>

      <div className="sidebar-footer">
        <Settings size={17} />
        <span>Settings</span>
        <span className="version">v1.0</span>
      </div>
    </aside>
  );
}
