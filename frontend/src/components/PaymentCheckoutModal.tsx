import { useEffect, useState } from 'react';
import { api } from '../api/client';
import type { Booking, PaymentOrder } from '../types';

type MethodId = 'UPI' | 'QR' | 'CARD' | 'NETBANKING' | 'WALLET';

interface Props {
  booking: Booking;
  order: PaymentOrder;
  onClose: () => void;
  onSuccess: (message: string) => void;
}

const METHODS: { id: MethodId; label: string; sub: string; icon: string }[] = [
  { id: 'UPI', label: 'UPI', sub: 'GPay, PhonePe, Paytm, BHIM', icon: '⚡' },
  { id: 'QR', label: 'UPI QR Code', sub: 'Scan & pay from any app', icon: '▦' },
  { id: 'CARD', label: 'Card', sub: 'Credit / Debit / RuPay', icon: '💳' },
  { id: 'NETBANKING', label: 'Net Banking', sub: 'All major Indian banks', icon: '🏦' },
  { id: 'WALLET', label: 'Wallets / Other', sub: 'Paytm, Amazon Pay, MobiKwik', icon: '👛' },
];

const BANKS = ['State Bank of India (SBI)', 'HDFC Bank', 'ICICI Bank', 'Axis Bank', 'Kotak Mahindra Bank', 'Punjab National Bank'];
const WALLETS = ['Paytm Wallet', 'Amazon Pay', 'MobiKwik', 'Freecharge'];
const UPI_APPS = ['GPay', 'PhonePe', 'Paytm', 'BHIM'];

function QrPreviewSvg({ seed }: { seed: string }) {
  // Deterministic crisp QR-like matrix for sandbox visual preview (no external images)
  const size = 21;
  const cells: JSX.Element[] = [];
  let hash = 0;
  for (let i = 0; i < seed.length; i++) {
    hash = (hash * 31 + seed.charCodeAt(i)) >>> 0;
  }

  const isFinder = (r: number, c: number) =>
    (r < 7 && c < 7) || (r < 7 && c >= size - 7) || (r >= size - 7 && c < 7);

  for (let r = 0; r < size; r++) {
    for (let c = 0; c < size; c++) {
      let filled = false;
      if (isFinder(r, c)) {
        const lr = r < 7 ? r : r - (size - 7);
        const lc = c < 7 ? c : c - (size - 7);
        filled =
          lr === 0 || lr === 6 || lc === 0 || lc === 6 || (lr >= 2 && lr <= 4 && lc >= 2 && lc <= 4);
      } else {
        const v = (hash ^ ((r * 37 + c * 17) * 2654435761)) >>> 0;
        filled = (v & 3) !== 0 && (v & 1) === 0;
      }
      if (filled) {
        cells.push(<rect key={`${r}-${c}`} x={c * 6} y={r * 6} width={6} height={6} fill="#111827" />);
      }
    }
  }

  return (
    <div className="qr-box">
      <svg viewBox={`0 0 ${size * 6} ${size * 6}`} width="164" height="164" aria-label="Sandbox UPI QR Code">
        <rect width={size * 6} height={size * 6} fill="#ffffff" />
        {cells}
      </svg>
    </div>
  );
}

