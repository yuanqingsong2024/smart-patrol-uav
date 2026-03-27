<template>
  <div class="template-page">
    <section class="panel">
      <div class="panel__header">
        <h2>告警模板管理</h2>
        <div class="header-actions">
           <div class="filter-inline">
             <select v-model="filters.status" class="input-sm">
                <option value="">所有状态</option>
                <option value="ACTIVE">启用</option>
                 <option value="INACTIVE">停用</option>
             </select>
             <input v-model="filters.keyword" placeholder="搜索模板" class="input-sm" />
             <button class="btn btn--primary btn--sm" @click="loadData">查询</button>
           </div>
           <button class="btn btn--primary btn--sm" @click="toggleForm">新建模板</button>
        </div>
      </div>

     <!-- Template Form -->
      <form v-if="showForm" class="tpl-form panel-inner" @submit.prevent="save">
        <div class="form-grid">
             <div class="form-row">
                <label>模板编码</label>
                <input v-model="form.code" required placeholder="如：fire_detected" :disabled="!!form.id" />
             </div>
             <div class="form-row">
                <label>模板名称</label>
                <input v-model="form.name" required placeholder="如：火情告警" />
             </div>
             <div class="form-row">
                <label>级别</label>
                <select v-model="form.level">
                    <option value="LOW">低</option>
                    <option value="MEDIUM">中</option>
                    <option value="HIGH">高</option>
                </select>
             </div>
             <div class="form-row">
                <label>状态</label>
                <select v-model="form.status">
                    <option value="ACTIVE">启用</option>
                    <option value="INACTIVE">停用</option>
                </select>
             </div>
              <div class="form-row full-width">
                <label>默认告警原因</label>
                <textarea v-model="form.reason" placeholder="告警触发时显示的默认描述" rows="2"></textarea>
             </div>
        </div>
        <div class="form-actions">
           <button class="btn btn--primary btn--sm" type="submit" :disabled="submitting">保存</button>
           <button class="btn btn--ghost btn--sm" type="button" @click="resetForm">取消</button>
        </div>
      </form>

      <StateLoading v-if="loading" message="加载模板..." />
      <table v-else class="table">
        <thead>
          <tr>
            <th>编码</th>
            <th>名称</th>
            <th>级别</th>
            <th>默认原因</th>
            <th>状态</th>
            <th width="120">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in list" :key="item.id">
            <td class="font-medium">{{ item.code }}</td>
            <td>{{ item.name }}</td>
            <td><span class="badge" :class="`level-${item.level}`">{{ item.level }}</span></td>
            <td class="muted wrap-text">{{ item.reason || '-' }}</td>
            <td><StatusBadge :text="statusLabel(item.status)" :tone="statusTone(item.status)" /></td>
            <td>
               <button class="btn-link" @click="edit(item)">编辑</button>
               <button class="btn-link text-danger" @click="remove(item)">删除</button>
            </td>
          </tr>
          <tr v-if="list.length === 0"><td colspan="6" class="text-center muted">无数据</td></tr>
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
import type { AlertTemplate } from "@/types/algorithm";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";

const list = ref<AlertTemplate[]>([]);
const loading = ref(false);
const submitting = ref(false);
const showForm = ref(false);

const page = ref(1);
const size = ref(20);
const total = ref(0);

const filters = reactive({ keyword: "", status: "" });
const form = reactive({ 
    id: null as number | null, 
    code: "", 
    name: "", 
    level: "MEDIUM" as AlertTemplate['level'], 
    reason: "", 
    status: "ACTIVE" 
});

const loadData = async () => {
    loading.value = true;
    try {
        const { data } = await api.get("/algorithm/templates", {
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
        if (form.id) {
            await api.put(`/algorithm/templates/${form.id}`, form);
        } else {
            await api.post("/algorithm/templates", form);
        }
        resetForm();
        loadData();
    } finally {
        submitting.value = false;
    }
};

const edit = (item: AlertTemplate) => {
    form.id = item.id;
    form.code = item.code;
    form.name = item.name;
    form.level = item.level;
    form.reason = item.reason ?? "";
    form.status = item.status;
    showForm.value = true;
};

const remove = async (item: AlertTemplate) => {
    if (!confirm(`确认删除模板 ${item.name} 吗？`)) return;
    await api.delete(`/algorithm/templates/${item.id}`);
    loadData();
};

const changePage = (p: number) => { page.value = p; loadData(); };
const toggleForm = () => { resetForm(); showForm.value = !showForm.value; };
const resetForm = () => {
    showForm.value = false;
    form.id = null; form.code = ""; form.name = ""; form.level = "MEDIUM"; 
    form.reason = ""; form.status = "ACTIVE";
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
/* Styles consistent with existing components, omitted for brevity but assumed similar to LibraryList */
.panel__header { display: flex; justify-content: space-between; align-items: center; }
.panel__header h2 { margin: 0; color: #e6f0ff; font-size: 18px; }
.header-actions { display: flex; gap: 12px; align-items: center; }
.filter-inline { display: flex; gap: 8px; }

.input-sm {
    background: rgba(0, 0, 0, 0.2); border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 4px; padding: 4px 8px; color: #e6f0ff; font-size: 13px; height: 28px;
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
.font-medium { font-weight: 500; }
.text-danger { color: #ff4d4f; }
.wrap-text { max-width: 200px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.badge { background: rgba(255,255,255,0.1); padding: 2px 6px; border-radius: 10px; font-size: 11px; }
.badge.level-HIGH { color: #f5222d; background: rgba(245,34,45,0.1); }
.badge.level-MEDIUM { color: #fa8c16; background: rgba(250,140,22,0.1); }
.badge.level-LOW { color: #52c41a; background: rgba(82,196,26,0.1); }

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
.btn-link { background: none; border: none; font-size: 12px; cursor: pointer; color: var(--sp-primary); padding: 0 4px; }
.btn-link:hover { text-decoration: underline; }
.btn--sm { height: 28px; font-size: 12px; padding: 0 12px; }
</style>
