import React from 'react';
import './components.css';

function statusPill(status) {
  if (status === 'BACKORDERED') return <span className="pill pill-danger">Backordered</span>;
  if (status === 'CONFIRMED') return <span className="pill pill-ok">Confirmed</span>;
  return <span className="pill pill-neutral">Pending</span>;
}

export default function RecentOrders({ orders, loading }) {
  if (loading) {
    return <p className="muted">Loading orders…</p>;
  }

  if (orders.length === 0) {
    return <p className="muted">No orders dispatched yet. Submit one above.</p>;
  }

  return (
    <table className="data-table">
      <thead>
        <tr>
          <th>ID</th>
          <th>Item</th>
          <th className="num">Qty</th>
          <th>Customer</th>
          <th>Status</th>
        </tr>
      </thead>
      <tbody>
        {orders.map((order) => (
          // Backordered rows dynamically turn red, per the dispatch rule.
          <tr key={order.id} className={order.status === 'BACKORDERED' ? 'row-danger' : ''}>
            <td className="mono">{order.id}</td>
            <td>{order.itemName}</td>
            <td className="num mono">{order.quantity}</td>
            <td>
              {order.customerType === 'PREMIUM' ? (
                <span className="pill pill-premium">Premium</span>
              ) : (
                'Regular'
              )}
            </td>
            <td>{statusPill(order.status)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
