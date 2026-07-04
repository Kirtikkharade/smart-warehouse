import React from 'react';
import './components.css';

export default function InventoryTable({ items, loading }) {
  if (loading) {
    return <p className="muted">Loading inventory…</p>;
  }

  if (items.length === 0) {
    return <p className="muted">No inventory items yet.</p>;
  }

  return (
    <table className="data-table">
      <thead>
        <tr>
          <th>ID</th>
          <th>Item</th>
          <th className="num">Stock</th>
          <th className="num">Threshold</th>
          <th>Status</th>
        </tr>
      </thead>
      <tbody>
        {items.map((item) => {
          const low = item.stockQuantity < item.restockThreshold;
          return (
            <tr key={item.id} className={low ? 'row-warning' : ''}>
              <td className="mono">{item.id}</td>
              <td>{item.name}</td>
              <td className="num mono">{item.stockQuantity}</td>
              <td className="num mono">{item.restockThreshold}</td>
              <td>
                {low ? (
                  <span className="pill pill-warning">Below threshold</span>
                ) : (
                  <span className="pill pill-ok">Healthy</span>
                )}
              </td>
            </tr>
          );
        })}
      </tbody>
    </table>
  );
}
