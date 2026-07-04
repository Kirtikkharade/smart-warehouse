import React, { useState } from 'react';
import './components.css';

export default function OrderForm({ items, onSubmit, submitting }) {
  const [itemId, setItemId] = useState('');
  const [quantity, setQuantity] = useState(1);
  const [customerType, setCustomerType] = useState('REGULAR');

  const selectedItem = itemId || (items[0] && items[0].id) || '';

  const handleSubmit = (e) => {
    e.preventDefault();
    const finalItemId = itemId || selectedItem;
    if (!finalItemId || quantity < 1) return;
    onSubmit({ itemId: Number(finalItemId), quantity: Number(quantity), customerType });
  };

  return (
    <form className="order-form" onSubmit={handleSubmit}>
      <label className="field">
        <span>Item</span>
        <select
          value={itemId || selectedItem}
          onChange={(e) => setItemId(e.target.value)}
          disabled={items.length === 0}
        >
          {items.map((item) => (
            <option key={item.id} value={item.id}>
              {item.name} ({item.stockQuantity} in stock)
            </option>
          ))}
        </select>
      </label>

      <label className="field">
        <span>Quantity</span>
        <input
          type="number"
          min="1"
          value={quantity}
          onChange={(e) => setQuantity(e.target.value)}
        />
      </label>

      <label className="field">
        <span>Customer type</span>
        <select value={customerType} onChange={(e) => setCustomerType(e.target.value)}>
          <option value="REGULAR">Regular</option>
          <option value="PREMIUM">Premium (priority dispatch)</option>
        </select>
      </label>

      <button type="submit" className="btn-primary" disabled={submitting || items.length === 0}>
        {submitting ? 'Dispatching…' : 'Submit order'}
      </button>
    </form>
  );
}
