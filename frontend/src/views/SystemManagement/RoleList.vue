<template>
  <div class="role-page">
    <section class="panel">
      <div class="panel__header">
        <h2>角色管理</h2>
        <div class="header-actions">
           <div class="filter-inline">
             <input v-model="keyword" placeholder="搜索角色" class="input-sm" />
             <button class="btn btn--primary btn--sm" @click="loadRoles">查询</button>
           </div>
           <button class="btn btn--primary btn--sm" @click="toggleForm">新建角色</button>
        </div>
      </div>

     <!-- Role Form -->
      <form v-if="showForm" class="role-form panel-inner" @submit.prevent="saveRole">
        <div class="form-row">
            <label>角色名称</label>
            <input v-model="form.name" required placeholder="如：系统管理员" />
        </div>
        <div class="form-row">
            <label>权限代码 (Comma separated)</label>
            <textarea v-model="form.permissions" rows="3" placeholder="dashboard.view, user.manage..."></textarea>
        </div>
        <div class="form-row template-row">
            <label>快速模版</label>
            <div class="tpl-actions">
                <select v-model="selectedTemplate">
                    <option value="">选择模版...</option>
                    <option v-for="t in templates" :key="t.code" :value="t.code">{{ t.name }}</option>
                </select>
                <button type="button" class="btn btn--ghost btn--xs" @click="applyTemplate">应用</button>
            </div>
        </div>
        <div class="form-actions">
           <button class="btn btn--primary btn--sm" type="submit" :disabled="submitting">保存</button>
           <button class="btn btn--ghost btn--sm" type="button" @click="resetForm">取消</button>
        </div>
      </form>

      <StateLoading v-if="loading" message="加载角色..." />
      <table v-else class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>角色名称</th>
            <th>权限数</th>
            <th>描述</th>
            <th width="120">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="role in roles" :key="role.id">
            <td>{{ role.id }}</td>
            <td class="font-medium">{{ role.name }}</td>
            <td><span class="badge">{{ role.permissions?.length || 0 }}</span></td>
            <td class="muted">{{ role.description || '-' }}</td>
            <td>
               <button class="btn-link" @click="editRole(role)">编辑</button>
               <button class="btn-link text-danger" @click="deleteRole(role)">删除</button>
            </td>
          </tr>
          <tr v-if="roles.length === 0"><td colspan="5" class="text-center muted">无角色数据</td></tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import api from "@/services/api";
import type { Role, RoleTemplate } from "@/types/system";
import StateLoading from "@/components/StateLoading.vue";

const roles = ref<Role[]>([]);
const templates = ref<RoleTemplate[]>([]);
const loading = ref(false);
const submitting = ref(false);
const showForm = ref(false);
const keyword = ref("");

const form = reactive({ id: null as number | null, name: "", permissions: "" });
const selectedTemplate = ref("");

const loadRoles = async () => {
    loading.value = true;
    try {
        const { data } = await api.get("/roles", { params: { keyword: keyword.value || undefined } });
        const list = data.data ?? data;
        roles.value = Array.isArray(list) ? list : list?.records ?? [];
    } finally {
        loading.value = false;
    }
};

const loadTemplates = async () => {
    try {
        // Mock templates or fetch from API if available
        templates.value = [
            { code: "admin", name: "管理员", permissions: ["*"] },
            { code: "viewer", name: "只读用户", permissions: ["dashboard.view", "device.view"] }
        ];
    } catch (error) {
        console.warn("加载角色模板失败", error);
    }
};

const saveRole = async () => {
    submitting.value = true;
    try {
        const payload = {
            name: form.name,
            permissions: form.permissions.split(',').map(s => s.trim()).filter(Boolean)
        };
        if (form.id) {
            await api.put(`/roles/${form.id}`, payload);
        } else {
            await api.post("/roles", payload);
        }
        resetForm();
        loadRoles();
    } finally {
        submitting.value = false;
    }
};

const editRole = (r: Role) => {
    form.id = r.id;
    form.name = r.name;
    form.permissions = r.permissions?.join(',') || "";
    showForm.value = true;
};

const deleteRole = async (r: Role) => {
    if (!confirm(`确认删除角色 ${r.name} 吗？`)) return;
    await api.delete(`/roles/${r.id}`);
    loadRoles();
};

const applyTemplate = () => {
    const t = templates.value.find(x => x.code === selectedTemplate.value);
    if (t) {
        form.permissions = t.permissions.join(',');
    }
};

const toggleForm = () => { resetForm(); showForm.value = !showForm.value; };
const resetForm = () => {
    showForm.value = false;
    form.id = null; form.name = ""; form.permissions = ""; selectedTemplate.value = "";
};

onMounted(() => {
    loadRoles();
    loadTemplates();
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
    display: flex; flex-direction: column; gap: 12px;
}
.form-row { display: flex; flex-direction: column; gap: 4px; }
.form-row label { font-size: 12px; color: var(--sp-text-muted); }
.form-row input, .form-row textarea, .form-row select {
    background: rgba(0,0,0,0.3); border: 1px solid rgba(0,121,254,0.3);
    color: #fff; padding: 6px; border-radius: 4px; font-size: 13px;
}
.template-row { display: flex; flex-direction: column; }
.tpl-actions { display: flex; gap: 8px; }
.form-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 4px; }

.table { width: 100%; border-collapse: collapse; }
.table th { text-align: left; padding: 12px; border-bottom: 1px solid rgba(0,121,254,0.2); color: var(--sp-text-muted); font-size: 12px;}
.table td { padding: 10px 12px; border-bottom: 1px solid rgba(0,121,254,0.1); color: #e6f0ff; font-size: 13px; }
.text-center { text-align: center; }
.muted { color: var(--sp-text-muted); }
.font-medium { font-weight: 500; }
.text-danger { color: #ff4d4f; }
.badge { background: rgba(255,255,255,0.1); padding: 2px 6px; border-radius: 10px; font-size: 11px; }

.btn {
  height: 32px; padding: 0 16px; border-radius: 6px; font-size: 13px; font-weight: 600;
  cursor: pointer; display: inline-flex; align-items: center; justify-content: center;
}
.btn--primary { background: var(--sp-primary); border: none; color: white; }
.btn--ghost { background: transparent; border: 1px solid rgba(0,121,254,0.3); color: #e6f0ff; }
.btn-link { background: none; border: none; font-size: 12px; cursor: pointer; color: var(--sp-primary); padding: 0 4px; }
.btn-link:hover { text-decoration: underline; }
.btn--sm { height: 28px; font-size: 12px; padding: 0 12px; }
.btn--xs { height: 24px; font-size: 11px; padding: 0 8px; }
</style>
