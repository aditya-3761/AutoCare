
import { Navigate, Outlet, Route, Routes } from 'react-router-dom';

import DashboardLayout from './layouts/DashboardLayout';
import Dashboard from './pages/Dashboard';
import ModulePage from './pages/ModulePage';
import AuthPage from './pages/AuthPage';
import PortalNotice from './pages/PortalNotice';

import Appointments from './pages/Appointments';
import Inventory from './pages/Inventory';
import Mechanics from './pages/Mechanics';
import Services from './pages/Services';
import Invoices from './pages/Invoices';
import Payments from './pages/Payments';

import Customers from './pages/Customers';
import Vehicles from './pages/Vehicles';
import ServiceRecords from './pages/ServiceRecords';

import { moduleConfig } from './api/moduleConfig';

// Get logged-in user session
function getSession() {
  try {
    return JSON.parse(
      localStorage.getItem('autocare_user') || 'null'
    );
  } catch {
    return null;
  }
}

// Protect admin dashboard and management pages
function AdminOnly() {
  const session = getSession();

  if (!localStorage.getItem('autocare_token') || !session) {
    return <Navigate to="/login" replace />;
  }

  if (
    !Array.isArray(session.roles) ||
    !session.roles.includes('ADMIN')
  ) {
    return <Navigate to="/portal" replace />;
  }

  return <Outlet />;
}

// Customer / Mechanic portal
function SignedInPortal() {
  const session = getSession();

  if (!localStorage.getItem('autocare_token') || !session) {
    return <Navigate to="/login" replace />;
  }

  if (session.roles?.includes('ADMIN')) {
    return <Navigate to="/" replace />;
  }

  return <PortalNotice />;
}

export default function App() {
  const session = getSession();

  const signedIn = Boolean(
    localStorage.getItem('autocare_token') && session
  );

  return (
    <Routes>

      {/* Login */}
      <Route
        path="/login"
        element={
          signedIn ? (
            <Navigate
              to={
                session.roles?.includes('ADMIN')
                  ? '/'
                  : '/portal'
              }
              replace
            />
          ) : (
            <AuthPage />
          )
        }
      />

      {/* Customer / Mechanic Portal */}
      <Route
        path="/portal"
        element={<SignedInPortal />}
      />

      {/* Admin Protected Routes */}
      <Route element={<AdminOnly />}>
        <Route element={<DashboardLayout />}>

          {/* Dashboard */}
          <Route
            path="/"
            element={<Dashboard />}
          />

          {/* All Management Modules */}
          {Object.entries(moduleConfig).map(([path, config]) => {

            let page;

            switch (path) {

              // Customers
              case 'customers':
                page = <Customers />;
                break;

              // Vehicles
              case 'vehicles':
                page = <Vehicles />;
                break;

              // Services
              case 'services':
                page = <Services />;
                break;

              // Appointments
              case 'appointments':
                page = <Appointments />;
                break;

              // Mechanics
              case 'mechanics':
                page = <Mechanics />;
                break;

              // Service Records
              case 'service-records':
                page = <ServiceRecords />;
                break;

              // Inventory
              case 'inventory':
                page = <Inventory />;
                break;

              // Invoices
              case 'invoices':
                page = <Invoices />;
                break;

              // Payments
              case 'payments':
                page = <Payments />;
                break;

              // Fallback
              default:
                page = <ModulePage config={config} />;
            }

            return (
              <Route
                key={path}
                path={path}
                element={page}
              />
            );
          })}

        </Route>
      </Route>

      {/* Unknown Routes */}
      <Route
        path="*"
        element={
          <Navigate
            to={
              signedIn
                ? (
                    session.roles?.includes('ADMIN')
                      ? '/'
                      : '/portal'
                  )
                : '/login'
            }
            replace
          />
        }
      />

    </Routes>
  );
}
