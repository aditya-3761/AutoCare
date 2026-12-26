
import api from './axiosInstance';

// Get all appointments (Admin)
export const getAllAppointments = () =>
  api.get('/appointments');

// Get all mechanics for assignment
export const getAllMechanics = () =>
  api.get('/mechanics');

// Approve or reject appointment
export const updateAppointmentStatus = (id, status) =>
  api.patch(`/appointments/${id}/status`, null, {
    params: { status }
  });

// Assign mechanic to an approved appointment
export const assignMechanic = (id, mechanicId) =>
  api.patch(`/appointments/${id}/assign`, null, {
    params: { mechanicId }
  });
