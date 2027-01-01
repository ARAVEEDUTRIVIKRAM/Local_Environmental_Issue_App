import React, { useEffect, useState } from "react";
import TopNav from "../components/TopNav";
import { Container, Card, Badge, Row, Col, Spinner, Form, Button } from "react-bootstrap";
import { useNavigate } from "react-router-dom";
import api from "../api/axiosClient";
import IssuePagination from "../components/IssuePagination";
import { toast } from "react-toastify";
import { categories, severities, statuses, label, assetUrl, statusColor } from "../utils/issues";

export default function ViewIssues() {
  const [data, setData] = useState({ content: [], totalElements: 0, totalPages: 0 });
  const [page, setPage] = useState(0);
  const [category, setCategory] = useState("");
  const [status, setStatus] = useState("");
  const [severity, setSeverity] = useState("");
  const [input, setInput] = useState("");
  const [search, setSearch] = useState("");
  const [loading, setLoading] = useState(true);
  const nav = useNavigate();

  useEffect(() => {
    let active = true;
    setLoading(true);
    api.get("/api/issues/page", { params: { page, size: 12, category: category || undefined,
      status: status || undefined, severity: severity || undefined, search: search || undefined } })
      .then(r => { if (active) setData(r.data); })
      .catch(() => { if (active) { setData({ content: [], totalElements: 0, totalPages: 0 }); toast.error("Could not load issues"); } })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [page, category, status, severity, search]);

  const filter = setter => event => { setter(event.target.value); setPage(0); };
  return <>
    <TopNav />
    <Container className="mt-4">
      <h3 className="neon-title">All Reported Issues</h3>
      <Form onSubmit={e => { e.preventDefault(); setSearch(input); setPage(0); }}>
        <Row className="g-2 my-2">
          <Col md={4}><Form.Control aria-label="Search title" placeholder="Search title" maxLength={100} value={input} onChange={e => setInput(e.target.value)} /></Col>
          <Col md><Form.Select aria-label="Category" value={category} onChange={filter(setCategory)}><option value="">All categories</option>
            {categories.map(c => <option key={c} value={c}>{label(c)}</option>)}</Form.Select></Col>
          <Col md><Form.Select aria-label="Status" value={status} onChange={filter(setStatus)}><option value="">All statuses</option>
            {statuses.map(s => <option key={s} value={s}>{label(s)}</option>)}</Form.Select></Col>
          <Col md><Form.Select aria-label="Severity" value={severity} onChange={filter(setSeverity)}><option value="">All severities</option>
            {severities.map(s => <option key={s} value={s}>{label(s)}</option>)}</Form.Select></Col>
          <Col xs="auto"><Button type="submit" variant="info">Search</Button></Col>
        </Row>
      </Form>
      {loading ? <div className="text-center my-5"><Spinner animation="border" /></div> : <>
        {data.content.length === 0 && <p className="text-center mt-5">No matching issues found.</p>}
        <Row>
          {data.content.map(issue => <Col md={4} key={issue.id} className="mb-3">
            <Card className="neon-card h-100">
              {issue.imagePath && <Card.Img variant="top" src={assetUrl(issue.imagePath)} alt="Reported issue" style={{ height: 180, objectFit: "cover" }} />}
              <Card.Body>
                <Card.Title>{issue.title}</Card.Title>
                <p>{label(issue.category)} · {label(issue.severity)}</p>
                <Badge bg={statusColor(issue.status)}>{label(issue.status)}</Badge>
                <Button className="d-block mt-3" size="sm" variant="outline-light" onClick={() => nav("/issues/" + issue.id)}>View details</Button>
              </Card.Body>
            </Card>
          </Col>)}
        </Row>
        <IssuePagination data={data} page={page} onChange={setPage} />
      </>}
    </Container>
  </>;
}
