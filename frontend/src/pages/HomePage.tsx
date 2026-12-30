import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api/client';
import type { Barber, ServiceItem } from '../types';

export default function HomePage() {
  const [services, setServices] = useState<ServiceItem[]>([]);
  const [barbers, setBarbers] = useState<Barber[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([api.getServices(), api.getBarbers()])
      .then(([s, b]) => {
        setServices(s);
        setBarbers(b);
      })
      .catch((e: Error) => setError(e.message))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="container">
      <section className="hero">
        <div className="hero-badge">Instant Slot Hold • Secure Payments • Auto Refunds</div>
        <h1>Book Your Next Cut<br />Without the Wait.</h1>
        <p>
          Pick your stylist, lock your slot for 5 minutes during checkout, pay securely online,
          and cancel anytime with transparent tiered refunds.
        </p>
        <div className="row" style={{ justifyContent: 'center' }}>
          <Link to="/book" className="btn btn-primary">Book Appointment</Link>
          <Link to="/bookings" className="btn btn-secondary">Manage Bookings</Link>
        </div>
      </section>

      {error && <div className="alert alert-error">{error}</div>}

      <section className="section">
        <h2 className="section-title">Services & Pricing</h2>
        <div className="grid grid-3">
          {loading
            ? Array.from({ length: 6 }).map((_, i) => (
                <div key={i} className="card skeleton-card">
                  <div className="skeleton skeleton-sm" />
                  <div className="skeleton skeleton-lg" />
                  <div className="skeleton skeleton-md" />
                </div>
              ))
            : services.map((s) => (
                <div key={s.id} className="card stack" style={{ gap: 10 }}>
                  <div className="row">
                    <span className="badge badge-pending">{s.category}</span>
                    <span className="muted">{s.durationMinutes} min</span>
                  </div>
                  <h3>{s.name}</h3>
                  <p className="muted">{s.description}</p>
                  <div className="row" style={{ marginTop: 'auto' }}>
                    <span className="price">₹{s.price}</span>
                    <Link to={`/book?serviceId=${s.id}`} className="btn btn-secondary btn-sm">
                      Select
                    </Link>
                  </div>
                </div>
              ))}
        </div>
      </section>

      <section className="section">
        <h2 className="section-title">Meet Our Barbers</h2>
        <div className="grid grid-3">
          {loading
            ? Array.from({ length: 3 }).map((_, i) => (
                <div key={i} className="card skeleton-card">
                  <div className="skeleton skeleton-lg" />
                  <div className="skeleton skeleton-sm" />
                  <div className="skeleton skeleton-md" />
                </div>
              ))
            : barbers.map((b) => (
                <div key={b.id} className="card stack" style={{ gap: 8 }}>
                  <div className="row">
                    <h3>{b.name}</h3>
                    <span className="badge badge-confirmed">★ {b.rating}</span>
                  </div>
                  <p style={{ color: 'var(--accent)', fontSize: '0.88rem', fontWeight: 600 }}>
                    {b.specialization}
                  </p>
                  <p className="muted">{b.bio}</p>
                  <p className="muted">{b.experienceYears} yrs experience</p>
                </div>
              ))}
        </div>
      </section>

      <section className="section" style={{ paddingBottom: 64 }}>
        <div className="card">
          <h2 className="section-title" style={{ marginBottom: 12 }}>Cancellation & Refund Policy</h2>
          <div className="grid grid-3">
            <div>
              <strong>2+ hours before</strong>
              <p className="muted">100% instant refund & slot released.</p>
            </div>
            <div>
              <strong>30 min – 2 hours before</strong>
              <p className="muted">50% refund processed automatically.</p>
            </div>
            <div>
              <strong>Under 30 minutes</strong>
              <p className="muted">No refund, slot released for walk-ins.</p>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}
