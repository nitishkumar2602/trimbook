import type { BookingStatus } from '../types';

export default function StatusBadge({ status }: { status: BookingStatus }) {
  const cls =
    status === 'CONFIRMED'
      ? 'badge-confirmed'
      : status === 'PENDING_PAYMENT'
      ? 'badge-pending'
      : status === 'COMPLETED'
      ? 'badge-completed'
      : status === 'CANCELLED' || status === 'NO_SHOW'
      ? 'badge-cancelled'
      : 'badge-expired';

  return <span className={`badge ${cls}`}>{status.replace('_', ' ')}</span>;
}
