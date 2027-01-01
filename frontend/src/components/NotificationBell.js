import React, { useState } from "react";
import { Dropdown, Badge } from "react-bootstrap";
import { BellFill } from "react-bootstrap-icons";
import api from "../api/axiosClient";
import { toast } from "react-toastify";

export default function NotificationBell() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(false);
  const load = async () => {
    setLoading(true);
    try { setItems((await api.get("/api/notifications")).data); }
    catch { toast.error("Could not load notifications"); }
    finally { setLoading(false); }
  };
  const read = async item => {
    if (item.readFlag) return;
    try {
      await api.put("/api/notifications/" + item.id + "/read");
      setItems(previous => previous.map(n => n.id === item.id ? {...n, readFlag: true} : n));
    } catch { toast.error("Could not mark notification as read"); }
  };
  return <Dropdown align="end" onToggle={show => { if (show) load(); }}>
    <Dropdown.Toggle variant="outline-light" size="sm" aria-label="Notifications">
      <BellFill /> {items.some(i => !i.readFlag) && <Badge bg="danger">{items.filter(i => !i.readFlag).length}</Badge>}
    </Dropdown.Toggle>
    <Dropdown.Menu style={{ width: 290, maxWidth: "90vw", maxHeight: 360, overflowY: "auto" }}>
      <Dropdown.Header>Recent notifications</Dropdown.Header>
      {loading ? <Dropdown.ItemText>Loading...</Dropdown.ItemText> : !items.length ? <Dropdown.ItemText>No notifications</Dropdown.ItemText> :
        items.map(n => <Dropdown.Item key={n.id} onClick={() => read(n)} style={{ whiteSpace: "normal" }}>
          <span className={n.readFlag ? "" : "fw-bold"}>{n.message}</span>
          <small className="d-block">{new Date(n.createdAt).toLocaleString()}</small>
        </Dropdown.Item>)}
    </Dropdown.Menu>
  </Dropdown>;
}
