<template>
  <div class="task-monitor-page">
    <div class="back-link">
      <button class="btn btn--ghost btn--sm" @click="goBack">← 返回任务列表</button>
    </div>

    <section class="panel status-bar" v-if="task">
      <div class="status-info">
        <h2 class="task-title">任务 #{{ task.id }} · {{ task.name }}</h2>
        <StatusBadge :text="statusLabel(task.status)" :tone="statusTone(task.status)" />
        <span class="muted-text">进度: {{ progressValue }}%</span>
        <span v-if="telemetryWarning" class="warning-chip">{{ telemetryWarning }}</span>
      </div>
      <div class="status-actions">
        <button class="btn btn--primary" v-if="task.status === 'CREATED' && canManageTask" @click="startTask">启动</button>
        <button class="btn btn--ghost" v-if="task.status === 'RUNNING' && canManageTask" @click="sendControl('pause')">暂停</button>
        <button class="btn btn--ghost" v-if="task.status === 'RUNNING' && canManageTask" @click="sendControl('resume')">继续</button>
        <button class="btn btn--danger" v-if="['RUNNING', 'SUSPENDED'].includes(task.status) && canManageTask" @click="sendControl('return')">返航</button>
      </div>
    </section>

    <section v-if="controlError" class="panel error-banner">
      <strong>操作失败</strong>
      <span>{{ controlError }}</span>
    </section>

    <div class="monitor-grid">
      <section class="video-section panel">
        <div class="panel__header">
          <h3>实时画面</h3>
          <div class="layout-toggle">
            <button class="btn btn--ghost btn--xs" @click="layout = 1" :class="{ active: layout === 1 }">单</button>
            <button class="btn btn--ghost btn--xs" @click="layout = 4" :class="{ active: layout === 4 }">四</button>
          </div>
        </div>

        <div class="video-container" :class="`layout-${layout}`">
          <article v-for="slot in videoSlots" :key="slot.id" class="video-slot" :class="`video-slot--${slot.tone}`">
            <div class="video-slot__head">
              <span class="video-slot__label">{{ slot.title }}</span>
              <span class="video-slot__status">{{ slot.badge }}</span>
            </div>

            <div class="video-slot__body">
              <div class="video-slot__eyebrow">{{ slot.eyebrow }}</div>
              <strong class="video-slot__headline">{{ slot.headline }}</strong>
              <p class="video-slot__desc">{{ slot.description }}</p>
              <div class="video-slot__player" v-if="slot.url">
                <video :src="slot.url" controls muted playsinline @error="handleVideoError(slot.id)"></video>
                <div v-if="failedVideoSlots[slot.id]" class="video-slot__fallback">
                  <span>视频流暂不可用</span>
                  <small>请检查流地址、编码格式或服务端推流状态</small>
                </div>
              </div>
            </div>

            <div class="video-slot__foot">
              <span>{{ slot.footerLeft }}</span>
              <span v-if="slot.url" class="video-slot__link">
                <a :href="slot.url" target="_blank" rel="noopener">打开视频流</a>
              </span>
              <span v-else>{{ slot.footerRight }}</span>
            </div>
          </article>
        </div>
      </section>

      <section class="map-section panel">
        <div class="panel__header">
          <h3>实时态势</h3>
          <div class="telemetry-compact" v-if="latestTelemetry">
            <span>高度 {{ formatNumber(latestTelemetry.altitude, 1) }} m</span>
            <span>电量 {{ formatPercent(latestTelemetry.batteryLevel) }}</span>
          </div>
        </div>

        <div class="track-panel" :class="{ 'is-empty': !latestTelemetry }">
          <template v-if="latestTelemetry">
            <div class="track-panel__hero">
              <div>
                <div class="track-panel__eyebrow">最新遥测</div>
                <div class="track-panel__coords">{{ coordinateText }}</div>
                <div class="track-panel__time">{{ telemetryTimeText }}</div>
              </div>
              <div class="track-progress">
                <span>任务进度</span>
                <strong>{{ progressValue }}%</strong>
              </div>
            </div>

            <div class="track-bars">
              <div class="track-bar-card">
                <div class="track-bar-card__label">电量</div>
                <div class="track-bar-card__value">{{ formatPercent(latestTelemetry.batteryLevel) }}</div>
                <div class="track-bar">
                  <span class="track-bar__fill track-bar__fill--battery" :style="{ width: `${batteryWidth}%` }"></span>
                </div>
              </div>
              <div class="track-bar-card">
                <div class="track-bar-card__label">高度</div>
                <div class="track-bar-card__value">{{ formatNumber(latestTelemetry.altitude, 1) }} m</div>
                <div class="track-bar">
                  <span class="track-bar__fill track-bar__fill--altitude" :style="{ width: `${altitudeWidth}%` }"></span>
                </div>
              </div>
            </div>

            <div class="track-grid">
              <div class="track-metric">
                <span class="track-metric__label">任务状态</span>
                <strong>{{ statusLabel(task?.status) }}</strong>
              </div>
              <div class="track-metric">
                <span class="track-metric__label">设备编号</span>
                <strong>{{ task?.deviceId ?? '-' }}</strong>
              </div>
              <div class="track-metric">
                <span class="track-metric__label">计划编号</span>
                <strong>{{ task?.planId ?? '-' }}</strong>
              </div>
              <div class="track-metric">
                <span class="track-metric__label">定位状态</span>
                <strong>{{ locationStatus }}</strong>
              </div>
            </div>

            <div class="track-axis">
              <div class="track-axis__line"></div>
              <div class="track-axis__points">
                <div class="track-axis__point track-axis__point--start">
                  <span class="track-axis__dot"></span>
                  <span>起飞</span>
                </div>
                <div class="track-axis__point track-axis__point--current" :style="{ left: `${progressValue}%` }">
                  <span class="track-axis__dot"></span>
                  <span>当前位置</span>
                </div>
                <div class="track-axis__point track-axis__point--end">
                  <span class="track-axis__dot"></span>
                  <span>返航</span>
                </div>
              </div>
            </div>

            <section class="route-overlay-card">
              <div class="route-overlay-card__header">
                <h4>轨迹与航线叠加</h4>
                <span>{{ overlaySummary }}</span>
              </div>
              <div class="route-overlay-card__canvas" v-if="overlaySegments.route || overlaySegments.track">
                <svg viewBox="0 0 300 180" preserveAspectRatio="none">
                  <polyline
                    v-if="overlaySegments.route"
                    :points="overlaySegments.route"
                    class="overlay-line overlay-line--route"
                  />
                  <polyline
                    v-if="overlaySegments.track"
                    :points="overlaySegments.track"
                    class="overlay-line overlay-line--track"
                  />
                </svg>
                <div class="route-overlay-card__legend">
                  <span><i class="legend-dot legend-dot--route"></i> 规划航线</span>
                  <span><i class="legend-dot legend-dot--track"></i> 实时轨迹</span>
                </div>
              </div>
              <div v-else class="route-overlay-card__empty">暂无可叠加的轨迹点数据</div>
            </section>
          </template>

          <StateEmpty
            v-else
            title="等待遥测接入"
            description="当前任务尚未收到实时位置与飞行数据，接入后将在此展示任务态势。"
          />
        </div>
      </section>
    </div>

    <div class="bottom-grid">
      <div class="bottom-left">
        <section class="panel event-panel">
          <div class="panel__header"><h3>事件日志</h3></div>
          <div class="event-list">
            <div v-for="alert in alerts" :key="alert.id" class="event-item" :class="alert.level">
              <span class="time">{{ new Date(alert.timestamp).toLocaleTimeString() }}</span>
              <span class="msg">{{ alert.message }}</span>
            </div>
            <div v-if="alerts.length === 0" class="muted-text center">暂无事件</div>
          </div>
        </section>

        <section class="panel command-panel">
          <div class="panel__header"><h3>指令回执</h3></div>
          <div class="command-list">
            <div v-for="item in commandFeed" :key="item.id" class="command-item">
              <span class="command-item__time">{{ item.time }}</span>
              <span class="command-item__type">{{ item.command }}</span>
              <span class="command-item__status" :class="`command-item__status--${item.statusTone}`">
                {{ item.statusText }}
              </span>
            </div>
            <div v-if="commandFeed.length === 0" class="muted-text center">暂无指令回执</div>
          </div>
        </section>
      </div>

      <section class="panel control-panel">
        <div class="panel__header"><h3>云台控制</h3></div>
        <div class="control-grid">
          <button class="btn btn--ghost" v-if="canManageTask" @click="sendControl('gimbal.up')">上扬</button>
          <button class="btn btn--ghost" v-if="canManageTask" @click="sendControl('gimbal.down')">下俯</button>
          <button class="btn btn--ghost" v-if="canManageTask" @click="sendControl('camera.shot')">拍照</button>
          <button class="btn btn--ghost" v-if="canManageTask" @click="sendControl('camera.record')">录像</button>
          <div v-if="!canManageTask" class="muted-text center">当前账号无任务控制权限</div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { storeToRefs } from "pinia";
