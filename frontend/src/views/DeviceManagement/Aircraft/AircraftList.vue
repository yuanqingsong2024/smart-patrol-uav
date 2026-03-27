<template>
  <div class="device-subpage">
    <section class="kpi-grid device-kpis">
      <div class="kpi-card device-kpi" data-tone="primary">
        <div class="device-kpi__top">
          <span class="kpi-label">设备在线</span>
          <span class="device-kpi__badge">运行中</span>
        </div>
        <div class="kpi-value">{{ deviceOnline }}<span>台</span></div>
        <div class="kpi-sub">在线率 {{ deviceOnlineRate }}% · 总数 {{ devices.length }} 台</div>
      </div>
    </section>

    <div class="grid grid--two device-section">
      <section class="panel">
        <div class="panel__header">
          <h2>新建设备</h2>
        </div>
        <form class="form-grid" @submit.prevent="createDevice">
          <label class="form-row">
            设备序列号
            <input v-model.trim="deviceForm.serialNumber" type="text" placeholder="例如：SN-001" />
          </label>
          <label class="form-row">
            设备名称
            <input v-model.trim="deviceForm.name" type="text" placeholder="可选" />
          </label>
          <label class="form-row">
            当前状态
            <select v-model="deviceForm.status">
              <option value="ONLINE">在线</option>
              <option value="OFFLINE">离线</option>
              <option value="MAINTENANCE">维护中</option>
            </select>
          </label>
          <label class="form-row">
            电量 (%)
            <input v-model.number="deviceForm.batteryLevel" type="number" min="0" max="100" placeholder="0-100" />
          </label>
          <div>
            <button class="btn btn--primary" type="submit" :disabled="deviceSubmitting">
              {{ deviceSubmitting ? "保存中..." : "创建设备" }}
            </button>
          </div>
          <p v-if="deviceFormError" class="form-error">{{ deviceFormError }}</p>
        </form>
      </section>

      <section class="panel">
        <div class="panel__header">
          <h2>设备清单</h2>
          <span class="table__muted">共 {{ devices.length }} 台</span>
        </div>
        <StateLoading v-if="deviceLoading" message="正在加载设备..." />
        <StateError v-else-if="deviceError" :title="deviceError" description="请稍后重试或检查后端服务。" />
        <StateEmpty v-else-if="devices.length === 0" title="暂无设备" description="创建首台设备后即可开始计划与任务。" />
        <table v-else class="table">
          <thead>
            <tr>
              <th>ID</th>
              <th>序列号</th>
              <th>名称</th>
              <th>状态</th>
              <th>电量</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="device in devices" :key="device.id">
              <td>{{ device.id }}</td>
              <td>{{ device.serialNumber }}</td>
              <td>{{ device.name || "-" }}</td>
              <td>
                <StatusBadge :text="statusLabel(device.status)" :tone="statusTone(device.status)" />
              </td>
              <td>{{ device.batteryLevel ?? "-" }}</td>
              <td>
                <button class="btn btn--ghost btn--sm" type="button" @click="openDeviceDetail(device)">查看</button>
              </td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>

    <div v-if="selectedDevice" class="detail-overlay" @click.self="selectedDevice = null">
      <section class="detail-card">
        <div class="panel__header">
          <h2>设备详情</h2>
          <button class="btn btn--ghost btn--sm" type="button" @click="selectedDevice = null">关闭</button>
        </div>
        <div class="detail-grid">
          <div class="detail-item">
            <span>设备 ID</span>
            <strong>{{ selectedDevice.id }}</strong>
          </div>
          <div class="detail-item">
            <span>序列号</span>
            <strong>{{ selectedDevice.serialNumber }}</strong>
          </div>
          <div class="detail-item">
            <span>设备名称</span>
            <strong>{{ selectedDevice.name || "-" }}</strong>
          </div>
          <div class="detail-item">
            <span>当前状态</span>
            <strong>{{ statusLabel(selectedDevice.status) }}</strong>
          </div>
          <div class="detail-item">
            <span>电量</span>
            <strong>{{ selectedDevice.batteryLevel ?? "-" }}</strong>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, inject, watch } from "vue";
import api from "@/services/api";
import StateEmpty from "@/components/StateEmpty.vue";
import StateError from "@/components/StateError.vue";
import StateLoading from "@/components/StateLoading.vue";
import StatusBadge from "@/components/StatusBadge.vue";
import type { Device } from "@/types/device";

const refreshKey = inject('deviceRefreshKey', ref(0));

const devices = ref<Device[]>([]);
const deviceLoading = ref(false);
const deviceError = ref("");
const deviceSubmitting = ref(false);
const deviceFormError = ref("");
const selectedDevice = ref<Device | null>(null);

const deviceForm = reactive({
  serialNumber: "",
  name: "",
  status: "ONLINE",
  batteryLevel: 100
});

const deviceOnline = computed(() => devices.value.filter(d => d.status === "ONLINE").length);
const deviceOnlineRate = computed(() => {
  if (devices.value.length === 0) return 0;
  return Math.round((deviceOnline.value / devices.value.length) * 100);
});

