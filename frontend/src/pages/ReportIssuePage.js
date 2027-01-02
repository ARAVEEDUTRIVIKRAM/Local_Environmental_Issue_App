import React, { useEffect, useState } from "react";
import { Container, Form, Button, Card, Row, Col } from "react-bootstrap";
import TopNav from "../components/TopNav";
import MapPicker from "../components/MapPicker";
import IssueAiAssistant from "../components/IssueAiAssistant";
import { toast } from "react-toastify";
import { uploadFileApi, createIssueApi } from "../services/api";
import { useNavigate } from "react-router-dom";
import { categories, severities, label, apiError } from "../utils/issues";

export default function ReportIssuePage() {
  const nav = useNavigate();
  const [form, setForm] = useState({ title: "", description: "", category: "SANITATION", severity: "MEDIUM", suggestedAction: "", location: "" });
  const [coords, setCoords] = useState({ lat: null, lng: null });
  const [file, setFile] = useState(null);
  const [preview, setPreview] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    const url = file ? URL.createObjectURL(file) : null;
    setPreview(url);
    return () => { if (url) URL.revokeObjectURL(url); };
  }, [file]);

  const field = name => e => setForm(previous => ({ ...previous, [name]: e.target.value }));
  const submit = async e => {
    e.preventDefault();
    if (submitting) return;
    setSubmitting(true);
    try {
      let imagePath = null;
      if (file) imagePath = (await uploadFileApi(file)).data;
      const response = await createIssueApi({
        ...form, latitude: coords.lat, longitude: coords.lng, imagePath,
      });
      toast.success("Issue reported successfully");
      nav("/issues/" + response.data.id);
    } catch (error) {
      toast.error(apiError(error, "Failed to report issue"));
    } finally { setSubmitting(false); }
  };

  return <>
    <TopNav />
    <Container className="my-4">
      <Card className="neon-card p-4 mx-auto" style={{ maxWidth: 660 }}>
        <h3 className="neon-title">Report Issue</h3>
        <Form onSubmit={submit}>
          <Form.Group className="mb-3"><Form.Label>Title</Form.Label>
            <Form.Control required maxLength={255} value={form.title} onChange={field("title")} />
          </Form.Group>
          <Form.Group className="mb-3"><Form.Label>Description</Form.Label>
            <Form.Control as="textarea" rows={4} required maxLength={5000} value={form.description} onChange={field("description")} />
          </Form.Group>
          <IssueAiAssistant title={form.title} description={form.description}
            onApply={({ category, severity, suggestedAction }) => setForm(previous => ({
              ...previous, category, severity, suggestedAction,
            }))} />
          <Row className="mb-3">
            <Col><Form.Label>Category</Form.Label><Form.Select value={form.category} onChange={field("category")}>
              {categories.map(c => <option key={c} value={c}>{label(c)}</option>)}
            </Form.Select></Col>
            <Col><Form.Label>Severity</Form.Label><Form.Select value={form.severity} onChange={field("severity")}>
              {severities.map(s => <option key={s} value={s}>{label(s)}</option>)}
            </Form.Select></Col>
          </Row>
          <Form.Group className="mb-3"><Form.Label>Suggested action (optional)</Form.Label>
            <Form.Control maxLength={1000} value={form.suggestedAction} onChange={field("suggestedAction")} />
          </Form.Group>
          <Form.Group className="mb-3"><Form.Label>Location description (optional)</Form.Label>
            <Form.Control maxLength={255} value={form.location} onChange={field("location")} placeholder="Street or landmark" />
          </Form.Group>
          <Form.Group className="mb-3"><Form.Label>JPEG or PNG photo (optional, max 5 MB)</Form.Label>
            <Form.Control type="file" accept="image/jpeg,image/png" onChange={e => setFile(e.target.files?.[0] || null)} />
          </Form.Group>
          {preview && <img src={preview} alt="Selected issue" className="mb-3" style={{maxWidth: "100%", maxHeight: 240, objectFit: "contain"}} />}
          <Form.Label>Click the map to pin the location (optional)</Form.Label>
          <MapPicker lat={coords.lat} lng={coords.lng} onChange={setCoords} />
          {coords.lat != null && <div className="d-flex align-items-center justify-content-between mt-2">
            <small>{coords.lat.toFixed(5)}, {coords.lng.toFixed(5)}</small>
            <Button type="button" variant="outline-light" size="sm" onClick={() => setCoords({lat: null, lng: null})}>Clear pin</Button>
          </div>}
          <Button type="submit" variant="warning" disabled={submitting} className="w-100 mt-3">{submitting ? "Submitting..." : "Submit Issue"}</Button>
        </Form>
      </Card>
    </Container>
  </>;
}
