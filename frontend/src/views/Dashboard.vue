<template>
  <div class="dash">
    <header class="dash__top">
      <div class="dash__time">
        <span class="dash__dot"></span>
        <span class="dash__clock-icon">⏱</span>
        <span>{{ nowTime }}</span>
      </div>
      <div class="dash__title">
        <span class="dash__title-line"></span>
        <h1>无人机智能巡检系统</h1>
        <span class="dash__title-line"></span>
      </div>
      <div ref="overlayRootRef" class="dash__meta">
        <span class="dash__meta-weather"><span class="dash__meta-icon">{{ weather.icon }}</span>{{ weatherText }}</span>
        <div class="dash__meta-entry dash__meta-entry--notice">
          <button
            class="dash__meta-notice"
            type="button"
            aria-label="查看通知"
            :aria-expanded="noticePanelOpen"
            @click="toggleNoticePanel"
          >
            <span v-if="noticeCount > 0" class="dash__meta-badge">{{ noticeBadgeText }}</span>
          </button>
          <div v-if="noticePanelOpen" class="dash__notice-panel" role="dialog" aria-label="通知中心">
            <div class="dash__overlay-header">
              <div>
                <div class="dash__overlay-title">通知中心</div>
                <div class="dash__overlay-subtitle">最近告警与系统提醒</div>
              </div>
              <button class="dash__overlay-close" type="button" @click="closeOverlays">关闭</button>
            </div>
            <div v-if="noticeItems.length === 0" class="dash__notice-empty">
              当前暂无新的通知消息
            </div>
            <ul v-else class="dash__notice-list">
              <li v-for="item in noticeItems" :key="item.id" class="dash__notice-item">
                <div class="dash__notice-topline">
                  <span class="dash__notice-level" :class="`is-${item.level}`">{{ item.levelLabel }}</span>
                  <span class="dash__notice-time">{{ item.timestamp }}</span>
                </div>
                <div class="dash__notice-message">{{ item.message }}</div>
              </li>
            </ul>
          </div>
        </div>
        <div class="dash__meta-entry dash__meta-entry--user">
          <button
            class="dash__user"
            type="button"
            aria-label="打开管理员菜单"
            :aria-expanded="userMenuOpen"
            @click="toggleUserMenu"
          >
            <span class="dash__user-icon">👤</span>
            <span>{{ displayName }}</span>
          </button>
          <div v-if="userMenuOpen" class="dash__user-menu" role="menu" aria-label="管理员菜单">
            <button class="dash__user-menu-item" type="button" role="menuitem" @click="goToProfile">
              个人中心
            </button>
            <button class="dash__user-menu-item" type="button" role="menuitem" @click="goToChangePassword">
              修改密码
            </button>
            <button class="dash__user-menu-item dash__user-menu-item--danger" type="button" role="menuitem" @click="logout">
              退出登录
            </button>
          </div>
        </div>
      </div>
      <div class="dash__top-arc"></div>
    </header>

    <aside class="dash__nav">
      <RouterLink
        v-for="(item, idx) in navItems"
        :key="item.label"
        :to="item.route"
        class="dash__nav-item"
        active-class="is-active"
        :class="{ 'is-active': $route.path === item.route }"
      >
        <span class="dash__nav-icon">{{ item.icon }}</span>
        <span>{{ item.label }}</span>
      </RouterLink>
    </aside>

    <main class="dash__main">
      <section class="dash__left">
        <div class="panel panel--glow panel--left">
          <div class="panel__title">无人机监控</div>
          <div class="stat stat--primary">
            <div class="stat__icon">✈</div>
            <div>
              <div class="stat__label">无人机在线总数量</div>
              <div class="stat__value">{{ metrics?.deviceOnline ?? 0 }}<span>架</span></div>
            </div>
          </div>
          <div class="stat-grid">
            <div class="stat-card">
              <div class="stat-card__label">执行中数量</div>
              <div class="stat-card__value">{{ metrics?.taskRunning ?? 0 }}<span>架</span></div>
            </div>
            <div class="stat-card">
              <div class="stat-card__label">待执行数量</div>
              <div class="stat-card__value">{{ metrics?.planSubmitted ?? 0 }}<span>架</span></div>
            </div>
          </div>
        </div>

        <div class="panel panel--glow panel--left">
          <div class="panel__title">机场监控</div>
          <div class="stat stat--secondary">
            <div class="stat__icon">⏱</div>
            <div>
              <div class="stat__label">机场在线总数量</div>
              <div class="stat__value">{{ metrics?.planTotal ?? 0 }}<span>架</span></div>
            </div>
          </div>
          <div class="stat-grid">
            <div class="stat-card stat-card--mint">
              <div class="stat-card__label">执行中数量</div>
              <div class="stat-card__value">{{ metrics?.taskRunning ?? 0 }}<span>架</span></div>
            </div>
            <div class="stat-card stat-card--mint">
              <div class="stat-card__label">待执行数量</div>
              <div class="stat-card__value">{{ metrics?.taskTotal ?? 0 }}<span>架</span></div>
            </div>
          </div>
        </div>

        <div class="panel panel--legend panel--left">
          <div class="panel__title">图例</div>
          <ul>
            <li><span class="legend legend--blue"></span> 待执行任务机坪</li>
            <li><span class="legend legend--orange"></span> 执行任务机坪</li>
            <li><span class="legend legend--green"></span> 执行任务无人机</li>
            <li><span class="legend legend--red"></span> 异常任务无人机</li>
          </ul>
        </div>
      </section>

      <section class="dash__map">
        <div class="map">
          <div class="map__bg"></div>
          <div
            v-for="point in mapPoints"
            :key="point.deviceId"
            class="map__marker"
            :style="markerStyle(point)"
          >
            <span class="map__marker-dot"></span>
          </div>
        </div>
      </section>

      <section class="dash__right">
        <div class="panel panel--glow panel--right">
          <div class="panel__title">设备信息</div>
          <div class="info-card" v-for="item in displayDeviceCards" :key="item.title">
            <div class="info-card__title">{{ item.title }}</div>
             <div class="info-card__row">设备地点：{{ item.location }}</div>
             <div class="info-card__row">设备名称：{{ item.name }}</div>
             <div class="info-card__row">设备编号：{{ item.sn }}</div>
             <div class="info-card__chip">{{ item.status }}</div>
             <div class="info-card__icon">
               <span>📡</span>
             </div>
          </div>
        </div>

        <div class="panel panel--glow panel--right">
          <div class="panel__title">人员统计</div>
          <div class="stat stat--mini stat--right">
            <div class="stat__icon">👥</div>
            <div>
              <div class="stat__label">飞手总人数</div>
              <div class="stat__value">{{ pilotCount }}<span>人</span></div>
            </div>
          </div>
          <div class="stat stat--mini stat--right">
            <div class="stat__icon">🛰</div>
            <div>
              <div class="stat__label">在线飞手人数</div>
              <div class="stat__value">{{ pilotOnline }}<span>人</span></div>
            </div>
          </div>
        </div>

        <div class="panel panel--glow panel--right">
          <div class="panel__title">历史数据统计</div>
          <div class="history-grid">
            <div class="history-item">
              <div class="history-label">飞行里程</div>
              <div class="history-value">{{ historyDistance }}<span>KM</span></div>
              <div class="history-icon">🧭</div>
            </div>
            <div class="history-item">
              <div class="history-label">飞行时长</div>
              <div class="history-value">{{ historyHours }}<span>H</span></div>
              <div class="history-icon">⏱</div>
            </div>
            <div class="history-item">
              <div class="history-label">飞行总架次</div>
              <div class="history-value">{{ metrics?.taskTotal ?? 0 }}<span>次</span></div>
              <div class="history-icon">📦</div>
            </div>
            <div class="history-item">
              <div class="history-label">航线总数量</div>
              <div class="history-value">{{ metrics?.planTotal ?? 0 }}<span>个</span></div>
              <div class="history-icon">🧩</div>
            </div>
          </div>
        </div>
      </section>
    </main>

    <StateLoading v-if="loading" message="正在加载总览数据..." />
    <StateError v-else-if="error" :title="error" description="请稍后重试或检查后端服务。" />
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import { useRouter } from "vue-router";
import api from "@/services/api";
import StateError from "@/components/StateError.vue";
import StateLoading from "@/components/StateLoading.vue";
import { resolveWsBaseUrl, WsClient } from "@/services/ws";
import { useAuthStore } from "@/stores/auth";