export default function PaymentCheckoutModal({ booking, order, onClose, onSuccess }: Props) {
  const [method, setMethod] = useState<MethodId>('UPI');
  const [upiId, setUpiId] = useState('rohan@okhdfcbank');
  const [selectedUpiApp, setSelectedUpiApp] = useState(UPI_APPS[0]);
  const [cardNumber, setCardNumber] = useState('');
  const [cardExpiry, setCardExpiry] = useState('');
  const [cardCvv, setCardCvv] = useState('');
  const [cardName, setCardName] = useState('');
  const [selectedBank, setSelectedBank] = useState(BANKS[0]);
  const [selectedWallet, setSelectedWallet] = useState(WALLETS[0]);
  const [secondsLeft, setSecondsLeft] = useState(300);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!booking.holdExpiresAt) return;
    const target = new Date(booking.holdExpiresAt).getTime();
    const tick = () => {
      const diff = Math.max(0, Math.floor((target - Date.now()) / 1000));
      setSecondsLeft(diff);
    };
    tick();
    const timer = setInterval(tick, 1000);
    return () => clearInterval(timer);
  }, [booking.holdExpiresAt]);

  const mins = String(Math.floor(secondsLeft / 60)).padStart(2, '0');
  const secs = String(secondsLeft % 60).padStart(2, '0');

  const handlePay = async () => {
    setError('');
    if (method === 'UPI' && !upiId.includes('@')) {
      setError('Please enter a valid UPI ID (e.g., name@okhdfcbank)');
      return;
    }
    if (method === 'CARD') {
      const digits = cardNumber.replace(/\s+/g, '');
      if (digits.length < 12 || !cardExpiry.trim() || cardCvv.length < 3 || !cardName.trim()) {
        setError('Please fill in sandbox card details (use any dummy 12–16 digit test card).');
        return;
      }
    }

    setBusy(true);
    try {
      const mock = await api.mockCheckout(booking.id);
      const result = await api.verifyPayment({
        bookingId: booking.id,
        gatewayOrderId: mock.gatewayOrderId,
        gatewayPaymentId: mock.gatewayPaymentId,
        signature: mock.signature,
        paymentMethod: method,
      });
      onSuccess(`${result.message} Paid via ${method}.`);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Payment verification failed');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="modal-backdrop">
      <div className="checkout-modal">
        {/* Header */}
        <div className="checkout-header">
          <div>
            <div className="brand" style={{ fontSize: '1.05rem' }}>
              ✂ Trim<span>Book</span> Checkout
            </div>
            <p className="muted" style={{ fontSize: '0.8rem' }}>
              Booking #{booking.id} • {booking.serviceName}
              {booking.haircutStyle ? ` (${booking.haircutStyle})` : ''}
            </p>
          </div>
          <div style={{ textAlign: 'right' }}>
            <div className="price" style={{ fontSize: '1.25rem' }}>₹{order.amount}</div>
            <div className="muted" style={{ fontSize: '0.76rem' }}>
              Hold expires in <strong style={{ color: secondsLeft < 60 ? '#fca5a5' : 'var(--accent)' }}>{mins}:{secs}</strong>
            </div>
          </div>
        </div>

        {/* Body: Sidebar + Details */}
        <div className="checkout-body">
          <div className="checkout-sidebar">
            {METHODS.map((m) => (
              <button
                key={m.id}
                type="button"
                className={`method-tab ${method === m.id ? 'active' : ''}`}
                onClick={() => {
                  setMethod(m.id);
                  setError('');
                }}
              >
                <span className="method-icon">{m.icon}</span>
                <div>
                  <div className="method-title">{m.label}</div>
                  <div className="method-sub">{m.sub}</div>
                </div>
              </button>
            ))}
          </div>

          <div className="checkout-panel stack">
            {error && <div className="alert alert-error">{error}</div>}

            {method === 'UPI' && (
              <div className="stack">
                <h4>Pay using UPI App or ID</h4>
                <div className="chip-row">
                  {UPI_APPS.map((app) => (
                    <button
                      type="button"
                      key={app}
                      className={`chip ${selectedUpiApp === app ? 'active' : ''}`}
                      onClick={() => setSelectedUpiApp(app)}
                    >
                      {app}
                    </button>
                  ))}
                </div>
                <div className="field">
                  <label>UPI ID ({selectedUpiApp})</label>
                  <input
                    className="input"
                    value={upiId}
                    onChange={(e) => setUpiId(e.target.value)}
                    placeholder="yourname@okhdfcbank"
                  />
                </div>
                <p className="muted" style={{ fontSize: '0.8rem' }}>
                  Sandbox mode: simulated instant approval via HMAC-SHA256 verification.
                </p>
              </div>
            )}

            {method === 'QR' && (
              <div className="stack" style={{ alignItems: 'center', textAlign: 'center' }}>
                <h4>Scan UPI QR Code</h4>
                <QrPreviewSvg seed={order.gatewayOrderId} />
                <p className="muted" style={{ fontSize: '0.82rem' }}>
                  Open GPay, PhonePe, Paytm, or BHIM and scan to pay <strong>₹{order.amount}</strong>.<br />
                  Order: <code>{order.gatewayOrderId}</code>
                </p>
                <span className="badge badge-pending">Demo Sandbox QR — Click Verify Below</span>
              </div>
            )}

            {method === 'CARD' && (
              <div className="stack">
                <h4>Credit / Debit / RuPay Card</h4>
                <div className="field">
                  <label>Card Number (dummy test card)</label>
                  <input
                    className="input"
                    placeholder="4111 1111 1111 1111"
                    maxLength={19}
                    value={cardNumber}
                    onChange={(e) => setCardNumber(e.target.value)}
                  />
                </div>
                <div className="row" style={{ flexWrap: 'nowrap' }}>
                  <div className="field" style={{ flex: 1 }}>
                    <label>Expiry (MM/YY)</label>
                    <input
                      className="input"
                      placeholder="12/29"
                      maxLength={5}
                      value={cardExpiry}
                      onChange={(e) => setCardExpiry(e.target.value)}
                    />
                  </div>
                  <div className="field" style={{ flex: 1 }}>
                    <label>CVV</label>
                    <input
                      className="input"
                      type="password"
                      placeholder="123"
                      maxLength={4}
                      value={cardCvv}
                      onChange={(e) => setCardCvv(e.target.value)}
                    />
                  </div>
                </div>
                <div className="field">
                  <label>Name on Card</label>
                  <input
                    className="input"
                    placeholder="Rohan Sharma"
                    value={cardName}
                    onChange={(e) => setCardName(e.target.value)}
                  />
                </div>
                <p className="muted" style={{ fontSize: '0.78rem' }}>
                  Card details are never sent or stored on our server (sandbox simulation).
                </p>
              </div>
            )}

            {method === 'NETBANKING' && (
              <div className="stack">
                <h4>Select Your Bank</h4>
                <div className="bank-grid">
                  {BANKS.map((bank) => (
                    <button
                      type="button"
                      key={bank}
                      className={`chip ${selectedBank === bank ? 'active' : ''}`}
                      onClick={() => setSelectedBank(bank)}
                      style={{ textAlign: 'left', padding: '10px 12px' }}
                    >
                      {bank}
                    </button>
                  ))}
                </div>
                <p className="muted" style={{ fontSize: '0.8rem' }}>
                  You'll be verified via sandbox bank confirmation for <strong>{selectedBank}</strong>.
                </p>
              </div>
            )}

            {method === 'WALLET' && (
              <div className="stack">
                <h4>Wallets & Other Modes</h4>
                <div className="chip-row">
                  {WALLETS.map((w) => (
                    <button
                      type="button"
                      key={w}
                      className={`chip ${selectedWallet === w ? 'active' : ''}`}
                      onClick={() => setSelectedWallet(w)}
                    >
                      {w}
                    </button>
                  ))}
                </div>
                <p className="muted" style={{ fontSize: '0.82rem' }}>
                  Selected: <strong>{selectedWallet}</strong> — instant sandbox payment confirmation.
                </p>
              </div>
            )}

            <div className="checkout-footer">
              <button className="btn btn-secondary" onClick={onClose} disabled={busy}>
                Cancel
              </button>
              <button
                className="btn btn-primary"
                onClick={handlePay}
                disabled={busy || secondsLeft === 0}
              >
                {busy
                  ? 'Verifying...'
                  : secondsLeft === 0
                  ? 'Hold Expired'
                  : method === 'QR'
                  ? `I've Paid ₹${order.amount} — Verify`
                  : `Pay ₹${order.amount} via ${method}`}
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
