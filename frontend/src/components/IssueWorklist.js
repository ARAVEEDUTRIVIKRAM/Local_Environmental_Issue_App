import React, { useEffect, useState } from "react";
import { Badge, Button, Container, Form, Spinner, Table } from "react-bootstrap";
import { useNavigate } from "react-router-dom";
import { toast } from "react-toastify";
import api from "../api/axiosClient";
import TopNav from "./TopNav";
import MapPreview from "./MapPreview";
import IssuePagination from "./IssuePagination";
import { apiError, label, statusColor, statuses } from "../utils/issues";

export default function IssueWorklist({ role }) {
  const nav = useNavigate();
  const [data, setData] = useState({content: [], totalElements: 0, totalPages: 0});
  const [page, setPage] = useState(0);
  const [filter, setFilter] = useState("");
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(null);
  const [revision, setRevision] = useState(0);

  useEffect(() => {
    let active = true;
    setLoading(true);
    api.get("/api/issues/page", {params: {page, size: 15, status: filter || undefined}})
      .then(r => { if (active) setData(r.data); })
      .catch(() => { if (active) { setData({content: [], totalElements: 0, totalPages: 0}); toast.error("Failed to load issues"); } })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [page, filter, revision]);

  const change = async (id, status) => {
    setBusy(id);
    try {
      await api.put("/api/" + role + "/issues/" + id + "/status", null, { params: { status } });
      setRevision(n => n + 1);
      toast.success("Status updated");
    } catch (error) {
      toast.error(apiError(error, "Update failed"));
    } finally { setBusy(null); }
  };

  return <>
    <TopNav />
    <Container className="my-4">
      <h3 className="neon-title">{role === "admin" ? "Admin" : "Official"} dashboard</h3>
      <Form.Select value={filter} aria-label="Filter status" onChange={e => {setFilter(e.target.value); setPage(0);}} style={{ maxWidth: 220 }} className="my-3">
        <option value="">All statuses</option>{statuses.map(s => <option value={s} key={s}>{label(s)}</option>)}
      </Form.Select>
      {loading ? <Spinner animation="border" /> : <>
        {role === "admin" && <div className="mb-4"><h5>Mapped issues on this page</h5><MapPreview issues={data.content} /></div>}
        <Table responsive striped hover className="neon-card">
          <thead><tr><th>Title</th><th>Category</th><th>Severity</th><th>Status</th><th>Next action</th></tr></thead>
          <tbody>{data.content.map(i => <tr key={i.id}>
            <td><Button variant="link" onClick={() => nav("/issues/" + i.id)}>{i.title}</Button></td>
            <td>{label(i.category)}</td><td>{label(i.severity)}</td>
            <td><Badge bg={statusColor(i.status)}>{label(i.status)}</Badge></td>
            <td>{i.status === "OPEN" ? <Button size="sm" disabled={busy !== null} onClick={() => change(i.id, "IN_PROGRESS")}>Start work</Button>
              : i.status === "IN_PROGRESS" ? <Button size="sm" variant="success" disabled={busy !== null} onClick={() => change(i.id, "RESOLVED")}>Resolve</Button>
              : <span>Completed</span>}</td>
          </tr>)}</tbody>
        </Table>
        {!data.content.length && <p>No matching issues.</p>}
        <IssuePagination data={data} page={page} onChange={setPage} />
      </>}
    </Container>
  </>;
}
