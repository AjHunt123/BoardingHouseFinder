/** Shapes of the data the Spring Boot API returns (see documentation/api-documentation.md). */

export type Role = 'STUDENT' | 'LANDLORD' | 'ADMIN';
export type VerificationStatus = 'PENDING' | 'VERIFIED' | 'REJECTED';

export interface UserProfile {
  uid: string;
  email: string;
  fullName: string;
  contactNumber?: string;
  role: Role;
  accountStatus: 'ACTIVE' | 'SUSPENDED' | 'DEACTIVATED';
  landlordVerificationStatus?: VerificationStatus;
  createdAt?: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  fullName: string;
  contactNumber?: string;
  role: 'STUDENT' | 'LANDLORD';
}

export interface DemoAccount {
  label: string;
  email: string;
  password: string;
  role: Role;
}

export interface ApiErrorBody {
  timestamp?: string;
  status: number;
  error?: string;
  message: string;
  path?: string;
  fieldErrors?: Record<string, string>;
}

export interface NotificationItem {
  id: string;
  type: string;
  title: string;
  message: string;
  referenceId?: string;
  read: boolean;
  createdAt?: string;
}

export interface ListingSummary {
  id: string;
  name: string;
  addressLine: string;
  city: string;
  latitude: number;
  longitude: number;
  minPrice?: number;
  totalAvailableSlots: number;
  avgRating: number;
  reviewCount: number;
  coverPhoto?: string;
  amenityIds: string[];
  distanceToCampusM?: number;
  travelTimeMinutes?: number;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface LandlordStats {
  listingsByStatus: Record<string, number>;
  reservationsByStatus: Record<string, number>;
  totalSlots: number;
  availableSlots: number;
  averageRating: number;
  totalReviews: number;
}

export interface AdminDashboard {
  usersByRole: Record<string, number>;
  usersByStatus: Record<string, number>;
  listingsByStatus: Record<string, number>;
  reservationsByStatus: Record<string, number>;
  reportsByStatus: Record<string, number>;
  reviewsByStatus: Record<string, number>;
  pendingLandlordVerifications: number;
  generatedAt: string;
}

export type RoomType = 'SINGLE' | 'DOUBLE' | 'SHARED' | 'BEDSPACE' | 'STUDIO';
export type ReservationStatus = 'PENDING' | 'APPROVED' | 'DECLINED' | 'CANCELLED' | 'COMPLETED';

export interface Amenity {
  id: string;
  name: string;
  icon?: string;
}

export interface Campus {
  id: string;
  name: string;
  address?: string;
  latitude: number;
  longitude: number;
}

export interface Room {
  id: string;
  roomType: RoomType;
  label: string;
  monthlyPrice: number;
  totalSlots: number;
  availableSlots: number;
}

export interface CampusDistance {
  campusId: string;
  campusName: string;
  distanceMeters: number;
  travelTimeMinutes: number;
  method: string;
}

export interface ListingDetail {
  id: string;
  landlordId?: string;
  name: string;
  description?: string;
  addressLine: string;
  city: string;
  latitude: number;
  longitude: number;
  houseRules?: string;
  status: ListingStatus;
  rejectionReason?: string;
  photos: string[];
  amenities: Amenity[];
  geofenceRadiusM: number;
  avgRating: number;
  reviewCount: number;
  minPrice?: number;
  totalAvailableSlots: number;
  rooms: Room[];
  campusDistances: CampusDistance[];
  demo: boolean;
}

export interface Review {
  id: string;
  boardingHouseId: string;
  authorName: string;
  rating: number;
  reviewText?: string;
  createdAt?: string;
}

export interface Reservation {
  id: string;
  boardingHouseId: string;
  boardingHouseName: string;
  roomId: string;
  roomLabel: string;
  monthlyPrice: number;
  status: ReservationStatus;
  moveInDate?: string;
  message?: string;
  decisionNote?: string;
  decidedAt?: string;
  createdAt?: string;
  /** Only in the landlord's view. The contact number is only there once the request is approved. */
  studentName?: string;
  studentContactNumber?: string;
  /** Only in the answer to approve/decline: did the email copy reach the external email service? */
  emailStatus?: 'SENT' | 'FAILED' | 'SKIPPED';
}

export type ListingStatus = 'DRAFT' | 'PENDING' | 'APPROVED' | 'REJECTED' | 'SUSPENDED' | 'ARCHIVED';

/** Body for creating or fully replacing a listing (the landlord form). */
export interface ListingFormBody {
  name: string;
  description?: string;
  addressLine: string;
  city: string;
  latitude: number;
  longitude: number;
  houseRules?: string;
  amenityIds: string[];
  photoUrls: string[];
  geofenceRadiusM: number;
}

export interface RoomBody {
  roomType: RoomType;
  label: string;
  monthlyPrice: number;
  totalSlots: number;
  availableSlots?: number;
}

export interface VerificationRecord {
  id: string;
  status: VerificationStatus;
  idDocumentUrl: string;
  ownershipDocumentUrl?: string;
  notes?: string;
  remarks?: string;
  reviewedAt?: string;
  createdAt?: string;
}

export interface ReservationRequestBody {
  listingId: string;
  roomId: string;
  moveInDate?: string;
  message?: string;
}

export interface ReportRequestBody {
  targetType: 'LISTING' | 'REVIEW';
  targetId: string;
  reason: string;
  details?: string;
}

export interface AdminUser {
  uid: string;
  email: string;
  fullName: string;
  contactNumber?: string;
  role: Role;
  accountStatus: 'ACTIVE' | 'SUSPENDED' | 'DEACTIVATED';
  statusNote?: string;
  landlordVerificationStatus?: VerificationStatus;
  createdAt?: string;
}

/** A landlord verification request as the administrator sees it. */
export interface AdminVerification extends VerificationRecord {
  landlordId: string;
  landlordName: string;
  landlordEmail: string;
}

export type ReportStatus = 'OPEN' | 'RESOLVED' | 'DISMISSED';
export type ReportAction = 'DISMISS' | 'HIDE_REVIEW' | 'SUSPEND_LISTING';

export interface ReportItem {
  id: string;
  reporterName?: string;
  targetType: 'LISTING' | 'REVIEW';
  targetId: string;
  targetLabel?: string;
  reason: string;
  details?: string;
  status: ReportStatus;
  resolutionNote?: string;
  createdAt?: string;
}

/** A user with their online status (administrator's User activity page). */
export interface UserPresence {
  uid: string;
  email: string;
  fullName: string;
  role: Role;
  accountStatus: 'ACTIVE' | 'SUSPENDED' | 'DEACTIVATED';
  online: boolean;
  lastSeen?: string;
  lastLoginAt?: string;
  lastLogoutAt?: string;
}

/** One thing a user did, e.g. "Signed in". */
export interface ActivityItem {
  id: string;
  uid: string;
  email?: string;
  role?: Role;
  action: string;
  timestamp?: string;
}
