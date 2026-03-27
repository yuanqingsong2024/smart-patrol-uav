<template>
  <AppShell title="报表与统计">
    <section class="toolbar">
      <div>
        <h1>报表与统计</h1>
        <p>飞行数据、任务状态、排行与巡检报告汇总。</p>
      </div>
      <div class="toolbar__actions">
        <button class="btn btn--ghost" type="button" @click="resetFilters">重置筛选</button>
        <button class="btn btn--primary" type="button" @click="loadAll">刷新数据</button>
        <button class="btn btn--ghost" type="button" @click="exportSummary">导出摘要</button>
      </div>
    </section>

    <section class="panel">
      <div class="panel__header">
        <h2>筛选条件</h2>
      </div>
      <div class="filter-row">
        <div class="form-row">
          <label>开始时间</label>
          <input v-model="filters.startAt" type="datetime-local" />
        </div>
        <div class="form-row">
          <label>结束时间</label>
          <input v-model="filters.endAt" type="datetime-local" />
        </div>
        <div class="form-row">
          <label>时间范围</label>
          <select v-model="filters.timeRange">
            <option value="day">今日</option>
            <option value="week">最近7天</option>
            <option value="month">最近30天</option>
            <option value="">自定义</option>
          </select>
        </div>
        <div class="form-row">
          <label>飞行趋势指标</label>
          <select v-model="filters.metric">
            <option value="flightCount">飞行次数</option>
            <option value="flightTime">飞行时长</option>
            <option value="flightDistance">飞行里程</option>
          </select>
        </div>
      </div>
    </section>

    <section class="panel caliber-panel">
      <div class="panel__header">
        <h2>统计口径说明</h2>
      </div>
      <ul class="caliber-list">
        <li><strong>飞行次数</strong>：统计时间范围内状态为“已完成”的任务数。</li>
        <li><strong>飞行时长</strong>：统计时间范围内任务开始/结束时间差，单位为分钟。</li>
        <li><strong>飞行里程</strong>：基于任务遥测轨迹点按球面距离累计，单位为公里。</li>
        <li><strong>任务完成率</strong>：已完成任务数 / 任务总数。</li>
        <li><strong>告警总数</strong>：设备异常与 HMS 告警之和。</li>
        <li><strong>设备异常数</strong>：目标类型为 DEVICE 的异常记录数。</li>
        <li><strong>飞手排行</strong>：按任务分配记录统计飞手任务量或飞行时长。</li>
      </ul>
    </section>

    <section class="grid">
      <article class="card">
        <h2>{{ summary.flightCount }}</h2>
        <p>飞行次数</p>
      </article>
      <article class="card">
        <h2>{{ summary.flightTime }}</h2>
        <p>飞行时长 (分钟)</p>
      </article>
      <article class="card">
        <h2>{{ formatDistance(summary.flightDistance) }}</h2>
        <p>飞行里程（公里）</p>
      </article>
      <article class="card">
        <h2>{{ summary.taskCount }}</h2>
        <p>任务总数</p>
      </article>
      <article class="card">
        <h2>{{ formatRate(summary.taskCompletionRate) }}</h2>
        <p>任务完成率</p>
      </article>
      <article class="card">
        <h2>{{ summary.alertCount }}</h2>
        <p>告警总数</p>
      </article>
      <article class="card">
        <h2>{{ summary.deviceExceptionCount }}</h2>
        <p>设备异常数</p>
      </article>
    </section>

    <div class="grid grid--two">
      <section class="panel">
        <div class="panel__header">
          <h2>飞行趋势</h2>
        </div>
        <div v-if="trendLoading" class="table__muted">加载中...</div>
        <ul v-else class="trend-list">
          <li v-for="item in flightTrends" :key="item.timestamp" class="trend-row">
            <div class="trend-date">{{ item.timestamp }}</div>
            <div class="trend-bar trend-bar--created" :style="{ width: trendWidth(item.value) }">
              {{ formatTrendValue(item.value) }}
            </div>
          </li>
          <li v-if="flightTrends.length === 0" class="table__muted">暂无趋势数据</li>
        </ul>
      </section>

      <section class="panel">
        <div class="panel__header">
          <h2>任务状态分布</h2>
        </div>
        <div v-if="statusLoading" class="table__muted">加载中...</div>
        <table v-else class="table">
          <thead>
            <tr>
              <th>状态</th>
              <th>数量</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in taskStatus" :key="item.status">
              <td>{{ item.status }}</td>
              <td>{{ item.count }}</td>
            </tr>
            <tr v-if="taskStatus.length === 0">
              <td colspan="2" class="table__muted">暂无数据</td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>

    <div class="grid grid--two">
      <section class="panel">
        <div class="panel__header">
          <h2>飞手排行</h2>
        </div>
        <div v-if="pilotLoading" class="table__muted">加载中...</div>
        <table v-else class="table">
          <thead>
            <tr>
              <th>飞手</th>
              <th>指标值</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in pilotRanks" :key="item.id || item.name">
              <td>{{ item.name }}</td>
              <td>{{ item.value }}</td>
            </tr>
            <tr v-if="pilotRanks.length === 0">
              <td colspan="2" class="table__muted">暂无排行</td>
            </tr>
          </tbody>
        </table>
      </section>

      <section class="panel">
        <div class="panel__header">
          <h2>设备异常排行</h2>
        </div>
        <div v-if="deviceRankLoading" class="table__muted">加载中...</div>
        <table v-else class="table">
          <thead>
            <tr>
              <th>设备</th>
              <th>异常数</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in deviceRanks" :key="item.id || item.name">
              <td>{{ item.name }}</td>
              <td>{{ item.value }}</td>
            </tr>
            <tr v-if="deviceRanks.length === 0">
              <td colspan="2" class="table__muted">暂无排行</td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>

    <section class="panel">
      <div class="panel__header">
        <h2>巡检报告</h2>
      </div>
      <form class="form-grid report-form" @submit.prevent="createInspection">
        <div class="form-row">
          <label>任务ID</label>
          <input v-model="inspectionForm.taskId" placeholder="请输入任务ID" required />
        </div>
        <div class="form-row">
          <label>报告标题</label>
          <input v-model="inspectionForm.title" placeholder="可选，默认巡检报告" />
        </div>
        <div class="form-actions">
          <button class="btn btn--primary" type="submit" :disabled="inspectionSubmitting">
            {{ inspectionSubmitting ? "生成中..." : "生成报告" }}
          </button>
        </div>
      </form>
      <div class="panel__header spacer">
        <h3>报告列表</h3>
      </div>
      <div v-if="inspectionLoading" class="table__muted">加载中...</div>
      <table v-else class="table">
        <thead>
          <tr>
            <th>报告ID</th>
            <th>任务ID</th>
            <th>设备ID</th>
            <th>标题</th>
            <th>模板</th>
            <th>签名</th>
            <th>生成时间</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in inspectionReports" :key="item.reportId">
            <td>{{ item.reportId }}</td>
            <td>{{ item.taskId }}</td>
            <td>{{ item.deviceId || "-" }}</td>
            <td>{{ item.title }}</td>
            <td>{{ item.templateCode || "-" }}</td>
            <td class="table__muted">{{ item.signature || "-" }}</td>
            <td>{{ formatTime(item.createdAt) }}</td>
          </tr>
          <tr v-if="inspectionReports.length === 0">
            <td colspan="7" class="table__muted">暂无报告</td>
          </tr>
        </tbody>
      </table>
      <div class="pagination" v-if="inspectionTotal > 0">
        <div class="pagination__info">第 {{ inspectionPage }} / {{ inspectionTotalPages }} 页，共 {{ inspectionTotal }} 条</div>
        <div class="pagination__controls">
          <button class="btn btn--ghost" type="button" :disabled="inspectionPage <= 1" @click="changeInspectionPage(inspectionPage - 1)">
            上一页
          </button>
          <button
            class="btn btn--ghost"
            type="button"
            :disabled="inspectionPage >= inspectionTotalPages"
            @click="changeInspectionPage(inspectionPage + 1)"
          >
            下一页
          </button>
          <select v-model.number="inspectionSize" @change="changeInspectionPage(1)">
            <option :value="10">10条</option>
            <option :value="20">20条</option>
            <option :value="50">50条</option>
          </select>
        </div>
      </div>
    </section>
  </AppShell>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import AppShell from "@/layouts/AppShell.vue";
