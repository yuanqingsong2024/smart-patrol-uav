<template>
  <div class="device-subpage">
    <div class="grid grid--two device-section">
      <section class="panel">
        <div class="panel__header">
          <h2>新建计划</h2>
        </div>
        <form class="form-grid" @submit.prevent="createPlan">
          <label class="form-row">
            目标类型
            <select v-model="planForm.targetType">
              <option value="DEVICE">设备</option>
              <option value="DOCK">机场</option>
            </select>
          </label>
          <label class="form-row">
            目标对象
            <select v-model.number="planForm.targetId">
              <option :value="null">未选择</option>
              <option v-for="target in planTargets" :key="target.id" :value="target.id">
                {{ planForm.targetType === "DEVICE" ? targetLabel(target, "device") : targetLabel(target, "dock") }}
              </option>
            </select>
          </label>
          <label class="form-row">
            计划标题
            <input v-model.trim="planForm.title" type="text" placeholder="例如：季度维护" />
          </label>
          <label class="form-row">
            计划时间
            <input v-model="planForm.scheduledAt" type="datetime-local" />
          </label>
          <label class="form-row">
            说明
            <textarea v-model.trim="planForm.description" placeholder="可选" />
          </label>
          <div>
            <button class="btn btn--primary" type="submit" :disabled="planSubmitting">
              {{ planSubmitting ? "保存中..." : "新增计划" }}
            </button>
          </div>
          <p v-if="planError" class="form-error">{{ planError }}</p>
        </form>
      </section>

      <section class="panel">
        <div class="panel__header">
          <h2>计划列表</h2>
          <span class="table__muted">共 {{ plans.length }} 条</span>
        </div>
        <StateLoading v-if="planLoading" message="正在加载计划..." />
        <StateEmpty v-else-if="plans.length === 0" title="暂无维护计划" description="创建维护计划以便跟踪。" />
        <table v-else class="table">
          <thead>
            <tr>
              <th>ID</th>
              <th>目标</th>
              <th>标题</th>
              <th>计划时间</th>
              <th>状态</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="plan in plans" :key="plan.id">
              <td>{{ plan.id }}</td>
              <td>{{ planTargetLabel(plan) }}</td>
              <td>{{ plan.title }}</td>
              <td>{{ formatDate(plan.scheduledAt) }}</td>
              <td>
                <StatusBadge :text="planStatusLabel(plan.status)" :tone="planStatusTone(plan.status)" />
              </td>
            </tr>
          </tbody>
        </table>
      </section>
    </div>

    <div class="grid grid--two device-section">
      <section class="panel">
        <div class="panel__header">
          <h2>新建记录</h2>
        </div>
        <form class="form-grid" @submit.prevent="createRecord">
          <label class="form-row">
            关联计划
            <select v-model.number="recordForm.planId">
              <option :value="null">未关联</option>
              <option v-for="plan in plans" :key="plan.id" :value="plan.id">
                #{{ plan.id }} {{ plan.title }}
              </option>
            </select>
          </label>
          <label class="form-row">
            目标类型
            <select v-model="recordForm.targetType">
              <option value="DEVICE">设备</option>
              <option value="DOCK">机场</option>
            </select>
          </label>
          <label class="form-row">
            目标对象
            <select v-model.number="recordForm.targetId">
              <option :value="null">未选择</option>
              <option v-for="target in recordTargets" :key="target.id" :value="target.id">
                {{ recordForm.targetType === "DEVICE" ? targetLabel(target, "device") : targetLabel(target, "dock") }}
              </option>
            </select>
          </label>
          <label class="form-row">
            执行时间
            <input v-model="recordForm.performedAt" type="datetime-local" />
          </label>
          <label class="form-row">
            维护人员
            <input v-model.trim="recordForm.engineer" type="text" placeholder="可选" />
          </label>
          <label class="form-row">
            结果
            <select v-model="recordForm.result">
              <option value="PASS">通过</option>
              <option value="FAIL">失败</option>
            </select>
          </label>
          <label class="form-row">
            记录说明
            <textarea v-model.trim="recordForm.notes" placeholder="可选" />
          </label>
          <div>
            <button class="btn btn--primary" type="submit" :disabled="recordSubmitting">
              {{ recordSubmitting ? "保存中..." : "新增记录" }}
            </button>
          </div>
          <p v-if="recordError" class="form-error">{{ recordError }}</p>
        </form>
      </section>

      <section class="panel">
        <div class="panel__header">
          <h2>记录列表</h2>
          <span class="table__muted">共 {{ records.length }} 条</span>
        </div>
        <StateLoading v-if="recordLoading" message="正在加载记录..." />
        <StateEmpty v-else-if="records.length === 0" title="暂无维护记录" description="维护记录将用于追溯与统计。" />
        <table v-else class="table">
          <thead>
            <tr>
              <th>ID</th>
              <th>目标</th>
              <th>执行时间</th>
              <th>结果</th>
              <th>人员</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="record in records" :key="record.id">
              <td>{{ record.id }}</td>
              <td>{{ recordTargetLabel(record) }}</td>
              <td>{{ formatDate(record.performedAt) }}</td>
              <td>{{ record.result || "-" }}</td>
              <td>{{ record.engineer || "-" }}</td>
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
import StateLoading from "@/components/StateLoading.vue";
import StatusBadge from "@/components/StatusBadge.vue";
import type { Device, Dock, MaintenancePlan, MaintenanceRecord } from "@/types/device";