import api, { normalizeApiErrorMessage } from "@/services/api";
import { useAuthStore } from "@/stores/auth";
import StateEmpty from "@/components/StateEmpty.vue";
import StatusBadge from "@/components/StatusBadge.vue";
import { resolveWsBaseUrl, WsClient } from "@/services/ws";
import type { CommandAudit, Plan, Route, StreamInfo, Task, TaskSummary, TaskTrack, Telemetry, Waypoint } from "@/types/mission";

type AlertItem = {
  id: number;
  level: string;
  message: string;
  timestamp: number;
};

type VideoSlot = {
  id: string;
  title: string;
  badge: string;
  eyebrow: string;
  headline: string;
  description: string;
  footerLeft: string;
  footerRight: string;
  url?: string | null;
  protocol?: string | null;
  tone: "live" | "warm" | "idle";
};

type CommandResult = {
  id: string;
  command: string;
  status: string;
  timestamp: string;
};

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const { permissions } = storeToRefs(authStore);
const taskId = Number(route.params.id);

const task = ref<Task | null>(null);
const plan = ref<Plan | null>(null);
const routeDetail = ref<Route | null>(null);
const routeWaypoints = ref<Waypoint[]>([]);
const taskTrack = ref<TaskTrack | null>(null);
const summary = ref<TaskSummary | null>(null);
const latestTelemetry = ref<Telemetry | null>(null);
const streams = ref<StreamInfo[]>([]);
const alerts = ref<AlertItem[]>([]);
const commandAudits = ref<CommandAudit[]>([]);
const commandResults = ref<CommandResult[]>([]);
const failedVideoSlots = ref<Record<string, boolean>>({});
const controlError = ref("");
const layout = ref(4);
let wsClient: WsClient | null = null;
const canManageTask = computed(() => permissions.value.includes("task.manage"));

