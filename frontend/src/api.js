const BASE_URL = 'http://localhost:8080/api';

async function handle(response) {
  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    try {
      const body = await response.json();
      message = body.error || message;
    } catch {
      // ignore parse errors
    }
    throw new Error(message);
  }
  return response.json();
}

export async function fetchInventory() {
  const res = await fetch(`${BASE_URL}/inventory`);
  return handle(res);
}

export async function fetchRecentOrders() {
  const res = await fetch(`${BASE_URL}/orders`);
  return handle(res);
}

export async function submitOrder({ itemId, quantity, customerType }) {
  const res = await fetch(`${BASE_URL}/orders`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ itemId, quantity, customerType }),
  });
  return handle(res);
}
