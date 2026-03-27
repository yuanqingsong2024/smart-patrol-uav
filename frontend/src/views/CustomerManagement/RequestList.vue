<template>
  <div class="request-page">
    <section class="panel">
      <div class="panel__header">
        <h2>需求管理</h2>
        <div class="header-actions">
           <div class="filter-inline">
             <select v-model="filters.status" class="input-sm">
                <option value="">所有状态</option>
                <option value="open">待处理</option>
                <option value="in_progress">进行中</option>
                <option value="closed">已关闭</option>
             </select>
             <select v-model="filters.priority" class="input-sm">
                <option value="">所有优先级</option>
                <option value="high">高</option>
                <option value="medium">中</option>
                <option value="low">低</option>
             </select>
             <input v-model="filters.customerId" placeholder="客户ID" class="input-sm" />
             <button class="btn btn--primary btn--sm" @click="loadData">查询</button>
           </div>
           <button class="btn btn--primary btn--sm" @click="toggleForm">新增需求</button>
        </div>
      </div>

     <!-- Request Form -->
      <form v-if="showForm" class="req-form panel-inner" @submit.prevent="save">
        <div class="form-grid">
             <div class="form-row">
                <label>客户ID</label>
                <input v-model="form.customerId" required placeholder="客户ID" />
             </div>
             <div class="form-row">
                <label>优先级</label>
                <select v-model="form.priority">
                    <option value="low">低</option>
                    <option value="medium">中</option>
                    <option value="high">高</option>
                </select>
             </div>
             <div class="form-row">
                <label>状态</label>
                <select v-model="form.status">
                    <option value="open">待处理</option>
                    <option value="in_progress">进行中</option>
                    <option value="closed">已关闭</option>
                </select>
             </div>
        </div>
         <div class="form-row" style="margin-bottom: 12px;">
            <label>需求描述</label>
            <textarea v-model="form.description" required rows="3" placeholder="详细描述需求内容"></textarea>
         </div>
        <div class="form-actions">
           <button class="btn btn--primary btn--sm" type="submit" :disabled="submitting">保存</button>
           <button class="btn btn--ghost btn--sm" type="button" @click="resetForm">取消</button>
        </div>
      </form>

      <StateLoading v-if="loading" message="加载需求列表..." />
      <table v-else class="table">
        <thead>
          <tr>
            <th>需求ID</th>
            <th>客户ID</th>
            <th>优先级</th>
            <th>状态</th>
            <th>描述</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in list" :key="item.id">
            <td class="muted">{{ item.id }}</td>
            <td>{{ item.customerId }}</td>
            <td><span class="badge" :class="`p-${item.priority}`">{{ priorityLabel(item.priority) }}</span></td>
            <td><StatusBadge :text="statusLabel(item.status)" :tone="statusTone(item.status)" /></td>
            <td class="wrap-text" :title="item.description">{{ item.description }}</td>
          </tr>
          <tr v-if="list.length === 0"><td colspan="5" class="text-center muted">无数据</td></tr>
        </tbody>
      </table>
      
      <!-- Pagination -->
       <div class="pagination" v-if="total > 0">
         <span class="page-info">共 {{ total }} 条</span>
         <div class="page-ctrl">
            <button class="btn-icon" :disabled="page <= 1" @click="changePage(page - 1)">←</button>
            <span>{{ page }}</span>
            <button class="btn-icon" :disabled="page * size >= total" @click="changePage(page + 1)">→</button>
         </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import api from "@/services/api";
import type { CustomerRequest } from "@/types/customer";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";

const list = ref<CustomerRequest[]>([]);
const loading = ref(false);
const submitting = ref(false);
const showForm = ref(false);

const page = ref(1);
const size = ref(20);
const total = ref(0);

const filters = reactive({ customerId: "", priority: "", status: "" });
const form = reactive({ 
    id: null as number | null, 
    customerId: "", 
    description: "", 
    priority: "medium" as CustomerRequest['priority'], 
    status: "open" as CustomerRequest['status']
});

const loadData = async () => {
    loading.value = true;
    try {
        const { data } = await api.get("/customer-requests", {
            params: {
                customerId: filters.customerId || undefined,
                priority: filters.priority || undefined,
                status: filters.status || undefined,
                page: page.value,
                size: size.value
            }
        });
        const payload = data.data ?? {};
        if (Array.isArray(payload)) {
             list.value = payload; total.value = payload.length;
        } else {
             list.value = payload.items ?? payload.records ?? [];
             total.value = payload.total ?? 0;
        }
    } finally {
        loading.value = false;
    }
};