const progressValue = computed(() => clamp(summary.value?.progress ?? 0, 0, 100));
const batteryWidth = computed(() => clamp(latestTelemetry.value?.batteryLevel ?? 0, 0, 100));
const altitudeWidth = computed(() => clamp(((latestTelemetry.value?.altitude ?? 0) / 120) * 100, 0, 100));
const coordinateText = computed(() => {
  if (!latestTelemetry.value) {
    return "--, --";
  }
  return `${formatNumber(latestTelemetry.value.latitude, 6)}, ${formatNumber(latestTelemetry.value.longitude, 6)}`;
});
const telemetryTimeText = computed(() => {
  const value = latestTelemetry.value?.recordedAt;
  if (!value) {
    return "等待实时回传";
  }
  return `更新时间 ${new Date(value).toLocaleString()}`;
});
const locationStatus = computed(() => {
  if (!latestTelemetry.value?.latitude || !latestTelemetry.value?.longitude) {
    return "待定位";
  }
  return "已锁定";
});
const telemetryWarning = computed(() => {
  const recordedAt = latestTelemetry.value?.recordedAt;
  if (!recordedAt) {
    return "遥测未接入";
  }
  const ageMs = Date.now() - new Date(recordedAt).getTime();
  if (ageMs > 60_000) {
    return "遥测数据超过 60 秒未更新";
  }
  return "";
});
const overlaySegments = computed(() => {
  const routePoints = routeWaypoints.value
    .map((point) => ({ latitude: point.latitude, longitude: point.longitude }))
    .filter((point) => point.latitude != null && point.longitude != null);
  const trackPoints = (taskTrack.value?.points ?? [])
    .map((point) => ({ latitude: point.latitude, longitude: point.longitude }))
    .filter((point) => point.latitude != null && point.longitude != null);
  const allPoints = [...routePoints, ...trackPoints];
  if (allPoints.length < 2) {
    return { route: "", track: "" };
  }
  const latitudes = allPoints.map((point) => Number(point.latitude));
  const longitudes = allPoints.map((point) => Number(point.longitude));
  const minLat = Math.min(...latitudes);
  const maxLat = Math.max(...latitudes);
  const minLng = Math.min(...longitudes);
  const maxLng = Math.max(...longitudes);
  const width = maxLng - minLng || 1;
  const height = maxLat - minLat || 1;
  const normalize = (points: Array<{ latitude: number; longitude: number }>) => points
    .map((point) => {
      const x = ((point.longitude - minLng) / width) * 280 + 10;
      const y = 170 - ((point.latitude - minLat) / height) * 150;
      return `${x.toFixed(1)},${y.toFixed(1)}`;
    })
    .join(" ");
  return {
    route: routePoints.length >= 2 ? normalize(routePoints as Array<{ latitude: number; longitude: number }>) : "",
    track: trackPoints.length >= 2 ? normalize(trackPoints as Array<{ latitude: number; longitude: number }>) : ""
  };
});
const overlaySummary = computed(() => `航线 ${routeWaypoints.value.length} 点 / 轨迹 ${(taskTrack.value?.points ?? []).length} 点`);

