import React, { useEffect } from "react";
import { MapContainer, TileLayer, Marker, useMap, useMapEvents } from "react-leaflet";
import L from "leaflet";
import "leaflet/dist/leaflet.css";

const icon = new L.Icon({
  iconUrl: "https://cdnjs.cloudflare.com/ajax/libs/leaflet/1.9.4/images/marker-icon.png",
  iconSize: [25, 41],
  iconAnchor: [12, 41],
});
const DEFAULT_CENTER = [12.9716, 77.5946];

function LocationMarker({ lat, lng, onChange, readOnly }) {
  const map = useMap();
  const valid = Number.isFinite(lat) && Number.isFinite(lng);
  useMapEvents({
    click(event) {
      if (!readOnly && onChange) onChange({ lat: event.latlng.lat, lng: event.latlng.lng });
    },
  });
  useEffect(() => {
    if (valid && readOnly) map.setView([lat, lng], 14);
  }, [lat, lng, valid, readOnly, map]);
  return valid ? <Marker position={[lat, lng]} icon={icon} /> : null;
}

export default function MapPicker({ lat, lng, onChange, readOnly = false }) {
  const center = Number.isFinite(lat) && Number.isFinite(lng) ? [lat, lng] : DEFAULT_CENTER;
  return (
    <MapContainer center={center} zoom={13} style={{ height: 300, width: "100%", borderRadius: 8 }}>
      <TileLayer attribution="&copy; OpenStreetMap contributors" url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
      <LocationMarker lat={lat} lng={lng} onChange={onChange} readOnly={readOnly} />
    </MapContainer>
  );
}
