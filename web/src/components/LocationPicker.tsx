import { useEffect } from 'react';
import { Circle, CircleMarker, MapContainer, TileLayer, useMap, useMapEvents } from 'react-leaflet';
import 'leaflet/dist/leaflet.css';

interface Props {
  latitude: number | null;
  longitude: number | null;
  radiusM: number;
  onPick: (latitude: number, longitude: number) => void;
}

const CEBU: [number, number] = [10.3399, 123.9123];

function ClickToPick({ onPick }: { onPick: Props['onPick'] }) {
  useMapEvents({ click: (e) => onPick(Number(e.latlng.lat.toFixed(6)), Number(e.latlng.lng.toFixed(6))) });
  return null;
}

/** Re-centres when the coordinates are typed in, and fixes the size once the page has laid out. */
function Follow({ position }: { position: [number, number] | null }) {
  const map = useMap();
  useEffect(() => {
    const t = window.setTimeout(() => map.invalidateSize(), 50);
    return () => window.clearTimeout(t);
  }, [map]);
  useEffect(() => {
    if (position) map.setView(position, Math.max(map.getZoom(), 16), { animate: false });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [position?.[0], position?.[1]]);
  return null;
}

/** Click the map to place the boarding house. Shows the nearby-alert circle around the pin. */
export function LocationPicker({ latitude, longitude, radiusM, onPick }: Props) {
  const has = latitude !== null && longitude !== null && Number.isFinite(latitude) && Number.isFinite(longitude);
  const position: [number, number] | null = has ? [latitude as number, longitude as number] : null;
  return (
    <div className="map-wrap">
      <div style={{ height: 300 }}>
        <MapContainer center={position ?? CEBU} zoom={position ? 16 : 13} scrollWheelZoom={false} style={{ height: '100%', width: '100%' }}>
          <TileLayer
            url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
            attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
            referrerPolicy="origin"
            maxZoom={19}
          />
          <ClickToPick onPick={onPick} />
          <Follow position={position} />
          {position && (
            <>
              <Circle center={position} radius={radiusM} pathOptions={{ color: '#1c8a4b', weight: 2, dashArray: '6 5', fillOpacity: 0.12 }} />
              <CircleMarker center={position} radius={9} pathOptions={{ color: '#1c8a4b', fillColor: '#1c8a4b', fillOpacity: 0.85 }} />
            </>
          )}
        </MapContainer>
      </div>
      <div className="map-legend">
        <span>Click the map to place the pin exactly on your boarding house. The dashed circle is the {radiusM} m nearby-alert area.</span>
      </div>
    </div>
  );
}
