# TrimBook — Salon Appointment, Payment & Cancellation Platform

[![TrimBook CI](https://github.com/nitishkumar2602/trimbook/actions/workflows/ci.yml/badge.svg)](https://github.com/nitishkumar2602/trimbook/actions/workflows/ci.yml)

A full-stack **Java 21 + Spring Boot 3 + React + TypeScript** salon/haircut booking platform featuring **slot holds**, **double-booking prevention**, **Razorpay-compatible HMAC-SHA256 payment verification**, and **policy-driven cancellation refunds**.

## Key Features
- **Customer Portal:** Browse services & barbers, check live available slots, hold a slot for 5 minutes while paying, complete checkout, view booking history, and cancel with an upfront refund preview.
- **Double-Booking Prevention:** Uses JPA `PESSIMISTIC_WRITE` row locking on the barber record during booking creation plus `@Version` optimistic locking on `Booking`, preventing overlapping duration conflicts (e.g., 10:00–10:45 vs 10:30–11:00).
- **Auto-Expiring Slot Holds:** A scheduled background job (`HoldExpiryScheduler`) releases abandoned `PENDING_PAYMENT` holds every 60 seconds.
- **Secure Payment Verification:** Server-side **HMAC-SHA256** signature verification (`order_id|payment_id`) with idempotent repeat verification. Runs in **Sandbox Mode** out of the box (no external keys needed) or switches seamlessly to live **Razorpay Test/Prod API** when keys are set.
- **Tiered Cancellation & Refund Policy:**
  - **2+ hours before appointment:** 100% refund
  - **30 min – 2 hours before:** 50% refund
  - **Under 30 minutes:** 0% refund (slot is still freed immediately)
- **Role-Based Dashboards:**
  - **Barber Desk (`/barber`):** View upcoming schedule, mark appointments `COMPLETED` or `NO_SHOW`.
  - **Admin Dashboard (`/admin`):** Net revenue, total refunded, booking counts, and full booking ledger.

## Architecture
```text
React + TypeScript (Vite)
        │  REST + JWT Bearer
        ▼
Spring Boot 3 (Java 21)
  ├── Spring Security (Stateless JWT + RBAC: CUSTOMER, BARBER, ADMIN)
  ├── BookingService (Pessimistic Lock + Hold Expiry Scheduler)
  ├── PaymentGatewayService (Razorpay REST API / Sandbox + HMAC-SHA256)
  ├── CancellationPolicyService (100% / 50% / 0% Refund Engine)
  └── Flyway Migrations + Spring Data JPA
        │
        ▼
PostgreSQL 16 (prod / Docker)  |  H2 PostgreSQL-mode (local dev & tests)
```

## Demo Accounts (Seeded Automatically)
| Role | Email | Password |
|---|---|---|
| **Customer** | `customer@trimbook.com` | `customer123` |
| **Barber** | `barber1@trimbook.com` | `barber123` |
| **Admin** | `admin@trimbook.com` | `admin123` |

## Running Locally (Zero Setup — H2 Dev Profile)

### 1. Start the Backend
From `backend/`:
```bash
mvn spring-boot:run
```
- API base URL: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- H2 Console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:mem:trimbook`)

### 2. Start the Frontend
From `frontend/`:
```bash
npm install
npm run dev
```
Open `http://localhost:5173`.

## Running with Docker Compose (PostgreSQL)
```bash
cp .env.example .env
docker compose up --build
```
- App: `http://localhost:3000`
- API & Swagger: `http://localhost:8080/swagger-ui.html`

## Free Cloud Deployment (Render + Vercel)
1. **Backend + PostgreSQL (Render):**
   - Go to Render Dashboard → **New** → **Blueprint** → select `nitishkumar2602/trimbook`.
   - Render detects `render.yaml` and deploys `trimbook-db` (PostgreSQL) + `trimbook-backend` (Docker).
   - When prompted for `CORS_ALLOWED_ORIGINS`, temporarily enter `http://localhost:5173` (you'll update it with your Vercel URL next).
   - Copy your backend URL, e.g., `https://trimbook-backend.onrender.com`.
2. **Frontend (Vercel):**
   - Go to Vercel → **Add New Project** → import `nitishkumar2602/trimbook`.
   - Set **Root Directory** to `frontend`.
   - Add Environment Variable: `VITE_API_URL` = `https://trimbook-backend.onrender.com/api`.
   - Click **Deploy** (`frontend/vercel.json` handles React Router refreshes automatically).
3. **Connect CORS:** Back on Render → `trimbook-backend` → **Environment** → update `CORS_ALLOWED_ORIGINS` to your Vercel URL (e.g., `https://trimbook.vercel.app`) and save.

## Running Tests
From `backend/`:
```bash
mvn test
```
Tests cover:
- `CancellationPolicyServiceTest` — 100% / 50% / 0% refund boundary rules
- `PaymentSignatureTest` — HMAC-SHA256 valid & tampered signature checks
- `BookingFlowIntegrationTest` — End-to-end hold → double-book rejection (409) → overlap rejection → order → invalid signature rejection → valid payment verification → idempotency → cancel with 100% refund → immediate rebook

## Key REST Endpoints
| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register customer account |
| `POST` | `/api/auth/login` | Public | Sign in and receive JWT |
| `GET` | `/api/catalog/services` | Public | List active services |
| `GET` | `/api/catalog/barbers` | Public | List active barbers |
| `GET` | `/api/catalog/slots?barberId=&serviceId=&date=` | Public | Generate available time slots |
| `POST` | `/api/bookings` | Authenticated | Hold a slot (`PENDING_PAYMENT`) |
| `GET` | `/api/bookings/my` | Authenticated | Customer booking history |
| `GET` | `/api/bookings/{id}/cancel-preview` | Owner/Barber/Admin | Preview refund amount & % |
| `POST` | `/api/bookings/{id}/cancel` | Owner/Barber/Admin | Cancel & trigger refund |
| `POST` | `/api/payments/order` | Owner/Admin | Create Razorpay/sandbox order |
| `POST` | `/api/payments/mock-checkout/{bookingId}` | Owner/Admin | Sandbox signature helper |
| `POST` | `/api/payments/verify` | Owner/Admin | Verify HMAC & confirm booking |
| `GET` | `/api/barber/schedule` | Barber/Admin | Upcoming 7-day barber schedule |
| `PATCH` | `/api/barber/bookings/{id}/status` | Barber/Admin | Mark `COMPLETED` / `NO_SHOW` |
| `GET` | `/api/admin/analytics` | Admin | Revenue, refund & booking KPIs |

## Optional Live Integrations
- **Razorpay Test Mode:** Sign up at Razorpay Dashboard → Settings → API Keys (Test Mode), then set `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, and `RAZORPAY_MOCK_ENABLED=false` in `.env`.
- **Email Confirmations & Refund Alerts:** `EmailNotificationService` runs asynchronously (`@Async`) after payment verification and cancellations. In local dev (blank `MAIL_HOST`), formatted emails are logged cleanly to the backend console. Set `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, and `MAIL_PASSWORD` (e.g., Mailtrap or Gmail App Password) to send real emails.

## Resume Bullet Points
- Built **TrimBook**, a full-stack salon appointment platform using **Java 21, Spring Boot 3, PostgreSQL, Flyway, and React + TypeScript** with JWT-based RBAC for customers, barbers, and admins.
- Prevented concurrent and overlapping double-bookings using JPA **pessimistic row locking** (`PESSIMISTIC_WRITE`), **optimistic locking** (`@Version`), and a scheduled 5-minute slot-hold expiry job.
- Implemented Razorpay-compatible checkout with **server-side HMAC-SHA256 signature verification**, idempotent payment confirmation, and a policy-driven cancellation/refund engine (100% / 50% / 0%).
- Added automated **JUnit 5** unit and Spring Boot integration tests, OpenAPI/Swagger documentation, and **Docker Compose** deployment.
