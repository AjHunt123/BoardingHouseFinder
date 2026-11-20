import type { Amenity, Campus, ListingDetail, ListingSummary, PageResponse, Reservation } from '../types/api';

export const campuses: Campus[] = [
  { id: 'uc-banilad', name: 'University of Cebu - Banilad Campus', latitude: 10.33833, longitude: 123.91194 },
  { id: 'uc-main', name: 'University of Cebu - Main Campus', latitude: 10.29692, longitude: 123.89693 },
];

export const amenities: Amenity[] = [
  { id: 'wifi', name: 'Wi-Fi' },
  { id: 'laundry', name: 'Laundry area' },
];

export const sunrise: ListingSummary = {
  id: 'demo-house-01',
  name: 'Sunrise Boarding House (Demo)',
  addressLine: 'Gov. M. Cuenco Ave.',
  city: 'Cebu City',
  latitude: 10.3395,
  longitude: 123.9126,
  minPrice: 3500,
  totalAvailableSlots: 3,
  avgRating: 4.5,
  reviewCount: 2,
  coverPhoto: 'https://picsum.photos/a.jpg',
  amenityIds: ['wifi'],
  distanceToCampusM: 149,
  travelTimeMinutes: 1,
};

export const cuenco: ListingSummary = { ...sunrise, id: 'demo-house-03', name: 'Cuenco Study Nook (Demo)', totalAvailableSlots: 0, reviewCount: 0, avgRating: 0 };

export function page(items: ListingSummary[]): PageResponse<ListingSummary> {
  return { items, page: 0, size: 9, totalItems: items.length, totalPages: 1 };
}

export const sunriseDetail: ListingDetail = {
  id: 'demo-house-01',
  name: 'Sunrise Boarding House (Demo)',
  description: 'Quiet house near campus.',
  addressLine: 'Gov. M. Cuenco Ave.',
  city: 'Cebu City',
  latitude: 10.3395,
  longitude: 123.9126,
  houseRules: 'No smoking.',
  status: 'APPROVED',
  photos: ['https://picsum.photos/a.jpg', 'https://picsum.photos/b.jpg', 'https://picsum.photos/c.jpg'],
  amenities,
  geofenceRadiusM: 300,
  avgRating: 4.5,
  reviewCount: 2,
  minPrice: 3500,
  totalAvailableSlots: 3,
  rooms: [
    { id: 'r-single', roomType: 'SINGLE', label: 'Single room with fan', monthlyPrice: 3500, totalSlots: 3, availableSlots: 2 },
    { id: 'r-double', roomType: 'DOUBLE', label: 'Double room', monthlyPrice: 4800, totalSlots: 2, availableSlots: 0 },
  ],
  campusDistances: [{ campusId: 'uc-banilad', campusName: 'University of Cebu - Banilad Campus', distanceMeters: 149, travelTimeMinutes: 1, method: 'STRAIGHT_LINE' }],
  demo: true,
};

export const reservations: Reservation[] = [
  { id: 'res-1', boardingHouseId: 'demo-house-01', boardingHouseName: 'Sunrise Boarding House (Demo)', roomId: 'r-single', roomLabel: 'Single room with fan', monthlyPrice: 3500, status: 'APPROVED', createdAt: '2026-11-01T00:00:00Z' },
  { id: 'res-2', boardingHouseId: 'demo-house-02', boardingHouseName: "Banilad Scholars' Lodge (Demo)", roomId: 'r-x', roomLabel: 'Aircon single room', monthlyPrice: 5200, status: 'DECLINED', decisionNote: 'Reserved for returning tenants.', createdAt: '2026-10-01T00:00:00Z' },
  { id: 'res-3', boardingHouseId: 'demo-house-04', boardingHouseName: 'Kasambagan Budget Rooms (Demo)', roomId: 'r-y', roomLabel: 'Single room', monthlyPrice: 2600, status: 'PENDING', createdAt: '2026-11-10T00:00:00Z' },
];

export const landlordRoom = { id: 'room-1', roomType: 'SINGLE' as const, label: 'Single room with fan', monthlyPrice: 3500, totalSlots: 3, availableSlots: 2 };

export function landlordListing(overrides: Partial<ListingDetail> = {}): ListingDetail {
  return {
    id: 'l-1',
    name: 'My Draft House',
    addressLine: '1 Test St',
    city: 'Cebu City',
    latitude: 10.34,
    longitude: 123.91,
    status: 'DRAFT',
    photos: ['https://x.test/1.jpg', 'https://x.test/2.jpg', 'https://x.test/3.jpg'],
    amenities: [],
    geofenceRadiusM: 300,
    avgRating: 0,
    reviewCount: 0,
    totalAvailableSlots: 2,
    rooms: [landlordRoom],
    campusDistances: [],
    demo: false,
    ...overrides,
  };
}
