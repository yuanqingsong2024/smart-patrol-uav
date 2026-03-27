<template>
  <div class="pilot-list-page">
    <section class="toolbar">
      <div>
        <h1>人员设备</h1>
        <p>飞手档案、分配与飞行履历统一管理。</p>
      </div>
      <div class="toolbar__actions">
        <button class="btn btn--ghost" type="button" @click="loadPilots">刷新</button>
      </div>
    </section>

    <section class="panel">
      <div class="panel__header">
        <h2>飞手列表</h2>
        <button class="btn btn--primary" type="button" @click="togglePilotForm">
          {{ showPilotForm ? "收起表单" : "新增飞手" }}
        </button>
      </div>

      <form v-if="showPilotForm" class="form-grid section-form" @submit.prevent="createPilot">
        <div class="form-row">
          <label>姓名</label>
          <input v-model.trim="pilotForm.name" placeholder="飞手姓名" required />
        </div>
        <div class="form-row">
          <label>状态</label>
          <select v-model="pilotForm.status">
            <option value="available">可分配</option>
            <option value="assigned">已分配</option>
            <option value="unavailable">不可用</option>
          </select>
        </div>
        <div class="form-row">
          <label>证照编号</label>
          <input v-model.trim="pilotForm.licenseNo" placeholder="证照编号" />
        </div>
        <div class="form-row">
          <label>证照类型</label>
          <input v-model.trim="pilotForm.licenseType" placeholder="类型，如 A 类" />
        </div>
        <div class="form-row">
          <label>证照状态</label>
          <select v-model="pilotForm.licenseStatus">
            <option value="valid">有效</option>
            <option value="expired">过期</option>
            <option value="suspended">停用</option>
          </select>
        </div>
        <div class="form-row">
          <label>有效期开始</label>
          <input v-model="pilotForm.validFrom" type="date" />
        </div>
        <div class="form-row">
          <label>有效期结束</label>
          <input v-model="pilotForm.validTo" type="date" />
        </div>
        <div class="form-actions">
          <button class="btn btn--primary" type="submit" :disabled="pilotCreating">保存</button>
          <button class="btn btn--ghost" type="button" @click="resetPilotForm">重置</button>
        </div>
      </form>

      <div class="filter-row">
        <div class="form-row">
          <label>状态</label>
          <select v-model="pilotFilters.status">
            <option value="">全部</option>
            <option value="available">可分配</option>
            <option value="assigned">已分配</option>
            <option value="unavailable">不可用</option>
          </select>
        </div>
        <div class="form-row">
          <label>关键词</label>
          <input v-model="pilotFilters.keyword" placeholder="姓名/证照" />
        </div>
        <button class="btn btn--primary" type="button" @click="loadPilots">查询</button>
      </div>

      <div v-if="pilotLoading" class="table__muted">加载中...</div>
      <table v-else class="table">
        <thead>
          <tr>
            <th>姓名</th>
            <th>状态</th>
            <th>证照</th>
            <th>证照状态</th>
            <th>有效期</th>
            <th>飞手ID</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="pilot in pilotList"
            :key="pilot.id"
            class="table__row"
            @click="viewPilot(pilot.id)"
          >
            <td>{{ pilot.name }}</td>
            <td><span class="badge" :data-tone="statusTone(pilot.status)">{{ mapPilotStatus(pilot.status) }}</span></td>
            <td>{{ pilot.licenseNo || "-" }}</td>
            <td>
              <span class="badge" :data-tone="licenseTone(pilot.licenseStatus)">{{ mapLicenseStatus(pilot.licenseStatus) }}</span>
            </td>
            <td>{{ formatDateRange(pilot.validFrom, pilot.validTo) }}</td>
            <td class="table__muted">{{ pilot.id }}</td>
          </tr>
          <tr v-if="pilotList.length === 0">
            <td colspan="6" class="table__muted">暂无飞手数据</td>
          </tr>
        </tbody>
      </table>

      <div class="pagination" v-if="pilotTotal > 0">
        <div class="pagination__info">第 {{ pilotPage }} / {{ pilotTotalPages }} 页，共 {{ pilotTotal }} 条</div>
        <div class="pagination__controls">
          <button class="btn btn--ghost" type="button" :disabled="pilotPage <= 1" @click="changePilotPage(pilotPage - 1)">
            上一页
          </button>
          <button
            class="btn btn--ghost"
            type="button"
            :disabled="pilotPage >= pilotTotalPages"
            @click="changePilotPage(pilotPage + 1)"
          >
            下一页
          </button>
          <select v-model.number="pilotSize" @change="changePilotPage(1)">
            <option :value="10">10条</option>
            <option :value="20">20条</option>
            <option :value="50">50条</option>
          </select>
        </div>
      </div>
    </section>

    <div v-if="toast" class="toast">{{ toast }}</div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from "vue";
