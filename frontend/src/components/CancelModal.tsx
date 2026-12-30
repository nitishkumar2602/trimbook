import { useEffect, useState } from 'react';
import { api } from '../api/client';
import type { Booking, RefundPreview } from '../types';

interface Props {
  booking: Booking;
  onClose: () => void;
  onCancelled: () => void;
}

export default function CancelModal({ booking, onClose, onCancelled }: Props) {
  const [preview, setPreview] = useState<RefundPreview | null>(null);
  const [reason, setReason] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    api.previewCancellation(booking.id)
      .then(setPreview)
      .catch((e: Error) => setError(e.message))
      .finally(() => setLoading(false));
  }, [booking.id]);

  const handleConfirm = async () => {
    setSubmitting(true);
    setError('');
    try {
      await api.cancelBooking(booking.id, reason);
      onCancelled();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Cancellation failed');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="modal-backdrop">
      <div className="modal stack">
        <h3>Cancel Booking #{booking.id}</h3>
        <p className="muted">
          {booking.serviceName} with {booking.barberName}
        </p>

        {loading && <p className="muted">Calculating refund policy...</p>}
        {error && <div className="alert alert-error">{error}</div>}

        {preview && (
          <div className="alert alert-info stack" style={{ gap: 6 }}>
            <strong>Estimated Refund: ₹{preview.refundAmount} ({preview.refundPercentage}%)</strong>
            <span>{preview.policyDescription}</span>
          </div>
        )}

        <div className="field">
          <label>Reason (optional)</label>
          <textarea
            rows={2}
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            placeholder="e.g., Schedule conflict"
          />
        </div>

        <div className="row" style={{ justifyContent: 'flex-end' }}>
          <button className="btn btn-secondary" onClick={onClose} disabled={submitting}>
            Keep Booking
          </button>
          <button className="btn btn-danger" onClick={handleConfirm} disabled={loading || submitting}>
            {submitting ? 'Cancelling...' : 'Confirm Cancel'}
          </button>
        </div>
      </div>
    </div>
  );
}
