<template>
  <div class="org-page">
    <!-- 组织管理 -->
    <section class="panel">
      <div class="panel__header">
        <h2>组织列表</h2>
        <div class="header-actions">
           <div class="filter-inline">
             <input v-model="orgFilters.keyword" placeholder="搜索组织" class="input-sm" />
             <button class="btn btn--primary btn--sm" @click="loadOrgs">查询</button>
           </div>
           <button class="btn btn--primary btn--sm" @click="toggleOrgForm">新建组织</button>
        </div>
      </div>

      <!-- Org Form -->
      <form v-if="showOrgForm" class="inline-form" @submit.prevent="createOrg">
        <div class="form-group">
            <input v-model="orgForm.name" placeholder="组织名称" required />
            <input v-model="orgForm.parentId" placeholder="父级ID (可选)" />
             <select v-model="orgForm.status">
                <option value="active">启用</option>
                <option value="inactive">停用</option>
            </select>
        </div>
        <div class="form-actions">
           <button class="btn btn--primary btn--xs" type="submit" :disabled="orgCreating">保存</button>
           <button class="btn btn--ghost btn--xs" type="button" @click="resetOrgForm">取消</button>
        </div>
      </form>

      <StateLoading v-if="orgLoading" message="加载组织..." />
      <table v-else class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>名称</th>
            <th>上级</th>
            <th>状态</th>
            <th width="120">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="org in orgList" :key="org.id">
            <td>{{ org.id }}</td>
            <td class="font-medium">{{ org.name }}</td>
            <td>{{ org.parentId || '-' }}</td>
            <td><StatusBadge :text="statusLabel(org.status)" :tone="statusTone(org.status)" /></td>
            <td>
               <button class="btn-link" @click="editOrg(org)">编辑</button>
               <button class="btn-link text-danger" @click="deleteOrg(org)">删除</button>
            </td>
          </tr>
          <tr v-if="orgList.length === 0"><td colspan="5" class="text-center muted">无数据</td></tr>
        </tbody>
      </table>
    </section>

    <!-- 项目管理 -->
    <section class="panel">
      <div class="panel__header">
        <h2>项目列表</h2>
        <div class="header-actions">
            <div class="filter-inline">
                <select v-model.number="projectFilters.orgId" class="input-sm">
                    <option value="">所有组织</option>
                    <option v-for="o in orgList" :key="o.id" :value="o.id">{{ o.name }}</option>
                </select>
                <input v-model="projectFilters.keyword" placeholder="搜索项目" class="input-sm" />
                <button class="btn btn--primary btn--sm" @click="loadProjects">查询</button>
            </div>
            <button class="btn btn--primary btn--sm" @click="toggleProjectForm">新建项目</button>
        </div>
      </div>

       <!-- Project Form -->
      <form v-if="showProjectForm" class="inline-form" @submit.prevent="createProject">
        <div class="form-group">
            <input v-model="projectForm.name" placeholder="项目名称" required />
            <select v-model.number="projectForm.orgId" required>
                <option value="" disabled selected>选择组织</option>
                <option v-for="o in orgList" :key="o.id" :value="o.id">{{ o.name }}</option>
            </select>
             <select v-model="projectForm.status">
                <option value="active">启用</option>
                <option value="inactive">停用</option>
            </select>
        </div>
        <div class="form-actions">
           <button class="btn btn--primary btn--xs" type="submit" :disabled="projectCreating">保存</button>
           <button class="btn btn--ghost btn--xs" type="button" @click="resetProjectForm">取消</button>
        </div>
      </form>

      <StateLoading v-if="projectLoading" message="加载项目..." />
      <table v-else class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>名称</th>
            <th>所属组织</th>
            <th>状态</th>
            <th width="120">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="proj in projectList" :key="proj.id">
            <td>{{ proj.id }}</td>
            <td class="font-medium">{{ proj.name }}</td>
            <td>{{ getOrgName(proj.orgId) }}</td>
            <td><StatusBadge :text="statusLabel(proj.status)" :tone="statusTone(proj.status)" /></td>
            <td>
              <button class="btn-link" @click="editProject(proj)">编辑</button>
              <button class="btn-link text-danger" @click="deleteProject(proj)">删除</button>
            </td>
          </tr>
           <tr v-if="projectList.length === 0"><td colspan="5" class="text-center muted">无数据</td></tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import api from "@/services/api";
import type { Organization, Project } from "@/types/system";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";

// Organization
const orgList = ref<Organization[]>([]);
const orgLoading = ref(false);
const showOrgForm = ref(false);
const orgCreating = ref(false);
const orgFilters = reactive({ keyword: "", status: "" });
const orgForm = reactive({ id: null as number | null, name: "", parentId: "", status: "active" });

// Project
const projectList = ref<Project[]>([]);
const projectLoading = ref(false);
const showProjectForm = ref(false);
const projectCreating = ref(false);
const projectFilters = reactive({ keyword: "", status: "", orgId: "" });
const projectForm = reactive({ id: null as number | null, name: "", orgId: "" as string | number, status: "active" });

