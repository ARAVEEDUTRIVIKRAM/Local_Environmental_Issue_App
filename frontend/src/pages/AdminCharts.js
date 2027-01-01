import React, { useEffect, useState } from "react";
import { Container, Row, Col, Spinner } from "react-bootstrap";
import { PieChart, Pie, Cell, ResponsiveContainer, BarChart, Bar, XAxis, YAxis, Tooltip } from "recharts";
import api from "../api/axiosClient";
import TopNav from "../components/TopNav";
import NeonCard from "../components/NeonCard";
import { label } from "../utils/issues";
const COLORS = ["#00e5ff", "#ffc107", "#28a745"];
export default function AdminCharts() {
  const [stats, setStats] = useState(null);
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    let active = true;
    api.get("/api/admin/stats").then(r => {if (active) setStats(r.data);})
      .catch(() => {if (active) setFailed(true);});
    return () => {active = false;};
  }, []);
  return <>
    <TopNav />
    <Container className="my-4">
      <h3 className="neon-title">Issue analytics</h3>
      {failed ? <p>Could not load analytics.</p> : !stats ? <Spinner animation="border" /> : <>
        <NeonCard className="p-3 mb-3"><h5>All-time reported issues</h5><h2>{stats.total}</h2></NeonCard>
        <Row className="g-3">
          <Col md={5}><NeonCard className="p-3">
            <h5>Status breakdown (all time)</h5>
            {stats.total === 0 ? <p>No issues reported yet.</p> :
              <ResponsiveContainer width="100%" height={300}>
                <PieChart><Pie data={stats.statuses.map(s => ({...s, name: label(s.name)}))}
                    dataKey="value" nameKey="name" outerRadius={90} label>
                  {stats.statuses.map((s, i) => <Cell key={s.name} fill={COLORS[i % COLORS.length]} />)}
                </Pie><Tooltip /></PieChart>
              </ResponsiveContainer>}
            </NeonCard></Col>
          <Col md={7}><NeonCard className="p-3">
            <h5>Reports by month (last 12 months, UTC)</h5>
            <ResponsiveContainer width="100%" height={300}>
              <BarChart data={stats.months}><XAxis dataKey="date" /><YAxis allowDecimals={false} />
                <Tooltip /><Bar dataKey="count" name="Reports" fill="#00e5ff" /></BarChart>
            </ResponsiveContainer>
          </NeonCard></Col>
        </Row>
      </>}
    </Container>
  </>;
}