const router = useRouter();
const authStore = useAuthStore();
const displayName = computed(() => authStore.displayName || "admin");

const nowTime = ref("");
let timer: number | undefined;
const updateTime = () => {
  nowTime.value = new Date().toLocaleString();
};

const navItems = [
  { label: "首页", icon: "🏠", route: "/" },
  { label: "设备", icon: "📡", route: "/devices" },
  { label: "人员", icon: "👨‍✈️", route: "/personnel" },
  { label: "计划", icon: "📅", route: "/plans" },
  { label: "任务", icon: "📋", route: "/tasks" },
  { label: "资源", icon: "🎬", route: "/media" },
  { label: "客户", icon: "👥", route: "/customers" },
  { label: "系统", icon: "⚙", route: "/system" },
  { label: "统计", icon: "📊", route: "/statistics" }
];

type OverviewMetrics = {
  deviceTotal: number;
  deviceOnline: number;
  deviceOffline: number;
  pilotTotal: number;
  pilotAssigned: number;
  planTotal: number;
  planSubmitted: number;
  taskTotal: number;
  taskRunning: number;
  taskCompleted: number;
  alertOpen: number;
  totalFlightDistanceKm: number;
  totalFlightHours: number;
};

type MapPoint = {
  deviceId: number;
  deviceName: string;
  status?: string | null;
  latitude?: number | null;
  longitude?: number | null;
  altitude?: number | null;
  batteryLevel?: number | null;
  recordedAt?: string | null;
};

type TrendPoint = {
  date: string;
  created: number;
  completed: number;
};

