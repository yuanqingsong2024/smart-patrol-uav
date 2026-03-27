<template>
  <AppShell title="数据统计">
    <section class="stats-header">
      <div>
        <h1>数据统计</h1>
        <p>飞行任务、设备状态与业务趋势总览。</p>
      </div>
      <div class="stats-actions">
        <button class="btn btn--ghost" type="button">导出报表</button>
        <button class="btn btn--primary" type="button">刷新数据</button>
      </div>
    </section>

    <section class="panel stats-filters">
      <div class="panel__header">
        <h2>筛选条件</h2>
        <span class="table__muted">实时更新</span>
      </div>
      <div class="stats-filter-grid">
        <div class="form-row">
          <label>项目</label>
          <select v-model="filters.projectId" class="stats-select" :disabled="!hasProjectOptions" @change="loadAll">
            <option value="">全部项目</option>
            <option v-for="project in projects" :key="project.id" :value="String(project.id)">{{ project.name }}</option>
          </select>
          <div v-if="!hasProjectOptions" class="stats-filter-hint">暂无项目数据，当前按全部项目展示。</div>
        </div>
        <div class="form-row">
          <label>区域</label>
          <select v-model="filters.orgId" class="stats-select" :disabled="!hasOrgOptions" @change="loadAll">
            <option value="">全区域</option>
            <option v-for="org in orgs" :key="org.id" :value="String(org.id)">{{ org.name }}</option>
          </select>
          <div v-if="!hasOrgOptions" class="stats-filter-hint">暂无区域数据，当前按全区域展示。</div>
        </div>
        <div class="form-row">
          <label>统计周期</label>
          <select v-model="filters.timeRange" class="stats-select" @change="loadAll">
            <option value="week">近 7 日</option>
            <option value="month">近 30 日</option>
            <option value="quarter">近 90 日</option>
          </select>
        </div>
        <div class="form-row">
          <label>数据粒度</label>
          <select v-model="filters.bucket" class="stats-select" @change="loadAll">
            <option value="day">天</option>
            <option value="month">月</option>
          </select>
        </div>
        <div class="form-row">
          <label>趋势指标</label>
          <select v-model="filters.trendMetric" class="stats-select" @change="loadAll">
            <option value="flightcount">飞行次数</option>
            <option value="flightdistance">飞行里程</option>
            <option value="flighttime">飞行时长</option>
          </select>
        </div>
      </div>
      <div class="stats-tabs">
        <button class="stats-tab is-active" type="button">综合概览</button>
        <button class="stats-tab" type="button">设备表现</button>
        <button class="stats-tab" type="button">飞手效率</button>
        <button class="stats-tab" type="button">告警分析</button>
      </div>
    </section>

    <section class="stats-kpis">
      <div
        class="kpi-card kpi-card--compact"
        v-for="item in kpiCards"
        :key="item.label"
        :data-tone="item.tone"
      >
        <div class="kpi-meta">
          <span class="kpi-label">{{ item.label }}</span>
          <span class="kpi-tag" :data-tone="item.tone">{{ item.badge }}</span>
        </div>
        <div class="kpi-value">
          {{ item.value }}<span>{{ item.unit }}</span>
        </div>
        <div class="kpi-sub">
          <span>{{ item.detail }}</span>
          <span class="kpi-trend" :data-trend="item.trend">{{ item.trendText }}</span>
        </div>
      </div>
    </section>

    <section class="stats-main">
      <article class="panel stats-panel">
        <div class="panel__header">
          <div>
            <h2>飞行趋势</h2>
          <span class="table__muted">近 14 日{{ trendPrimaryLabel }}与{{ trendSecondaryLabel }}走势</span>
          </div>
          <div class="stats-legend">
            <span class="stats-dot" data-tone="primary"></span>{{ trendPrimaryLabel }}
            <span class="stats-dot" data-tone="mint"></span>{{ trendSecondaryLabel }}
          </div>
        </div>
        <div class="trend-chart">
          <svg viewBox="0 0 520 180" class="trend-svg" aria-hidden="true">
            <defs>
              <linearGradient id="trendArea" x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stop-color="rgba(28, 141, 255, 0.35)" />
                <stop offset="100%" stop-color="rgba(28, 141, 255, 0.02)" />
              </linearGradient>
              <linearGradient id="trendLine" x1="0" y1="0" x2="1" y2="0">
                <stop offset="0%" stop-color="#1c8dff" />
                <stop offset="100%" stop-color="#00d5ff" />
              </linearGradient>
            </defs>
            <g class="trend-grid">
              <line v-for="n in 4" :key="n" :x1="20" :y1="20 + n * 30" :x2="500" :y2="20 + n * 30" />
            </g>
            <path class="trend-area" :d="areaPath" />
            <path class="trend-line" :d="linePath" />
            <path class="trend-line trend-line--secondary" :d="secondaryLinePath" />
            <circle
              v-for="(point, index) in primaryPoints"
              :key="`primary-${index}`"
              :cx="point.x"
              :cy="point.y"
              r="3"
              class="trend-point"
            />
          </svg>
          <div class="trend-summary">
            <div class="summary-card" v-for="item in trendSummary" :key="item.label">
              <div class="summary-label">{{ item.label }}</div>
              <div class="summary-value">{{ item.value }}</div>
              <div class="summary-sub">{{ item.sub }}</div>
            </div>
          </div>
        </div>
        <div class="trend-list">
          <div class="trend-row" v-for="item in trendData" :key="item.date">
            <div class="trend-date">{{ item.date }}</div>
            <div class="trend-bars">
               <div class="trend-bar trend-bar--created" :style="{ width: item.created + '%' }">{{ trendPrimaryShortLabel }} {{ item.created }}%</div>
               <div class="trend-bar trend-bar--completed" :style="{ width: item.completed + '%' }">{{ trendSecondaryShortLabel }} {{ item.completed }}%</div>
              </div>
            </div>
            <div v-if="loading" class="table__muted">正在加载趋势数据...</div>
         </div>
       </article>

      <aside class="stats-side">
        <article class="panel stats-panel">
          <div class="panel__header">
            <h2>任务结构</h2>
            <span class="table__muted">近 30 日</span>
          </div>
          <div class="donut">
            <div class="donut__ring" :style="{ background: missionGradient }"></div>
            <div class="donut__center">
              <strong>{{ missionTypes[0].label }}</strong>
              <span>{{ missionTypes[0].value }}%</span>
            </div>
          </div>
          <ul class="legend-list">
            <li v-for="item in missionTypes" :key="item.label">
              <span class="legend-dot" :style="{ background: item.color }"></span>
              {{ item.label }} {{ item.value }}%
            </li>
          </ul>
        </article>

        <article class="panel stats-panel">
          <div class="panel__header">
            <h2>告警概览</h2>
            <span class="table__muted">本周趋势</span>
          </div>
          <div class="alert-bars">
            <div class="alert-row" v-for="item in alertSummary" :key="item.label">
              <div class="alert-label">
                <span class="alert-dot" :style="{ background: item.color }"></span>
                {{ item.label }}
              </div>
              <div class="alert-bar">
                <div class="alert-bar__fill" :style="{ width: item.percent + '%', background: item.color }"></div>
              </div>
              <div class="alert-value">{{ item.value }}</div>
            </div>
          </div>
          <div class="alert-footer">
            <div>
              <div class="alert-total">{{ alertTotal }}</div>
              <div class="table__muted">告警总数</div>
            </div>
            <button class="btn btn--ghost" type="button">查看详情</button>
          </div>
        </article>
      </aside>
    </section>

    <section class="stats-bottom">
      <article class="panel stats-panel">
        <div class="panel__header">
          <h2>设备健康概览</h2>
          <span class="table__muted">实时状态</span>
        </div>
        <div class="health-grid">
          <div class="health-card" v-for="item in healthCards" :key="item.label" :data-tone="item.tone">
            <div class="health-title">{{ item.label }}</div>
            <div class="health-value">{{ item.value }}<span>{{ item.unit }}</span></div>
            <div class="health-sub">{{ item.sub }}</div>
          </div>
        </div>
      </article>

      <article class="panel stats-panel">
        <div class="panel__header">
          <h2>飞手绩效排行</h2>
          <span class="table__muted">TOP 5</span>
        </div>
        <table class="table">
          <thead>
            <tr>
              <th>排名</th>
              <th>飞手</th>
              <th>任务数</th>
               <th>飞行时长(分钟)</th>
             </tr>
           </thead>
           <tbody>
             <tr v-for="(pilot, idx) in pilotRank" :key="pilot.name">
               <td>#{{ idx + 1 }}</td>
               <td>{{ pilot.name }}</td>
               <td>{{ pilot.tasks }}</td>
               <td>{{ pilot.flightTime }}</td>
             </tr>
             <tr v-if="pilotRank.length === 0">
               <td colspan="4" class="table__muted">暂无飞手排行</td>
             </tr>
           </tbody>
         </table>
       </article>

      <article class="panel stats-panel">
        <div class="panel__header">
          <h2>设备异常排行</h2>
          <span class="table__muted">近 30 日</span>
        </div>
        <div class="region-list">
          <div class="region-item" v-for="item in regionRanks" :key="item.name">
            <div class="region-header">
              <span>{{ item.name }}</span>
              <span class="table__muted">{{ item.value }} 次</span>
            </div>
            <div class="region-bar">
              <div class="region-bar__fill" :style="{ width: item.percent + '%' }"></div>
            </div>
          </div>
          <div v-if="regionRanks.length === 0" class="table__muted">暂无设备异常排行</div>
        </div>
        <div class="region-footer">
          <div>
            <div class="region-highlight">{{ regionHighlight }}</div>
            <div class="table__muted">异常最高设备</div>
          </div>
          <div class="region-note">基于设备异常记录自动汇总。</div>
        </div>
      </article>
    </section>
  </AppShell>