const videoSlots = computed<VideoSlot[]>(() => {
  return Array.from({ length: layout.value }, (_, index) => buildVideoSlot(index + 1));
});

const commandFeed = computed(() => {
  const results = commandResults.value.map((item) => ({
    id: `result-${item.id}`,
    command: item.command,
    status: item.status,
    timestamp: item.timestamp
  }));
  const audits = commandAudits.value.map((item) => ({
    id: `audit-${item.id}`,
    command: item.command,
    status: item.status ?? "ACCEPTED",
    timestamp: item.timestamp ?? new Date().toISOString()
  }));
  const merged = [...results, ...audits];
  merged.sort((a, b) => new Date(b.timestamp).getTime() - new Date(a.timestamp).getTime());
  return merged.slice(0, 8).map((item) => {
    const normalized = normalizeCommandStatus(item.status);
    return {
      id: item.id,
      command: item.command,
      time: formatTime(item.timestamp),
      statusText: normalized.text,
      statusTone: normalized.tone
    };
  });
});

const loadTask = async () => {
  try {
    const { data } = await api.get(`/tasks/${taskId}`);
    task.value = data.data ?? data;
    await loadPlanAndRoute();
  } catch {
    task.value = null;
  }
};

const loadPlanAndRoute = async () => {
  if (!task.value?.planId) {
    plan.value = null;
    routeDetail.value = null;
    routeWaypoints.value = [];
    return;
  }
  try {
    const { data } = await api.get(`/plans/${task.value.planId}`);
    plan.value = data.data ?? data;
  } catch {
    plan.value = null;
  }
  if (!plan.value?.routeId) {
    route.value = null;
    routeWaypoints.value = [];
    return;
  }
  try {
    const [routeResp, waypointResp] = await Promise.all([
      api.get(`/routes/${plan.value.routeId}`),
      api.get(`/routes/${plan.value.routeId}/waypoints`)
    ]);
    routeDetail.value = routeResp.data.data ?? routeResp.data;
    routeWaypoints.value = waypointResp.data.data ?? waypointResp.data ?? [];
  } catch {
    routeDetail.value = null;
    routeWaypoints.value = [];
  }
};

const loadSummary = async () => {
  try {
    const { data } = await api.get(`/tasks/${taskId}/summary`);
    summary.value = data.data ?? data;
  } catch {
    summary.value = null;
  }
};

const loadStreams = async () => {
  try {
    const { data } = await api.get(`/tasks/${taskId}/streams`);
    streams.value = data.data ?? data ?? [];
  } catch {
    streams.value = [];
  }
};

const loadCommandAudits = async () => {
  try {
    const { data } = await api.get(`/tasks/${taskId}/commands`);
    commandAudits.value = data.data ?? data ?? [];
  } catch {
    commandAudits.value = [];
  }
};

const loadTrack = async () => {
  try {
    const { data } = await api.get(`/tasks/${taskId}/track`);
    taskTrack.value = data.data ?? data;
  } catch {
    taskTrack.value = null;
  }
};