type AlertItem = {
  id: string;
  level: string;
  levelLabel: string;
  message: string;
  timestamp: string;
};

type DeviceSummaryCard = {
  deviceId: number | null;
  title: string;
  name: string;
  serialNumber: string;
  status?: string | null;
  healthStatus?: string | null;
  batteryLevel?: number | null;
  latitude?: number | null;
  longitude?: number | null;
  recordedAt?: string | null;
  lastSeenAt?: string | null;
};

type WeatherInfo = {
  icon: string;
  minTemperature: number;
  maxTemperature: number;
  condition: string;
};

const metrics = ref<OverviewMetrics | null>(null);
const mapPoints = ref<MapPoint[]>([]);
const trendPoints = ref<TrendPoint[]>([]);
const alerts = ref<AlertItem[]>([]);
const deviceCards = ref<DeviceSummaryCard[]>([]);
const weather = ref<WeatherInfo>({
  icon: "--",
  minTemperature: 0,
  maxTemperature: 0,
  condition: "暂无天气"
});
const loading = ref(false);
const error = ref("");
const noticePanelOpen = ref(false);
const userMenuOpen = ref(false);
const overlayRootRef = ref<HTMLElement | null>(null);
let wsClient: WsClient | null = null;

const filters = reactive({
  project: "all",
  area: "all",
  range: "24h"
});

const pilotCount = computed(() => Math.max(0, metrics.value?.pilotTotal ?? 0));
const pilotOnline = computed(() => Math.max(0, metrics.value?.pilotAssigned ?? 0));

const historyDistance = computed(() => Math.max(0, metrics.value?.totalFlightDistanceKm ?? 0));
const historyHours = computed(() => Math.max(0, metrics.value?.totalFlightHours ?? 0));
const noticeCount = computed(() => alerts.value.length || metrics.value?.alertOpen || 0);
const noticeBadgeText = computed(() => (noticeCount.value > 99 ? "99+" : String(noticeCount.value)));
const noticeItems = computed(() => alerts.value.slice(0, 8));
const weatherText = computed(() => `${weather.value.minTemperature}~${weather.value.maxTemperature}℃ ${weather.value.condition}`);

const displayDeviceCards = computed(() => {
  if (deviceCards.value.length === 0) {
    return [
      { title: "设备信息", location: "-", name: "-", sn: "-", status: "离线" }
    ];
  }
  return deviceCards.value.map((item) => ({
    title: item.title,
    location:
      item.latitude != null && item.longitude != null
        ? `${item.latitude.toFixed(4)}, ${item.longitude.toFixed(4)}`
        : "暂无定位",
    name: item.name || "无人机",
    sn: item.serialNumber || "-",
    status: item.recordedAt ? `最近上报 ${formatDate(item.recordedAt)}` : item.healthStatus || item.status || "暂无遥测"
  }));
});

const mapBounds = computed(() => {
  const points = mapPoints.value.filter(
    (point) => point.latitude != null && point.longitude != null
  );
  if (points.length < 2) {
    return null;
  }
  const latitudes = points.map((point) => point.latitude as number);
  const longitudes = points.map((point) => point.longitude as number);
  return {
    minLat: Math.min(...latitudes),
    maxLat: Math.max(...latitudes),
    minLng: Math.min(...longitudes),
    maxLng: Math.max(...longitudes)
  };
});

const markerStyle = (point: MapPoint) => {
  const fallback = { top: "52%", left: "50%" };
  if (point.latitude == null || point.longitude == null) {
    return fallback;
  }

  const bounds = mapBounds.value;
  if (!bounds) {
    return fallback;
  }

  const lngRange = Math.max(bounds.maxLng - bounds.minLng, 0.0001);
  const latRange = Math.max(bounds.maxLat - bounds.minLat, 0.0001);
  const paddingX = 22;
  const paddingY = 18;
  const usableWidth = 100 - paddingX * 2;
  const usableHeight = 100 - paddingY * 2;
  const x = paddingX + ((point.longitude - bounds.minLng) / lngRange) * usableWidth;
  const y = paddingY + (1 - (point.latitude - bounds.minLat) / latRange) * usableHeight;

  const clampedX = Math.min(Math.max(x, paddingX), 100 - paddingX);
  const clampedY = Math.min(Math.max(y, paddingY), 100 - paddingY);
  return {
    left: `${clampedX}%`,
    top: `${clampedY}%`
  };
};

