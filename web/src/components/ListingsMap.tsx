import { useEffect, useState } from 'react';
import { Circle, CircleMarker, MapContainer, Popup, TileLayer, Tooltip, useMap } from 'react-leaflet';
import { Link } from 'react-router-dom';
import 'leaflet/dist/leaflet.css';
import type { Campus } from '../types/api';
import { formatPeso } from '../utils/format';

export interface MapPoint {
  id: string;
  name: string;
  latitude: number;
  longitude: number;
  minPrice?: number | null;
  totalAvailableSlots?: number;
}

interface Props {
  points: MapPoint[];
  campuses?: Campus[];
  /** Highlighted campus (drawn bigger). */
  campusId?: string;
  height?: number;
  /** Detail page: one listing; shows its 300 m proximity circle and no "view details" link. */
  single?: boolean;
  geofenceRadiusM?: number;
}

const CEBU: [number, number] = [10.315, 123.91];

/** Single-listing maps: fix the size after layout and (re)centre on the house whenever `tick` changes. */
function FocusOnHouse({ lat, lng, zoom, tick }: { lat: number; lng: number; zoom: number; tick: number }) {
  const map = useMap();
  useEffect(() => {
    const t = window.setTimeout(() => {
      map.invalidateSize();
      map.setView([lat, lng], zoom, { animate: tick > 0 });
    }, 50);
    return () => window.clearTimeout(t);
  }, [map, lat, lng, zoom, tick]);
  return null;
}

/**
 * OpenStreetMap through Leaflet: free, no API key. Circle markers (no image pins) keep it simple.
 * Green = has free rooms, red = fully booked, blue = campus.
 */
export function ListingsMap({ points, campuses = [], campusId, height = 420, single = false, geofenceRadiusM }: Props) {
  const coords: Array<[number, number]> = [
    ...points.map((p) => [p.latitude, p.longitude] as [number, number]),
    ...campuses.map((c) => [c.latitude, c.longitude] as [number, number]),
  ];
  // A single-house map is always centred on the house (campuses 5 km away must not zoom it out).
  const bounds = !single && coords.length >= 2 ? coords : undefined;
  const house: [number, number] | undefined = single && points[0] ? [points[0].latitude, points[0].longitude] : undefined;
  const center: [number, number] = house ?? (coords.length === 1 ? coords[0] : CEBU);
  const [focusTick, setFocusTick] = useState(0);

  return (
    <div className="map-wrap">
      <div style={{ height }}>
        <MapContainer
          center={center}
          zoom={single ? 16 : 13}
          bounds={bounds}
          boundsOptions={{ padding: [40, 40] }}
          scrollWheelZoom={false}
          style={{ height: '100%', width: '100%' }}
        >
          <TileLayer
            url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
            attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
            referrerPolicy="origin"
            maxZoom={19}
          />
          {house && <FocusOnHouse lat={house[0]} lng={house[1]} zoom={16} tick={focusTick} />}
          {campuses.map((c) => (
            <CircleMarker
              key={c.id}
              center={[c.latitude, c.longitude]}
              radius={c.id === campusId ? 11 : 8}
              pathOptions={{ color: '#1f5fbf', fillColor: '#1f5fbf', fillOpacity: 0.85 }}
            >
              <Tooltip>{c.name}</Tooltip>
            </CircleMarker>
          ))}
          {single && geofenceRadiusM && points[0] && (
            <Circle
              center={[points[0].latitude, points[0].longitude]}
              radius={geofenceRadiusM}
              pathOptions={{ color: '#1c8a4b', weight: 2, dashArray: '6 5', fillOpacity: 0.12 }}
            />
          )}
          {points.map((p) => {
            const full = p.totalAvailableSlots === 0;
            const color = full ? '#c0392b' : '#1c8a4b';
            return (
              <CircleMarker key={p.id} center={[p.latitude, p.longitude]} radius={9} pathOptions={{ color, fillColor: color, fillOpacity: 0.8 }}>
                <Tooltip permanent={single} direction="top" offset={[0, -8]}>
                  {p.name}
                </Tooltip>
                {!single && (
                  <Popup>
                    <strong>{p.name}</strong>
                    <br />
                    {p.minPrice !== undefined && p.minPrice !== null ? `from ${formatPeso(p.minPrice)}/month` : 'No rooms yet'}
                    <br />
                    {full ? 'Fully booked' : `${p.totalAvailableSlots ?? 0} free slot(s)`}
                    <br />
                    <Link to={`/student/listings/${p.id}`}>View details</Link>
                  </Popup>
                )}
              </CircleMarker>
            );
          })}
        </MapContainer>
      </div>
      <div className="map-legend">
        {single && house && (
          <button type="button" className="btn btn-secondary btn-small" onClick={() => setFocusTick((n) => n + 1)}>
            📍 Show location
          </button>
        )}
        <span>
          <i className="dot dot-green" /> Rooms free
        </span>
        <span>
          <i className="dot dot-red" /> Fully booked
        </span>
        <span>
          <i className="dot dot-blue" /> Campus
        </span>
        {single && geofenceRadiusM ? <span>Dashed circle: {geofenceRadiusM} m nearby-alert area (Android)</span> : null}
      </div>
    </div>
  );
}