const startTask = async () => {
  await api.post(`/tasks/${taskId}/start`);
  await loadTask();
};

const sendControl = async (cmd: string) => {
  controlError.value = "";
  try {
    await api.post(`/tasks/${taskId}/control`, { command: cmd });
  } catch (error: any) {
    controlError.value = normalizeApiErrorMessage(
      error?.response?.data?.message || error?.message,
      "指令下发失败，请稍后重试"
    );
  }
};

const handleVideoError = (slotId: string) => {
  failedVideoSlots.value = {
    ...failedVideoSlots.value,
    [slotId]: true
  };
};

const goBack = () => router.push({ name: "TaskList" });

const setupWs = () => {
  const url = `${resolveWsBaseUrl()}/ws/tasks`;
  wsClient = new WsClient(url);

  wsClient.on("task.status", (payload: any) => {
    if (payload?.id === taskId) {
      task.value = { ...task.value, ...payload } as Task;
      loadSummary();
    }
  });

  wsClient.on("telemetry.latest", (payload: any) => {
    if (payload?.taskId === taskId) {
      latestTelemetry.value = payload;
    }
  });

  wsClient.on("alert.stream", (payload: any) => {
    if (Number(payload?.taskId) === taskId) {
      alerts.value.unshift({
        id: Date.now(),
        level: payload.level || "info",
        message: payload.message,
        timestamp: Date.now()
      });
      if (alerts.value.length > 50) {
        alerts.value.pop();
      }
    }
  });

  wsClient.on("command.result", (payload: any) => {
    if (payload?.taskId && Number(payload.taskId) !== taskId) {
      return;
    }
    const result: CommandResult = {
      id: String(payload?.commandId ?? Date.now()),
      command: payload?.commandType ?? payload?.command ?? "unknown",
      status: payload?.status ?? "UNKNOWN",
      timestamp: payload?.timestamp ?? new Date().toISOString()
    };
    commandResults.value.unshift(result);
    if (commandResults.value.length > 50) {
      commandResults.value.pop();
    }
  });

  wsClient.connect();
};

const buildVideoSlot = (index: number): VideoSlot => {
  const status = task.value?.status;
  const isPrimary = index === 1;
  const hasTelemetry = Boolean(latestTelemetry.value);
  const stream = streams.value[index - 1];
  const streamUrl = stream?.url ?? null;

  if (streamUrl) {
    return {
      id: `slot-${index}`,
      title: stream?.type ? `通道 ${index} · ${stream.type}` : `通道 ${index}`,
      badge: stream?.status ?? "在线",
      eyebrow: task.value?.name ?? "当前任务",
      headline: stream?.latencyMs ? `延迟 ${Math.round(stream.latencyMs)} ms` : "实时画面",
      description: "已接入视频流，可直接播放或新窗口打开查看。",
      footerLeft: stream?.protocol ? stream.protocol.toUpperCase() : "STREAM",
      footerRight: statusLabel(status),
      url: streamUrl,
      protocol: stream?.protocol ?? null,
      tone: "live"
    };
  }

  if (isPrimary && hasTelemetry) {
    return {
      id: `slot-${index}`,
      title: "主镜头",
      badge: status === "RUNNING" ? "直播中" : "在线",
      eyebrow: task.value?.name ?? "当前任务",
      headline: `机位 ${index} · ${statusLabel(status)}`,
      description: `已接收最新遥测，位置 ${coordinateText.value}，可用于辅助判断任务执行状态。`,
      footerLeft: `电量 ${formatPercent(latestTelemetry.value?.batteryLevel)}`,
      footerRight: `高度 ${formatNumber(latestTelemetry.value?.altitude, 1)} m`,
      url: null,
      protocol: null,
      tone: "live"
    };
  }

  if (isPrimary) {
    return {
      id: `slot-${index}`,
      title: "主镜头",
      badge: "待接入",
      eyebrow: task.value?.name ?? "当前任务",
      headline: `机位 ${index} · ${statusLabel(status)}`,
      description: "任务视频流尚未回传，可先通过右侧态势面板查看任务状态与遥测准备情况。",
      footerLeft: `状态 ${statusLabel(status)}`,
      footerRight: `进度 ${progressValue.value}%`,
      url: null,
      protocol: null,
      tone: "warm"
    };
  }

  return {
    id: `slot-${index}`,
    title: `辅镜头 ${index}`,
    badge: alerts.value.length > 0 ? "关注中" : "空闲",
    eyebrow: `辅助视角 ${index}`,
    headline: alerts.value.length > 0 ? "建议关注事件区域" : "等待视频源切入",
    description: alerts.value.length > 0
      ? `当前共有 ${alerts.value.length} 条实时事件，可切换到主镜头或事件日志联动查看。`
      : "当前没有额外视频源接入，保留为后续扩展机位。",
    footerLeft: `事件 ${alerts.value.length} 条`,
    footerRight: hasTelemetry ? `坐标已更新` : "待遥测",
    url: null,
    protocol: null,
    tone: alerts.value.length > 0 ? "warm" : "idle"
  };
};