const formatDate = (value?: string | null) => {
  if (!value) {
    return "-";
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return date.toLocaleString();
};

const mapAlertLevel = (level?: string | null) => {
  switch (level) {
    case "critical":
      return { label: "紧急", value: "critical" };
    case "warning":
      return { label: "告警", value: "warning" };
    case "info":
      return { label: "提示", value: "info" };
    default:
      return { label: "提示", value: "info" };
  }
};

const normalizeAlert = (payload: Record<string, unknown>) => {
  const levelInfo = mapAlertLevel(String(payload.level ?? "info"));
  return {
    id: String(payload.id ?? `${Date.now()}-${Math.random()}`),
    level: levelInfo.value,
    levelLabel: levelInfo.label,
    message: String(payload.message ?? "收到新的告警"),
    timestamp: formatDate(String(payload.timestamp ?? new Date().toISOString()))
  } as AlertItem;
};

const loadMetrics = async () => {
  const response = await api.get("/overview/metrics");
  const payload = response.data?.data ?? response.data;
  metrics.value = payload as OverviewMetrics;
};

const loadMapPoints = async () => {
  const response = await api.get("/overview/map", { params: { limit: 200 } });
  const payload = response.data?.data ?? response.data;
  mapPoints.value = Array.isArray(payload) ? payload : [];
};

const loadTrends = async () => {
  const days = filters.range === "7d" ? 7 : filters.range === "30d" ? 30 : 7;
  const response = await api.get("/overview/trends", { params: { days } });
  const payload = response.data?.data ?? response.data;
  trendPoints.value = Array.isArray(payload) ? payload : [];
};

const loadAlerts = async () => {
  try {
    const response = await api.get("/overview/alerts", { params: { limit: 8 } });
    const payload = response.data?.data ?? response.data;
    alerts.value = Array.isArray(payload) ? payload : [];
  } catch {
    alerts.value = [];
  }
};

const loadDeviceCards = async () => {
  const response = await api.get("/overview/device-summary", { params: { limit: 3 } });
  const payload = response.data?.data ?? response.data;
  deviceCards.value = Array.isArray(payload) ? payload : [];
};

const loadWeather = async () => {
  const response = await api.get("/overview/weather");
  const payload = response.data?.data ?? response.data;
  weather.value = {
    icon: String(payload?.icon ?? "--"),
    minTemperature: Number(payload?.minTemperature ?? 0),
    maxTemperature: Number(payload?.maxTemperature ?? 0),
    condition: String(payload?.condition ?? "暂无天气")
  };
};

const refresh = async () => {
  loading.value = true;
  error.value = "";
  try {
    await Promise.all([loadMetrics(), loadMapPoints(), loadTrends(), loadAlerts(), loadDeviceCards(), loadWeather()]);
  } catch {
    error.value = "总览数据加载失败";
  } finally {
    loading.value = false;
  }
};

const closeOverlays = () => {
  noticePanelOpen.value = false;
  userMenuOpen.value = false;
};

const toggleNoticePanel = () => {
  noticePanelOpen.value = !noticePanelOpen.value;
  if (noticePanelOpen.value) {
    userMenuOpen.value = false;
  }
};

const toggleUserMenu = () => {
  userMenuOpen.value = !userMenuOpen.value;
  if (userMenuOpen.value) {
    noticePanelOpen.value = false;
  }
};

const handleGlobalPointerDown = (event: MouseEvent) => {
  const root = overlayRootRef.value;
  const target = event.target;
  if (!root || !(target instanceof Node)) {
    return;
  }
  if (!root.contains(target)) {
    closeOverlays();
  }
};

const goToProfile = async () => {
  closeOverlays();
  await router.push("/profile");
};

const goToChangePassword = async () => {
  closeOverlays();
  await router.push("/profile/change-password");
};

const logout = async () => {
  closeOverlays();
  authStore.clearSession();
  await router.replace("/login");
};

const setupWebSocket = () => {
  const wsUrl = `${resolveWsBaseUrl()}/ws/tasks`;
  wsClient = new WsClient(wsUrl);
  wsClient.on("alert.stream", (payload) => {
    if (!payload || typeof payload !== "object") {
      return;
    }
    const alert = normalizeAlert(payload as Record<string, unknown>);
    alerts.value = [alert, ...alerts.value].slice(0, 20);
  });
  wsClient.on("task.status", () => {
    loadMetrics();
  });
  wsClient.connect();
};

onMounted(async () => {
  updateTime();
  timer = window.setInterval(updateTime, 1000);
  document.addEventListener("mousedown", handleGlobalPointerDown);
  await refresh();
  setupWebSocket();
});

onBeforeUnmount(() => {
  if (timer) {
    window.clearInterval(timer);
  }
  document.removeEventListener("mousedown", handleGlobalPointerDown);
  wsClient?.disconnect();
  wsClient = null;
});
</script>

<style scoped>
.dash {
  min-height: 100vh;
  background: radial-gradient(circle at 20% 20%, rgba(0, 121, 254, 0.22), transparent 45%),
    radial-gradient(circle at 80% 30%, rgba(0, 213, 255, 0.15), transparent 50%),
    linear-gradient(180deg, #0a0f1a 0%, #0a1326 60%, #0b1226 100%);
  color: #e6f0ff;
  position: relative;
  overflow: hidden;
}

.dash__top {
  height: 68px;
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  padding: 0 24px;
  border-bottom: 1px solid rgba(0, 121, 254, 0.2);
  background: linear-gradient(180deg, rgba(10, 18, 32, 0.95), rgba(9, 16, 28, 0.75));
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.4);
  position: relative;
}

.dash__top::before,
.dash__top::after {
  content: "";
  position: absolute;
  width: 120px;
  height: 2px;
  background: linear-gradient(90deg, transparent, rgba(0, 213, 255, 0.8), transparent);
  top: 12px;
}

.dash__top::before {
  left: 120px;
}

.dash__top::after {
  right: 120px;
}

.dash__top-arc {
  position: absolute;
  left: 50%;
  bottom: -18px;
  transform: translateX(-50%);
  width: 520px;
  height: 42px;
  border: 2px solid rgba(0, 213, 255, 0.45);
  border-top: none;
  border-radius: 0 0 120px 120px;
  box-shadow: 0 10px 24px rgba(0, 213, 255, 0.18);
  background: linear-gradient(180deg, rgba(0, 213, 255, 0.25), rgba(0, 213, 255, 0.02));
  pointer-events: none;
}

.dash__top-arc::before,
.dash__top-arc::after {
  content: "";
  position: absolute;
  top: 8px;
  width: 34px;
  height: 6px;
  background: linear-gradient(90deg, transparent, rgba(0, 213, 255, 0.85), transparent);
}

.dash__top-arc::before {
  left: 130px;
}

.dash__top-arc::after {
  right: 130px;
}


.dash__time,
.dash__meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  color: #b5c6e0;
}