import api from "@/services/api";

type Summary = {
  flightCount: number;
  flightTime: number;
  flightDistance: number;
  taskCount: number;
  taskCompletionRate: number;
  alertCount: number;
  deviceExceptionCount: number;
};

type TrendPoint = { timestamp: string; value: number };
type StatusItem = { status: string; count: number };
type RankItem = { id?: number; name: string; value: number };
type InspectionReport = {
  reportId: number;
  taskId: number;
  deviceId?: number;
  title: string;
  templateCode?: string;
  signature?: string;
  createdAt?: string;
};

const summary = reactive<Summary>({
  flightCount: 0,
  flightTime: 0,
  flightDistance: 0,
  taskCount: 0,
  taskCompletionRate: 0,
  alertCount: 0,
  deviceExceptionCount: 0
});

const filters = reactive({
  startAt: "",
  endAt: "",
  timeRange: "",
  metric: "flightCount"
});

const flightTrends = ref<TrendPoint[]>([]);
const taskStatus = ref<StatusItem[]>([]);
const pilotRanks = ref<RankItem[]>([]);
const deviceRanks = ref<RankItem[]>([]);

const trendLoading = ref(false);
const statusLoading = ref(false);
const pilotLoading = ref(false);
const deviceRankLoading = ref(false);

const inspectionForm = reactive({ taskId: "", title: "" });
const inspectionReports = ref<InspectionReport[]>([]);
const inspectionSubmitting = ref(false);
const inspectionLoading = ref(false);
const inspectionPage = ref(1);
const inspectionSize = ref(10);
const inspectionTotal = ref(0);
const inspectionTotalPages = computed(() => Math.max(1, Math.ceil(inspectionTotal.value / inspectionSize.value)));

