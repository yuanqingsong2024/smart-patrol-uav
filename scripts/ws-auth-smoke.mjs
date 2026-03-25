const wsUrl = process.env.WS_URL || process.env.WS_BASE_URL || "ws://localhost:8080/ws/tasks";
const token = process.env.TOKEN || "";
const timeoutMs = Number(process.env.WS_TIMEOUT_MS || 5000);

const withTokenUrl = token ? appendToken(wsUrl, token) : wsUrl;

const testCases = [
  { name: "no-token", url: wsUrl, shouldConnect: false },
  { name: "with-token", url: withTokenUrl, shouldConnect: true }
];

let finished = 0;
let failed = false;

for (const testCase of testCases) {
  runCase(testCase).catch((error) => {
    console.error(`[${testCase.name}] 连接失败:`, error.message || error);
    failed = true;
    finish();
  });
}

function runCase({ name, url, shouldConnect }) {
  return new Promise((resolve, reject) => {
    let settled = false;
    const ws = new WebSocket(url);
    const timer = setTimeout(() => {
      if (settled) return;
      settled = true;
      ws.close();
      reject(new Error("连接超时"));
    }, timeoutMs);

    ws.onopen = () => {
      if (settled) return;
      settled = true;
      clearTimeout(timer);
      if (!shouldConnect) {
        ws.close();
        reject(new Error("本应被拒绝，但连接成功"));
        return;
      }
      console.log(`[${name}] 连接成功: ${url}`);
      ws.close();
      resolve();
    };

    ws.onerror = () => {
      if (settled) return;
      settled = true;
      clearTimeout(timer);
      if (shouldConnect) {
        reject(new Error("连接错误"));
        return;
      }
      console.log(`[${name}] 已按预期拒绝连接`);
      resolve();
    };

    ws.onclose = () => {
      if (settled) return;
      settled = true;
      clearTimeout(timer);
      if (shouldConnect) {
        reject(new Error("连接关闭"));
        return;
      }
      console.log(`[${name}] 已按预期关闭连接`);
      resolve();
    };
  }).finally(finish);
}

function finish() {
  finished += 1;
  if (finished >= testCases.length) {
    if (failed) {
      process.exit(1);
    }
  }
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