.dash__meta-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  border: 1px solid rgba(0, 213, 255, 0.4);
  margin-right: 6px;
  font-size: 12px;
  background: rgba(0, 213, 255, 0.12);
}

.dash__meta-notice {
  width: 26px;
  height: 26px;
  border-radius: 6px;
  border: 1px solid rgba(0, 121, 254, 0.35);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: rgba(6, 14, 24, 0.8);
  position: relative;
  cursor: pointer;
  transition: all 0.2s ease;
}

.dash__meta-notice:hover,
.dash__meta-notice:focus-visible,
.dash__user:hover,
.dash__user:focus-visible,
.dash__overlay-close:hover,
.dash__overlay-close:focus-visible,
.dash__user-menu-item:hover,
.dash__user-menu-item:focus-visible {
  outline: none;
  border-color: rgba(0, 213, 255, 0.7);
  box-shadow: 0 0 14px rgba(0, 213, 255, 0.2);
}

.dash__meta-notice::before {
  content: "🔔";
  font-size: 14px;
  opacity: 0.7;
}

.dash__clock-icon {
  font-size: 14px;
  color: #00d5ff;
}

.dash__dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #00d5ff;
  box-shadow: 0 0 10px rgba(0, 213, 255, 0.9);
}

.dash__title {
  display: flex;
  align-items: center;
  gap: 18px;
  color: #ffffff;
}

