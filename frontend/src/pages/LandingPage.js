
import React, { useContext } from "react";
import { Container, Row, Col, Button } from "react-bootstrap";
import { motion } from "framer-motion";
import { useNavigate } from "react-router-dom";
import TopNav from "../components/TopNav";
import { AuthContext } from "../context/AuthContext";

export default function LandingPage() {
  const nav = useNavigate();
  const { user } = useContext(AuthContext);

  return (
    <>
      <TopNav />
      <Container className="mt-5">
        <Row className="align-items-center">
          <Col md={6}>
            <motion.h1
              className="neon-h1"
              initial={{ x: -20, opacity: 0 }}
              animate={{ x: 0, opacity: 1 }}
            >
              Make your neighborhood shine
            </motion.h1>

            <motion.p
              initial={{ x: -20, opacity: 0 }}
              animate={{ x: 0, opacity: 1 }}
              transition={{ delay: 0.1 }}
            >
              Report environmental issues, track resolution progress,
              and contribute to a cleaner community.
            </motion.p>

            <div className="d-flex flex-wrap gap-2">
              {user ? (
                <Button
                  variant="warning"
                  onClick={() => nav("/dashboard")}
                >
                  Go to Dashboard
                </Button>
              ) : (
                <>
                  <Button
                    variant="warning"
                    onClick={() => nav("/register")}
                  >
                    Create Account
                  </Button>

                  <Button
                    variant="outline-light"
                    onClick={() => nav("/login")}
                  >
                    Sign In
                  </Button>
                </>
              )}
            </div>
          </Col>

          <Col md={6}>
            <motion.img
              src="/assets/hero-neon.png"
              alt="Environmental issue reporting illustration"
              initial={{ scale: 0.9 }}
              animate={{ scale: 1 }}
              className="w-100 float-anim"
            />
          </Col>
        </Row>

        <Row className="mt-5 g-4">
          {[
            {
              title: "Report Issues",
              desc: "Submit reports with photos and location",
              img: "/assets/issue-card-1.jpg"
            },
            {
              title: "Track Status",
              desc: "Follow official updates and resolution progress",
              img: "/assets/issue-card-2.jpg"
            },
            {
              title: "Categorize Issues",
              desc: "Organize reports by category and severity",
              img: "/assets/issue-card-3.jpg"
            }
          ].map((f, i) => (
            <Col md={4} key={i}>
              <motion.div
                whileHover={{ y: -6 }}
                className="feature-card p-3 neon-card"
              >
                <img
                  src={f.img}
                  alt={f.title}
                  style={{
                    width: "100%",
                    height: 140,
                    objectFit: "cover",
                    borderRadius: 8
                  }}
                />
                <h5 className="neon-title mt-2">{f.title}</h5>
                <p className="muted">{f.desc}</p>
              </motion.div>
            </Col>
          ))}
        </Row>
      </Container>
    </>
  );
}