</template>

<script setup lang="ts">
import api from "@/services/api";
import AppShell from "@/layouts/AppShell.vue";
import { computed, onMounted, reactive, ref } from "vue";

type ProjectOption = { id: number; name: string };
type OrgOption = { id: number; name: string };
type SummaryResponse = {
  flightCount: number;
  flightTime: number;
  flightDistance: number;
  taskCount: number;
  taskCompletionRate: number;
  alertCount: number;
  deviceExceptionCount: number;
};
type OverviewMetrics = {
  deviceTotal: number;
  deviceOnline: number;
  deviceOffline: number;
};
type TrendPoint = { timestamp: string; value: number };
type StatusItem = { status: string; count: number };
type RankItem = { id?: number; name: string; value: number };
type DeviceItem = { id: number; status?: string | null };
type IssueItem = { targetId?: number | null; level?: string | null; status?: string | null };

const loading = ref(false);
const projects = ref<ProjectOption[]>([]);
const orgs = ref<OrgOption[]>([]);
const summary = ref<SummaryResponse>({
  flightCount: 0,
  flightTime: 0,
  flightDistance: 0,
  taskCount: 0,
  taskCompletionRate: 0,
  alertCount: 0,
  deviceExceptionCount: 0
});
const overviewMetrics = ref<OverviewMetrics>({
  deviceTotal: 0,
  deviceOnline: 0,
  deviceOffline: 0
});
const trendPrimaryPoints = ref<TrendPoint[]>([]);
const trendSecondaryPoints = ref<TrendPoint[]>([]);
const taskStatus = ref<StatusItem[]>([]);
const pilotTaskRanks = ref<RankItem[]>([]);
const pilotTimeRanks = ref<RankItem[]>([]);
const deviceExceptionRanks = ref<RankItem[]>([]);
const devices = ref<DeviceItem[]>([]);
const issues = ref<IssueItem[]>([]);

