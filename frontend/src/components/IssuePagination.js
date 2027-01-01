import React from "react";
import { Button } from "react-bootstrap";

export default function IssuePagination({ data, page, onChange }) {
  return <div className="d-flex justify-content-between align-items-center gap-2 my-3">
    <small>{data.totalElements || 0} issues · Page {page + 1} of {Math.max(data.totalPages || 0, page + 1)}</small>
    <div className="d-flex gap-2">
      <Button size="sm" variant="outline-light" disabled={page === 0} onClick={() => onChange(page - 1)}>Previous</Button>
      <Button size="sm" variant="outline-light" disabled={page + 1 >= data.totalPages} onClick={() => onChange(page + 1)}>Next</Button>
    </div>
  </div>;
}