const refreshKey = inject('deviceRefreshKey', ref(0));

const devices = ref<Device[]>([]);
const docks = ref<Dock[]>([]);
const plans = ref<MaintenancePlan[]>([]);
const records = ref<MaintenanceRecord[]>([]);

const planLoading = ref(false);
const recordLoading = ref(false);
const planError = ref("");
const recordError = ref("");
const planSubmitting = ref(false);
const recordSubmitting = ref(false);

const planForm = reactive({
  targetType: "DEVICE",
  targetId: null as number | null,
  title: "",
  scheduledAt: "",
  description: ""
});

const recordForm = reactive({
  planId: null as number | null,
  targetType: "DEVICE",
  targetId: null as number | null,
  performedAt: "",
  engineer: "",
  result: "PASS",
  notes: ""
});

const planTargets = computed(() => {
  return planForm.targetType === "DEVICE" ? devices.value : docks.value;
});

const recordTargets = computed(() => {
  return recordForm.targetType === "DEVICE" ? devices.value : docks.value;
});

const formatDate = (dateString?: string | null) => {
  if (!dateString) return "-";
  return new Date(dateString).toLocaleString();
};

const targetLabel = (item: any, type: string) => {
  if (type === "device") return item.name || item.serialNumber;
  return item.name;
};

const planTargetLabel = (plan: MaintenancePlan) => {
  const list = plan.targetType === "DEVICE" ? devices.value : docks.value;
  const item = list.find((x: any) => x.id === plan.targetId);
  if (!item) return `${plan.targetType}:${plan.targetId}`;
  return targetLabel(item, plan.targetType.toLowerCase());
};

const recordTargetLabel = (record: MaintenanceRecord) => {
    const list = record.targetType === "DEVICE" ? devices.value : docks.value;
    const item = list.find((x: any) => x.id === record.targetId);
    if (!item) return `${record.targetType}:${record.targetId}`;
    return targetLabel(item, record.targetType.toLowerCase());
};

const planStatusLabel = (status?: string | null) => {
  return status === "COMPLETED" ? "已完成" : "计划中";
};

const planStatusTone = (status?: string | null) => {
  return status === "COMPLETED" ? "success" : "warning";
};

const fetchData = async () => {
  planLoading.value = true;
  recordLoading.value = true;
  try {
    const [dRes, dockRes, pRes, rRes] = await Promise.all([
      api.get("/devices"),
      api.get("/docks"),
      api.get("/maintenance/plans"), // Assuming endpoints
      api.get("/maintenance/records")  // Assuming endpoints
    ]);
    devices.value = dRes.data?.items ?? (Array.isArray(dRes.data) ? dRes.data : []);
    docks.value = dockRes.data?.items ?? (Array.isArray(dockRes.data) ? dockRes.data : []);
    plans.value = pRes.data?.items ?? (Array.isArray(pRes.data) ? pRes.data : []);
    records.value = rRes.data?.items ?? (Array.isArray(rRes.data) ? rRes.data : []);
  } catch (e: any) {
    // console.error(e);
  } finally {
    planLoading.value = false;
    recordLoading.value = false;
  }
};

const createPlan = async () => {
    if (!planForm.title || !planForm.targetId) {
        planError.value = "请完善信息";
        return;
    }
    planSubmitting.value = true;
    planError.value = "";
    try {
        await api.post("/maintenance/plans", { ...planForm });
        planForm.title = "";
        planForm.description = "";
        planForm.scheduledAt = "";
        await fetchData();
    } catch (e: any) {
        planError.value = e.message || "创建失败";
    } finally {
        planSubmitting.value = false;
    }
};

const createRecord = async () => {
    if (!recordForm.targetId) {
        recordError.value = "请选择维护对象";
        return;
    }
    recordSubmitting.value = true;
    recordError.value = "";
    try {
        await api.post("/maintenance/records", { ...recordForm });
        recordForm.notes = "";
        recordForm.engineer = "";
        await fetchData();
    } catch (e: any) {
        recordError.value = e.message || "创建失败";
    } finally {
        recordSubmitting.value = false;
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