const loadSummary = async () => {
  const { data } = await api.get("/reports/summary", { params: buildParams() });
  const payload = data.data ?? data;
  Object.assign(summary, payload || {});
};

const loadTrends = async () => {
  trendLoading.value = true;
  try {
    const { data } = await api.get("/reports/flight-trends", {
      params: { ...buildParams(), metric: filters.metric }
    });
    const payload = data.data ?? data;
    flightTrends.value = Array.isArray(payload) ? payload : [];
  } finally {
    trendLoading.value = false;
  }
};

const loadStatus = async () => {
  statusLoading.value = true;
  try {
    const { data } = await api.get("/reports/task-status", { params: buildParams() });
    const payload = data.data ?? data;
    taskStatus.value = Array.isArray(payload) ? payload : [];
  } finally {
    statusLoading.value = false;
  }
};

const loadPilotRank = async () => {
  pilotLoading.value = true;
  try {
    const { data } = await api.get("/reports/pilot-rank", { params: buildParams() });
    const payload = data.data ?? data;
    pilotRanks.value = Array.isArray(payload) ? payload : [];
  } finally {
    pilotLoading.value = false;
  }
};

const loadDeviceRank = async () => {
  deviceRankLoading.value = true;
  try {
    const { data } = await api.get("/reports/device-exception-rank", { params: buildParams() });
    const payload = data.data ?? data;
    deviceRanks.value = Array.isArray(payload) ? payload : [];
  } finally {
    deviceRankLoading.value = false;
  }
};

const loadInspections = async () => {
  inspectionLoading.value = true;
  try {
    const { data } = await api.get("/reports/inspection", {
      params: { page: inspectionPage.value, size: inspectionSize.value }
    });
    const payload = data.data ?? {};
    const list = Array.isArray(payload.records) ? payload.records : Array.isArray(payload) ? payload : [];
    inspectionReports.value = list;
    inspectionTotal.value = payload.total ?? list.length;
  } finally {
    inspectionLoading.value = false;
  }
};

const loadAll = async () => {
  await Promise.all([loadSummary(), loadTrends(), loadStatus(), loadPilotRank(), loadDeviceRank(), loadInspections()]);
};

const resetFilters = () => {
  filters.startAt = "";
  filters.endAt = "";
  filters.timeRange = "";
  filters.metric = "flightCount";
  loadAll();
};

const createInspection = async () => {
  if (!inspectionForm.taskId) return;
  inspectionSubmitting.value = true;
  try {
    await api.post("/reports/inspection", {
      taskId: Number(inspectionForm.taskId),
      title: inspectionForm.title || undefined
    });
    inspectionForm.taskId = "";
    inspectionForm.title = "";
    await loadInspections();
  } finally {
    inspectionSubmitting.value = false;
  }
};

const changeInspectionPage = (page: number) => {
  const target = Math.max(1, Math.min(page, inspectionTotalPages.value));
  inspectionPage.value = target;
  loadInspections();
};

const buildParams = () => {
  return {
    startAt: filters.startAt ? new Date(filters.startAt).toISOString() : undefined,
    endAt: filters.endAt ? new Date(filters.endAt).toISOString() : undefined,
    timeRange: filters.timeRange || undefined
  };
};

const exportSummary = async () => {
  const { data } = await api.get("/reports/summary/export", {
    params: buildParams(),
    responseType: "blob"
  });
  const blob = new Blob([data], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = `report-summary-${formatDate(new Date())}.csv`;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
};

const trendWidth = (value: number) => {
  if (!value) return "10%";
  const max = Math.max(...flightTrends.value.map((item) => item.value), value);
  const percent = Math.max(10, Math.round((value / max) * 100));
  return `${percent}%`;
};

const formatRate = (value: number) => {
  if (!value) return "0%";
  return `${Math.round(value * 100)}%`;
};

const formatDistance = (value?: number) => {
  if (value == null || Number.isNaN(value)) return "0.00";
  return value.toFixed(2);
};

const formatTrendValue = (value?: number) => {
  if (value == null || Number.isNaN(value)) return "0";
  return filters.metric === "flightDistance" ? formatDistance(value) : String(value);
};

const formatTime = (value?: string) => {
  if (!value) return "-";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return date.toLocaleString();
};

const formatDate = (date: Date) => {
  const yyyy = date.getFullYear();
  const mm = String(date.getMonth() + 1).padStart(2, "0");
  const dd = String(date.getDate()).padStart(2, "0");
  return `${yyyy}${mm}${dd}`;
};

onMounted(loadAll);
</script>

<style scoped>
.caliber-panel {
  margin-bottom: 8px;
}

.caliber-list {
  margin: 0;
  padding-left: 18px;
  color: #c9d7ea;
  line-height: 1.8;
}

.caliber-list strong {
  color: #f3f8ff;
}

.toolbar__actions {
  display: flex;
  gap: 10px;
}

.report-form {
  margin-bottom: 16px;
}
</style>
