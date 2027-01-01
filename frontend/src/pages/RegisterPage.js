import React, { useState } from "react";
import { Container, Card, Form, Button } from "react-bootstrap";
import { useNavigate } from "react-router-dom";
import { toast } from "react-toastify";
import TopNav from "../components/TopNav";
import { registerApi } from "../services/api";
import { apiError } from "../utils/issues";
export default function RegisterPage() {
  const nav = useNavigate();
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [loading, setLoading] = useState(false);
  const register = async event => {
    event.preventDefault();
    if (password !== confirm) { toast.error("Passwords do not match"); return; }
    setLoading(true);
    try {
      await registerApi({ username, password });
      toast.success("Citizen account created. Sign in to continue.");
      nav("/login");
    } catch (e) { toast.error(apiError(e, "Registration failed")); }
    finally { setLoading(false); }
  };
  return <>
    <TopNav />
    <Container className="d-flex justify-content-center my-5">
      <Card className="p-4 neon-card" style={{maxWidth: 420, width:"100%"}}>
        <h4 className="neon-title">Create citizen account</h4>
        <Form onSubmit={register}>
          <Form.Group className="mb-3"><Form.Label>Username</Form.Label>
            <Form.Control required autoComplete="username" minLength={3} maxLength={60}
                value={username} onChange={e => setUsername(e.target.value)} />
          </Form.Group>
          <Form.Group className="mb-3"><Form.Label>Password (minimum 12 characters)</Form.Label>
            <Form.Control required type="password" autoComplete="new-password" minLength={12} maxLength={72}
                value={password} onChange={e => setPassword(e.target.value)} />
          </Form.Group>
          <Form.Group className="mb-3"><Form.Label>Confirm password</Form.Label>
            <Form.Control required type="password" autoComplete="new-password"
                value={confirm} onChange={e => setConfirm(e.target.value)} />
          </Form.Group>
          <Button type="submit" disabled={loading} variant="warning" className="w-100">{loading ? "Creating..." : "Register"}</Button>
        </Form>
        <Button variant="link" onClick={() => nav("/login")}>Already registered? Sign in</Button>
      </Card>
    </Container>
  </>;
}