const statusLabel = (value?: string) => {
  if (value === "CREATED") return "未开始";
  if (value === "RUNNING") return "执行中";
  if (value === "COMPLETED") return "已完成";
  if (value === "SUSPENDED") return "已暂停";
  if (value === "CANCELLED") return "已取消";
  return value || "-";
};

const statusTone = (value?: string) => {
  if (value === "RUNNING") return "positive";
  if (value === "COMPLETED") return "neutral";
  return "neutral";
};

const clamp = (value: number, min: number, max: number) => Math.min(max, Math.max(min, value));

const formatNumber = (value?: number | null, digits = 0) => {
  if (value == null || Number.isNaN(value)) {
    return "--";
  }
  return value.toFixed(digits);
};

const formatPercent = (value?: number | null) => {
  if (value == null || Number.isNaN(value)) {
    return "--";
  }
  return `${Math.round(value)}%`;
};

const formatTime = (value?: string | null) => {
  if (!value) {
    return "--";
  }
  try {
    return new Date(value).toLocaleTimeString();
  } catch {
    return "--";
  }
};

const normalizeCommandStatus = (status: string) => {
  const normalized = status.toUpperCase();
  if (normalized === "SUCCESS" || normalized === "OK") {
    return { text: "成功", tone: "success" };
  }
  if (normalized === "TIMEOUT") {
    return { text: "超时", tone: "warning" };
  }
  if (normalized === "FAILED" || normalized === "ERROR") {
    return { text: "失败", tone: "danger" };
  }
  return { text: "已受理", tone: "neutral" };
};

onMounted(() => {
  loadTask();
  loadSummary();
  loadStreams();
  loadCommandAudits();
  loadTrack();
  setupWs();
});

onBeforeUnmount(() => {
  wsClient?.disconnect();
});
</script>

<style scoped>
.task-monitor-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
  height: 100%;
}

.back-link {
  margin-bottom: -8px;
}

.panel {
  background: rgba(9, 16, 28, 0.6);
  border: 1px solid rgba(0, 121, 254, 0.2);
  border-radius: 12px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.panel__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  gap: 12px;
}

.panel__header h3 {
  margin: 0;
  color: #e6f0ff;
  font-size: 16px;
}

.status-bar {
  flex-direction: row;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
}

.status-info {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.task-title {
  margin: 0;
  font-size: 18px;
  color: #e6f0ff;
}

.status-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.warning-chip {
  padding: 4px 10px;
  border-radius: 999px;
  background: rgba(250, 173, 20, 0.18);
  color: #faad14;
  font-size: 12px;
  border: 1px solid rgba(250, 173, 20, 0.24);
}

.error-banner {
  flex-direction: row;
  align-items: center;
  gap: 10px;
  background: rgba(255, 77, 79, 0.12);
  border-color: rgba(255, 77, 79, 0.28);
  color: #ffd6d6;
}

.muted-text {
  color: var(--sp-text-muted);
  font-size: 13px;
}

.monitor-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 400px;
  gap: 16px;
  flex: 1;
  min-height: 0;
}

.video-section,
.map-section {
  min-height: 0;
}

.video-container {
  flex: 1;
  border-radius: 10px;
  display: grid;
  gap: 12px;
  min-height: 0;
}

.layout-1 {
  grid-template-columns: 1fr;
}

