import { useEffect, useState } from 'react';

export function App() {
  const [status, setStatus] = useState('正在检查后端连接…');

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

  return (
    <main>
      <h1>OrderFlow</h1>
      <p role="status">{status}</p>
    </main>
  );
}
