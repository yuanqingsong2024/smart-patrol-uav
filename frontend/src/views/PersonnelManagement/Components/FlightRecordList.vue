<template>
  <div class="component-container">
    <div class="panel__header spacer">
      <h2>飞行履历</h2>
      <button class="btn btn--primary" type="button" @click="toggleRecordForm">
        {{ showRecordForm ? "收起表单" : "新增履历" }}
      </button>
    </div>

    <form v-if="showRecordForm" class="form-grid section-form" @submit.prevent="createFlightRecord">
      <div class="form-row">
        <label>任务ID</label>
        <input v-model.number="recordForm.taskId" type="number" required />
      </div>
      <div class="form-row">
        <label>设备ID</label>
        <input v-model.number="recordForm.deviceId" type="number" required />
      </div>
      <div class="form-row">
        <label>航线ID</label>
        <input v-model.number="recordForm.routeId" type="number" />
      </div>
      <div class="form-row">
        <label>开始时间</label>
        <input v-model="recordForm.startAt" type="datetime-local" required />
      </div>
      <div class="form-row">
        <label>结束时间</label>
        <input v-model="recordForm.endAt" type="datetime-local" required />
      </div>
      <div class="form-row">
        <label>飞行时长(分钟)</label>
        <input v-model.number="recordForm.flightTimeMinutes" type="number" min="0" />
      </div>
      <div class="form-row">
        <label>飞行里程(km)</label>
        <input v-model.number="recordForm.flightDistanceKm" type="number" min="0" step="0.1" />
      </div>
      <div class="form-row">
        <label>结果</label>
        <select v-model="recordForm.result">
          <option value="completed">完成</option>
          <option value="failed">失败</option>
          <option value="canceled">取消</option>
        </select>
      </div>
      <div class="form-actions">
        <button class="btn btn--primary" type="submit" :disabled="recordCreating">提交</button>
        <button class="btn btn--ghost" type="button" @click="resetRecordForm">重置</button>
      </div>
    </form>

    <div v-if="recordLoading" class="table__muted">加载中...</div>
    <table v-else class="table">
      <thead>
        <tr>
          <th>任务ID</th>
          <th>设备ID</th>
          <th>航线ID</th>
          <th>开始</th>
          <th>结束</th>
          <th>时长(分钟)</th>
          <th>里程(km)</th>
          <th>结果</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in recordList" :key="item.id">
          <td>{{ item.taskId }}</td>
          <td>{{ item.deviceId }}</td>
          <td>{{ item.routeId || "-" }}</td>
          <td>{{ formatDate(item.startAt) }}</td>
          <td>{{ formatDate(item.endAt) }}</td>
          <td>{{ item.flightTimeMinutes ?? "-" }}</td>
          <td>{{ item.flightDistanceKm ?? "-" }}</td>
          <td>{{ mapFlightResult(item.result) }}</td>
        </tr>
        <tr v-if="recordList.length === 0">
          <td colspan="8" class="table__muted">暂无飞行履历</td>
        </tr>
      </tbody>
    </table>

    <div class="pagination" v-if="recordTotal > 0">
      <div class="pagination__info">第 {{ recordPage }} / {{ recordTotalPages }} 页，共 {{ recordTotal }} 条</div>
      <div class="pagination__controls">
        <button class="btn btn--ghost" type="button" :disabled="recordPage <= 1" @click="changeRecordPage(recordPage - 1)">
          上一页
        </button>
        <button
          class="btn btn--ghost"
          type="button"
          :disabled="recordPage >= recordTotalPages"
          @click="changeRecordPage(recordPage + 1)"
        >
          下一页
        </button>
        <select v-model.number="recordSize" @change="changeRecordPage(1)">
          <option :value="10">10条</option>
          <option :value="20">20条</option>
          <option :value="50">50条</option>
        </select>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch } from "vue";
import api from "@/services/api";
import type { FlightRecord } from "@/types/personnel";

const props = defineProps<{
  pilotId: number;
}>();

const emit = defineEmits(["toast"]);

const recordList = ref<FlightRecord[]>([]);
const recordLoading = ref(false);
const recordPage = ref(1);
const recordSize = ref(10);
const recordTotal = ref(0);
const recordTotalPages = computed(() => Math.max(1, Math.ceil(recordTotal.value / recordSize.value)));
const showRecordForm = ref(false);
const recordCreating = ref(false);

const recordForm = reactive({
  taskId: null as number | null,
  deviceId: null as number | null,
  routeId: null as number | null,
  startAt: "",
  endAt: "",
  flightTimeMinutes: null as number | null,
  flightDistanceKm: null as number | null,
  result: "completed"
});

