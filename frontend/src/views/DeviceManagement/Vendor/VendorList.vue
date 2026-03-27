<template>
  <div class="device-subpage">
    <section class="kpi-grid device-kpis">
      <div class="kpi-card device-kpi" data-tone="mint">
        <div class="device-kpi__top">
          <span class="kpi-label">厂商启用</span>
          <span class="device-kpi__badge">合作中</span>
        </div>
        <div class="kpi-value">{{ vendorActive }}<span>家</span></div>
        <div class="kpi-sub">启用率 {{ vendorActiveRate }}% · 总数 {{ vendors.length }} 家</div>
      </div>
    </section>

    <div class="grid grid--two device-section">
      <section class="panel">
        <div class="panel__header">
          <h2>新增厂商</h2>
        </div>
        <form class="form-grid" @submit.prevent="createVendor">
          <label class="form-row">
            厂商名称
            <input v-model.trim="vendorForm.name" type="text" placeholder="例如：DJI" />
          </label>
          <label class="form-row">
            厂商编号
            <input v-model.trim="vendorForm.code" type="text" placeholder="可选" />
          </label>
          <label class="form-row">
            状态
            <select v-model="vendorForm.status">
              <option value="ACTIVE">启用</option>
              <option value="INACTIVE">停用</option>
            </select>
          </label>
          <label class="form-row">
            联系人
            <input v-model.trim="vendorForm.contact" type="text" placeholder="可选" />
          </label>
          <label class="form-row">
            电话
            <input v-model.trim="vendorForm.phone" type="text" placeholder="可选" />
          </label>
          <label class="form-row">
            说明
            <textarea v-model.trim="vendorForm.description" placeholder="可选" />
          </label>
          <div>
            <button class="btn btn--primary" type="submit" :disabled="vendorSubmitting">
              {{ vendorSubmitting ? "保存中..." : "新增厂商" }}
            </button>
          </div>
          <p v-if="vendorFormError" class="form-error">{{ vendorFormError }}</p>
        </form>
      </section>

      <section class="panel">
        <div class="panel__header">
          <h2>厂商列表</h2>
          <span class="table__muted">共 {{ vendors.length }} 家</span>
        </div>
        <StateLoading v-if="vendorLoading" message="正在加载厂商..." />
        <StateError v-else-if="vendorError" :title="vendorError" description="请检查后端服务。" />
        <StateEmpty v-else-if="vendors.length === 0" title="暂无厂商" description="新增厂商后可关联机场。" />
        <table v-else class="table">
          <thead>
            <tr>
              <th>ID</th>
              <th>名称</th>
              <th>编号</th>
              <th>状态</th>
              <th>联系人</th>
              <th>电话</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="vendor in vendors" :key="vendor.id">
              <td>{{ vendor.id }}</td>
              <td>{{ vendor.name }}</td>
              <td>{{ vendor.code || "-" }}</td>
              <td>
                <StatusBadge :text="vendorStatusLabel(vendor.status)" :tone="vendorStatusTone(vendor.status)" />
              </td>
              <td>{{ vendor.contact || "-" }}</td>
              <td>{{ vendor.phone || "-" }}</td>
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
import type { Vendor } from "@/types/device";

const refreshKey = inject('deviceRefreshKey', ref(0));

const vendors = ref<Vendor[]>([]);
const vendorLoading = ref(false);
const vendorError = ref("");
const vendorSubmitting = ref(false);
const vendorFormError = ref("");

const vendorForm = reactive({
  name: "",
  code: "",
  status: "ACTIVE",
  contact: "",
  phone: "",
  description: ""
});

const vendorActive = computed(() => vendors.value.filter(v => v.status === "ACTIVE").length);
const vendorActiveRate = computed(() => {
  if (vendors.value.length === 0) return 0;
  return Math.round((vendorActive.value / vendors.value.length) * 100);
});

const vendorStatusLabel = (status?: string | null) => {
  return status === "ACTIVE" ? "启用" : "停用";
};

const vendorStatusTone = (status?: string | null) => {
  return status === "ACTIVE" ? "success" : "neutral";
};

const fetchVendors = async () => {
  vendorLoading.value = true;
  vendorError.value = "";
  try {
    const res = await api.get("/vendors");
    vendors.value = res.data?.items ?? (Array.isArray(res.data) ? res.data : []);
  } catch (e: any) {
    vendorError.value = e.message || "加载失败";
  } finally {
    vendorLoading.value = false;
  }
};

const createVendor = async () => {
  if (!vendorForm.name) {
    vendorFormError.value = "请输入厂商名称";
    return;
  }
  vendorSubmitting.value = true;
  vendorFormError.value = "";
  try {
    await api.post("/vendors", { ...vendorForm });
    vendorForm.name = "";
    vendorForm.code = "";
    vendorForm.contact = "";
    vendorForm.phone = "";
    vendorForm.description = "";
    await fetchVendors();
  } catch (e: any) {
    vendorFormError.value = e.message || "创建失败";
  } finally {
    vendorSubmitting.value = false;
  }
};

watch(refreshKey, () => {
  fetchVendors();
});

onMounted(() => {
  fetchVendors();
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

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
