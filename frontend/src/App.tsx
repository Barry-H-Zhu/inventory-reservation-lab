import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';

export function App() {
  const [status, setStatus] = useState('Checking backend connection…');

  const [orderMessage, setOrderMessage] = useState('');

  const [orderIdInput, setOrderIdInput] = useState('');

  const [skuInput, setSkuInput] = useState('');

  const [quantityInput, setQuantityInput] = useState('1');

  const [createOrderMessage, setCreateOrderMessage] = useState('');

  const [inventory, setInventory] = useState<{ sku: string; availableQuantity: number }[]>([]);

  useEffect(() => {
    const controller = new AbortController();

    async function checkBackend() {
      try {
        const response = await fetch('/actuator/health', {
          signal: controller.signal,
        });
        const health: { status?: string } | null = await response.json();
        const isUp = response.ok && health?.status === 'UP';

        setStatus(isUp ? 'Backend connected' : 'Backend unavailable');
      } catch {
        if (!controller.signal.aborted) {
          setStatus('Backend unavailable');
        }
      }
    }

    void checkBackend();
    return () => controller.abort();
  }, []);

  async function lookupOrder() {
    try {
      const orderId = orderIdInput.trim();

      if (/^[1-9]\d*$/.test(orderId) === false) {
        setOrderMessage('Enter a valid order ID.');
        return;
      }

      const response = await fetch('/api/orders/' + orderId);

      if (response.status === 404) {
        setOrderMessage('Order not found.');
        return;
      }

      if (!response.ok) {
        setOrderMessage('Unable to look up the order.');
        return;
      }

      const order: { orderId: number; status: string } = await response.json();
      setOrderMessage(`Order ${order.orderId}: ${order.status}`);
    } catch {
      setOrderMessage('Unable to look up the order.');
    }
  }

  async function loadInventory() {
    try {
      const response = await fetch('/api/inventory');

      if (!response.ok) {
        throw new Error(`Inventory request failed (HTTP ${response.status})`);
      }

      const items: { sku: string; availableQuantity: number }[] = await response.json();
      setInventory(items);
    } catch (error) {
      console.error('Unable to load inventory', error);
    }
  }

  async function handleCreateOrder(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    const response = await fetch('/api/orders', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        sku: skuInput.trim(),
        quantity: Number(quantityInput),
      }),
    });

    if (response.status === 409) {
      setCreateOrderMessage('Not enough stock to create the order.');
      return;
    }

    if (!response.ok) {
      setCreateOrderMessage('Unable to create the order.');
      return;
    }

    const { orderId } = await response.json();

    setCreateOrderMessage(`Order ${orderId} created.`);

    setOrderIdInput(String(orderId));
  }

  return (
    <main>
      <h1>OrderFlow</h1>
      <p role="status">{status}</p>

      <form onSubmit={handleCreateOrder}>
        <label>
          SKU
          <input
            value={skuInput}
            onChange={(event) => setSkuInput(event.target.value)}
          />
        </label>
        <label>
          Quantity
          <input
            type="number"
            inputMode="numeric"
            value={quantityInput}
            onChange={(event) => setQuantityInput(event.target.value)}
          />
        </label>
        <button type="submit">Create order</button>
        <p role="status">{createOrderMessage}</p>

        <button type="button" onClick={loadInventory}>Refresh inventory</button>
        <ul>
          {inventory.map((item) => (
            <li key={item.sku}>
              {item.sku}: {item.availableQuantity}
            </li>
          ))}
        </ul>
      </form>

      <label>
        Order ID
        <input
          inputMode="numeric"
          value={orderIdInput}
          onChange={(event) => setOrderIdInput(event.target.value)}
        />
      </label>

      <button type="button" onClick={lookupOrder}>Look up order</button>
      <p role="status">{orderMessage}</p>
    </main>
  );
}
