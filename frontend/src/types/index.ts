export type Role = 'CUSTOMER' | 'BARBER' | 'ADMIN';

export type BookingStatus =
  | 'PENDING_PAYMENT'
  | 'CONFIRMED'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'EXPIRED'
  | 'NO_SHOW';

export type PaymentStatus = 'CREATED' | 'PAID' | 'FAILED' | 'REFUNDED' | 'PARTIALLY_REFUNDED';
export type RefundStatus = 'NOT_APPLICABLE' | 'PENDING' | 'PROCESSED' | 'FAILED';

export interface UserSummary {
  id: number;
  name: string;
  email: string;
  phone?: string;
  role: Role;
  barberId?: number | null;
}

export interface AuthResponse {
  token: string;
  user: UserSummary;
}

export interface ServiceItem {
  id: number;
  name: string;
  description: string;
  category: string;
  durationMinutes: number;
  price: number;
  active: boolean;
}

export interface Barber {
  id: number;
  userId: number;
  name: string;
  email: string;
  specialization: string;
  bio: string;
  experienceYears: number;
  rating: number;
  active: boolean;
}

export interface TimeSlot {
  startTime: string;
  endTime: string;
  label: string;
  available: boolean;
}

export interface PaymentSummary {
  gatewayOrderId: string;
  gatewayPaymentId?: string;
  amount: number;
  currency: string;
  status: PaymentStatus;
  paymentMethod?: string;
  signatureVerified: boolean;
}

export interface RefundSummary {
  reason?: string;
  cancelledAt: string;
  refundPercentage: number;
  refundAmount: number;
  gatewayRefundId?: string;
  refundStatus: RefundStatus;
}

export interface Booking {
  id: number;
  customerId: number;
  customerName: string;
  customerEmail: string;
  barberId: number;
  barberName: string;
  serviceId: number;
  serviceName: string;
  durationMinutes: number;
  startTime: string;
  endTime: string;
  status: BookingStatus;
  holdExpiresAt?: string;
  totalAmount: number;
  haircutStyle?: string;
  notes?: string;
  payment?: PaymentSummary | null;
  refund?: RefundSummary | null;
  createdAt: string;
}

export interface RefundPreview {
  bookingId: number;
  refundPercentage: number;
  refundAmount: number;
  policyDescription: string;
}

export interface PaymentOrder {
  bookingId: number;
  gatewayOrderId: string;
  amount: number;
  amountInPaise: number;
  currency: string;
  keyId: string;
  mockMode: boolean;
  merchantUpiId: string;
  merchantName: string;
  upiQrPayload: string;
  demoSignatureHint?: string;
}

export interface MockCheckout {
  bookingId: number;
  gatewayOrderId: string;
  gatewayPaymentId: string;
  signature: string;
}

export interface Analytics {
  totalBookings: number;
  confirmedBookings: number;
  completedBookings: number;
  cancelledBookings: number;
  expiredBookings: number;
  pendingPaymentBookings: number;
  totalCustomers: number;
  totalBarbers: number;
  activeServices: number;
  grossRevenue: number;
  totalRefunded: number;
  netRevenue: number;
}
