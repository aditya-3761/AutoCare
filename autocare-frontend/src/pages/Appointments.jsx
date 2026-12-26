import '../styles/appointments.css';
import { useEffect, useMemo, useState } from 'react';
import {
  CalendarDays,
  RefreshCw,
  Search,
  CheckCircle,
  XCircle,
  UserRound,
  Car,
  Wrench,
  Clock
} from 'lucide-react';

import {
  getAllAppointments,
  getAllMechanics,
  updateAppointmentStatus,
  assignMechanic
} from '../api/appointmentApi';

const getList = (data) => {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  return [];
};

const getStatusClass = (status) =>
  (status || 'UNKNOWN').toLowerCase().replaceAll('_', '-');

const formatDate = (date) => {
  if (!date) return 'Not specified';

  return new Date(`${date}T00:00:00`).toLocaleDateString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric'
  });
};

export default function Appointments() {
  const [appointments, setAppointments] = useState([]);
  const [mechanics, setMechanics] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadData = async () => {
    setLoading(true);
    setError('');

    try {
      const [appointmentResponse, mechanicResponse] =
        await Promise.all([
          getAllAppointments(),
          getAllMechanics()
        ]);

      setAppointments(getList(appointmentResponse.data));
      setMechanics(getList(mechanicResponse.data));
    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        'Unable to load appointments or mechanics. Check backend APIs and permissions.'
      );
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const filteredAppointments = useMemo(() => {
    const query = search.toLowerCase();

    return appointments.filter((item) => {
      const customer = item.customer?.name || '';
      const vehicle = [
        item.vehicle?.registrationNumber,
        item.vehicle?.model,
        item.vehicle?.brand
      ].filter(Boolean).join(' ');

      const service = item.service?.serviceName || '';
      const mechanic = item.mechanic?.name || '';

      return [
        item.appointmentId,
        customer,
        vehicle,
        service,
        mechanic,
        item.status
      ].join(' ').toLowerCase().includes(query);
    });
  }, [appointments, search]);

  const handleStatus = async (id, status) => {
    setBusyId(id);
    setError('');
    setSuccess('');

    try {
      await updateAppointmentStatus(id, status);

      setSuccess(
        status === 'CONFIRMED'
          ? 'Appointment approved successfully.'
          : 'Appointment rejected successfully.'
      );

      await loadData();
    } catch (err) {
      setError(
        err.response?.data?.message ||
        `Unable to ${status.toLowerCase()} appointment.`
      );
    } finally {
      setBusyId(null);
    }
  };

  const handleAssign = async (id, mechanicId) => {
    if (!mechanicId) return;

    setBusyId(id);
    setError('');
    setSuccess('');

    try {
      await assignMechanic(id, mechanicId);

      setSuccess('Mechanic assigned successfully.');
      await loadData();
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Unable to assign mechanic.'
      );
    } finally {
      setBusyId(null);
    }
  };

  const counts = {
    total: appointments.length,
    requested: appointments.filter(
      a => a.status === 'REQUESTED'
    ).length,
    confirmed: appointments.filter(
      a => a.status === 'CONFIRMED'
    ).length,
    rejected: appointments.filter(
      a => a.status === 'REJECTED'
    ).length
  };

  return (
    <div className="page appointments-page">

      <div className="page-heading">
        <div>
          <div className="eyebrow">WORKSHOP OPERATIONS</div>
          <h1>Appointment Management</h1>
          <p>Review customer requests, approve appointments and assign mechanics.</p>
        </div>

        <button
          className="button secondary"
          onClick={loadData}
          disabled={loading}
        >
          <RefreshCw size={15} />
          Refresh
        </button>
      </div>

      {error && (
        <div className="appointment-alert error">
          {error}
        </div>
      )}

      {success && (
        <div className="appointment-alert success">
          {success}
        </div>
      )}

      <div className="appointment-stats">

        <div className="appointment-stat">
          <CalendarDays />
          <div>
            <small>Total Appointments</small>
            <strong>{counts.total}</strong>
          </div>
        </div>

        <div className="appointment-stat pending">
          <Clock />
          <div>
            <small>Pending Requests</small>
            <strong>{counts.requested}</strong>
          </div>
        </div>

        <div className="appointment-stat approved">
          <CheckCircle />
          <div>
            <small>Approved</small>
            <strong>{counts.confirmed}</strong>
          </div>
        </div>

        <div className="appointment-stat rejected">
          <XCircle />
          <div>
            <small>Rejected</small>
            <strong>{counts.rejected}</strong>
          </div>
        </div>

      </div>

      <div className="panel data-panel">

        <div className="table-toolbar">
          <div className="record-count">
            <CalendarDays size={17} />
            <b>{filteredAppointments.length}</b>
            <span>appointments</span>
          </div>

          <div className="table-search">
            <Search size={16} />
            <input
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search customer, vehicle or service..."
            />
          </div>
        </div>

        {loading ? (
          <div className="loading-state">
            Loading appointments...
          </div>
        ) : filteredAppointments.length === 0 ? (
          <div className="empty-state">
            <CalendarDays size={30} />
            <b>No appointments found</b>
            <span>Customer booking requests will appear here.</span>
          </div>
        ) : (

          <div className="table-wrap">
            <table className="appointment-table">

              <thead>
                <tr>
                  <th>ID</th>
                  <th>Customer</th>
                  <th>Vehicle</th>
                  <th>Service</th>
                  <th>Schedule</th>
                  <th>Mechanic</th>
                  <th>Status</th>
                  <th>Admin Actions</th>
                </tr>
              </thead>

              <tbody>
                {filteredAppointments.map((item) => {

                  const status = (item.status || '').toUpperCase();

                  const customer =
                    item.customer?.name ||
                    item.customer?.fullName ||
                    item.customer?.email ||
                    'Customer';

                  const vehicle = [
                    item.vehicle?.brand,
                    item.vehicle?.model
                  ].filter(Boolean).join(' ') ||
                    'Vehicle details unavailable';

                  const registration =
                    item.vehicle?.registrationNumber || 'N/A';

                  const service =
                    item.service?.serviceName || 'Service';

                  const mechanicId =
                    item.mechanic?.mechanicId || '';

                  const busy = busyId === item.appointmentId;

                  return (
                    <tr key={item.appointmentId}>

                      <td>
                        <strong>#{item.appointmentId}</strong>
                      </td>

                      <td>
                        <div className="appointment-person">
                          <UserRound size={16} />
                          <div>
                            <strong>{customer}</strong>
                            <small>{item.customer?.email || '—'}</small>
                          </div>
                        </div>
                      </td>

                      <td>
                        <div className="appointment-person">
                          <Car size={17} />
                          <div>
                            <strong>{vehicle}</strong>
                            <small>{registration}</small>
                          </div>
                        </div>
                      </td>

                      <td>
                        <strong>{service}</strong>
                        <small className="table-subtext">
                          {item.service?.estimatedDurationMinutes
                            ? `${item.service.estimatedDurationMinutes} minutes`
                            : 'Duration not specified'}
                        </small>
                      </td>

                      <td>
                        <strong>{formatDate(item.appointmentDate)}</strong>
                        <small className="table-subtext">
                          {item.appointmentTime || 'Time not specified'}
                        </small>
                      </td>

                      <td>
                        {mechanicId ? (
                          <div className="assigned-mechanic">
                            <Wrench size={15} />
                            <span>{item.mechanic?.name || 'Assigned'}</span>
                          </div>
                        ) : (
                          <span className="unassigned">
                            Not assigned
                          </span>
                        )}
                      </td>

                      <td>
                        <span className={`appointment-status ${getStatusClass(status)}`}>
                          {status.replaceAll('_', ' ') || 'UNKNOWN'}
                        </span>
                      </td>

                      <td>
                        <div className="appointment-actions">

                          {status === 'REQUESTED' && (
                            <>
                              <button
                                className="appointment-action approve"
                                disabled={busy}
                                onClick={() =>
                                  handleStatus(item.appointmentId, 'CONFIRMED')
                                }
                              >
                                <CheckCircle size={14} />
                                Approve
                              </button>

                              <button
                                className="appointment-action reject"
                                disabled={busy}
                                onClick={() =>
                                  handleStatus(item.appointmentId, 'REJECTED')
                                }
                              >
                                <XCircle size={14} />
                                Reject
                              </button>
                            </>
                          )}

                          {status === 'CONFIRMED' && (
                            <select
                              className="mechanic-select"
                              value={mechanicId}
                              disabled={busy}
                              onChange={(e) =>
                                handleAssign(
                                  item.appointmentId,
                                  e.target.value
                                )
                              }
                            >
                              <option value="">Assign mechanic</option>

                              {mechanics
                                .filter(m => m.active !== false)
                                .map(mechanic => (
                                  <option
                                    key={mechanic.mechanicId}
                                    value={mechanic.mechanicId}
                                  >
                                    {mechanic.name}
                                    {mechanic.available
                                      ? ' (Available)'
                                      : ' (Busy)'}
                                  </option>
                                ))}
                            </select>
                          )}

                          {status !== 'REQUESTED' &&
                            status !== 'CONFIRMED' && (
                              <span className="action-complete">
                                No actions
                              </span>
                            )}

                        </div>
                      </td>

                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}

        <div className="endpoint-note">
          Appointment management · Admin access only
        </div>

      </div>
    </div>
  );
}