const loadRecords = async () => {
  recordLoading.value = true;
  try {
    const { data } = await api.get(`/pilots/${props.pilotId}/flight-records`, {
      params: {
        page: recordPage.value,
        size: recordSize.value
      }
    });
    const payload = data.data ?? {};
    if (Array.isArray(payload.records)) {
      recordList.value = payload.records;
      recordTotal.value = payload.total ?? payload.records.length;
    } else if (Array.isArray(payload.items)) {
      recordList.value = payload.items;
      recordTotal.value = payload.total ?? payload.items.length;
    } else if (Array.isArray(payload)) {
      recordList.value = payload;
      recordTotal.value = payload.length;
    } else {
      recordList.value = [];
      recordTotal.value = 0;
    }
  } finally {
    recordLoading.value = false;
  }
};

const createFlightRecord = async () => {
  if (!recordForm.taskId || !recordForm.deviceId) {
    emit("toast", "请填写任务与设备");
    return;
  }
  recordCreating.value = true;
  try {
    await api.post(`/pilots/${props.pilotId}/flight-records`, {
      taskId: recordForm.taskId,
      deviceId: recordForm.deviceId,
      routeId: recordForm.routeId || null,
      startAt: new Date(recordForm.startAt).toISOString(),
      endAt: new Date(recordForm.endAt).toISOString(),
      flightTimeMinutes: recordForm.flightTimeMinutes ?? null,
      flightDistanceKm: recordForm.flightDistanceKm ?? null,
      result: recordForm.result
    });
    emit("toast", "履历已提交");
    resetRecordForm();
    showRecordForm.value = false;
    await loadRecords();
  } catch {
    emit("toast", "履历提交失败");
  } finally {
    recordCreating.value = false;
  }
};

const changeRecordPage = (page: number) => {
  const target = Math.max(1, Math.min(page, recordTotalPages.value));
  recordPage.value = target;
  loadRecords();
};

const resetRecordForm = () => {
  recordForm.taskId = null;
  recordForm.deviceId = null;
  recordForm.routeId = null;
  recordForm.startAt = "";
  recordForm.endAt = "";
  recordForm.flightTimeMinutes = null;
  recordForm.flightDistanceKm = null;
  recordForm.result = "completed";
};

const toggleRecordForm = () => {
    showRecordForm.value = !showRecordForm.value;
};

const formatDate = (value?: string | null) => {
  if (!value) return "-";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
};

const mapFlightResult = (value?: string | null) => {
  if (!value) return "-";
  const normalized = value.toUpperCase();
  if (normalized === "COMPLETED") return "完成";
  if (normalized === "FAILED") return "失败";
  if (normalized === "CANCELED") return "取消";
  return value;
};

watch(() => props.pilotId, () => {
    recordPage.value = 1;
    loadRecords();
});

onMounted(() => {
    loadRecords();
});
</script>

<style scoped>
/* Reuse styles or import common styles */
.component-container {
    display: flex;
    flex-direction: column;
    gap: 16px;
}
.panel__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.panel__header h2 {
    color: #e6f0ff;
    font-size: 16px; 
    margin: 0;
}
.section-form {
  padding-bottom: 16px;
  border-bottom: 1px dashed rgba(0, 121, 254, 0.2);
}
.form-grid {
    display: grid;
    gap: 16px;
    grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
}
.form-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  color: var(--sp-text-muted);
}
.form-row input, .form-row select {
  background: rgba(0, 0, 0, 0.2);
  border: 1px solid rgba(0, 121, 254, 0.2);
  border-radius: 6px;
  padding: 8px 12px;
  color: #e6f0ff;
  font-size: 14px;
}
.form-actions {
    display: flex;
    gap: 12px;
    grid-column: 1 / -1;
}
.table {
  width: 100%;
  border-collapse: collapse;
}
.table th {
  text-align: left;
  font-size: 12px;
  color: var(--sp-text-muted);
  padding: 12px 16px;
  border-bottom: 1px solid rgba(0, 121, 254, 0.2);
}
.table td {
  padding: 12px 16px;
  color: #e6f0ff;
  font-size: 14px;
  border-bottom: 1px solid rgba(0, 121, 254, 0.1);
}
.table__muted {
    font-size: 13px;
    color: var(--sp-text-muted);
    padding: 12px;
    text-align: center;
}
.btn {
  height: 32px;
  padding: 0 12px;
  border-radius: 6px;
  font-size: 13px;
  cursor: pointer;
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
.pagination {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-top: 16px;
    border-top: 1px solid rgba(0, 121, 254, 0.1);
}
.pagination__info {
    font-size: 13px;
    color: var(--sp-text-muted);
}
.pagination__controls {
    display: flex;
    gap: 8px;
    align-items: center;
}
.pagination__controls select {
    background: transparent;
    border: 1px solid rgba(0, 121, 254, 0.3);
    color: #e6f0ff;
    padding: 4px;
    border-radius: 4px;
}
</style>