const statusLabel = (status?: string | null) => {
  switch (status) {
    case "ONLINE": return "在线";
    case "OFFLINE": return "离线";
    case "MAINTENANCE": return "维护中";
    default: return "未知";
  }
};

const statusTone = (status?: string | null) => {
  switch (status) {
    case "ONLINE": return "success";
    case "OFFLINE": return "critical";
    case "MAINTENANCE": return "warning";
    default: return "neutral";
  }
};

const fetchDevices = async () => {
  deviceLoading.value = true;
  deviceError.value = "";
  try {
    const res = await api.get("/devices");
    devices.value = res.data?.items ?? (Array.isArray(res.data) ? res.data : []);
  } catch (e: any) {
    deviceError.value = e.message || "加载失败";
  } finally {
    deviceLoading.value = false;
  }
};

const createDevice = async () => {
  if (!deviceForm.serialNumber) {
    deviceFormError.value = "请输入设备序列号";
    return;
  }
  deviceSubmitting.value = true;
  deviceFormError.value = "";
  try {
    await api.post("/devices", { ...deviceForm });
    deviceForm.serialNumber = "";
    deviceForm.name = "";
    deviceForm.batteryLevel = 100;
    await fetchDevices();
  } catch (e: any) {
    deviceFormError.value = e.message || "创建失败";
  } finally {
    deviceSubmitting.value = false;
  }
};

const openDeviceDetail = (device: Device) => {
  selectedDevice.value = device;
};

watch(refreshKey, () => {
  fetchDevices();
});

onMounted(() => {
  fetchDevices();
});
</script>

<style scoped>
.device-subpage {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 20px;
}

.kpi-card {
  background: rgba(9, 16, 28, 0.6);
  border: 1px solid rgba(0, 121, 254, 0.2);
  border-radius: 12px;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  position: relative;
  overflow: hidden;
}

.kpi-card::before {
  content: "";
  position: absolute;
  top: 0;
  left: 0;
  width: 4px;
  height: 100%;
}

.kpi-card[data-tone="primary"]::before { background: var(--sp-primary); }
.kpi-card[data-tone="sky"]::before { background: #00d5ff; }
.kpi-card[data-tone="mint"]::before { background: #00ff9d; }

.device-kpi__top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.kpi-label {
  font-size: 14px;
  color: var(--sp-text-muted);
}

.device-kpi__badge {
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 99px;
  background: rgba(0, 121, 254, 0.1);
  color: #e6f0ff;
}

.kpi-value {
  font-size: 32px;
  font-weight: 700;
  color: #e6f0ff;
  letter-spacing: -0.5px;
}

.kpi-value span {
  font-size: 14px;
  color: var(--sp-text-muted);
  font-weight: 400;
  margin-left: 4px;
}

.kpi-sub {
  font-size: 12px;
  color: var(--sp-text-muted);
}

.grid {
  display: grid;
  gap: 24px;
}

.grid--two {
  grid-template-columns: 1fr 2fr;
}

@media (max-width: 1024px) {
  .grid--two {
    grid-template-columns: 1fr;
  }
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

.table__muted {
  font-size: 13px;
  color: var(--sp-text-muted);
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

.form-row input,
.form-row select,
.form-row textarea {
  background: rgba(0, 0, 0, 0.2);
  border: 1px solid rgba(0, 121, 254, 0.2);
  border-radius: 6px;
  padding: 8px 12px;
  color: #e6f0ff;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
}

.form-row input:focus,
.form-row select:focus,
.form-row textarea:focus {
  border-color: var(--sp-primary);
}

.form-error {
  color: #ff4d4f;
  font-size: 13px;
  margin: 0;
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

.table tr:last-child td {
  border-bottom: none;
}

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
  transition: all 0.2s ease;
  white-space: nowrap;
}

.btn--primary {
  background: var(--sp-primary);
  border: 1px solid var(--sp-primary);
  color: #fff;
  box-shadow: 0 2px 8px rgba(0, 121, 254, 0.3);
}

.btn--primary:hover {
  background: #0060cb;
  border-color: #0060cb;
}

.btn--ghost {
  background: transparent;
  border: 1px solid rgba(0, 121, 254, 0.3);
  color: #e6f0ff;
}

.btn--ghost:hover {
  border-color: rgba(0, 121, 254, 0.6);
  background: rgba(0, 121, 254, 0.1);
}

.btn--sm {
  height: 28px;
  font-size: 12px;
  padding: 0 10px;
}

.detail-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  display: grid;
  place-items: center;
  z-index: 50;
}

.detail-card {
  width: min(560px, calc(100vw - 32px));
  background: rgba(9, 16, 28, 0.95);
  border: 1px solid rgba(0, 121, 254, 0.25);
  border-radius: 12px;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.detail-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
  border: 1px solid rgba(0, 121, 254, 0.15);
  border-radius: 8px;
  padding: 10px;
}

.detail-item span {
  font-size: 12px;
  color: var(--sp-text-muted);
}

.detail-item strong {
  font-size: 14px;
  color: #e6f0ff;
}

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
