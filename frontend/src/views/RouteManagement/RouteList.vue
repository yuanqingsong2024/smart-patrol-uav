<template>
  <div class="route-list-page">
    <section class="toolbar">
      <div>
        <h1>航线管理</h1>
        <p>管理飞行航线与航点信息。</p>
      </div>
      <div class="toolbar__actions">
        <button class="btn btn--primary" type="button" @click="createRoute">新建航线</button>
        <button class="btn btn--ghost" type="button" @click="loadRoutes">刷新</button>
      </div>
    </section>

    <section class="panel">
      <div class="panel__header">
        <h2>航线列表</h2>
        <span class="table__muted">共 {{ routes.length }} 条</span>
      </div>

      <div class="filter-row">
        <label class="form-row">
          搜索
          <input v-model="filters.keyword" placeholder="航线名称" />
        </label>
        <div class="filter-actions">
           <button class="btn btn--primary" type="button" @click="loadRoutes">查询</button>
        </div>
      </div>

      <StateLoading v-if="loading" message="正在加载航线..." />
      <StateError v-else-if="error" :title="error" description="请检查网络连接。" />
      <StateEmpty v-else-if="routes.length === 0" title="暂无航线" description="请点击上方按钮新建航线。" />
      
      <table v-else class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>名称</th>
            <th>类型</th>
            <th>项目</th>
            <th>创建时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="route in routes" :key="route.id" class="table__row" @click="viewRoute(route.id)">
            <td>{{ route.id }}</td>
            <td class="font-bold">{{ route.name }}</td>
            <td>{{ route.type || "-" }}</td>
            <td>{{ route.projectId || "-" }}</td>
            <td>{{ formatDate(route.createdAt) }}</td>
            <td>
              <button class="btn btn--ghost btn--sm" @click.stop="viewRoute(route.id)">详情</button>
            </td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import { useRouter } from "vue-router";
import api from "@/services/api";
import type { Route } from "@/types/mission";
import StateLoading from "@/components/StateLoading.vue";
import StateError from "@/components/StateError.vue";
import StateEmpty from "@/components/StateEmpty.vue";

const router = useRouter();
const routes = ref<Route[]>([]);
const loading = ref(false);
const error = ref("");
const filters = reactive({ keyword: "" });

const loadRoutes = async () => {
  loading.value = true;
  error.value = "";
  try {
    const response = await api.get("/routes", { params: { keyword: filters.keyword || undefined } });
    const payload = response.data?.data ?? response.data;
    routes.value = Array.isArray(payload) ? payload : payload?.records ?? [];
  } catch {
    error.value = "加载失败";
  } finally {
    loading.value = false;
  }
};

const viewRoute = (id: number) => {
  router.push({ name: "RouteDetail", params: { id } });
};

const createRoute = () => {
    // TODO: Implement create route logic or navigation
    alert("新建航线功能开发中");
};

const formatDate = (value?: string | null) => {
  if (!value) return "-";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString();
};

onMounted(() => {
  loadRoutes();
});
</script>

<style scoped>
.route-list-page {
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
.toolbar__actions {
    display: flex;
    gap: 12px;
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
.filter-row {
    display: flex;
    gap: 12px;
    align-items: flex-end;
    margin-bottom: 12px;
}
.form-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  color: var(--sp-text-muted);
}
.form-row input {
  background: rgba(0, 0, 0, 0.2);
  border: 1px solid rgba(0, 121, 254, 0.2);
  border-radius: 6px;
  padding: 8px 12px;
  color: #e6f0ff;
  font-size: 14px;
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
    background-color: rgba(0, 121, 254, 0.05);
}
.table__muted {
    font-size: 13px;
    color: var(--sp-text-muted);
}
.font-bold {
    font-weight: 600;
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
  transition: all 0.2s;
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
.btn--sm {
    height: 28px;
    padding: 0 12px;
    font-size: 12px;
}
</style>