const filters = reactive({
  projectId: "",
  orgId: "",
  timeRange: "month",
  bucket: "day",
  trendMetric: "flightdistance"
});

const colorPalette = ["#1c8dff", "#ffb14a", "#20e3b2", "#ff6b6b", "#9f7aea", "#38bdf8"];

const trendMetricMeta = {
  flightcount: { label: "飞行次数", shortLabel: "次数", unit: "次", digits: 0 },
  flightdistance: { label: "飞行里程", shortLabel: "里程", unit: "KM", digits: 2 },
  flighttime: { label: "飞行时长", shortLabel: "时长", unit: "分钟", digits: 0 }
} as const;

const trendPrimaryMetric = computed(() => filters.trendMetric as keyof typeof trendMetricMeta);
const trendSecondaryMetric = computed<keyof typeof trendMetricMeta>(() => (
  trendPrimaryMetric.value === "flighttime" ? "flightcount" : "flighttime"
));
const trendPrimaryLabel = computed(() => trendMetricMeta[trendPrimaryMetric.value].label);
const trendPrimaryShortLabel = computed(() => trendMetricMeta[trendPrimaryMetric.value].shortLabel);
const trendPrimaryUnit = computed(() => trendMetricMeta[trendPrimaryMetric.value].unit);
const trendPrimaryDigits = computed(() => trendMetricMeta[trendPrimaryMetric.value].digits);
const trendSecondaryLabel = computed(() => trendMetricMeta[trendSecondaryMetric.value].label);
const trendSecondaryShortLabel = computed(() => trendMetricMeta[trendSecondaryMetric.value].shortLabel);
const trendSecondaryUnit = computed(() => trendMetricMeta[trendSecondaryMetric.value].unit);
const trendSecondaryDigits = computed(() => trendMetricMeta[trendSecondaryMetric.value].digits);
const hasProjectOptions = computed(() => projects.value.length > 0);
const hasOrgOptions = computed(() => orgs.value.length > 0);

