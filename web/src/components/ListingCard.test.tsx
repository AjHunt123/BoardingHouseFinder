import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { ListingCard } from './ListingCard';
import type { ListingSummary } from '../types/api';

vi.mock('./ListingsMap', () => ({
  ListingsMap: ({ points, geofenceRadiusM }: { points: Array<{ name: string }>; geofenceRadiusM?: number }) => (
    <div data-testid="map">
      {points[0].name} circle {geofenceRadiusM} m
    </div>
  ),
}));

const listing: ListingSummary = {
  id: 'l1',
  name: 'Sunrise Boarding House',
  addressLine: '12 Gorordo Ave, Lahug',
  city: 'Cebu City',
  latitude: 10.3399,
  longitude: 123.9123,
  minPrice: 3500,
  totalAvailableSlots: 2,
  avgRating: 4.5,
  reviewCount: 2,
  amenityIds: [],
  distanceToCampusM: 149,
};

describe('ListingCard - show on map', () => {
  it('opens a map with the location and circle, and closes again', async () => {
    const user = userEvent.setup();
    render(
      <MemoryRouter>
        <ListingCard listing={listing} />
      </MemoryRouter>,
    );
    expect(screen.queryByRole('dialog')).toBeNull();
    await user.click(screen.getByRole('button', { name: /show on map/i }));
    expect(screen.getByRole('dialog', { name: /location of sunrise/i })).toBeInTheDocument();
    expect(screen.getByTestId('map')).toHaveTextContent('circle 300 m');
    expect(screen.getByText(/10\.33990, 123\.91230/)).toBeInTheDocument();
    await user.keyboard('{Escape}');
    expect(screen.queryByRole('dialog')).toBeNull();
  });
});
