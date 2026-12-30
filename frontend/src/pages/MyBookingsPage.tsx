import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import CancelModal from '../components/CancelModal';
import PaymentCheckoutModal from '../components/PaymentCheckoutModal';
import StatusBadge from '../components/StatusBadge';
import type { Booking, PaymentOrder } from '../types';

export default function MyBookingsPage() {
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [cancelTarget, setCancelTarget] = useState<Booking | null>(null);
  const [payTarget, setPayTarget] = useState<{ booking: Booking; order: PaymentOrder } | null>(null);
  const [payingId, setPayingId] = useState<number | null>(null);

  const load = () => {
    setLoading(true);
    api.getMyBookings()
      .then(setBookings)
      .catch((e: Error) => setError(e.message))
      .finally(() => setLoading(false));
  };

  useEffect(load, []);

  const handlePayNow = async (booking: Booking) => {
    setPayingId(booking.id);
    setError('');
    try {
      const order = await api.createOrder(booking.id);
      setPayTarget({ booking, order });
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Unable to start payment');
    } finally {
      setPayingId(null);
    }
  };

  return (
    <div className="container section stack" style={{ gap: 20, paddingBottom: 64 }}>
      <div className="row">
        <div>
          <h1>My Bookings</h1>
          <p className="muted">Track appointments, complete held payments, or cancel with instant refund.</p>
        </div>
        <Link to="/book" className="btn btn-primary">+ New Booking</Link>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {loading && <p className="muted">Loading bookings...</p>}

      {!loading && bookings.length === 0 && (
        <div className="card stack">
          <p className="muted">You haven't booked any haircuts yet.</p>
          <Link to="/book" className="btn btn-primary" style={{ width: 'fit-content' }}>Book Your First Cut</Link>
        </div>
      )}

      <div className="stack">
        {bookings.map((b) => (
          <div key={b.id} className="card stack" style={{ gap: 10 }}>
            <div className="row">
              <div>
                <strong>#{b.id} • {b.serviceName}</strong>
                {b.haircutStyle && (
                  <span className="badge badge-pending" style={{ marginLeft: 8 }}>{b.haircutStyle}</span>
                )}
                <p className="muted">with {b.barberName} • {new Date(b.startTime).toLocaleString()}</p>
              </div>
              <div className="row">
                <span className="price" style={{ fontSize: '1.05rem' }}>₹{b.totalAmount}</span>
                <StatusBadge status={b.status} />
              </div>
            </div>

            {b.payment && (
              <p className="muted" style={{ fontSize: '0.82rem' }}>
                Payment: <strong>{b.payment.status}</strong>
                {b.payment.paymentMethod && <> via <strong>{b.payment.paymentMethod}</strong></>}
                {' '}• Order: <code>{b.payment.gatewayOrderId}</code>
                {b.payment.signatureVerified && ' • ✓ HMAC verified'}
              </p>
            )}

            {b.refund && (
              <div className="alert alert-info" style={{ fontSize: '0.84rem' }}>
                Cancelled on {new Date(b.refund.cancelledAt).toLocaleString()} — Refund:{' '}
                <strong>₹{b.refund.refundAmount} ({b.refund.refundPercentage}%)</strong> [{b.refund.refundStatus}]
                {b.refund.gatewayRefundId && <> • Ref: <code>{b.refund.gatewayRefundId}</code></>}
              </div>
            )}

            <div className="row" style={{ justifyContent: 'flex-end' }}>
              {b.status === 'PENDING_PAYMENT' && (
                <button
                  className="btn btn-primary btn-sm"
                  disabled={payingId === b.id}
                  onClick={() => handlePayNow(b)}
                >
                  {payingId === b.id ? 'Opening...' : 'Complete Payment'}
                </button>
              )}
              {(b.status === 'PENDING_PAYMENT' || b.status === 'CONFIRMED') && (
                <button className="btn btn-danger btn-sm" onClick={() => setCancelTarget(b)}>
                  Cancel Booking
                </button>
              )}
            </div>
          </div>
        ))}
      </div>

      {payTarget && (
        <PaymentCheckoutModal
          booking={payTarget.booking}
          order={payTarget.order}
          onClose={() => setPayTarget(null)}
          onSuccess={() => {
            setPayTarget(null);
            load();
          }}
        />
      )}

      {cancelTarget && (
        <CancelModal
          booking={cancelTarget}
          onClose={() => setCancelTarget(null)}
          onCancelled={() => {
            setCancelTarget(null);
            load();
          }}
        />
      )}
    </div>
  );
}
