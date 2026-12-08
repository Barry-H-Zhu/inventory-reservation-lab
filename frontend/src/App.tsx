import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';

export function App() {
  const [status, setStatus] = useState('正在检查后端连接…');

  const [orderMessage, setOrderMessage] = useState('');

  const [orderIdInput, setOrderIdInput] = useState('');

  const [skuInput, setSkuInput] = useState('');

  const [quantityInput, setQuantityInput] = useState('1');

  const [createOrderMessage, setCreateOrderMessage] = useState('');

  useEffect(() => {
    const controller = new AbortController();

    async function checkBackend() {
      try {
        const response = await fetch('/actuator/health', {
          signal: controller.signal,
        });
        const health: { status?: string } | null = await response.json();
        const isUp = response.ok && health?.status === 'UP';

        setStatus(isUp ? '后端已连接' : '后端暂不可用');
      } catch {
        if (!controller.signal.aborted) {
          setStatus('后端暂不可用');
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
        setOrderMessage('请输入有效的订单号');
        return;
      }

      const response = await fetch('/api/orders/' + orderId);

      if (response.status === 404) {
        setOrderMessage('未找到订单');
        return;
      }

      if (!response.ok) {
        setOrderMessage('查询订单失败');
        return;
      }

      const order: { orderId: number; status: string } = await response.json();
      setOrderMessage(`订单 ${order.orderId}: ${order.status}`);
    } catch {
      setOrderMessage('查询订单失败');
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
      setCreateOrderMessage('库存不足，无法创建订单');
      return;
    }

    if (!response.ok) {
      setCreateOrderMessage('创建订单失败');
      return;
    }

    const { orderId } = await response.json();

    setCreateOrderMessage(`订单创建成功，订单号：${orderId}`);

    setOrderIdInput(String(orderId));
  }

  return (
    <main>
      <h1>OrderFlow</h1>
      <p role="status">{status}</p>

      <form onSubmit={handleCreateOrder}>
        <label>
          商品编号
          <input
            value={skuInput}
            onChange={(event) => setSkuInput(event.target.value)}
          />
        </label>
        <label>
          数量
          <input
            type="number"
            inputMode="numeric"
            value={quantityInput}
            onChange={(event) => setQuantityInput(event.target.value)}
          />
        </label>
        <button type="submit">创建订单</button>
        <p role="status">{createOrderMessage}</p>
      </form>

      <label>
        订单号
        <input
          inputMode="numeric"
          value={orderIdInput}
          onChange={(event) => setOrderIdInput(event.target.value)}
        />
      </label>

      <button type="button" onClick={lookupOrder}>查询订单</button>
      <p role="status">{orderMessage}</p>
    </main>
  );
}