const buildReportParams = () => ({
  timeRange: filters.timeRange === "quarter" ? "month" : filters.timeRange,
  bucket: filters.bucket,
  projectId: filters.projectId || undefined,
  orgId: filters.orgId || undefined
});

const formatMetricValue = (value: number, digits = 0) => {
  return value.toLocaleString("zh-CN", {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits
  });
};

const formatPercent = (value: number) => `${Math.round(value * 100)}%`;

const statusLabel = (status: string) => {
  switch (status) {
    case "CREATED":
      return "待创建";
    case "READY":
      return "就绪";
    case "RUNNING":
      return "执行中";
    case "COMPLETED":
      return "已完成";
    case "FAILED":
      return "失败";
    case "CANCELLED":
      return "已取消";
    default:
      return status || "未知";
  }
};

const normalizeLevel = (level?: string | null) => {
  const normalized = String(level ?? "").trim().toUpperCase();
  if (["CRITICAL", "FATAL", "HIGH", "ALERT"].includes(normalized)) {
    return "紧急";
  }
  if (["WARN", "WARNING", "MEDIUM"].includes(normalized)) {
    return "重要";
  }
  return "提示";
};

const loadProjects = async () => {
  const { data } = await api.get("/projects");
  const payload = data.data ?? data;
  projects.value = Array.isArray(payload)
    ? payload.map((item: Record<string, unknown>) => ({ id: Number(item.id), name: String(item.name ?? "未命名项目") }))
    : [];
};

const loadOrgs = async () => {
  const { data } = await api.get("/orgs");
  const payload = data.data ?? data;
  orgs.value = Array.isArray(payload)
    ? payload.map((item: Record<string, unknown>) => ({ id: Number(item.id), name: String(item.name ?? "未命名区域") }))
    : [];
};

const loadAll = async () => {
  loading.value = true;
  try {
    const params = buildReportParams();
    const [
      projectRes,
      orgRes,
      summaryRes,
      overviewRes,
      primaryTrendRes,
      secondaryTrendRes,
      taskStatusRes,
      pilotTaskRes,
      pilotTimeRes,
      deviceRankRes,
      deviceRes,
      issueRes
    ] = await Promise.all([
      api.get("/projects"),
      api.get("/orgs"),
      api.get("/reports/summary", { params }),
      api.get("/overview/metrics"),
      api.get("/reports/flight-trends", { params: { ...params, metric: trendPrimaryMetric.value } }),
      api.get("/reports/flight-trends", { params: { ...params, metric: trendSecondaryMetric.value } }),
      api.get("/reports/task-status", { params }),
      api.get("/reports/pilot-rank", { params: { ...params, metric: "flightcount" } }),
      api.get("/reports/pilot-rank", { params: { ...params, metric: "flighttime" } }),
      api.get("/reports/device-exception-rank", { params }),
      api.get("/devices"),
      api.get("/issues", { params: { status: "OPEN" } })
    ]);

    const projectPayload = projectRes.data.data ?? projectRes.data;
    projects.value = Array.isArray(projectPayload)
      ? projectPayload.map((item: Record<string, unknown>) => ({ id: Number(item.id), name: String(item.name ?? "未命名项目") }))
      : [];

    const orgPayload = orgRes.data.data ?? orgRes.data;
    orgs.value = Array.isArray(orgPayload)
      ? orgPayload.map((item: Record<string, unknown>) => ({ id: Number(item.id), name: String(item.name ?? "未命名区域") }))
      : [];

    summary.value = (summaryRes.data.data ?? summaryRes.data) as SummaryResponse;
    overviewMetrics.value = (overviewRes.data.data ?? overviewRes.data) as OverviewMetrics;
    trendPrimaryPoints.value = Array.isArray(primaryTrendRes.data.data ?? primaryTrendRes.data) ? (primaryTrendRes.data.data ?? primaryTrendRes.data) : [];
    trendSecondaryPoints.value = Array.isArray(secondaryTrendRes.data.data ?? secondaryTrendRes.data) ? (secondaryTrendRes.data.data ?? secondaryTrendRes.data) : [];
    taskStatus.value = Array.isArray(taskStatusRes.data.data ?? taskStatusRes.data) ? (taskStatusRes.data.data ?? taskStatusRes.data) : [];
    pilotTaskRanks.value = Array.isArray(pilotTaskRes.data.data ?? pilotTaskRes.data) ? (pilotTaskRes.data.data ?? pilotTaskRes.data) : [];
    pilotTimeRanks.value = Array.isArray(pilotTimeRes.data.data ?? pilotTimeRes.data) ? (pilotTimeRes.data.data ?? pilotTimeRes.data) : [];
    deviceExceptionRanks.value = Array.isArray(deviceRankRes.data.data ?? deviceRankRes.data) ? (deviceRankRes.data.data ?? deviceRankRes.data) : [];

    const devicePayload = deviceRes.data.data ?? deviceRes.data;
    devices.value = Array.isArray(devicePayload) ? devicePayload : Array.isArray(devicePayload?.records) ? devicePayload.records : [];

    const issuePayload = issueRes.data.data ?? issueRes.data;
    issues.value = Array.isArray(issuePayload) ? issuePayload : [];
  } finally {
    loading.value = false;
  }
};