.layout-4 {
  grid-template-columns: repeat(2, minmax(0, 1fr));
  grid-template-rows: repeat(2, minmax(0, 1fr));
}

.video-slot {
  min-height: 150px;
  border-radius: 12px;
  padding: 14px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  border: 1px solid rgba(255, 255, 255, 0.08);
  background: linear-gradient(160deg, rgba(7, 14, 26, 0.96), rgba(15, 40, 68, 0.78));
}

.video-slot--live {
  border-color: rgba(0, 213, 255, 0.35);
  box-shadow: inset 0 0 0 1px rgba(0, 213, 255, 0.08);
}

.video-slot--warm {
  border-color: rgba(250, 173, 20, 0.28);
}

.video-slot--idle {
  border-color: rgba(159, 177, 204, 0.12);
}

.video-slot__head,
.video-slot__foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.video-slot__label,
.video-slot__status,
.video-slot__eyebrow,
.video-slot__foot {
  font-size: 12px;
}

.video-slot__label,
.video-slot__eyebrow,
.video-slot__foot {
  color: #9fb1cc;
}

.video-slot__status {
  color: #00d5ff;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(0, 213, 255, 0.12);
}

.video-slot__body {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.video-slot__player {
  margin-top: 6px;
  border-radius: 10px;
  overflow: hidden;
  background: rgba(0, 0, 0, 0.45);
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.video-slot__player video {
  width: 100%;
  height: 160px;
  display: block;
  object-fit: cover;
  background: #000;
}

.video-slot__fallback {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px 12px;
  color: #ffd6d6;
  background: rgba(255, 77, 79, 0.12);
  border-top: 1px solid rgba(255, 77, 79, 0.2);
}

.video-slot__fallback small {
  color: #ffbcbc;
  font-size: 12px;
}

.video-slot__headline {
  color: #f5fbff;
  font-size: 18px;
  line-height: 1.35;
}

.video-slot__desc {
  margin: 0;
  color: #c9d7ea;
  font-size: 13px;
  line-height: 1.5;
}

.video-slot__link a {
  color: #79c7ff;
  text-decoration: none;
}

.video-slot__link a:hover {
  text-decoration: underline;
}

.track-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 14px;
  border-radius: 12px;
  padding: 16px;
  background: radial-gradient(circle at top, rgba(0, 121, 254, 0.14), rgba(10, 18, 32, 0.96));
  border: 1px solid rgba(0, 121, 254, 0.18);
  min-height: 0;
}

.track-panel.is-empty {
  justify-content: center;
}

.track-panel__hero {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.track-panel__eyebrow {
  font-size: 12px;
  color: #9fb1cc;
  margin-bottom: 6px;
}

.track-panel__coords {
  font-size: 20px;
  font-weight: 700;
  color: #f2f8ff;
}

.track-panel__time {
  margin-top: 8px;
  font-size: 12px;
  color: #9fb1cc;
}

.track-progress {
  min-width: 96px;
  padding: 10px 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.08);
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
  color: #9fb1cc;
  font-size: 12px;
}

.track-progress strong {
  color: #ffffff;
  font-size: 24px;
}

.track-bars {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.track-bar-card {
  padding: 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.07);
}

.track-bar-card__label {
  color: #9fb1cc;
  font-size: 12px;
}

.track-bar-card__value {
  color: #ffffff;
  font-size: 18px;
  font-weight: 700;
  margin: 6px 0 10px;
}

.track-bar {
  height: 8px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.08);
  overflow: hidden;
}

.track-bar__fill {
  display: block;
  height: 100%;
  border-radius: inherit;
}

.track-bar__fill--battery {
  background: linear-gradient(90deg, #22c55e, #00d5ff);
}

.track-bar__fill--altitude {
  background: linear-gradient(90deg, #00a8ff, #7c3aed);
}

.track-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.track-metric {
  padding: 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.07);
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.track-metric__label {
  font-size: 12px;
  color: #9fb1cc;
}

.track-metric strong {
  color: #ffffff;
  font-size: 15px;
}

.track-axis {
  position: relative;
  padding-top: 12px;
}

.route-overlay-card {
  margin-top: 8px;
  padding: 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.08);
}

.route-overlay-card__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
  color: #c9d7ea;
  font-size: 12px;
}

.route-overlay-card__header h4 {
  margin: 0;
  color: #f2f8ff;
  font-size: 14px;
}