const save = async () => {
    submitting.value = true;
    try {
        await api.post("/customer-requests", form);
        resetForm();
        loadData();
    } finally {
        submitting.value = false;
    }
};

const changePage = (p: number) => { page.value = p; loadData(); };
const toggleForm = () => { resetForm(); showForm.value = !showForm.value; };
const resetForm = () => {
    showForm.value = false;
    form.id = null; form.customerId = ""; form.description = ""; 
    form.priority = "medium"; form.status = "open";
};

const statusLabel = (s: string) => {
    const map: Record<string, string> = { open: '待处理', in_progress: '进行中', closed: '已关闭' };
    return map[s] || s;
};
const statusTone = (s: string) => (s === 'open' ? 'neutral' : s === 'in_progress' ? 'positive' : 'neutral');

const priorityLabel = (p: string) => {
    const map: Record<string, string> = { low: '低', medium: '中', high: '高' };
    return map[p] || p;
};

onMounted(loadData);
</script>

<style scoped>
/* Reuse styles form CustomerList for consistency */
.panel {
    background: rgba(9, 16, 28, 0.6);
    border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 12px;
    padding: 20px;
    display: flex; flex-direction: column; gap: 16px;
    height: 100%;
}
.panel__header { display: flex; justify-content: space-between; align-items: center; }
.panel__header h2 { margin: 0; color: #e6f0ff; font-size: 18px; }
.header-actions { display: flex; gap: 12px; align-items: center; }
.filter-inline { display: flex; gap: 8px; }

.input-sm {
    background: rgba(0, 0, 0, 0.2); border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 4px; padding: 4px 8px; color: #e6f0ff; font-size: 13px; height: 28px;
}

.panel-inner { background: rgba(255,255,255,0.03); padding: 16px; border-radius: 8px; }
.form-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin-bottom: 12px; }
.form-row { display: flex; flex-direction: column; gap: 4px; }
.form-row label { font-size: 12px; color: var(--sp-text-muted); }
.form-row input, .form-row select, .form-row textarea {
    background: rgba(0,0,0,0.3); border: 1px solid rgba(0,121,254,0.3);
    color: #fff; padding: 6px; border-radius: 4px; font-size: 13px;
}
.form-actions { display: flex; justify-content: flex-end; gap: 8px; }

.table { width: 100%; border-collapse: collapse; }
.table th { text-align: left; padding: 12px; border-bottom: 1px solid rgba(0,121,254,0.2); color: var(--sp-text-muted); font-size: 12px;}
.table td { padding: 10px 12px; border-bottom: 1px solid rgba(0,121,254,0.1); color: #e6f0ff; font-size: 13px; }
.text-center { text-align: center; }
.muted { color: var(--sp-text-muted); }
.wrap-text { max-width: 300px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }

.badge { background: rgba(255,255,255,0.1); padding: 2px 6px; border-radius: 10px; font-size: 11px; }
.badge.p-high { color: #f5222d; background: rgba(245,34,45,0.1); }
.badge.p-medium { color: #fa8c16; background: rgba(250,140,22,0.1); }
.badge.p-low { color: #52c41a; background: rgba(82,196,26,0.1); }

.pagination { display: flex; justify-content: space-between; align-items: center; padding-top: 8px; border-top: 1px solid rgba(0,121,254,0.2); margin-top: auto;}
.page-info { font-size: 12px; color: var(--sp-text-muted); }
.page-ctrl { display: flex; gap: 8px; align-items: center; color: #fff; font-size: 13px; }
.btn-icon { background: none; border: 1px solid rgba(0,121,254,0.3); color: #fff; border-radius: 4px; cursor: pointer; width: 24px; height: 24px; padding: 0;}

.btn {
  height: 32px; padding: 0 16px; border-radius: 6px; font-size: 13px; font-weight: 600;
  cursor: pointer; display: inline-flex; align-items: center; justify-content: center;
}
.btn--primary { background: var(--sp-primary); border: none; color: white; }
.btn--ghost { background: transparent; border: 1px solid rgba(0,121,254,0.3); color: #e6f0ff; }
.btn--sm { height: 28px; font-size: 12px; padding: 0 12px; }
</style>
