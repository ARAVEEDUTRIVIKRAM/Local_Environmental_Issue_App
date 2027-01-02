import React, { useContext } from "react";
import { AuthContext } from "../context/AuthContext";
import TopNav from "../components/TopNav";
import { Container, Button } from "react-bootstrap";
import { Navigate, useNavigate } from "react-router-dom";

export default function Dashboard() {
  const nav = useNavigate();
  const { user } = useContext(AuthContext);
  if (user?.role === "ADMIN") return <Navigate to="/admin" replace />;
  if (user?.role === "OFFICIAL") return <Navigate to="/official" replace />;

  return (
    <>
      <TopNav />
      <Container className="mt-4">
        <h3 className="neon-title">Citizen Dashboard</h3>
        <p className="muted">Welcome! You can report and track environmental issues.</p>

        <Button variant="warning" className="me-2" onClick={() => nav("/report")}>
          + Report Issue
        </Button>

        <Button variant="outline-light" onClick={() => nav("/issues")}>
          View All Issues
        </Button>
      </Container>
    </>
  );
}