.dash__title h1 {
  font-size: 22px;
  margin: 0;
  letter-spacing: 2px;
  text-shadow: 0 0 16px rgba(0, 213, 255, 0.35);
  background: linear-gradient(180deg, #ffffff 0%, #bfe8ff 60%, #6bc5ff 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.dash__title-line {
  width: 80px;
  height: 2px;
  background: linear-gradient(90deg, transparent, #00d5ff, transparent);
  position: relative;
}

.dash__title-line:first-of-type::after {
  content: "";
  position: absolute;
  right: -8px;
  top: -2px;
  width: 10px;
  height: 6px;
  border-top: 2px solid rgba(0, 213, 255, 0.8);
  border-right: 2px solid rgba(0, 213, 255, 0.8);
  transform: skewX(-20deg);
}

.dash__title-line:last-of-type::before {
  content: "";
  position: absolute;
  left: -8px;
  top: -2px;
  width: 10px;
  height: 6px;
  border-top: 2px solid rgba(0, 213, 255, 0.8);
  border-left: 2px solid rgba(0, 213, 255, 0.8);
  transform: skewX(20deg);
}

.dash__user {
  padding: 6px 12px;
  border-radius: 999px;
  background: rgba(0, 121, 254, 0.2);
  color: #ffffff;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: 1px solid rgba(0, 213, 255, 0.35);
  cursor: pointer;
  transition: all 0.2s ease;
}

.dash__meta-entry {
  position: relative;
}

.dash__notice-panel,
.dash__user-menu {
  position: absolute;
  top: calc(100% + 12px);
  right: 0;
  z-index: 30;
  border-radius: 14px;
  border: 1px solid rgba(0, 213, 255, 0.28);
  background: linear-gradient(180deg, rgba(10, 18, 32, 0.98), rgba(7, 14, 24, 0.98));
  box-shadow: 0 18px 32px rgba(0, 0, 0, 0.38), inset 0 0 18px rgba(0, 121, 254, 0.08);
}

.dash__notice-panel {
  width: 340px;
  padding: 14px;
}

.dash__overlay-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.dash__overlay-title {
  font-size: 14px;
  font-weight: 700;
  color: #ffffff;
}

.dash__overlay-subtitle {
  margin-top: 4px;
  font-size: 11px;
  color: #8ea6c4;
}

.dash__overlay-close {
  border: 1px solid rgba(0, 213, 255, 0.25);
  background: rgba(0, 121, 254, 0.12);
  color: #d7ebff;
  border-radius: 999px;
  padding: 4px 10px;
  cursor: pointer;
}

.dash__notice-empty {
  border-radius: 12px;
  padding: 18px 14px;
  background: rgba(9, 16, 28, 0.72);
  color: #9fb6d4;
  font-size: 12px;
  text-align: center;
}

.dash__notice-list {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  gap: 10px;
}

.dash__notice-item {
  padding: 10px 12px;
  border-radius: 12px;
  background: rgba(8, 15, 26, 0.72);
  border: 1px solid rgba(0, 121, 254, 0.18);
}

.dash__notice-topline {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.dash__notice-level {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 48px;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 10px;
  font-weight: 700;
}

.dash__notice-level.is-critical {
  background: rgba(255, 95, 95, 0.18);
  color: #ff8f8f;
  border: 1px solid rgba(255, 95, 95, 0.35);
}

.dash__notice-level.is-warning {
  background: rgba(255, 177, 74, 0.18);
  color: #ffd291;
  border: 1px solid rgba(255, 177, 74, 0.35);
}

.dash__notice-level.is-info {
  background: rgba(0, 213, 255, 0.16);
  color: #8fe9ff;
  border: 1px solid rgba(0, 213, 255, 0.28);
}

.dash__notice-time {
  font-size: 11px;
  color: #88a3c2;
}

.dash__notice-message {
  font-size: 12px;
  line-height: 1.5;
  color: #d8e7fb;
}

.dash__user-menu {
  width: 180px;
  padding: 8px;
  display: grid;
  gap: 6px;
}

.dash__user-menu-item {
  border: 1px solid rgba(0, 121, 254, 0.18);
  background: rgba(10, 18, 32, 0.8);
  color: #e6f0ff;
  border-radius: 10px;
  padding: 10px 12px;
  text-align: left;
  cursor: pointer;
  transition: all 0.2s ease;
}

.dash__user-menu-item--danger {
  color: #ff9d9d;
  border-color: rgba(255, 95, 95, 0.22);
}

.dash__user-icon {
  font-size: 12px;
  opacity: 0.8;
}

.dash__meta-weather {
  color: #c8d6f0;
}

.dash__meta-badge {
  min-width: 16px;
  height: 16px;
  border-radius: 999px;
  background: #ff4d4f;
  color: #ffffff;
  font-size: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 0 8px rgba(255, 77, 79, 0.6);
  position: absolute;
  top: -6px;
  right: -6px;
}

.dash__nav {
  position: absolute;
  top: 84px;
  left: 14px;
  display: grid;
  gap: 6px;
  width: 58px;
  padding: 6px 4px;
  border-radius: 14px;
  background: rgba(7, 13, 24, 0.6);
  border: 1px solid rgba(0, 121, 254, 0.2);
  box-shadow: inset 0 0 16px rgba(0, 121, 254, 0.12);
}

.dash__nav::before {
  content: "";
  position: absolute;
  right: -6px;
  top: 12px;
  bottom: 12px;
  width: 2px;
  border-radius: 2px;
  background: linear-gradient(180deg, transparent, rgba(0, 213, 255, 0.5), transparent);
  opacity: 0.8;
}

.dash__nav-item {
  display: grid;
  place-items: center;
  gap: 4px;
  padding: 8px 4px;
  border-radius: 10px;
  background: rgba(11, 20, 36, 0.85);
  border: 1px solid rgba(0, 121, 254, 0.28);
  color: #9ad1ff;
  font-size: 10px;
  text-align: center;
  position: relative;
}

.dash__nav-icon {
  width: 22px;
  height: 22px;
  border-radius: 6px;
  background: rgba(0, 121, 254, 0.25);
  border: 1px solid rgba(0, 213, 255, 0.5);
  box-shadow: inset 0 0 8px rgba(0, 213, 255, 0.35);
  display: grid;
  place-items: center;
  font-size: 14px;
  color: #9ad1ff;
}

.dash__nav-item.is-active {
  background: rgba(0, 121, 254, 0.35);
  color: #ffffff;
  border-color: rgba(0, 213, 255, 0.7);
  box-shadow: 0 0 16px rgba(0, 213, 255, 0.35);
}

.dash__main {
  display: grid;
  grid-template-columns: 320px 1fr 300px;
  gap: 18px;
  padding: 24px 26px 32px 96px;
  align-items: start;
}

.dash__left,
.dash__right {
  display: grid;
  gap: 16px;
  align-content: start;
}

.panel {
  background: rgba(13, 23, 40, 0.75);
  border: 1px solid rgba(0, 121, 254, 0.25);
  border-radius: 14px;
  padding: 14px 16px;
  color: #e6f0ff;
  position: relative;
}

.panel--left {
  background: rgba(12, 20, 34, 0.78);
}

.panel--right {
  background: rgba(10, 18, 32, 0.78);
}

.panel--glow {
  box-shadow: inset 0 0 20px rgba(0, 121, 254, 0.15);
}

.panel__title {
  font-size: 13px;
  margin-bottom: 12px;
  padding-left: 10px;
  position: relative;
}

.panel__title::before {
  content: "";
  position: absolute;
  left: 0;
  top: 4px;
  width: 6px;
  height: 6px;
  background: #00d5ff;
  border-radius: 2px;
}

.panel__title::after {
  content: "";
  position: absolute;
  left: 14px;
  top: 7px;
  height: 2px;
  width: 72px;
  background: linear-gradient(90deg, rgba(0, 213, 255, 0.75), transparent);
}

.panel::after {
  content: "";
  position: absolute;
  right: 10px;
  top: 10px;
  width: 36px;
  height: 4px;
  background: linear-gradient(90deg, transparent, rgba(0, 121, 254, 0.9), transparent);
  opacity: 0.6;
}

.panel--right::before,
.panel--left::before {
  content: "";
  position: absolute;
  left: 12px;
  bottom: 10px;
  width: 18px;
  height: 18px;
  border-left: 2px solid rgba(0, 213, 255, 0.6);
  border-bottom: 2px solid rgba(0, 213, 255, 0.6);
  border-radius: 0 0 0 6px;
  opacity: 0.7;
}

.panel--right::after {
  right: 12px;
}

.stat {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 12px 12px;
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(0, 121, 254, 0.45), rgba(0, 121, 254, 0.18));
}

.stat--primary {
  background: linear-gradient(135deg, rgba(96, 189, 255, 0.75), rgba(66, 140, 230, 0.25));
  border: 1px solid rgba(96, 189, 255, 0.35);
  box-shadow: inset 0 0 16px rgba(96, 189, 255, 0.3);
}

.stat--secondary {
  background: linear-gradient(135deg, rgba(155, 132, 255, 0.65), rgba(110, 88, 220, 0.2));
  border: 1px solid rgba(155, 132, 255, 0.35);
  box-shadow: inset 0 0 16px rgba(155, 132, 255, 0.3);
}

.stat--mini {
  margin-bottom: 10px;
  background: rgba(11, 21, 36, 0.75);
  border: 1px solid rgba(0, 121, 254, 0.2);
}

.stat--right {
  position: relative;
  padding-right: 48px;
}

.stat--right::after {
  content: "";
  position: absolute;
  right: 12px;
  top: 50%;
  width: 2px;
  height: 24px;
  background: linear-gradient(180deg, rgba(0, 213, 255, 0.7), transparent);
  transform: translateY(-50%);
}

.stat__icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.18);
  display: grid;
  place-items: center;
  font-size: 20px;
  color: #ffffff;
  box-shadow: inset 0 0 10px rgba(255, 255, 255, 0.4);
}

