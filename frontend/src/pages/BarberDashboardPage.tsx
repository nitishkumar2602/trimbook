import { useEffect, useState } from 'react';
import { api } from '../api/client';
import StatusBadge from '../components/StatusBadge';
import type { Booking, BookingStatus } from '../types';

export default function BarberDashboardPage() {
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [date, setDate] = useState(new Date().toISOString().split('T')[0]);
  const [error, setError] = useState('');

  const load = () => {
    setError('');
    api.getBarberSchedule(date)
      .then(setBookings)
      .catch((e: Error) => setError(e.message));
  };

  useEffect(load, [date]);

  const updateStatus = async (id: number, status: BookingStatus) => {
    try {
      await api.updateBookingStatus(id, status);
      load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Status update failed');
    }
  };

  return (
    <div className="container section stack" style={{ gap: 20 }}>
      <div className="row">
        <div>
          <h1>Barber Desk</h1>
          <p className="muted">Upcoming 7-day appointments starting from the selected date.</p>
        </div>
        <input className="input" type="date" value={date} onChange={(e) => setDate(e.target.value)} />
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="card table-wrap">
        <table>
          <thead>
            <tr>
              <th>Time</th>
              <th>Customer</th>
              <th>Service & Style</th>
              <th>Status</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {bookings.length === 0 ? (
              <tr>
                <td colSpan={5} className="muted">No appointments scheduled in this window.</td>
              </tr>
            ) : (
              bookings.map((b) => (
                <tr key={b.id}>
                  <td>{new Date(b.startTime).toLocaleString()}</td>
                  <td>{b.customerName}</td>
                  <td>
                    {b.serviceName} ({b.durationMinutes}m)
                    {b.haircutStyle && <div className="muted" style={{ fontSize: '0.78rem' }}>Style: {b.haircutStyle}</div>}
                  </td>
                  <td><StatusBadge status={b.status} /></td>
                  <td>
                    {b.status === 'CONFIRMED' && (
                      <div className="row" style={{ justifyContent: 'flex-start', gap: 6 }}>
                        <button className="btn btn-primary btn-sm" onClick={() => updateStatus(b.id, 'COMPLETED')}>
                          Complete
                        </button>
                        <button className="btn btn-danger btn-sm" onClick={() => updateStatus(b.id, 'NO_SHOW')}>
                          No Show
                        </button>
                      </div>
                    )}
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