.route-overlay-card__canvas {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.route-overlay-card__canvas svg {
  width: 100%;
  height: 180px;
  border-radius: 10px;
  background: linear-gradient(180deg, rgba(6, 18, 31, 0.95), rgba(15, 32, 54, 0.9));
  border: 1px solid rgba(0, 121, 254, 0.18);
}

.overlay-line {
  fill: none;
  stroke-width: 3;
  stroke-linejoin: round;
  stroke-linecap: round;
}

.overlay-line--route {
  stroke: #7c3aed;
  stroke-dasharray: 6 4;
}

.overlay-line--track {
  stroke: #00d5ff;
}

.route-overlay-card__legend {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  color: #9fb1cc;
  font-size: 12px;
}

.legend-dot {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  margin-right: 6px;
}

.legend-dot--route {
  background: #7c3aed;
}

.legend-dot--track {
  background: #00d5ff;
}

.route-overlay-card__empty {
  color: #9fb1cc;
  font-size: 13px;
}

.track-axis__line {
  height: 6px;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(0, 213, 255, 0.25), rgba(0, 213, 255, 0.85));
}

.track-axis__points {
  position: relative;
  height: 34px;
}

.track-axis__point {
  position: absolute;
  top: -5px;
  transform: translateX(-50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #9fb1cc;
}

.track-axis__point--start {
  left: 0;
  transform: translateX(0);
  align-items: flex-start;
}

.track-axis__point--end {
  left: 100%;
  transform: translateX(-100%);
  align-items: flex-end;
}

.track-axis__dot {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  border: 3px solid rgba(255, 255, 255, 0.25);
  background: #00d5ff;
  box-shadow: 0 0 0 4px rgba(0, 213, 255, 0.12);
}

.telemetry-compact {
  font-family: monospace;
  font-size: 12px;
  color: #00ff9d;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.bottom-grid {
  display: grid;
  grid-template-columns: 1fr 300px;
  gap: 16px;
}

.bottom-left {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 0;
}

.event-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 4px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  padding-top: 8px;
}

.event-item {
  font-size: 12px;
  display: flex;
  gap: 8px;
  color: #e6f0ff;
}

.event-item.warning {
  color: #faad14;
}

.event-item.critical {
  color: #ff4d4f;
}

.command-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 6px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
  padding-top: 8px;
}

.command-item {
  display: grid;
  grid-template-columns: 72px 1fr auto;
  gap: 8px;
  font-size: 12px;
  color: #e6f0ff;
  align-items: center;
}

.command-item__time {
  color: #9fb1cc;
}

.command-item__status {
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 12px;
}

.command-item__status--success {
  background: rgba(34, 197, 94, 0.18);
  color: #22c55e;
}

.command-item__status--warning {
  background: rgba(250, 173, 20, 0.2);
  color: #faad14;
}

.command-item__status--danger {
  background: rgba(255, 77, 79, 0.2);
  color: #ff4d4f;
}

.command-item__status--neutral {
  background: rgba(255, 255, 255, 0.12);
  color: #e6f0ff;
}

.control-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.btn {
  height: 32px;
  padding: 0 16px;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.btn--primary {
  background: var(--sp-primary);
  border: none;
  color: white;
}

.btn--ghost {
  background: transparent;
  border: 1px solid rgba(0, 121, 254, 0.3);
  color: #e6f0ff;
}

.btn--danger {
  background: #ff4d4f;
  border: none;
  color: white;
}

.btn--sm {
  height: 28px;
  padding: 0 12px;
  font-size: 12px;
}

.btn--xs {
  height: 24px;
  padding: 0 8px;
  font-size: 12px;
}

.btn.active {
  background: rgba(0, 121, 254, 0.3);
  border-color: var(--sp-primary);
}

.center {
  justify-content: center;
}

@media (max-width: 1280px) {
  .monitor-grid {
    grid-template-columns: 1fr;
  }

  .bottom-grid {
    height: auto;
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .status-bar,
  .track-panel__hero,
  .panel__header {
    flex-direction: column;
    align-items: flex-start;
  }

  .track-bars,
  .track-grid,
  .layout-4,
  .control-grid {
    grid-template-columns: 1fr;
  }
}
</style>
