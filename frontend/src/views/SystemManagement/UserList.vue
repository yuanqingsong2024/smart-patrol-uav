<template>
  <div class="user-page">
    <section class="panel">
      <div class="panel__header">
        <h2>用户管理</h2>
        <div class="header-actions">
           <div class="filter-inline">
             <select v-model.number="filters.orgId" class="input-sm">
                <option value="">所有组织</option>
                <option v-for="o in orgs" :key="o.id" :value="o.id">{{ o.name }}</option>
             </select>
             <input v-model="filters.keyword" placeholder="搜索用户" class="input-sm" />
             <button class="btn btn--primary btn--sm" @click="loadUsers">查询</button>
           </div>
           <button class="btn btn--primary btn--sm" @click="toggleForm">新建用户</button>
        </div>
      </div>

      <!-- User Form -->
      <form v-if="showForm" class="user-form panel-inner" @submit.prevent="saveUser">
        <div class="form-grid">
             <div class="form-row">
                <label>用户名</label>
                <input v-model="form.username" required placeholder="登录名" />
             </div>
             <div class="form-row">
                <label>姓名</label>
                <input v-model="form.name" placeholder="真实姓名" />
             </div>
             <div class="form-row">
                <label>组织</label>
                <select v-model.number="form.orgId">
                    <option value="">未选择</option>
                    <option v-for="o in orgs" :key="o.id" :value="o.id">{{ o.name }}</option>
                </select>
             </div>
             <div class="form-row">
                <label>状态</label>
                <select v-model="form.status">
                    <option value="enabled">启用</option>
                    <option value="disabled">停用</option>
                </select>
             </div>
             <div class="form-row">
                <label>联系方式</label>
                <input v-model="form.phone" placeholder="手机号" />
             </div>
              <div class="form-row">
                <label>邮箱</label>
                <input v-model="form.email" placeholder="Email" />
             </div>
        </div>
        <div class="form-actions">
           <button class="btn btn--primary btn--sm" type="submit" :disabled="submitting">保存</button>
           <button class="btn btn--ghost btn--sm" type="button" @click="resetForm">取消</button>
        </div>
      </form>

      <StateLoading v-if="loading" message="加载用户..." />
      <table v-else class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>用户名</th>
            <th>姓名</th>
            <th>组织</th>
            <th>状态</th>
            <th>联系方式</th>
            <th width="140">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="user in users" :key="user.id">
            <td>{{ user.id }}</td>
            <td class="font-medium">{{ user.username }}</td>
            <td>{{ user.name || '-' }}</td>
            <td>{{ getOrgName(user.orgId) }}</td>
            <td><StatusBadge :text="statusLabel(user.status)" :tone="statusTone(user.status)" /></td>
            <td class="muted">{{ user.phone || user.email || '-' }}</td>
            <td>
               <button class="btn-link" @click="editUser(user)">编辑</button>
               <button class="btn-link" @click="toggleStatus(user)">
                   {{ user.status === 'enabled' ? '禁用' : '启用' }}
               </button>
               <button class="btn-link text-danger" @click="deleteUser(user)">删除</button>
            </td>
          </tr>
          <tr v-if="users.length === 0"><td colspan="7" class="text-center muted">无用户数据</td></tr>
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
import type { User, Organization } from "@/types/system";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";

const users = ref<User[]>([]);
const orgs = ref<Organization[]>([]);
const loading = ref(false);
const submitting = ref(false);
const showForm = ref(false);

const page = ref(1);
const size = ref(20);
const total = ref(0);

const filters = reactive({ keyword: "", orgId: "" });
const form = reactive({ 
    id: null as number | null, 
    username: "", 
    name: "", 
    orgId: "" as string | number, 
    phone: "", 
    email: "", 
    status: "enabled" 
});

const loadOrgs = async () => {
    try {
        const { data } = await api.get("/orgs");
        const list = data.data ?? data;
        orgs.value = Array.isArray(list) ? list : list?.records ?? [];
    } catch (error) {
        console.warn("加载组织列表失败", error);
        orgs.value = [];
    }
};

const loadUsers = async () => {
    loading.value = true;
    try {
        const { data } = await api.get("/users", {
            params: {
                keyword: filters.keyword || undefined,
                orgId: filters.orgId || undefined,
                page: page.value,
                size: size.value
            }
        });
        const payload = data.data ?? {};
        if (Array.isArray(payload)) {
             users.value = payload; total.value = payload.length;
        } else {
             users.value = payload.items ?? payload.records ?? [];
             total.value = payload.total ?? 0;
        }
    } finally {
        loading.value = false;
    }
};

const saveUser = async () => {
    submitting.value = true;
    try {
        if (form.id) {
            await api.put(`/users/${form.id}`, { ...form });
        } else {
            await api.post("/users", { ...form });
        }
        resetForm();
        loadUsers();
    } finally {
        submitting.value = false;
    }
};

const editUser = (u: User) => {
    form.id = u.id;
    form.username = u.username;
    form.name = u.name ?? "";
    form.orgId = u.orgId ?? "";
    form.phone = u.phone ?? "";
    form.email = u.email ?? "";
    form.status = u.status;
    showForm.value = true;
};

const toggleStatus = async (u: User) => {
    const newStatus = u.status === 'enabled' ? 'disabled' : 'enabled';
    await api.put(`/users/${u.id}/status`, { status: newStatus });
    loadUsers();
};

const deleteUser = async (u: User) => {
    if (!confirm(`确认删除用户 ${u.username} 吗？`)) return;
    await api.delete(`/users/${u.id}`);
    loadUsers();
};

const changePage = (p: number) => { page.value = p; loadUsers(); };
const toggleForm = () => { resetForm(); showForm.value = !showForm.value; };
const resetForm = () => {
    showForm.value = false;
    form.id = null; form.username = ""; form.name = ""; form.orgId = ""; 
    form.phone = ""; form.email = ""; form.status = "enabled";
};

// Utils
const getOrgName = (id?: number | null) => orgs.value.find(o => o.id === id)?.name || '-';
const statusLabel = (s: string) => (s === 'enabled' ? '正常' : '禁用');
const statusTone = (s: string) => (s === 'enabled' ? 'positive' : 'danger');

onMounted(() => {
    loadOrgs();
    loadUsers();
});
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
    display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin-bottom: 12px;
}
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
.text-danger { color: #ff4d4f; }

.pagination { display: flex; justify-content: space-between; align-items: center; padding-top: 8px; border-top: 1px solid rgba(0,121,254,0.2); }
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
