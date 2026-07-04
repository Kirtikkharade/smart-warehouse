import React, { useCallback, useEffect, useState } from 'react';
import './App.css';
import InventoryTable from './components/InventoryTable';
import OrderForm from './components/OrderForm';
import RecentOrders from './components/RecentOrders';
import { fetchInventory, fetchRecentOrders, submitOrder } from './api';

export default function App() {
  const [inventory, setInventory] = useState([]);
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const loadAll = useCallback(async () => {
    try {
      const [inv, ord] = await Promise.all([fetchInventory(), fetchRecentOrders()]);
      setInventory(inv);
      setOrders(ord);
      setError(null);
    } catch (e) {
      setError('Could not reach the dispatcher API. Is the Spring Boot backend running on :8080?');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const handleSubmitOrder = async (orderInput) => {
    setSubmitting(true);
    setError(null);
    try {
      await submitOrder(orderInput);
      await loadAll(); // refresh inventory + orders after dispatch decision
    } catch (e) {
      setError(e.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="app-shell">
      <header className="app-header">
        <div className="header-mark">SW-01</div>
        <div className="header-title">
          <h1>Smart Warehouse Dispatcher</h1>
          <p>Inventory &amp; order dispatch console</p>
        </div>
        <div className={`header-status ${error ? 'status-down' : 'status-up'}`}>
          <span className="status-dot" />
          {error ? 'API unreachable' : 'Dispatcher online'}
        </div>
      </header>
      <div className="hazard-strip" aria-hidden="true" />

      {error && <div className="banner banner-error">{error}</div>}

      <main className="app-grid">
        <section className="panel panel-inventory">
          <h2>Inventory</h2>
          <InventoryTable items={inventory} loading={loading} />
        </section>

        <section className="panel panel-form">
          <h2>Dispatch a new order</h2>
          <OrderForm items={inventory} onSubmit={handleSubmitOrder} submitting={submitting} />
        </section>

        <section className="panel panel-orders">
          <h2>Recent orders</h2>
          <RecentOrders orders={orders} loading={loading} />
        </section>
      </main>
    </div>
  );
}
