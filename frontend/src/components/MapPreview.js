import React, { useEffect, useMemo } from "react";
import { MapContainer, TileLayer, Marker, Popup, useMap } from "react-leaflet";
import L from "leaflet";
import { issueCoordinates, label } from "../utils/issues";
import "leaflet/dist/leaflet.css";

const icon = new L.DivIcon({
  html: '<div style="width:14px;height:14px;border-radius:50%;background:#00e5ff;border:2px solid #333"></div>',
  className: "", iconSize: [14, 14]
});
function FitMarkers({ points }) {
  const map = useMap();
  useEffect(() => {
    if (points.length) map.fitBounds(points, { padding: [25, 25], maxZoom: 14 });
  }, [map, points]);
  return null;
}
export default function MapPreview({ issues = [] }) {
  const markers = useMemo(() => issues.map(issue => ({ issue, coordinates: issueCoordinates(issue) }))
    .filter(item => item.coordinates), [issues]);
  const points = useMemo(() => markers.map(m => m.coordinates), [markers]);
  if (!points.length) return <p className="muted">No mapped issues on this page.</p>;
  return <MapContainer center={points[0]} zoom={12} style={{ height: 380, borderRadius: 8 }}>
    <TileLayer attribution="&copy; OpenStreetMap contributors" url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
    <FitMarkers points={points} />
    {markers.map(({ issue, coordinates }) => <Marker key={issue.id} position={coordinates} icon={icon}>
      <Popup><strong>{issue.title}</strong><br />{label(issue.status)}</Popup>
    </Marker>)}
  </MapContainer>;
}