const trendSeries = computed(() => {
  const secondaryMap = new Map(trendSecondaryPoints.value.map((item) => [item.timestamp, item.value]));
  return trendPrimaryPoints.value.map((item) => ({
    label: item.timestamp.slice(5).replace("-", "/"),
    primary: item.value,
    secondary: secondaryMap.get(item.timestamp) ?? 0
  }));
});

const kpiCards = computed(() => {
  const onlineRate = overviewMetrics.value.deviceTotal > 0
    ? overviewMetrics.value.deviceOnline / overviewMetrics.value.deviceTotal
    : 0;
  const openIssueCount = issues.value.length;
  return [
    {
      label: "飞行里程",
      value: formatMetricValue(summary.value.flightDistance, 2),
      unit: "KM",
      detail: "累计飞行里程",
      badge: summary.value.flightDistance > 0 ? "实" : "缺",
      trend: summary.value.flightDistance > 0 ? "up" : "down",
      trendText: `${summary.value.flightCount} 次飞行`,
      tone: "primary"
    },
    {
      label: "执行任务",
      value: formatMetricValue(summary.value.taskCount),
      unit: "次",
      detail: `完成率 ${formatPercent(summary.value.taskCompletionRate)}`,
      badge: "稳",
      trend: "up",
      trendText: `${summary.value.flightCount} 次完成`,
      tone: "mint"
    },
    {
      label: "在线设备",
      value: formatMetricValue(overviewMetrics.value.deviceOnline),
      unit: "台",
      detail: `在线率 ${formatPercent(onlineRate)}`,
      badge: onlineRate >= 0.8 ? "优" : "警",
      trend: onlineRate >= 0.8 ? "up" : "down",
      trendText: `${overviewMetrics.value.deviceOffline} 台离线`,
      tone: "sky"
    },
    {
      label: "告警总数",
      value: formatMetricValue(summary.value.alertCount),
      unit: "条",
      detail: `当前处理中 ${openIssueCount} 条`,
      badge: openIssueCount > 0 ? "警" : "稳",
      trend: openIssueCount > 0 ? "down" : "up",
      trendText: `${summary.value.deviceExceptionCount} 台设备异常`,
      tone: "amber"
    }
  ];
});

const trendSummary = computed(() => {
  const highest = trendSeries.value.reduce((max, item) => (item.primary > max.primary ? item : max), trendSeries.value[0] ?? { label: "-", primary: 0, secondary: 0 });
  const averageSecondary = trendSeries.value.length === 0
    ? 0
    : trendSeries.value.reduce((sum, item) => sum + item.secondary, 0) / trendSeries.value.length;
  const averagePrimary = trendSeries.value.length === 0
    ? 0
    : trendSeries.value.reduce((sum, item) => sum + item.primary, 0) / trendSeries.value.length;
  return [
    { label: `最高${trendPrimaryLabel.value}`, value: `${formatMetricValue(highest.primary, trendPrimaryDigits.value)} ${trendPrimaryUnit.value}`, sub: highest.label },
    { label: `平均${trendSecondaryLabel.value}`, value: `${formatMetricValue(averageSecondary, trendSecondaryDigits.value)} ${trendSecondaryUnit.value}`, sub: `近 ${trendSeries.value.length} 个周期` },
    { label: `平均${trendPrimaryLabel.value}`, value: `${formatMetricValue(averagePrimary, trendPrimaryDigits.value)} ${trendPrimaryUnit.value}`, sub: "按统计周期汇总" }
  ];
});

const trendData = computed(() => {
  const maxPrimary = Math.max(...trendSeries.value.map((item) => item.primary), 1);
  const maxSecondary = Math.max(...trendSeries.value.map((item) => item.secondary), 1);
  return trendSeries.value.map((item) => ({
    date: item.label,
    created: Math.max(10, Math.round((item.primary / maxPrimary) * 100)),
    completed: Math.max(10, Math.round((item.secondary / maxSecondary) * 100))
  }));
});

