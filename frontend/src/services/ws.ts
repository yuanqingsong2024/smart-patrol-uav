type WsHandler = (payload: unknown) => void;

const TOKEN_KEY = "sp_token";

/**
 * 基于显式 WS 配置、API 基础地址或当前页面地址推导任务 WebSocket 基础地址，
 * 避免生产静态站点在未单独配置时错误回退到前端域名。
 */
export const resolveWsBaseUrl = () => {
  const explicitWsBase = (import.meta.env.VITE_WS_BASE_URL as string | undefined)?.trim();
  if (explicitWsBase) {
    return explicitWsBase.replace(/\/$/, "");
  }

  const apiBase = (import.meta.env.VITE_API_BASE_URL as string | undefined)?.trim();
  if (apiBase) {
    try {
      const parsed = new URL(apiBase, window.location.origin);
      const protocol = parsed.protocol === "https:" ? "wss:" : "ws:";
      return `${protocol}//${parsed.host}`;
    } catch {
      // 忽略非法配置，继续使用默认推导。
    }
  }

  const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";
  const inferredHost = window.location.port === "15173"
    ? `${window.location.hostname}:18080`
    : window.location.host;
  return `${protocol}//${inferredHost}`;
};

export const attachWsToken = (url: string, token?: string | null) => {
  if (!url) {
    return url;
  }
  const resolvedToken = token ?? window.localStorage.getItem(TOKEN_KEY);
  if (!resolvedToken) {
    return url;
  }
  try {
    const parsed = new URL(url, window.location.origin);
    parsed.searchParams.set("token", resolvedToken);
    if (/^wss?:/i.test(parsed.protocol)) {
      return parsed.toString();
    }
    return parsed.pathname + parsed.search + parsed.hash;
  } catch {
    const separator = url.includes("?") ? "&" : "?";
    return `${url}${separator}token=${encodeURIComponent(resolvedToken)}`;
  }
};

export class WsClient {
  private url: string;
  private socket: WebSocket | null = null;
  private handlers = new Map<string, WsHandler[]>();
  private reconnectTimer: number | null = null;
  private reconnectDelay = 2000;

  constructor(url: string) {
    this.url = url;
  }

  connect() {
    if (this.socket && this.socket.readyState === WebSocket.OPEN) {
      return;
    }
    this.socket = new WebSocket(attachWsToken(this.url));
    this.socket.onmessage = (event) => {
      try {
        const message = JSON.parse(event.data as string) as {
          event?: string;
          type?: string;
          data?: unknown;
        };
        const key = message.event ?? message.type;
        if (!key) {
          return;
        }
        const listeners = this.handlers.get(key) ?? [];
        listeners.forEach((handler) => handler(message.data));
      } catch {
        // ignore invalid payloads
      }
    };
    this.socket.onclose = () => this.scheduleReconnect();
    this.socket.onerror = () => this.scheduleReconnect();
  }

  disconnect() {
    if (this.reconnectTimer) {
      window.clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    this.socket?.close();
    this.socket = null;
  }

  on(event: string, handler: WsHandler) {
    const listeners = this.handlers.get(event) ?? [];
    listeners.push(handler);
    this.handlers.set(event, listeners);
  }

  off(event: string, handler: WsHandler) {
    const listeners = this.handlers.get(event) ?? [];
    this.handlers.set(
      event,
      listeners.filter((item) => item !== handler)
    );
  }

  private scheduleReconnect() {
    if (this.reconnectTimer) {
      return;
    }
    this.reconnectTimer = window.setTimeout(() => {
      this.reconnectTimer = null;
      this.connect();
    }, this.reconnectDelay);
  }
}
