<template>
  <div class="library-page">
    <section class="panel">
      <div class="panel__header">
        <h2>算法库管理</h2>
        <div class="header-actions">
           <div class="filter-inline">
             <select v-model="filters.status" class="input-sm">
                <option value="">所有状态</option>
                <option value="ACTIVE">启用</option>
                 <option value="INACTIVE">停用</option>
             </select>
             <input v-model="filters.keyword" placeholder="搜索算法库" class="input-sm" />
             <button class="btn btn--primary btn--sm" @click="loadData">查询</button>
           </div>
           <button class="btn btn--primary btn--sm" @click="toggleForm">新建算法库</button>
        </div>
      </div>

     <!-- Library Form -->
      <form v-if="showForm" class="algo-form panel-inner" @submit.prevent="save">
        <div class="form-grid">
             <div class="form-row">
                <label>算法库名称</label>
                <input v-model="form.name" required placeholder="如：目标检测库" />
             </div>
             <div class="form-row">
                <label>供应商</label>
                <input v-model="form.vendor" placeholder="供应商" />
             </div>
             <div class="form-row">
                <label>版本号</label>
                <input v-model="form.version" placeholder="v1.0.0" />
             </div>
             <div class="form-row">
                <label>状态</label>
                <select v-model="form.status">
                    <option value="ACTIVE">启用</option>
                    <option value="INACTIVE">停用</option>
                </select>
             </div>
              <div class="form-row full-width">
                <label>依赖 (逗号分隔)</label>
                <input v-model="form.dependencies" placeholder="opencv>=4, torch>=1.8" />
             </div>
        </div>
        <div class="form-actions">
           <button class="btn btn--primary btn--sm" type="submit" :disabled="submitting">保存</button>
           <button class="btn btn--ghost btn--sm" type="button" @click="resetForm">取消</button>
        </div>
      </form>

      <StateLoading v-if="loading" message="加载算法库..." />
      <table v-else class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>名称</th>
            <th>供应商</th>
            <th>版本</th>
            <th>依赖数</th>
            <th>状态</th>
            <th width="120">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in list" :key="item.id">
            <td>{{ item.id }}</td>
            <td class="font-medium">{{ item.name }}</td>
            <td>{{ item.vendor || '-' }}</td>
            <td>{{ item.version || '-' }}</td>
            <td><span class="badge">{{ item.dependencies?.length || 0 }}</span></td>
            <td><StatusBadge :text="statusLabel(item.status)" :tone="statusTone(item.status)" /></td>
            <td>
               <button class="btn-link" @click="edit(item)">编辑</button>
               <button class="btn-link text-danger" @click="remove(item)">删除</button>
            </td>
          </tr>
          <tr v-if="list.length === 0"><td colspan="7" class="text-center muted">无数据</td></tr>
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
import type { AlgorithmLibrary } from "@/types/algorithm";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";

const list = ref<AlgorithmLibrary[]>([]);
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
    vendor: "", 
    version: "", 
    status: "ACTIVE", 
    dependencies: "" 
});

const loadData = async () => {
    loading.value = true;
    try {
        const { data } = await api.get("/algorithm/libraries", {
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
        const payload = {
            ...form,
            dependencies: form.dependencies.split(',').map(s => s.trim()).filter(Boolean)
        };
        if (form.id) {
            await api.put(`/algorithm/libraries/${form.id}`, payload);
        } else {
            await api.post("/algorithm/libraries", payload);
        }
        resetForm();
        loadData();
    } finally {
        submitting.value = false;
    }
};

const edit = (item: AlgorithmLibrary) => {
    form.id = item.id;
    form.name = item.name;
    form.vendor = item.vendor ?? "";
    form.version = item.version ?? "";
    form.status = item.status;
    form.dependencies = item.dependencies?.join(', ') ?? "";
    showForm.value = true;
};

const remove = async (item: AlgorithmLibrary) => {
    if (!confirm(`确认删除算法库 ${item.name} 吗？`)) return;
    await api.delete(`/algorithm/libraries/${item.id}`);
    loadData();
};

const changePage = (p: number) => { page.value = p; loadData(); };
const toggleForm = () => { resetForm(); showForm.value = !showForm.value; };
const resetForm = () => {
    showForm.value = false;
    form.id = null; form.name = ""; form.vendor = ""; form.version = ""; 
    form.status = "ACTIVE"; form.dependencies = "";
};

const statusLabel = (s: string) => (s === 'ACTIVE' ? '启用' : '停用');
const statusTone = (s: string) => (s === 'ACTIVE' ? 'positive' : 'neutral');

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
.panel__header {
    display: flex; justify-content: space-between; align-items: center;
}
.panel__header h2 { margin: 0; color: #e6f0ff; font-size: 18px; }
.header-actions { display: flex; gap: 12px; align-items: center; }
.filter-inline { display: flex; gap: 8px; }

.input-sm {
    background: rgba(0, 0, 0, 0.2);
    border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 4px;
    padding: 4px 8px;
    color: #e6f0ff;
    font-size: 13px;
    height: 28px;
}

.panel-inner {
    background: rgba(255,255,255,0.03);
    padding: 16px;
    border-radius: 8px;
}
.form-grid {
    display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; margin-bottom: 12px;
}
.form-row { display: flex; flex-direction: column; gap: 4px; }
.form-row.full-width { grid-column: span 2; }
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
.text-danger { color: #ff4d4f; }
.badge { background: rgba(255,255,255,0.1); padding: 2px 6px; border-radius: 10px; font-size: 11px; }

.pagination { display: flex; justify-content: space-between; align-items: center; padding-top: 8px; border-top: 1px solid rgba(0,121,254,0.2); margin-top: auto;}
.page-info { font-size: 12px; color: var(--sp-text-muted); }
.page-ctrl { display: flex; gap: 8px; align-items: center; color: #fff; font-size: 13px; }
.btn-icon { background: none; border: 1px solid rgba(0,121,254,0.3); color: #fff; border-radius: 4px; cursor: pointer; width: 24px; height: 24px; padding: 0;}
.btn-icon:disabled { opacity: 0.5; cursor: not-allowed; }

.btn {
  height: 32px; padding: 0 16px; border-radius: 6px; font-size: 13px; font-weight: 600;
  cursor: pointer; display: inline-flex; align-items: center; justify-content: center;
}
.btn--primary { background: var(--sp-primary); border: none; color: white; }
.btn--ghost { background: transparent; border: 1px solid rgba(0,121,254,0.3); color: #e6f0ff; }
.btn-link { background: none; border: none; font-size: 12px; cursor: pointer; color: var(--sp-primary); padding: 0 4px; }
.btn-link:hover { text-decoration: underline; }
.btn--sm { height: 28px; font-size: 12px; padding: 0 12px; }
</style>