.stat--mini .stat__icon {
  width: 36px;
  height: 36px;
  border-radius: 10px;
  font-size: 18px;
}

.stat__label {
  font-size: 12px;
  color: #b5c6e0;
}

.stat__value {
  font-size: 24px;
  font-weight: 700;
}

.stat__value span {
  font-size: 12px;
  margin-left: 6px;
  color: #9ad1ff;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  margin-top: 12px;
}

.stat-card {
  background: rgba(0, 0, 0, 0.22);
  border-radius: 12px;
  padding: 10px 12px;
  border: 1px solid rgba(0, 121, 254, 0.2);
  position: relative;
}

.stat-card--mint {
  background: rgba(0, 213, 128, 0.18);
  border-color: rgba(0, 213, 128, 0.35);
}

.stat-card::after {
  content: "";
  position: absolute;
  right: 10px;
  top: 10px;
  width: 22px;
  height: 2px;
  background: linear-gradient(90deg, rgba(0, 213, 255, 0.7), transparent);
  opacity: 0.7;
}

.stat-card__label {
  font-size: 12px;
  color: #b5c6e0;
  margin-bottom: 4px;
}

.stat-card__value {
  font-size: 18px;
  font-weight: 700;
}

.stat-card__value span {
  font-size: 11px;
  margin-left: 4px;
  color: #9ad1ff;
}

.panel--legend ul {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  gap: 6px;
  font-size: 12px;
  color: #b5c6e0;
}

.panel--legend li {
  display: flex;
  align-items: center;
  gap: 8px;
}

.legend {
  display: inline-block;
  width: 12px;
  height: 12px;
  margin-right: 6px;
  border-radius: 3px;
  border: 1px solid rgba(255, 255, 255, 0.5);
  box-shadow: inset 0 0 6px rgba(255, 255, 255, 0.45);
  position: relative;
}

.legend::after {
  content: "";
  position: absolute;
  left: 14px;
  top: 5px;
  width: 22px;
  height: 2px;
  background: linear-gradient(90deg, currentColor, transparent);
  opacity: 0.7;
}

