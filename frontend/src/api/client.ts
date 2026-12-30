import type {
  Analytics,
  AuthResponse,
  Barber,
  Booking,
  BookingStatus,
  MockCheckout,
  PaymentOrder,
  RefundPreview,
  ServiceItem,
  TimeSlot,
  UserSummary,
} from '../types';

const API_BASE = import.meta.env.VITE_API_URL ?? '/api';
const TOKEN_KEY = 'trimbook_token';

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token: string | null) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = getStoredToken();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...((options.headers as Record<string, string>) || {}),
  };
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const body = await res.json();
      message = body.message || message;
    } catch {
      // ignore non-JSON errors
    }
    throw new Error(message);
  }
  return res.json();
}

export const api = {
  // Auth
  register: (payload: { name: string; email: string; password: string; phone?: string }) =>
    request<AuthResponse>('/auth/register', { method: 'POST', body: JSON.stringify(payload) }),
  login: (payload: { email: string; password: string }) =>
    request<AuthResponse>('/auth/login', { method: 'POST', body: JSON.stringify(payload) }),
  me: () => request<UserSummary>('/auth/me'),

  // Catalog
  getServices: () => request<ServiceItem[]>('/catalog/services'),
  getBarbers: () => request<Barber[]>('/catalog/barbers'),
  getSlots: (barberId: number, serviceId: number, date: string) =>
    request<TimeSlot[]>(`/catalog/slots?barberId=${barberId}&serviceId=${serviceId}&date=${date}`),

  // Bookings
  createBooking: (payload: {
    barberId: number;
    serviceId: number;
    startTime: string;
    haircutStyle?: string;
    notes?: string;
  }) => request<Booking>('/bookings', { method: 'POST', body: JSON.stringify(payload) }),
  getMyBookings: () => request<Booking[]>('/bookings/my'),
  previewCancellation: (bookingId: number) =>
    request<RefundPreview>(`/bookings/${bookingId}/cancel-preview`),
  cancelBooking: (bookingId: number, reason: string) =>
    request<Booking>(`/bookings/${bookingId}/cancel`, {
      method: 'POST',
      body: JSON.stringify({ reason }),
    }),

  // Payments
  createOrder: (bookingId: number) =>
    request<PaymentOrder>('/payments/order', { method: 'POST', body: JSON.stringify({ bookingId }) }),
  mockCheckout: (bookingId: number) =>
    request<MockCheckout>(`/payments/mock-checkout/${bookingId}`, { method: 'POST' }),
  verifyPayment: (payload: {
    bookingId: number;
    gatewayOrderId: string;
    gatewayPaymentId: string;
    signature: string;
    paymentMethod?: string;
  }) => request<{ verified: boolean; bookingStatus: string; message: string }>('/payments/verify', {
    method: 'POST',
    body: JSON.stringify(payload),
  }),

  // Barber
  getBarberSchedule: (date?: string) =>
    request<Booking[]>(`/barber/schedule${date ? `?date=${date}` : ''}`),
  updateBookingStatus: (bookingId: number, status: BookingStatus) =>
    request<Booking>(`/barber/bookings/${bookingId}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    }),

  // Admin
  getAnalytics: () => request<Analytics>('/admin/analytics'),
  getAllBookings: () => request<Booking[]>('/admin/bookings'),
  createService: (payload: Omit<ServiceItem, 'id'>) =>
    request<ServiceItem>('/admin/services', { method: 'POST', body: JSON.stringify(payload) }),
};
