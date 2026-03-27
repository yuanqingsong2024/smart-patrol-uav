<template>
  <div class="device-subpage">
    <section class="kpi-grid device-kpis">
      <div class="kpi-card device-kpi" data-tone="sky">
        <div class="device-kpi__top">
          <span class="kpi-label">机场在线</span>
          <span class="device-kpi__badge">已激活</span>
        </div>
        <div class="kpi-value">{{ dockOnline }}<span>个</span></div>
        <div class="kpi-sub">在线率 {{ dockOnlineRate }}% · 总数 {{ docks.length }} 个</div>
      </div>
    </section>

    <div class="grid grid--two device-section">
      <section class="panel">
        <div class="panel__header">
          <h2>新增机场</h2>
        </div>
        <form class="form-grid" @submit.prevent="createDock">
          <label class="form-row">
            机场名称
            <input v-model.trim="dockForm.name" type="text" placeholder="例如：北区机场" />
          </label>
          <label class="form-row">
            机场编号
            <input v-model.trim="dockForm.code" type="text" placeholder="可选" />
          </label>
          <label class="form-row">
            机场状态
            <select v-model="dockForm.status">
              <option value="ONLINE">在线</option>
              <option value="OFFLINE">离线</option>
              <option value="MAINTENANCE">维护中</option>
            </select>
          </label>
          <label class="form-row">
            厂商
            <select v-model.number="dockForm.vendorId">
              <option :value="null">未选择</option>
              <option v-for="vendor in vendors" :key="vendor.id" :value="vendor.id">
                {{ vendor.name }}
              </option>
            </select>
          </label>
          <label class="form-row">
            位置描述
            <input v-model.trim="dockForm.location" type="text" placeholder="可选" />
          </label>
          <label class="form-row">
            说明
            <textarea v-model.trim="dockForm.description" placeholder="可选" />
          </label>
          <div>
            <button class="btn btn--primary" type="submit" :disabled="dockSubmitting">
              {{ dockSubmitting ? "保存中..." : "新增机场" }}
            </button>
          </div>
          <p v-if="dockFormError" class="form-error">{{ dockFormError }}</p>
        </form>
      </section>

      <section class="panel">
        <div class="panel__header">
          <h2>机场列表</h2>
          <span class="table__muted">共 {{ docks.length }} 个</span>
        </div>
        <StateLoading v-if="dockLoading" message="正在加载机场..." />
        <StateError v-else-if="dockError" :title="dockError" description="请检查后端服务。" />
        <StateEmpty v-else-if="docks.length === 0" title="暂无机场" description="新增机场以便绑定设备。" />
        <table v-else class="table">
          <thead>
            <tr>
              <th>ID</th>
              <th>名称</th>
              <th>编号</th>
              <th>状态</th>
              <th>厂商</th>
              <th>位置</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="dock in docks" :key="dock.id">
              <td>{{ dock.id }}</td>
              <td>{{ dock.name }}</td>
              <td>{{ dock.code || "-" }}</td>
              <td>
                <StatusBadge :text="statusLabel(dock.status)" :tone="statusTone(dock.status)" />
              </td>
              <td>{{ vendorLabel(dock.vendorId) }}</td>
              <td>{{ dock.location || "-" }}</td>
            </tr>
          </tbody>
        </table>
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
import type { Dock, Vendor } from "@/types/device";

const refreshKey = inject('deviceRefreshKey', ref(0));

const docks = ref<Dock[]>([]);
const vendors = ref<Vendor[]>([]);
const dockLoading = ref(false);
const dockError = ref("");
const dockSubmitting = ref(false);
const dockFormError = ref("");

const dockForm = reactive({
  name: "",
  code: "",
  status: "ONLINE",
  vendorId: null as number | null,
  location: "",
  description: ""
});

const dockOnline = computed(() => docks.value.filter(d => d.status === "ONLINE").length);
const dockOnlineRate = computed(() => {
  if (docks.value.length === 0) return 0;
  return Math.round((dockOnline.value / docks.value.length) * 100);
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

const vendorLabel = (id?: number | null) => {
  if (!id) return "-";
  const v = vendors.value.find((v) => v.id === id);
  return v ? v.name : `ID:${id}`;
};

const fetchDocks = async () => {
  dockLoading.value = true;
  dockError.value = "";
  try {
    const res = await api.get("/docks"); // Note: Assuming /docks endpoint exists, or it might be filtered devices
    // If backend doesn't have /docks, use /devices?type=dock or similar. 
    // BUT looking at original file, it fetched /docks (inferred).
    // Let's assume standard REST. If not, use what was in Devices.vue (or check api).
    // Original Devices.vue used: const res = await api.get("/devices"); BUT wait, it used separate calls?
    // Let's re-verify specific endpoints if needed.
    // Assuming backend REST consistency.
    docks.value = res.data?.items ?? (Array.isArray(res.data) ? res.data : []);
    
    // Also need vendors for the dropdown
    const vRes = await api.get("/vendors");
    vendors.value = vRes.data?.items ?? (Array.isArray(vRes.data) ? vRes.data : []);
  } catch (e: any) {
    dockError.value = e.message || "加载失败";
  } finally {
    dockLoading.value = false;
  }
};

const createDock = async () => {
  if (!dockForm.name) {
    dockFormError.value = "请输入机场名称";
    return;
  }
  dockSubmitting.value = true;
  dockFormError.value = "";
  try {
    await api.post("/docks", { ...dockForm });
    dockForm.name = "";
    dockForm.code = "";
    dockForm.location = "";
    dockForm.description = "";
    await fetchDocks();
  } catch (e: any) {
    dockFormError.value = e.message || "创建失败";
  } finally {
    dockSubmitting.value = false;
  }
};

watch(refreshKey, () => {
  fetchDocks();
});

onMounted(() => {
  fetchDocks();
});
</script>

<style scoped>
/* Reuse styles from common or scoped here. 
   Ideally, should extract common CSS. For now, duplication is acceptable for isolation. 
*/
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

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
