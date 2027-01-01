import api from "../api/axiosClient";

export const categories = ["SANITATION", "ROAD_SAFETY", "ENVIRONMENTAL_HAZARD", "PUBLIC_INFRASTRUCTURE", "OTHER"];
export const severities = ["LOW", "MEDIUM", "HIGH", "CRITICAL"];
export const statuses = ["OPEN", "IN_PROGRESS", "RESOLVED"];
export const label = (value) => value ? value.toLowerCase().split("_").map(w => w[0].toUpperCase() + w.slice(1)).join(" ") : "Not specified";
export const statusColor = (value) => value === "RESOLVED" ? "success" : value === "IN_PROGRESS" ? "warning" : "danger";

export function issueCoordinates(issue) {
  let lat = issue.latitude;
  let lng = issue.longitude;
  if (lat == null || lng == null) {
    const parts = (issue.location || "").split(",").map(s => s.trim());
    if (parts.length !== 2 || parts.some(s => s === "")) return null;
    lat = Number(parts[0]); lng = Number(parts[1]);
  }
  return Number.isFinite(lat) && Number.isFinite(lng) && Math.abs(lat) <= 90 && Math.abs(lng) <= 180
    ? [lat, lng] : null;
}

export function assetUrl(path) {
  if (!path) return "/assets/issue-card-1.jpg";
  if (path.startsWith("/uploads/")) return new URL(path, api.defaults.baseURL || window.location.origin).href;
  if (/^https?:\/\//i.test(path)) return path;
  return "/assets/issue-card-1.jpg";
}

export function issueText(issue) {
  const raw = issue.description || "";
  const legacy = /^\[(Sanitation|Road Safety|Environmental Hazard|Public Infrastructure) \| (Low|Medium|High|Critical)\]\r?\nSuggested Action: ([^\r\n]*)\r?\n\r?\n([\s\S]*)$/.exec(raw);
  return { description: legacy ? legacy[4] : raw, action: issue.suggestedAction || (legacy && legacy[3]) || "" };
}

export function apiError(error, message) {
  const data = error.response?.data;
  if (data && typeof data.message === "string") return data.message;
  if (data && typeof data === "object") {
    const first = Object.entries(data).find(([, value]) => typeof value === "string");
    if (first) return first[0] + ": " + first[1];
  }
  return message;
}
