import React, { useEffect, useState } from "react";
import { Alert, Badge, Button, Spinner } from "react-bootstrap";
import { Link } from "react-router-dom";
import api from "../api/axiosClient";
import { apiError, label } from "../utils/issues";

export default function IssueAiAssistant({ title, description, onApply }) {
  const [enabled, setEnabled] = useState(false);
  const [busy, setBusy] = useState("");
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");
  useEffect(() => {
    let active = true;
    api.get("/api/issues/ai/availability").then(({ data }) => {
      if (active) setEnabled(data.enabled === true);
    }).catch(() => { if (active) setEnabled(false); });
    return () => { active = false; };
  }, []);

  const ready = title.trim().length > 0 && description.trim().length > 0;
  const reportKey = JSON.stringify([title, description]);
  const current = result?.key === reportKey ? result : null;
  const request = async (kind) => {
    if (!ready || busy) return;
    setBusy(kind);
    setResult(null);
    setError("");
    try {
      const { data } = await api.post("/api/issues/ai/" + kind, { title, description }, { timeout: 190000 });
      setResult({ key: reportKey, kind, data });
    } catch (e) {
      setError(apiError(e, "AI assistance is unavailable or timed out. Continue manually."));
    } finally { setBusy(""); }
  };

  if (!enabled) return null;
  return <section className="border rounded p-3 mb-3" aria-label="AI assistance">
    <div className="d-flex justify-content-between align-items-center mb-2">
      <strong>AI report assistance</strong><Badge bg="info" text="dark">Optional</Badge>
    </div>
    <p className="small mb-2">Enter a title and description first. Review all suggestions before applying them. Avoid including personal or sensitive details.</p>
    <div className="d-flex flex-wrap gap-2">
      <Button type="button" variant="outline-info" disabled={!ready || !!busy} onClick={() => request("suggest")}>
        Suggest category &amp; severity
      </Button>
      <Button type="button" variant="outline-info" disabled={!ready || !!busy} onClick={() => request("similar")}>
        Find similar reports
      </Button>
    </div>
    {busy && <p role="status" className="small mt-2 mb-0">
      <Spinner size="sm" className="me-2" />Analyzing report… The first request can take several minutes on a CPU. You can still submit manually.
    </p>}
    {error && <Alert variant="warning" className="mt-2 mb-0">{error}</Alert>}
    {result && !current && <p className="small mt-2 mb-0">Report text changed. Run the AI check again for current suggestions.</p>}
    {current?.kind === "suggest" && <div className="mt-3">
      <p className="mb-1"><strong>Category:</strong> {label(current.data.category)}</p>
      <p className="mb-1"><strong>Severity:</strong> {label(current.data.severity)}</p>
      <p className="mb-2"><strong>Suggested action:</strong> {current.data.suggestedAction}</p>
      <Button size="sm" type="button" variant="outline-light" onClick={() => onApply(current.data)}>Apply suggestions</Button>
      <p className="small mt-2 mb-0">AI suggestions are not verified assessments. You can edit the fields.</p>
    </div>}
    {current?.kind === "similar" && <div className="mt-3">
      <strong>Possible similar reports</strong>
      {current.data.length === 0 ? <p className="small mt-2">No sufficiently similar reports among the 12 most recent reports.</p> :
        <ul className="mt-2 mb-2">{current.data.map(item => <li key={item.id}>
          <Link to={"/issues/" + item.id} target="_blank" rel="noopener noreferrer">{item.title}</Link>
          {" · "}{label(item.status)}{" · "}similarity {item.similarity.toFixed(2)}
        </li>)}</ul>}
      <p className="small mb-0">Based on report text, not verified location or duplication. A similar report does not prevent submission.</p>
    </div>}
  </section>;
}