const missionTypes = computed(() => {
  const total = taskStatus.value.reduce((sum, item) => sum + item.count, 0);
  if (total === 0) {
    return [{ label: "暂无任务", value: 100, color: colorPalette[0] }];
  }
  return taskStatus.value
    .filter((item) => item.count > 0)
    .sort((a, b) => b.count - a.count)
    .slice(0, 5)
    .map((item, index) => ({
      label: statusLabel(item.status),
      value: Math.max(1, Math.round((item.count / total) * 100)),
      color: colorPalette[index % colorPalette.length]
    }));
});

const alertSummary = computed(() => {
  const counts = new Map<string, number>([
    ["紧急", 0],
    ["重要", 0],
    ["提示", 0]
  ]);
  for (const issue of issues.value) {
    const key = normalizeLevel(issue.level);
    counts.set(key, (counts.get(key) ?? 0) + 1);
  }
  const total = Array.from(counts.values()).reduce((sum, value) => sum + value, 0);
  return [
    { label: "紧急", value: counts.get("紧急") ?? 0, color: "#ff6b6b" },
    { label: "重要", value: counts.get("重要") ?? 0, color: "#ffb14a" },
    { label: "提示", value: counts.get("提示") ?? 0, color: "#1c8dff" }
  ].map((item) => ({
    ...item,
    percent: total === 0 ? 0 : Math.round((item.value / total) * 100)
  }));
});

const healthCards = computed(() => {
  const total = devices.value.length;
  const online = devices.value.filter((item) => item.status === "ONLINE").length;
  const maintenance = devices.value.filter((item) => item.status === "MAINTENANCE").length;
  const offline = devices.value.filter((item) => item.status === "OFFLINE").length;
  const alertDeviceCount = new Set(
    issues.value
      .filter((item) => item.targetId != null)
      .map((item) => item.targetId as number)
  ).size;
  const onlineRate = total === 0 ? 0 : online / total;
  return [
    { label: "在线设备", value: String(online), unit: "台", sub: `在线率 ${formatPercent(onlineRate)}`, tone: "positive" },
    { label: "维护中", value: String(maintenance), unit: "台", sub: "来自设备状态汇总", tone: "warning" },
    { label: "离线", value: String(offline), unit: "台", sub: "等待恢复连接", tone: "neutral" },
    { label: "告警设备", value: String(alertDeviceCount), unit: "台", sub: "按当前未关闭问题统计", tone: "danger" }
  ];
});

const pilotRank = computed(() => {
  const timeMap = new Map(pilotTimeRanks.value.map((item) => [item.id ?? item.name, item.value]));
  return pilotTaskRanks.value.slice(0, 5).map((item) => ({
    name: item.name,
    tasks: item.value,
    flightTime: timeMap.get(item.id ?? item.name) ?? 0
  }));
});

const regionRanks = computed(() => {
  const max = Math.max(...deviceExceptionRanks.value.map((item) => item.value), 1);
  return deviceExceptionRanks.value.slice(0, 5).map((item) => ({
    name: item.name,
    value: item.value,
    percent: Math.max(10, Math.round((item.value / max) * 100))
  }));
});

const chartPadding = 24;
const chartWidth = 520;
const chartHeight = 180;

const normalizePoints = (key: "primary" | "secondary") => {
  const values = trendSeries.value.map((item) => item[key]);
  if (values.length === 0) {
    return [];
  }
  const max = Math.max(...values);
  const min = Math.min(...values);
  const range = max - min || 1;
  const innerWidth = chartWidth - chartPadding * 2;
  const innerHeight = chartHeight - chartPadding * 2;
  return values.map((value, index) => {
    const x = values.length === 1 ? chartPadding + innerWidth / 2 : chartPadding + (innerWidth / (values.length - 1)) * index;
    const y = chartPadding + innerHeight - ((value - min) / range) * innerHeight;
    return { x, y };
  });
};

const buildPath = (points: { x: number; y: number }[]) => {
  if (points.length === 0) return "";
  return points.reduce((path, point, index) => {
    return path + `${index === 0 ? "M" : "L"}${point.x},${point.y} `;
  }, "");
};

const primaryPoints = computed(() => normalizePoints("primary"));
const secondaryPoints = computed(() => normalizePoints("secondary"));

const linePath = computed(() => buildPath(primaryPoints.value));
const secondaryLinePath = computed(() => buildPath(secondaryPoints.value));

const areaPath = computed(() => {
  const points = primaryPoints.value;
  if (points.length === 0) return "";
  const first = points[0];
  const last = points[points.length - 1];
  return `${buildPath(points)}L${last.x},${chartHeight - chartPadding} L${first.x},${chartHeight - chartPadding} Z`;
});

