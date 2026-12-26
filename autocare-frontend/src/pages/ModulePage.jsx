
import { useEffect, useState } from 'react';
import {
  RefreshCw,
  Search,
  Database,
} from 'lucide-react';

import api from '../api/axiosInstance';

const ignoredFields = [
  'hibernateLazyInitializer',
  'handler',
];

const formatValue = (value) => {
  if (value === null || value === undefined) return '—';

  if (typeof value === 'boolean') {
    return value ? 'Yes' : 'No';
  }

  if (typeof value === 'object') {
    if (Array.isArray(value)) {
      return value.length
        ? value.map(formatValue).join(', ')
        : '—';
    }

    if (value.name) return value.name;
    if (value.fullName) return value.fullName;
    if (value.email) return value.email;
    if (value.id) return `ID: ${value.id}`;

    return JSON.stringify(value);
  }

  return String(value);
};

const getRows = (data) => {
  if (Array.isArray(data)) return data;

  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  if (Array.isArray(data?.items)) return data.items;

  if (data && typeof data === 'object') {
    return [data];
  }

  return [];
};

export default function ModulePage({ config }) {
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [query, setQuery] = useState('');

  const load = async () => {
    setLoading(true);
    setError('');

    try {
      const response = await api.get(config.endpoint);
      setRows(getRows(response.data));
    } catch (err) {
      setRows([]);

      if (err.response?.status === 403) {
        setError('Your account does not have permission to access this module.');
      } else if (err.response?.status === 401) {
        setError('Your session has expired. Please sign in again.');
      } else {
        setError(
          err.response?.data?.message ||
          `Unable to load ${config.title}. Check the API endpoint and backend.`
        );
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    setQuery('');
    load();
  }, [config.endpoint]);

  const filteredRows = rows.filter((row) =>
    JSON.stringify(row)
      .toLowerCase()
      .includes(query.toLowerCase())
  );

  const columns = [
    ...new Set(
      filteredRows.flatMap((row) =>
        Object.keys(row || {})
      ),
    ),
  ]
    .filter((key) => !ignoredFields.includes(key))
    .slice(0, 10);

  return (
    <div className="page">
      <div className="page-heading">
        <div>
          <div className="eyebrow">WORKSHOP OPERATIONS</div>
          <h1>{config.title}</h1>
          <p>{config.description}</p>
        </div>

        <button
          className="button secondary"
          onClick={load}
          disabled={loading}
        >
          <RefreshCw size={15} />
          {loading ? 'Refreshing...' : 'Refresh'}
        </button>
      </div>

      <div className="panel data-panel">
        <div className="table-toolbar">
          <div className="record-count">
            <Database size={17} />
            <b>{rows.length}</b>
            <span>records</span>
          </div>

          <div className="table-search">
            <Search size={16} />
            <input
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder={`Search ${config.title.toLowerCase()}...`}
            />
          </div>
        </div>

        {error && (
          <div className="notice warning">
            {error}
          </div>
        )}

        {loading ? (
          <div className="loading-state">
            Loading {config.title.toLowerCase()}...
          </div>
        ) : filteredRows.length === 0 ? (
          <div className="empty-state">
            <Database size={28} />
            <b>No records to display</b>
            <span>
              {error
                ? 'Resolve the API issue and refresh.'
                : 'No matching records were returned by the API.'}
            </span>
          </div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  {columns.map((column) => (
                    <th key={column}>
                      {column.replace(/([A-Z])/g, ' $1')}
                    </th>
                  ))}
                </tr>
              </thead>

              <tbody>
                {filteredRows.map((row, index) => (
                  <tr
                    key={
                      row.id ||
                      row.customerId ||
                      row.vehicleId ||
                      row.appointmentId ||
                      row.recordId ||
                      row.partId ||
                      row.invoiceId ||
                      row.paymentId ||
                      index
                    }
                  >
                    {columns.map((column) => (
                      <td key={column}>
                        {formatValue(row[column])}
                      </td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <div className="endpoint-note">
          GET endpoint: <code>{config.endpoint}</code>
        </div>
      </div>
    </div>
  );
}
