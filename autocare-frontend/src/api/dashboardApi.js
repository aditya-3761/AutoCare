
import api from './axiosInstance';

// ADMIN DASHBOARD
export const getDashboardSummary = () =>
  api.get('/reports/dashboard');

// INVENTORY REPORTS
export const getLowStockReport = () =>
  api.get('/reports/inventory/low-stock');

export const getOutOfStockReport = () =>
  api.get('/reports/inventory/out-of-stock');

export const getRecentInventoryTransactions = () =>
  api.get('/reports/inventory/transactions');

// INVOICE REPORTS
export const getOutstandingInvoices = () =>
  api.get('/reports/invoices/outstanding');

// PAYMENT REPORTS
export const getRecentPayments = () =>
  api.get('/reports/payments/recent');

// BACKWARD-COMPATIBLE ALIASES
export const getLowStockParts = getLowStockReport;
export const getOutOfStockParts = getOutOfStockReport;
export const getInventoryTransactions = getRecentInventoryTransactions;
