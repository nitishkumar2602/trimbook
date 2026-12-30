import { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { api } from '../api/client';
import { HAIRCUT_STYLES } from '../constants/haircutStyles';
import type { Barber, Booking, PaymentOrder, ServiceItem, TimeSlot } from '../types';

function defaultDate() {
  const d = new Date();
  d.setDate(d.getDate() + 1);
  return d.toISOString().split('T')[0];
}

export default function BookPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();

  const [services, setServices] = useState<ServiceItem[]>([]);
  const [barbers, setBarbers] = useState<Barber[]>([]);
  const [selectedService, setSelectedService] = useState<number | null>(
    params.get('serviceId') ? Number(params.get('serviceId')) : null,
  );
  const [selectedBarber, setSelectedBarber] = useState<number | null>(null);
  const [date, setDate] = useState(defaultDate());
  const [slots, setSlots] = useState<TimeSlot[]>([]);
  const [selectedSlot, setSelectedSlot] = useState<TimeSlot | null>(null);
  const [haircutStyle, setHaircutStyle] = useState<string>(HAIRCUT_STYLES[0].name);
  const [notes, setNotes] = useState('');

  const [heldBooking, setHeldBooking] = useState<Booking | null>(null);
  const [paymentOrder, setPaymentOrder] = useState<PaymentOrder | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    Promise.all([api.getServices(), api.getBarbers()])
      .then(([s, b]) => {
        setServices(s);
        setBarbers(b);
        if (!selectedService && s.length > 0) setSelectedService(s[0].id);
        if (b.length > 0) setSelectedBarber(b[0].id);
      })
      .catch((e: Error) => setError(e.message));
  }, []);

  useEffect(() => {
    if (!selectedBarber || !selectedService || !date) return;
    setSelectedSlot(null);
    api.getSlots(selectedBarber, selectedService, date)
      .then(setSlots)
      .catch((e: Error) => setError(e.message));
  }, [selectedBarber, selectedService, date]);

  const handleHoldSlot = async () => {
    if (!selectedBarber || !selectedService || !selectedSlot) return;
    setBusy(true);
    setError('');
    setSuccess('');
    try {
      const booking = await api.createBooking({
        barberId: selectedBarber,
        serviceId: selectedService,
        startTime: selectedSlot.startTime,
        haircutStyle: needsStylePicker ? haircutStyle : undefined,
        notes,
      });
      const order = await api.createOrder(booking.id);
      setHeldBooking(booking);
      setPaymentOrder(order);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Unable to hold slot');
    } finally {
      setBusy(false);
    }
  };

  const handleSandboxPay = async () => {
    if (!heldBooking) return;
    setBusy(true);
    setError('');
    try {
      const mock = await api.mockCheckout(heldBooking.id);
      const result = await api.verifyPayment({
        bookingId: heldBooking.id,
        gatewayOrderId: mock.gatewayOrderId,
        gatewayPaymentId: mock.gatewayPaymentId,
        signature: mock.signature,
      });
      setSuccess(result.message);
      setTimeout(() => navigate('/bookings'), 1200);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Payment verification failed');
    } finally {
      setBusy(false);
    }
  };

  const serviceObj = services.find((s) => s.id === selectedService);
  const needsStylePicker =
    serviceObj?.category === 'Haircut' || serviceObj?.category === 'Combo';

  return (
    <div className="container section stack" style={{ gap: 24, paddingBottom: 64 }}>
      <div>
        <h1>Book an Appointment</h1>
        <p className="muted">Slots are held for 5 minutes while you complete payment.</p>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}

      {!heldBooking ? (
        <>
          <div className="card stack">
            <h3>1. Choose Service</h3>
            <div className="grid grid-3">
              {services.map((s) => (
                <div
                  key={s.id}
                  onClick={() => setSelectedService(s.id)}
                  className={`card card-selectable ${selectedService === s.id ? 'card-selected' : ''}`}
                >
                  <div className="row">
                    <strong>{s.name}</strong>
                    <span className="price" style={{ fontSize: '1rem' }}>₹{s.price}</span>
                  </div>
                  <p className="muted">{s.durationMinutes} min • {s.category}</p>
                </div>
              ))}
            </div>
          </div>

          {needsStylePicker && (
            <div className="card stack">
              <div>
                <h3>2. Choose Haircut Style</h3>
                <p className="muted">Pick your preferred style so your barber is ready.</p>
              </div>
              <div className="grid grid-4">
                {HAIRCUT_STYLES.map((style) => (
                  <div
                    key={style.name}
                    onClick={() => setHaircutStyle(style.name)}
                    className={`card card-selectable stack ${haircutStyle === style.name ? 'card-selected' : ''}`}
                    style={{ gap: 6, padding: 14 }}
                  >
                    <div className="row" style={{ gap: 6 }}>
                      <span className="badge badge-pending" style={{ fontSize: '0.68rem' }}>
                        {style.tag}
                      </span>
                      <span className="muted" style={{ fontSize: '0.75rem' }}>{style.length}</span>
                    </div>
                    <strong style={{ fontSize: '0.94rem' }}>{style.name}</strong>
                    <p className="muted" style={{ fontSize: '0.78rem' }}>{style.description}</p>
                  </div>
                ))}
              </div>
            </div>
          )}

          <div className="card stack">
            <h3>{needsStylePicker ? '3.' : '2.'} Choose Barber & Date</h3>
            <div className="grid grid-3">
              {barbers.map((b) => (
                <div
                  key={b.id}
                  onClick={() => setSelectedBarber(b.id)}
                  className={`card card-selectable ${selectedBarber === b.id ? 'card-selected' : ''}`}
                >
                  <div className="row">
                    <strong>{b.name}</strong>
                    <span className="muted">★ {b.rating}</span>
                  </div>
                  <p className="muted">{b.specialization}</p>
                </div>
              ))}
            </div>
            <div className="field" style={{ maxWidth: 240 }}>
              <label>Appointment Date</label>
              <input
                className="input"
                type="date"
                min={new Date().toISOString().split('T')[0]}
                value={date}
                onChange={(e) => setDate(e.target.value)}
              />
            </div>
          </div>

          <div className="card stack">
            <h3>{needsStylePicker ? '4.' : '3.'} Pick an Available Slot</h3>
            {slots.length === 0 ? (
              <p className="muted">Barber is off on this day. Please pick another date.</p>
            ) : (
              <div className="slots-grid">
                {slots.map((slot) => (
                  <button
                    key={slot.startTime}
                    disabled={!slot.available}
                    className={`slot-btn ${selectedSlot?.startTime === slot.startTime ? 'selected' : ''}`}
                    onClick={() => setSelectedSlot(slot)}
                  >
                    {slot.label}
                  </button>
                ))}
              </div>
            )}

            <div className="field">
              <label>Notes for barber (optional)</label>
              <input
                className="input"
                placeholder="e.g., Mid skin fade, keep top length"
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
              />
            </div>

            <div className="row">
              <div>
                <span className="muted">Total payable: </span>
                <span className="price">₹{serviceObj?.price ?? 0}</span>
              </div>
              <button
                className="btn btn-primary"
                disabled={!selectedSlot || busy}
                onClick={handleHoldSlot}
              >
                {busy ? 'Holding slot...' : 'Proceed to Payment'}
              </button>
            </div>
          </div>
        </>
      ) : (
        <div className="card stack" style={{ maxWidth: 520 }}>
          <div className="row">
            <h2>Complete Payment</h2>
            <span className="badge badge-pending">Slot Held</span>
          </div>
          <p className="muted">
            Booking #{heldBooking.id} — {heldBooking.serviceName}
            {heldBooking.haircutStyle ? ` (${heldBooking.haircutStyle})` : ''} with {heldBooking.barberName}<br />
            {new Date(heldBooking.startTime).toLocaleString()}
          </p>
          <div className="alert alert-info">
            Order ID: <code>{paymentOrder?.gatewayOrderId}</code><br />
            Amount: <strong>₹{paymentOrder?.amount}</strong><br />
            Mode: {paymentOrder?.mockMode ? 'Razorpay Sandbox (HMAC-SHA256 verified)' : 'Live Razorpay'}
          </div>
          <div className="row">
            <button className="btn btn-secondary" onClick={() => setHeldBooking(null)} disabled={busy}>
              Back
            </button>
            <button className="btn btn-primary" onClick={handleSandboxPay} disabled={busy}>
              {busy ? 'Verifying payment...' : `Pay ₹${paymentOrder?.amount} (Sandbox)`}
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