const loadOrgs = async () => {
    orgLoading.value = true;
    try {
        const { data } = await api.get("/orgs", { params: { keyword: orgFilters.keyword || undefined } });
        const list = data.data ?? data;
        orgList.value = Array.isArray(list) ? list : list?.records ?? [];
    } finally {
        orgLoading.value = false;
    }
};

const loadProjects = async () => {
    projectLoading.value = true;
    try {
        const { data } = await api.get("/projects", { 
            params: { 
                keyword: projectFilters.keyword || undefined,
                orgId: projectFilters.orgId || undefined 
            } 
        });
        const list = data.data ?? data;
        projectList.value = Array.isArray(list) ? list : list?.records ?? [];
    } finally {
        projectLoading.value = false;
    }
};

const createOrg = async () => {
    orgCreating.value = true;
    try {
        if (orgForm.id) {
             await api.put(`/orgs/${orgForm.id}`, { ...orgForm });
        } else {
             await api.post("/orgs", { ...orgForm });
        }
        resetOrgForm();
        loadOrgs();
    } finally {
        orgCreating.value = false;
    }
};

const createProject = async () => {
    projectCreating.value = true;
    try {
         if (projectForm.id) {
             await api.put(`/projects/${projectForm.id}`, { ...projectForm });
        } else {
             await api.post("/projects", { ...projectForm });
        }
        resetProjectForm();
        loadProjects();
    } finally {
        projectCreating.value = false;
    }
};

const editOrg = (item: Organization) => {
    orgForm.id = item.id;
    orgForm.name = item.name;
    orgForm.parentId = item.parentId ? String(item.parentId) : "";
    orgForm.status = item.status;
    showOrgForm.value = true;
};

const deleteOrg = async (item: Organization) => {
    if(!confirm(`确认删除组织 ${item.name} 吗？`)) return;
    await api.delete(`/orgs/${item.id}`);
    loadOrgs();
};

const editProject = (item: Project) => {
    projectForm.id = item.id;
    projectForm.name = item.name;
    projectForm.orgId = item.orgId;
    projectForm.status = item.status;
    showProjectForm.value = true;
};

const deleteProject = async (item: Project) => {
    if(!confirm(`确认删除项目 ${item.name} 吗？`)) return;
    await api.delete(`/projects/${item.id}`);
    loadProjects();
};

const toggleOrgForm = () => { resetOrgForm(); showOrgForm.value = !showOrgForm.value; };
const toggleProjectForm = () => { resetProjectForm(); showProjectForm.value = !showProjectForm.value; };

const resetOrgForm = () => {
    showOrgForm.value = false;
    orgForm.id = null; orgForm.name = ""; orgForm.parentId = ""; orgForm.status = "active";
};
const resetProjectForm = () => {
    showProjectForm.value = false;
    projectForm.id = null; projectForm.name = ""; projectForm.orgId = ""; projectForm.status = "active";
};

// Utils
const getOrgName = (id: number) => orgList.value.find(o => o.id === id)?.name || id;
const statusLabel = (s: string) => (s === 'active' ? '启用' : '停用');
const statusTone = (s: string) => (s === 'active' ? 'positive' : 'neutral');

onMounted(() => {
    loadOrgs();
    loadProjects();
});
</script>

<style scoped>
.org-page { display: flex; flex-direction: column; gap: 24px; }
.panel {
    background: rgba(9, 16, 28, 0.6);
    border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 12px;
    padding: 20px;
}
.panel__header {
    display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;
}
.panel__header h2 { margin: 0; color: #e6f0ff; font-size: 16px; }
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

.inline-form {
    background: rgba(255,255,255,0.03);
    padding: 12px;
    border-radius: 8px;
    margin-bottom: 16px;
    display: flex;
    justify-content: space-between;
    align-items: center;
}
.form-group { display: flex; gap: 12px; }
.form-group input, .form-group select {
    background: rgba(0,0,0,0.3); border: 1px solid rgba(0,121,254,0.3);
    color: #fff; padding: 4px 8px; border-radius: 4px;
}
.form-actions { display: flex; gap: 8px; }

.table { width: 100%; border-collapse: collapse; }
.table th { text-align: left; padding: 12px; border-bottom: 1px solid rgba(0,121,254,0.2); color: var(--sp-text-muted); font-size: 12px;}
.table td { padding: 10px 12px; border-bottom: 1px solid rgba(0,121,254,0.1); color: #e6f0ff; font-size: 13px; }
.text-center { text-align: center; }
.muted { color: var(--sp-text-muted); }
.font-medium { font-weight: 500; }
.text-danger { color: #ff4d4f; }

.btn {
  height: 32px; padding: 0 16px; border-radius: 6px; font-size: 13px; font-weight: 600;
  cursor: pointer; display: inline-flex; align-items: center; justify-content: center;
}
.btn--primary { background: var(--sp-primary); border: none; color: white; }
.btn--ghost { background: transparent; border: 1px solid rgba(0,121,254,0.3); color: #e6f0ff; }
.btn-link { background: none; border: none; font-size: 12px; cursor: pointer; color: var(--sp-primary); padding: 0 4px; }
.btn-link:hover { text-decoration: underline; }
.btn--sm { height: 28px; font-size: 12px; padding: 0 12px; }
.btn--xs { height: 24px; font-size: 12px; padding: 0 8px; }
</style>
