<template>
  <div class="customer-page">
    <section class="panel">
      <div class="panel__header">
        <h2>客户列表</h2>
        <div class="header-actions">
           <div class="filter-inline">
             <select v-model="filters.status" class="input-sm">
                <option value="">所有状态</option>
                <option value="active">合作中</option>
                 <option value="inactive">暂停</option>
             </select>
             <input v-model="filters.keyword" placeholder="搜索客户" class="input-sm" />
             <button class="btn btn--primary btn--sm" @click="loadData">查询</button>
           </div>
           <button class="btn btn--primary btn--sm" @click="toggleForm">新增客户</button>
        </div>
      </div>

     <!-- Customer Form -->
      <form v-if="showForm" class="customer-form panel-inner" @submit.prevent="save">
        <div class="form-grid">
             <div class="form-row">
                <label>客户名称</label>
                <input v-model="form.name" required placeholder="客户企业名称" />
             </div>
             <div class="form-row">
                <label>联系人</label>
                <input v-model="form.contact" placeholder="姓名" />
             </div>
             <div class="form-row">
                <label>联系电话</label>
                <input v-model="form.phone" placeholder="手机号" />
             </div>
             <div class="form-row">
                <label>状态</label>
                <select v-model="form.status">
                    <option value="active">合作中</option>
                    <option value="inactive">暂停</option>
                </select>
             </div>
        </div>
        <div class="form-actions">
           <button class="btn btn--primary btn--sm" type="submit" :disabled="submitting">保存</button>
           <button class="btn btn--ghost btn--sm" type="button" @click="resetForm">取消</button>
        </div>
      </form>

      <StateLoading v-if="loading" message="加载客户数据..." />
      <table v-else class="table">
        <thead>
          <tr>
            <th>客户ID</th>
            <th>名称</th>
            <th>联系人</th>
            <th>电话</th>
            <th>状态</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in list" :key="item.id">
            <td class="muted">{{ item.id }}</td>
            <td class="font-medium">{{ item.name }}</td>
            <td>{{ item.contact || '-' }}</td>
            <td>{{ item.phone || '-' }}</td>
            <td><StatusBadge :text="statusLabel(item.status)" :tone="statusTone(item.status)" /></td>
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
import type { Customer } from "@/types/customer";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";

const list = ref<Customer[]>([]);
const loading = ref(false);
const submitting = ref(false);
const showForm = ref(false);

const page = ref(1);
const size = ref(20);
const total = ref(0);

const filters = reactive({ keyword: "", status: "" });
const form = reactive({ 
    id: null as number | null, 
    name: "", 
    contact: "", 
    phone: "", 
    status: "active" as Customer['status']
});

const loadData = async () => {
    loading.value = true;
    try {
        const { data } = await api.get("/customers", {
            params: {
                keyword: filters.keyword || undefined,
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
        await api.post("/customers", form);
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
    form.id = null; form.name = ""; form.contact = ""; form.phone = ""; form.status = "active";
};

const statusLabel = (s: string) => (s === 'active' ? '合作中' : '暂停');
const statusTone = (s: string) => (s === 'active' ? 'positive' : 'neutral');

onMounted(loadData);
</script>

<style scoped>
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
.form-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; margin-bottom: 12px; }
.form-row { display: flex; flex-direction: column; gap: 4px; }
.form-row label { font-size: 12px; color: var(--sp-text-muted); }
.form-row input, .form-row select {
    background: rgba(0,0,0,0.3); border: 1px solid rgba(0,121,254,0.3);
    color: #fff; padding: 6px; border-radius: 4px; font-size: 13px;
}
.form-actions { display: flex; justify-content: flex-end; gap: 8px; }

.table { width: 100%; border-collapse: collapse; }
.table th { text-align: left; padding: 12px; border-bottom: 1px solid rgba(0,121,254,0.2); color: var(--sp-text-muted); font-size: 12px;}
.table td { padding: 10px 12px; border-bottom: 1px solid rgba(0,121,254,0.1); color: #e6f0ff; font-size: 13px; }
.text-center { text-align: center; }
.muted { color: var(--sp-text-muted); }
.font-medium { font-weight: 500; }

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