const missionGradient = computed(() => {
  let acc = 0;
  const slices = missionTypes.value.map((item) => {
    const start = acc;
    const end = acc + item.value;
    acc = end;
    return `${item.color} ${start}% ${end}%`;
  });
  return `conic-gradient(${slices.join(", ")})`;
});

const alertTotal = computed(() => alertSummary.value.reduce((sum, item) => sum + item.value, 0));
const regionHighlight = computed(() => regionRanks.value[0]?.name || "-");

onMounted(loadAll);
</script>

<style scoped>
.stats-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
  padding: 14px 16px;
  background: var(--sp-surface);
  border-radius: 14px;
  border: 1px solid var(--sp-border);
  box-shadow: inset 0 0 18px rgba(0, 121, 254, 0.12);
  flex-wrap: wrap;
}

.stats-header h1 {
  margin: 0 0 6px;
  font-size: 20px;
  color: var(--sp-text-strong);
}

.stats-header p {
  margin: 0;
  color: var(--sp-text-muted);
}

.stats-actions {
  display: flex;
  gap: 12px;
}

.stats-filters {
  margin-bottom: 20px;
}

.stats-filter-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 12px;
}

.stats-select {
  padding: 10px 12px;
  border-radius: 10px;
  border: 1px solid var(--sp-border);
  font-size: 14px;
  font-family: inherit;
  background: rgba(6, 12, 20, 0.8);
  color: var(--sp-text-strong);
}

.stats-select:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.stats-filter-hint {
  margin-top: 6px;
  font-size: 12px;
  color: var(--sp-text-muted);
}

.stats-tabs {
  margin-top: 16px;
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.stats-tab {
  padding: 6px 14px;
  border-radius: 999px;
  background: rgba(10, 18, 32, 0.8);
  border: 1px solid rgba(0, 121, 254, 0.25);
  color: var(--sp-text);
  font-size: 12px;
  cursor: pointer;
  transition: 0.2s ease;
}

.stats-tab.is-active {
  background: rgba(0, 121, 254, 0.35);
  color: #ffffff;
  border-color: rgba(0, 213, 255, 0.55);
  box-shadow: 0 0 12px rgba(0, 213, 255, 0.25);
}

.stats-tab:focus-visible,
.stats-select:focus-visible {
  outline: 2px solid rgba(0, 213, 255, 0.7);
  outline-offset: 2px;
}

.stats-kpis {
  display: grid;
  gap: 16px;
  margin-bottom: 24px;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
}

.kpi-card--compact {
  display: grid;
  gap: 8px;
  position: relative;
  overflow: hidden;
}

.kpi-card--compact::after {
  content: "";
  position: absolute;
  right: -20px;
  top: -20px;
  width: 60px;
  height: 60px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(0, 213, 255, 0.25), transparent 70%);
  opacity: 0.6;
}

.kpi-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.kpi-tag {
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 11px;
  border: 1px solid rgba(0, 121, 254, 0.35);
  background: rgba(8, 14, 26, 0.6);
  color: var(--sp-text-strong);
}

.kpi-tag[data-tone="primary"] {
  border-color: rgba(0, 213, 255, 0.5);
  color: #8fc7ff;
}

.kpi-tag[data-tone="mint"] {
  border-color: rgba(46, 214, 143, 0.5);
  color: #58f5bf;
}

.kpi-tag[data-tone="sky"] {
  border-color: rgba(0, 213, 255, 0.5);
  color: #7ddcff;
}

.kpi-tag[data-tone="amber"] {
  border-color: rgba(255, 178, 75, 0.5);
  color: #ffd27f;
}

.kpi-value span {
  font-size: 12px;
  margin-left: 6px;
  color: var(--sp-text-muted);
}

.kpi-sub {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--sp-text-muted);
}

.kpi-trend {
  font-weight: 600;
}

.kpi-trend[data-trend="up"] {
  color: #58f5bf;
}

.kpi-trend[data-trend="down"] {
  color: #ff6b6b;
}

.stats-main {
  display: grid;
  gap: 16px;
  grid-template-columns: minmax(0, 2.2fr) minmax(0, 1fr);
  margin-bottom: 24px;
}

.stats-side {
  display: grid;
  gap: 16px;
  align-content: start;
}

.stats-panel {
  position: relative;
}

.stats-legend {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: var(--sp-text-muted);
}

.stats-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
  margin-right: 4px;
}

.stats-dot[data-tone="primary"] {
  background: #1c8dff;
}