import { useRouter } from "vue-router";
import api from "@/services/api";
import type { Pilot } from "@/types/personnel";

const router = useRouter();

const pilotFilters = reactive({ status: "", keyword: "" });
const pilotList = ref<Pilot[]>([]);
const pilotLoading = ref(false);
const pilotPage = ref(1);
const pilotSize = ref(10);
const pilotTotal = ref(0);
const pilotTotalPages = computed(() => Math.max(1, Math.ceil(pilotTotal.value / pilotSize.value)));

const showPilotForm = ref(false);
const pilotCreating = ref(false);
const pilotForm = reactive({
  name: "",
  status: "available",
  licenseNo: "",
  licenseType: "",
  licenseStatus: "valid",
  validFrom: "",
  validTo: ""
});
const toast = ref("");

const loadPilots = async () => {
  pilotLoading.value = true;
  try {
    const { data } = await api.get("/pilots", {
      params: {
        status: pilotFilters.status || undefined,
        keyword: pilotFilters.keyword || undefined,
        page: pilotPage.value,
        size: pilotSize.value
      }
    });
    const payload = data.data ?? {};
    if (Array.isArray(payload.records)) {
      pilotList.value = payload.records;
      pilotTotal.value = payload.total ?? payload.records.length;
    } else if (Array.isArray(payload.items)) {
      pilotList.value = payload.items;
      pilotTotal.value = payload.total ?? payload.items.length;
    } else if (Array.isArray(payload)) {
      pilotList.value = payload;
      pilotTotal.value = payload.length;
    } else {
      pilotList.value = [];
      pilotTotal.value = 0;
    }
  } finally {
    pilotLoading.value = false;
  }
};

const createPilot = async () => {
  if (!pilotForm.name) {
    showToast("请填写飞手姓名");
    return;
  }
  pilotCreating.value = true;
  try {
    await api.post("/pilots", {
      name: pilotForm.name,
      status: pilotForm.status,
      licenseNo: pilotForm.licenseNo || null,
      licenseType: pilotForm.licenseType || null,
      licenseStatus: pilotForm.licenseStatus || null,
      validFrom: pilotForm.validFrom ? new Date(pilotForm.validFrom).toISOString() : null,
      validTo: pilotForm.validTo ? new Date(pilotForm.validTo).toISOString() : null
    });
    showToast("飞手已创建");
    resetPilotForm();
    showPilotForm.value = false;
    await loadPilots();
  } catch {
    showToast("创建失败");
  } finally {
    pilotCreating.value = false;
  }
};

const resetPilotForm = () => {
  pilotForm.name = "";
  pilotForm.status = "available";
  pilotForm.licenseNo = "";
  pilotForm.licenseType = "";
  pilotForm.licenseStatus = "valid";
  pilotForm.validFrom = "";
  pilotForm.validTo = "";
};

const togglePilotForm = () => {
    showPilotForm.value = !showPilotForm.value;
};

const viewPilot = (id: number) => {
    router.push({ name: 'PilotDetail', params: { id } });
};

const changePilotPage = (page: number) => {
  const target = Math.max(1, Math.min(page, pilotTotalPages.value));
  pilotPage.value = target;
  loadPilots();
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

onMounted(() => {
  loadPilots();
});
</script>

<style scoped>
.pilot-list-page {
    display: flex;
    flex-direction: column;
    gap: 24px;
}
.toolbar {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
}
.toolbar h1 {
    font-size: 24px;
    font-weight: 600;
    color: #e6f0ff;
    margin: 0 0 8px 0;
}
.toolbar p {
    color: var(--sp-text-muted);
    font-size: 14px;
    margin: 0;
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
.section-form {
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px dashed #e2e8f0;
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
.filter-row {
  display: grid;
  grid-template-columns: 200px 200px auto;
  gap: 12px;
  align-items: end;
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
.table__row {
  cursor: pointer;
  transition: background-color 0.2s;
}
.table__row:hover {
  background: rgba(0, 121, 254, 0.05);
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
