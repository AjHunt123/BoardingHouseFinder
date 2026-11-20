import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { fakeServer, route } from '../test/fakeServer';
import { sunriseDetail } from '../test/fixtures';
import { compareStore } from '../utils/compareStore';
import { ComparePage } from './ComparePage';

const lodge = { ...sunriseDetail, id: 'demo-house-02', name: "Banilad Scholars' Lodge (Demo)", minPrice: 2200 };

beforeEach(() => compareStore.clear());
afterEach(() => vi.restoreAllMocks());

const renderPage = () =>
  render(
    <MemoryRouter>
      <ComparePage />
    </MemoryRouter>,
  );

describe('ComparePage', () => {
  it('explains how to pick listings when none are selected', () => {
    renderPage();
    expect(screen.getByText(/pick up to 3 listings/i)).toBeInTheDocument();
  });

  it('asks the API for the selected listings and shows them side by side', async () => {
    compareStore.toggle('demo-house-01');
    compareStore.toggle('demo-house-02');
    const calls = fakeServer(route('GET', '/api/compare', { body: [sunriseDetail, lodge] }));
    renderPage();
    expect(await screen.findByText("Banilad Scholars' Lodge (Demo)")).toBeInTheDocument();
    expect(screen.getByText('₱3,500/month')).toBeInTheDocument();
    expect(screen.getByText('₱2,200/month')).toBeInTheDocument();
    expect(calls[0].search.get('ids')).toBe('demo-house-01,demo-house-02');
  });
});
