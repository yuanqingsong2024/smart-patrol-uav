<template>
  <div class="component-container">
    <div class="panel__header spacer">
      <h2>任务分配</h2>
      <button class="btn btn--primary" type="button" @click="toggleAssignForm">
        {{ showAssignForm ? "收起表单" : "新增分配" }}
      </button>
    </div>

    <form v-if="showAssignForm" class="form-grid section-form" @submit.prevent="createAssignment">
      <div class="form-row">
        <label>任务ID</label>
        <input v-model.number="assignmentForm.taskId" type="number" placeholder="任务ID" required />
      </div>
      <div class="form-row">
        <label>设备</label>
        <select v-model.number="assignmentForm.deviceId">
          <option :value="null">请选择</option>
          <option v-for="device in devices" :key="device.id" :value="device.id">
            {{ device.name || device.serialNumber }}
          </option>
        </select>
      </div>
      <div class="form-row">
        <label>开始时间</label>
        <input v-model="assignmentForm.startAt" type="datetime-local" required />
      </div>
      <div class="form-row">
        <label>结束时间</label>
        <input v-model="assignmentForm.endAt" type="datetime-local" required />
      </div>
      <div class="form-actions">
        <button class="btn btn--primary" type="submit" :disabled="assignmentCreating">提交</button>
        <button class="btn btn--ghost" type="button" @click="resetAssignmentForm">重置</button>
      </div>
    </form>

    <div v-if="assignmentLoading" class="table__muted">加载中...</div>
    <table v-else class="table">
      <thead>
        <tr>
          <th>任务ID</th>
          <th>设备ID</th>
          <th>开始</th>
          <th>结束</th>
          <th>状态</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in assignmentList" :key="item.id">
          <td>{{ item.taskId }}</td>
          <td>{{ item.deviceId }}</td>
          <td>{{ formatDate(item.startAt) }}</td>
          <td>{{ formatDate(item.endAt) }}</td>
          <td>{{ mapAssignmentStatus(item.status) }}</td>
        </tr>
        <tr v-if="assignmentList.length === 0">
          <td colspan="5" class="table__muted">暂无分配记录</td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import api from "@/services/api";
import type { Assignment } from "@/types/personnel";
import type { Device } from "@/types/device";

const props = defineProps<{
  pilotId: number;
}>();

const emit = defineEmits(["toast"]);

const assignmentList = ref<Assignment[]>([]);
const assignmentLoading = ref(false);
const showAssignForm = ref(false);
const assignmentCreating = ref(false);
const devices = ref<Device[]>([]);

const assignmentForm = reactive({
  taskId: null as number | null,
  deviceId: null as number | null,
  startAt: "",
  endAt: ""
});

const loadDevices = async () => {
    try {
        const response = await api.get("/devices");
        const payload = response.data?.data ?? response.data;
        devices.value = Array.isArray(payload) ? payload : (payload?.items ?? []);
    } catch {
        // quiet fail
    }
};

const loadAssignments = async () => {
  assignmentLoading.value = true;
  try {
    const { data } = await api.get(`/pilots/${props.pilotId}/assignments`);
    const payload = data.data ?? data;
    assignmentList.value = Array.isArray(payload) ? payload : payload?.records ?? [];
  } finally {
    assignmentLoading.value = false;
  }
};

const createAssignment = async () => {
  if (!assignmentForm.taskId || !assignmentForm.deviceId) {
    emit("toast", "请填写任务与设备");
    return;
  }
  assignmentCreating.value = true;
  try {
    await api.post(`/pilots/${props.pilotId}/assignments`, {
      taskId: assignmentForm.taskId,
      deviceId: assignmentForm.deviceId,
      startAt: new Date(assignmentForm.startAt).toISOString(),
      endAt: new Date(assignmentForm.endAt).toISOString()
    });
    emit("toast", "分配已提交");
    resetAssignmentForm();
    showAssignForm.value = false;
    await loadAssignments();
  } catch {
    emit("toast", "分配失败");
  } finally {
    assignmentCreating.value = false;
  }
};

const resetAssignmentForm = () => {
  assignmentForm.taskId = null;
  assignmentForm.deviceId = null;
  assignmentForm.startAt = "";
  assignmentForm.endAt = "";
};

const toggleAssignForm = () => {
  showAssignForm.value = !showAssignForm.value;
};

const formatDate = (value?: string | null) => {
  if (!value) return "-";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString();
};

const mapAssignmentStatus = (status?: string | null) => {
  if (!status) return "-";
  if (status.toUpperCase() === "ASSIGNED") return "已分配";
  return status.toUpperCase();
};

onMounted(() => {
    loadAssignments();
    loadDevices();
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
</style>
