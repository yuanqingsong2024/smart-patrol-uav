const wsUrl = process.env.WS_URL || process.env.WS_BASE_URL || "ws://localhost:8080/ws/tasks";
const token = process.env.TOKEN || "";
const maxRetries = Number(process.env.WS_MAX_RETRIES || 3);
const retryDelayMs = Number(process.env.WS_RETRY_DELAY_MS || 1500);
const connectTimeoutMs = Number(process.env.WS_CONNECT_TIMEOUT_MS || 4000);

const targetUrl = token ? appendToken(wsUrl, token) : wsUrl;
let attempt = 0;

connect();

function connect() {
  attempt += 1;
  const label = `attempt-${attempt}`;
  let settled = false;
  console.log(`[${label}] connecting: ${targetUrl}`);

  const ws = new WebSocket(targetUrl);
  const timer = setTimeout(() => {
    if (settled) return;
    settled = true;
    ws.close();
    console.log(`[${label}] timeout, closing and scheduling reconnect`);
    scheduleReconnect();
  }, connectTimeoutMs);

  ws.onopen = () => {
    if (settled) return;
    settled = true;
    clearTimeout(timer);
    console.log(`[${label}] connected`);
    ws.close();
    scheduleReconnect();
  };

  ws.onerror = () => {
    if (settled) return;
    settled = true;
    clearTimeout(timer);
    console.log(`[${label}] error, scheduling reconnect`);
    scheduleReconnect();
  };

  ws.onclose = () => {
    if (settled) return;
    settled = true;
    clearTimeout(timer);
    console.log(`[${label}] closed, scheduling reconnect`);
    scheduleReconnect();
  };
}

function scheduleReconnect() {
  if (attempt >= maxRetries) {
    console.log(`reconnect attempts reached: ${attempt}/${maxRetries}`);
    return;
  }
  setTimeout(connect, retryDelayMs);
}

function appendToken(url, tokenValue) {
  try {
    const parsed = new URL(url);
    parsed.searchParams.set("token", tokenValue);
    return parsed.toString();
  } catch {
    const sep = url.includes("?") ? "&" : "?";
    return `${url}${sep}token=${encodeURIComponent(tokenValue)}`;
  }
}