.stats-dot[data-tone="mint"] {
  background: #20e3b2;
}

.trend-chart {
  display: grid;
  gap: 16px;
}

.trend-svg {
  width: 100%;
  height: 180px;
}

.trend-grid line {
  stroke: rgba(0, 121, 254, 0.15);
  stroke-dasharray: 4 6;
}

.trend-area {
  fill: url(#trendArea);
}

.trend-line {
  fill: none;
  stroke: url(#trendLine);
  stroke-width: 2.5;
}

.trend-line--secondary {
  stroke: rgba(32, 227, 178, 0.9);
  stroke-width: 2;
}

.trend-point {
  fill: #1c8dff;
  stroke: rgba(255, 255, 255, 0.6);
  stroke-width: 1;
}

.trend-summary {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 12px;
}

.summary-card {
  padding: 12px;
  border-radius: 12px;
  background: rgba(8, 14, 26, 0.6);
  border: 1px solid rgba(0, 121, 254, 0.2);
}

.summary-label {
  font-size: 12px;
  color: var(--sp-text-muted);
  margin-bottom: 4px;
}

.summary-value {
  font-size: 18px;
  font-weight: 700;
  color: var(--sp-text-strong);
}

.summary-sub {
  font-size: 11px;
  color: #7ddcff;
}

.donut {
  position: relative;
  display: grid;
  place-items: center;
  height: 200px;
}

.donut__ring {
  width: 160px;
  height: 160px;
  border-radius: 50%;
  mask: radial-gradient(circle, transparent 55%, #000 56%);
}

.donut__center {
  position: absolute;
  display: grid;
  place-items: center;
  gap: 4px;
  color: #e6f0ff;
}

.donut__center strong {
  font-size: 16px;
}

.donut__center span {
  font-size: 13px;
  color: #9fb1cc;
}

.legend-list {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  gap: 6px;
  font-size: 12px;
  color: #b5c6e0;
}

.legend-dot {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 3px;
  margin-right: 8px;
}

.alert-bars {
  display: grid;
  gap: 12px;
}

.alert-row {
  display: grid;
  grid-template-columns: 80px 1fr 40px;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--sp-text);
}

.alert-label {
  display: flex;
  align-items: center;
  gap: 6px;
}

.alert-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.alert-bar {
  height: 6px;
  background: rgba(8, 14, 26, 0.6);
  border-radius: 999px;
  overflow: hidden;
}

.alert-bar__fill {
  height: 100%;
  border-radius: 999px;
}

.alert-value {
  text-align: right;
  color: var(--sp-text-muted);
}

.alert-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
}

.alert-total {
  font-size: 20px;
  font-weight: 700;
  color: var(--sp-text-strong);
}

.health-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 12px;
}

.health-card {
  padding: 12px;
  border-radius: 12px;
  border: 1px solid rgba(0, 121, 254, 0.25);
  background: rgba(8, 14, 26, 0.6);
  display: grid;
  gap: 6px;
}

.health-card[data-tone="positive"] {
  border-color: rgba(46, 214, 143, 0.35);
}

.health-card[data-tone="warning"] {
  border-color: rgba(255, 178, 75, 0.35);
}

.health-card[data-tone="danger"] {
  border-color: rgba(255, 107, 107, 0.35);
}

.health-title {
  font-size: 12px;
  color: #9fb1cc;
}

.health-value {
  font-size: 20px;
  font-weight: 700;
  color: #e6f0ff;
}

.health-value span {
  font-size: 12px;
  margin-left: 4px;
  color: var(--sp-text-muted);
}

.health-sub {
  font-size: 11px;
  color: var(--sp-text-muted);
}

.stats-bottom {
  display: grid;
  gap: 16px;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
}

.region-list {
  display: grid;
  gap: 12px;
}

.region-header {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--sp-text);
}

.region-bar {
  height: 6px;
  background: rgba(8, 14, 26, 0.6);
  border-radius: 999px;
  overflow: hidden;
  margin-top: 6px;
}

.region-bar__fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(28, 141, 255, 0.8), rgba(0, 213, 255, 0.6));
}

.region-footer {
  display: grid;
  gap: 6px;
  margin-top: 16px;
}

.region-highlight {
  font-size: 18px;
  font-weight: 700;
  color: var(--sp-text-strong);
}

.region-note {
  font-size: 12px;
  color: var(--sp-text-muted);
}

@media (max-width: 1200px) {
  .stats-main {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .stats-actions {
    width: 100%;
    justify-content: flex-start;
  }

  .alert-row {
    grid-template-columns: 1fr;
    gap: 6px;
  }
}
</style>