.legend--blue { background: #4cc2ff; }
.legend--orange { background: #ffb14a; }
.legend--green { background: #27e1a2; }
.legend--red { background: #ff5f5f; }

.map {
  position: relative;
  height: calc(100vh - 160px);
  border-radius: 18px;
  overflow: hidden;
  border: 1px solid rgba(0, 121, 254, 0.3);
  box-shadow: 0 0 30px rgba(0, 0, 0, 0.45);
  background: rgba(0, 0, 0, 0.2);
}

.map::before {
  content: "";
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(0, 213, 255, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0, 213, 255, 0.06) 1px, transparent 1px);
  background-size: 50px 50px;
  opacity: 0.35;
  pointer-events: none;
  z-index: 1;
}

.map::after {
  content: "";
  position: absolute;
  inset: 0;
  box-shadow: inset 0 0 90px rgba(0, 0, 0, 0.55);
  pointer-events: none;
  z-index: 2;
}

.map__bg {
  position: absolute;
  inset: 0;
  z-index: 0;
  background:
    linear-gradient(0deg, rgba(7, 12, 24, 0.45), rgba(7, 12, 24, 0.45)),
    url("@/assets/prototype/dashboard/dashboard-map.png");
  background-size: cover;
  background-position: center;
  filter: brightness(0.9) saturate(1.1);
}

.map__marker {
  position: absolute;
  transform: translate(-50%, -50%);
  z-index: 3;
}

.map__marker-dot {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: rgba(255, 153, 0, 0.9);
  box-shadow: 0 0 16px rgba(255, 153, 0, 0.8);
  display: block;
  border: 2px solid rgba(255, 255, 255, 0.7);
}

.map__marker:nth-child(2) .map__marker-dot {
  background: rgba(64, 180, 255, 0.9);
  box-shadow: 0 0 16px rgba(64, 180, 255, 0.9);
}

.map__marker:nth-child(3) .map__marker-dot {
  background: rgba(72, 227, 170, 0.9);
  box-shadow: 0 0 16px rgba(72, 227, 170, 0.9);
}

.map__marker:nth-child(4) .map__marker-dot {
  background: rgba(255, 99, 132, 0.9);
  box-shadow: 0 0 16px rgba(255, 99, 132, 0.9);
}

.info-card {
  padding: 10px 12px 12px;
  border-radius: 12px;
  background: rgba(8, 14, 26, 0.6);
  border: 1px solid rgba(0, 121, 254, 0.2);
  margin-bottom: 10px;
  position: relative;
}

.info-card::before {
  content: "";
  position: absolute;
  left: 10px;
  top: 10px;
  width: 6px;
  height: 6px;
  border-radius: 2px;
  background: rgba(0, 213, 255, 0.8);
  box-shadow: 0 0 6px rgba(0, 213, 255, 0.6);
}

.info-card::after {
  content: "";
  position: absolute;
  right: 12px;
  bottom: 10px;
  width: 28px;
  height: 2px;
  background: linear-gradient(90deg, rgba(0, 213, 255, 0.7), transparent);
  opacity: 0.6;
}

.info-card__title {
  font-size: 12px;
  margin-bottom: 6px;
}

.info-card__row {
  font-size: 11px;
  color: #b5c6e0;
  line-height: 1.6;
}

.info-card__chip {
  position: absolute;
  right: 10px;
  top: 12px;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  background: rgba(255, 77, 79, 0.2);
  color: #ff6b6b;
  border: 1px solid rgba(255, 77, 79, 0.6);
}

.info-card__icon {
  position: absolute;
  right: 12px;
  bottom: 10px;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: rgba(0, 121, 254, 0.2);
  border: 1px solid rgba(0, 213, 255, 0.45);
  box-shadow: inset 0 0 10px rgba(0, 213, 255, 0.35);
  display: grid;
  place-items: center;
  color: #e6f0ff;
}

.history-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.history-item {
  padding: 10px;
  border-radius: 12px;
  background: rgba(0, 0, 0, 0.35);
  border: 1px solid rgba(0, 121, 254, 0.18);
  position: relative;
  overflow: hidden;
}

.history-icon {
  position: absolute;
  right: 10px;
  bottom: 10px;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(0, 121, 254, 0.2);
  border: 1px solid rgba(0, 213, 255, 0.4);
  display: grid;
  place-items: center;
  font-size: 14px;
  color: #e6f0ff;
  box-shadow: inset 0 0 10px rgba(0, 213, 255, 0.3);
}

.history-item::after {
  content: "";
  position: absolute;
  right: -8px;
  top: -8px;
  width: 38px;
  height: 38px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(0, 213, 255, 0.2), transparent 70%);
  opacity: 0.7;
}

.history-label {
  font-size: 11px;
  color: #b5c6e0;
  margin-bottom: 6px;
}

.history-value {
  font-size: 16px;
  font-weight: 700;
}

.history-value span {
  font-size: 11px;
  margin-left: 4px;
  color: #9ad1ff;
}

@media (max-width: 1200px) {
  .dash__main {
    grid-template-columns: 260px 1fr;
  }

  .dash__right {
    grid-column: 1 / -1;
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
    gap: 16px;
  }

  .map {
    height: 520px;
  }
}

@media (max-width: 900px) {
  .dash__nav {
    position: static;
    width: auto;
    display: flex;
    flex-wrap: wrap;
    padding: 12px 24px;
  }

  .dash__main {
    padding: 16px 16px 32px;
    grid-template-columns: 1fr;
  }

  .map {
    height: 420px;
  }
}
</style>
