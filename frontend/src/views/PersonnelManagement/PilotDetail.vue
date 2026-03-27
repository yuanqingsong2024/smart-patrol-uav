<template>
  <div class="pilot-detail-page">
    <div class="back-link">
      <button class="btn btn--ghost btn--sm" @click="goBack">← 返回列表</button>
    </div>

    <section class="panel" v-if="pilot">
      <div class="panel__header">
        <h2>飞手详情</h2>
        <span class="table__muted">ID: {{ pilot.id }}</span>
      </div>
      <div class="detail-grid">
        <div>
          <h3>基础信息</h3>
          <div class="detail-list">
            <div>姓名：{{ pilot.name }}</div>
            <div>状态：<span class="badge" :data-tone="statusTone(pilot.status)">{{ mapPilotStatus(pilot.status) }}</span></div>
            <div>证照编号：{{ pilot.licenseNo || "-" }}</div>
            <div>证照类型：{{ pilot.licenseType || "-" }}</div>
            <div>证照状态：<span class="badge" :data-tone="licenseTone(pilot.licenseStatus)">{{ mapLicenseStatus(pilot.licenseStatus) }}</span></div>
            <div>有效期：{{ formatDateRange(pilot.validFrom, pilot.validTo) }}</div>
          </div>
        </div>
        <div>
          <h3>飞行统计</h3>
          <div class="stats-grid">
            <div class="stat-card">
              <div class="stat-card__label">飞行次数</div>
              <div class="stat-card__value">{{ stats.flightCount ?? 0 }}</div>
            </div>
            <div class="stat-card">
              <div class="stat-card__label">飞行时长(分钟)</div>
              <div class="stat-card__value">{{ stats.flightTimeTotal ?? 0 }}</div>
            </div>
            <div class="stat-card">
              <div class="stat-card__label">飞行里程(km)</div>
              <div class="stat-card__value">{{ stats.flightDistanceTotal ?? 0 }}</div>
            </div>
            <div class="stat-card">
              <div class="stat-card__label">完成率</div>
              <div class="stat-card__value">{{ formatRate(stats.taskCompletionRate) }}</div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <div v-if="loading" class="loading-state">加载中...</div>

    <section class="panel" v-if="pilot">
      <AssignmentList :pilot-id="pilot.id" @toast="showToast" />
    </section>

    <section class="panel" v-if="pilot">
      <FlightRecordList :pilot-id="pilot.id" @toast="showToast" />
    </section>

    <div v-if="toast" class="toast">{{ toast }}</div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import api from "@/services/api";
import type { Pilot, PilotStats } from "@/types/personnel";
import AssignmentList from "./Components/AssignmentList.vue";
import FlightRecordList from "./Components/FlightRecordList.vue";

const route = useRoute();
const router = useRouter();
const pilotId = Number(route.params.id);

const pilot = ref<Pilot | null>(null);
const stats = ref<PilotStats>({});
const loading = ref(false);
const toast = ref("");

const loadData = async () => {
  if (!pilotId) return;
  loading.value = true;
  try {
    const [{ data: detail }, { data: statsData }] = await Promise.all([
      api.get(`/pilots/${pilotId}`),
      api.get(`/pilots/${pilotId}/stats`)
    ]);
    pilot.value = detail.data ?? detail;
    stats.value = statsData.data ?? statsData ?? {};
  } catch (e) {
      showToast("加载失败");
  } finally {
    loading.value = false;
  }
};

const goBack = () => {
    router.push({ name: 'PilotList' });
};

const showToast = (message: string) => {
  toast.value = message;
  setTimeout(() => (toast.value = ""), 2000);
};

const mapPilotStatus = (status?: string | null) => {
  if (!status) return "未知";
  if (status.toUpperCase() === "AVAILABLE") return "可分配";
  if (status.toUpperCase() === "ASSIGNED") return "已分配";
  return "不可用";
};

const mapLicenseStatus = (status?: string | null) => {
  if (!status) return "未知";
  if (status.toUpperCase() === "VALID") return "有效";
  if (status.toUpperCase() === "EXPIRED") return "过期";
  return "停用";
};

const statusTone = (status?: string | null) => {
  if (!status) return "neutral";
  const value = status.toUpperCase();
  if (value === "AVAILABLE") return "positive";
  if (value === "ASSIGNED") return "warning";
  return "danger";
};

const licenseTone = (status?: string | null) => {
  if (!status) return "neutral";
  const value = status.toUpperCase();
  if (value === "VALID") return "positive";
  if (value === "EXPIRED") return "danger";
  return "warning";
};

const formatDate = (value?: string | null) => {
  if (!value) return "-";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
};

const formatDateRange = (start?: string | null, end?: string | null) => {
  const startText = start ? formatDate(start) : "-";
  const endText = end ? formatDate(end) : "-";
  return `${startText} ~ ${endText}`;
};

const formatRate = (value?: number) => {
  if (value == null) return "0%";
  return `${Math.round(value * 100)}%`;
};

onMounted(() => {
    loadData();
});
</script>

<style scoped>
.pilot-detail-page {
    display: flex;
    flex-direction: column;
    gap: 24px;
}
.back-link {
    margin-bottom: -12px;
}
.panel {
  background: rgba(9, 16, 28, 0.6);
  border: 1px solid rgba(0, 121, 254, 0.2);
  border-radius: 12px;
  padding: 24px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.panel__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.panel__header h2 {
  font-size: 18px;
  font-weight: 600;
  color: #e6f0ff;
  margin: 0;
}
.detail-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 24px;
}
.detail-list {
  display: grid;
  gap: 12px;
  color: #e6f0ff;
  font-size: 14px;
  margin-top: 12px;
}
.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: 12px;
  margin-top: 12px;
}
.stat-card {
    background: rgba(0, 0, 0, 0.2);
    border: 1px solid rgba(0, 121, 254, 0.2);
    padding: 12px;
    border-radius: 8px;
}
.stat-card__label {
    font-size: 12px;
    color: var(--sp-text-muted);
}
.stat-card__value {
    font-size: 20px;
    font-weight: 600;
    color: #e6f0ff;
    margin-top: 4px;
}
.badge {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.1);
}
.badge[data-tone="positive"] { background: rgba(0, 255, 157, 0.15); color: #00ff9d; }
.badge[data-tone="warning"] { background: rgba(255, 170, 0, 0.15); color: #ffaa00; }
.badge[data-tone="danger"] { background: rgba(255, 77, 79, 0.15); color: #ff4d4f; }
.badge[data-tone="neutral"] { background: rgba(255, 255, 255, 0.1); color: #ccc; }
.btn {
  height: 36px;
  padding: 0 16px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.btn--ghost {
  background: transparent;
  border: 1px solid rgba(0, 121, 254, 0.3);
  color: #e6f0ff;
}
.btn--sm {
    height: 28px;
    padding: 0 12px;
    font-size: 12px;
}
.loading-state {
    text-align: center;
    color: var(--sp-text-muted);
    padding: 20px;
}
.table__muted {
    font-size: 13px;
    color: var(--sp-text-muted);
}
.toast {
  position: fixed;
  bottom: 24px;
  right: 24px;
  background: #333;
  color: #fff;
  padding: 12px 24px;
  border-radius: 8px;
  z-index: 1000;
}
</style>
