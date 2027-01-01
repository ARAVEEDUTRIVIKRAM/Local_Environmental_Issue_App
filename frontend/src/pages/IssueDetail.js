import React, { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import api from "../api/axiosClient";
import TopNav from "../components/TopNav";
import { Container, Card, Spinner, Badge } from "react-bootstrap";
import { toast } from "react-toastify";
import MapPicker from "../components/MapPicker";
import { assetUrl, issueCoordinates, issueText, label, statusColor } from "../utils/issues";

export default function IssueDetail() {
  const { id } = useParams();
  const [issue, setIssue] = useState(null);
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);
  useEffect(() => {
    let active = true;
    setLoading(true);
    Promise.all([api.get("/api/issues/" + id), api.get("/api/issues/" + id + "/history")])
      .then(([detail, timeline]) => { if (active) { setIssue(detail.data); setHistory(timeline.data); } })
      .catch(() => { if (active) { setIssue(null); toast.error("Could not load issue"); } })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [id]);

  const coords = issue && issueCoordinates(issue);
  const text = issue && issueText(issue);
  return <>
    <TopNav />
    <Container className="my-4">
      {loading ? <div className="text-center"><Spinner animation="border" /></div> : !issue ? <p>Issue not found or unavailable.</p> :
        <Card className="neon-card p-4">
          <div className="d-flex flex-wrap gap-4">
            <img src={assetUrl(issue.imagePath)} alt="Reported issue" style={{ width: 320, maxWidth: "100%", borderRadius: 8, objectFit: "cover", alignSelf: "start" }} />
            <div style={{ flex: "1 1 280px" }}>
              <h3>{issue.title}</h3>
              <Badge bg={statusColor(issue.status)}>{label(issue.status)}</Badge>
              <p className="mt-2">{label(issue.category)} · {label(issue.severity)}</p>
              <p className="muted">{issue.createdAt && new Date(issue.createdAt).toLocaleString()}</p>
              <p style={{ whiteSpace: "pre-wrap" }}>{text.description}</p>
              {text.action && <p><strong>Suggested action:</strong> {text.action}</p>}
              {issue.location && !coords && <p><strong>Location:</strong> {issue.location}</p>}
              {coords && <><h5>Issue location</h5><MapPicker lat={coords[0]} lng={coords[1]} readOnly /></>}
            </div>
          </div>
          <hr />
          <h5>Status history</h5>
          {history.length ? <ol>{history.map((h, i) => <li key={i}>
            <strong>{h.fromStatus ? label(h.fromStatus) + " → " : ""}{label(h.toStatus)}</strong>
            <small className="d-block">{new Date(h.changedAt).toLocaleString()}</small>
          </li>)}</ol> : <p>No recorded history for this legacy issue.</p>}
        </Card>}
    </Container>
  </>;
}
