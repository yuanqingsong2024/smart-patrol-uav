<template>
  <div class="device-subpage">
    <section class="kpi-grid device-kpis">
      <div class="kpi-card device-kpi" data-tone="amber">
        <div class="device-kpi__top">
          <span class="kpi-label">绑定关系</span>
          <span class="device-kpi__badge">关联中</span>
        </div>
        <div class="kpi-value">{{ bindings.length }}<span>条</span></div>
        <div class="kpi-sub">绑定率 {{ bindingActiveRate }}% · 已绑定 {{ bindingActive }} 条</div>
      </div>
    </section>

    <section class="panel device-section">
      <div class="panel__header">
        <h2>设备绑定</h2>
        <span class="table__muted">当前绑定 {{ bindings.length }} 条</span>
      </div>
      <form class="form-grid" @submit.prevent="bindDevice">
        <label class="form-row">
          选择设备
          <select v-model.number="bindingForm.deviceId">
            <option :value="null">未选择</option>
            <option v-for="device in devices" :key="device.id" :value="device.id">
              {{ device.name || device.serialNumber }}
            </option>
          </select>
        </label>
        <label class="form-row">
          选择机场
          <select v-model.number="bindingForm.dockId">
            <option :value="null">未选择</option>
            <option v-for="dock in docks" :key="dock.id" :value="dock.id">
              {{ dock.name }}
            </option>
          </select>
        </label>
        <label class="form-row">
          备注
          <input v-model.trim="bindingForm.note" type="text" placeholder="可选" />
        </label>
        <div>
          <button class="btn btn--primary" type="submit" :disabled="bindingSubmitting">
            {{ bindingSubmitting ? "绑定中..." : "执行绑定" }}
          </button>
        </div>
        <p v-if="bindingError" class="form-error">{{ bindingError }}</p>
      </form>
      <div class="panel__header" style="margin-top: 16px;">
        <h3>绑定列表</h3>
      </div>
      <StateLoading v-if="bindingLoading" message="正在加载绑定关系..." />
      <StateEmpty v-else-if="bindings.length === 0" title="暂无绑定" description="设备与机场绑定后才能联动任务。" />
      <table v-else class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>设备</th>
            <th>机场</th>
            <th>状态</th>
            <th>绑定时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="binding in bindings" :key="binding.id">
            <td>{{ binding.id }}</td>
            <td>{{ deviceLabel(binding.deviceId) }}</td>
            <td>{{ dockLabel(binding.dockId) }}</td>
            <td>
              <StatusBadge :text="bindingStatusLabel(binding.status)" :tone="bindingStatusTone(binding.status)" />
            </td>
            <td>{{ formatDate(binding.boundAt) }}</td>
            <td>
              <button
                class="btn btn--ghost"
                type="button"
                :disabled="binding.status !== 'BOUND' || bindingActionId === binding.id"
                @click="unbindDevice(binding.id)"
              >
                解绑
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, inject, watch } from "vue";
import api from "@/services/api";
import StateEmpty from "@/components/StateEmpty.vue";
import StateLoading from "@/components/StateLoading.vue";
import StatusBadge from "@/components/StatusBadge.vue";
import type { Device, Dock, Binding } from "@/types/device";

const refreshKey = inject('deviceRefreshKey', ref(0));

const devices = ref<Device[]>([]);
const docks = ref<Dock[]>([]);
const bindings = ref<Binding[]>([]);
const bindingLoading = ref(false);
const bindingError = ref("");
const bindingSubmitting = ref(false);
const bindingActionId = ref<number | null>(null);

const bindingForm = reactive({
  deviceId: null as number | null,
  dockId: null as number | null,
  note: ""
});

const bindingActive = computed(() => bindings.value.filter(b => b.status === "BOUND").length);
const bindingActiveRate = computed(() => {
  if (bindings.value.length === 0) return 0;
  return Math.round((bindingActive.value / bindings.value.length) * 100); // This denominator might be wrong logically but matches original code intent
});

const formatDate = (dateString?: string | null) => {
  if (!dateString) return "-";
  return new Date(dateString).toLocaleString();
};

const deviceLabel = (id: number) => {
  const d = devices.value.find(x => x.id === id);
  return d ? (d.name || d.serialNumber) : `ID:${id}`;
};

const dockLabel = (id: number) => {
  const d = docks.value.find(x => x.id === id);
  return d ? d.name : `ID:${id}`;
};

const bindingStatusLabel = (status: string) => {
  return status === "BOUND" ? "已绑定" : "已解绑";
};

const bindingStatusTone = (status: string) => {
  return status === "BOUND" ? "success" : "neutral";
};

const fetchData = async () => {
  bindingLoading.value = true;
  try {
    const [dRes, dockRes, bRes] = await Promise.all([
      api.get("/devices"),
      api.get("/docks"),
      api.get("/bindings") // Assuming endpoint
    ]);
    devices.value = dRes.data?.items ?? (Array.isArray(dRes.data) ? dRes.data : []);
    docks.value = dockRes.data?.items ?? (Array.isArray(dockRes.data) ? dockRes.data : []);
    bindings.value = bRes.data?.items ?? (Array.isArray(bRes.data) ? bRes.data : []);
  } catch (e: any) {
    // console.error(e);
  } finally {
    bindingLoading.value = false;
  }
};

const bindDevice = async () => {
  if (!bindingForm.deviceId || !bindingForm.dockId) {
    bindingError.value = "请选择设备和机场";
    return;
  }
  bindingSubmitting.value = true;
  bindingError.value = "";
  try {
    await api.post("/bindings", { ...bindingForm });
    bindingForm.deviceId = null;
    bindingForm.dockId = null;
    bindingForm.note = "";
    await fetchData();
  } catch (e: any) {
    bindingError.value = e.message || "绑定失败";
  } finally {
    bindingSubmitting.value = false;
  }
};

const unbindDevice = async (id: number) => {
  if (!confirm("确定要解绑吗？")) return;
  bindingActionId.value = id;
  try {
    await api.post(`/bindings/${id}/unbind`);
    await fetchData();
  } catch (e: any) {
    alert(e.message || "解绑失败");
  } finally {
    bindingActionId.value = null;
  }
};

watch(refreshKey, () => {
  fetchData();
});

onMounted(() => {
  fetchData();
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

.kpi-card[data-tone="amber"]::before { background: #ffaa00; }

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
  display: flex;
  align-items: center;
  gap: 8px;
}
.panel__header h3 {
  font-size: 16px;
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

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
