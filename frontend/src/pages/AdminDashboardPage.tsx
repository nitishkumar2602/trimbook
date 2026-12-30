import { useEffect, useState } from 'react';
import { api } from '../api/client';
import StatusBadge from '../components/StatusBadge';
import type { Analytics, Booking } from '../types';

export default function AdminDashboardPage() {
  const [analytics, setAnalytics] = useState<Analytics | null>(null);
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([api.getAnalytics(), api.getAllBookings()])
      .then(([a, b]) => {
        setAnalytics(a);
        setBookings(b);
      })
      .catch((e: Error) => setError(e.message));
  }, []);

  return (
    <div className="container section stack" style={{ gap: 24, paddingBottom: 64 }}>
      <div>
        <h1>Admin Overview</h1>
        <p className="muted">Live bookings, refunds, and revenue metrics.</p>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {analytics && (
        <div className="grid grid-4">
          <div className="card">
            <span className="muted">Net Revenue</span>
            <div className="stat-value" style={{ color: 'var(--accent)' }}>₹{analytics.netRevenue}</div>
          </div>
          <div className="card">
            <span className="muted">Total Refunded</span>
            <div className="stat-value" style={{ color: '#fca5a5' }}>₹{analytics.totalRefunded}</div>
          </div>
          <div className="card">
            <span className="muted">Total Bookings</span>
            <div className="stat-value">{analytics.totalBookings}</div>
          </div>
          <div className="card">
            <span className="muted">Cancelled / Expired</span>
            <div className="stat-value">{analytics.cancelledBookings + analytics.expiredBookings}</div>
          </div>
        </div>
      )}

      <div className="card table-wrap stack">
        <h3>Recent Bookings</h3>
        <table>
          <thead>
            <tr>
              <th>#</th>
              <th>Customer</th>
              <th>Barber</th>
              <th>Service & Style</th>
              <th>Slot</th>
              <th>Amount</th>
              <th>Method</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {bookings.length === 0 ? (
              <tr>
                <td colSpan={7} className="muted">No bookings yet.</td>
              </tr>
            ) : (
              bookings.map((b) => (
                <tr key={b.id}>
                  <td>{b.id}</td>
                  <td>{b.customerName}</td>
                  <td>{b.barberName}</td>
                  <td>
                    {b.serviceName}
                    {b.haircutStyle && <div className="muted" style={{ fontSize: '0.78rem' }}>{b.haircutStyle}</div>}
                  </td>
                  <td>{new Date(b.startTime).toLocaleString()}</td>
                  <td>₹{b.totalAmount}</td>
                  <td>{b.payment?.paymentMethod ? <span className="badge badge-completed">{b.payment.paymentMethod}</span> : '—'}</td>
                  <td><StatusBadge status={b.status} /></td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
