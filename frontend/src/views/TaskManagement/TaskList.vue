<template>
  <div class="task-list-page">
    <section class="toolbar">
      <div>
        <h1>任务中心</h1>
        <p>执行任务调度与状态监控。</p>
      </div>
      <div class="toolbar__actions">
         <button class="btn btn--ghost" type="button" @click="loadData">刷新列表</button>
      </div>
    </section>

    <section class="panel">
        <div class="panel__header">
            <h2>任务列表</h2>
             <div class="filter-row">
                <select v-model="filters.status" @change="loadTasks">
                    <option value="">全部状态</option>
                    <option value="CREATED">未开始</option>
                    <option value="RUNNING">执行中</option>
                    <option value="COMPLETED">已完成</option>
                    <option value="FAILED">失败</option>
                </select>
                <select v-model.number="filters.deviceId" @change="loadTasks">
                    <option :value="null">全部设备</option>
                    <option v-for="d in devices" :key="d.id" :value="d.id">
                        {{ d.name || d.serialNumber }}
                    </option>
                </select>
            </div>
        </div>

        <StateLoading v-if="loading" message="加载中..." />
        <table v-else class="table">
            <thead>
                <tr>
                    <th>ID</th>
                    <th>任务名称</th>
                    <th>状态</th>
                    <th>设备</th>
                    <th>开始时间</th>
                    <th>操作</th>
                </tr>
            </thead>
            <tbody>
                <tr v-for="task in tasks" :key="task.id" class="table__row" @click="openMonitor(task.id)">
                    <td>{{ task.id }}</td>
                    <td class="font-bold">{{ task.name }}</td>
                    <td><StatusBadge :text="statusLabel(task.status)" :tone="statusTone(task.status)" /></td>
                    <td>{{ deviceLabel(task.deviceId) }}</td>
                    <td>{{ formatDate(task.startedAt) }}</td>
                    <td class="action-cell">
                        <button class="btn btn--ghost btn--sm" @click.stop="openMonitor(task.id)">监控</button>
                        
                        <button 
                            class="btn btn--primary btn--sm" 
                            v-if="task.status === 'CREATED' && canManageTask()"
                            @click.stop="startTask(task)"
                        >
                            启动
                        </button>
                        <button 
                            class="btn btn--danger btn--sm" 
                            v-if="['CREATED', 'RUNNING', 'SUSPENDED'].includes(task.status) && canManageTask()"
                            @click.stop="cancelTask(task)"
                        >
                            取消
                        </button>
                    </td>
                </tr>
                <tr v-if="tasks.length === 0">
                    <td colspan="6" class="table__muted">暂无任务</td>
                </tr>
            </tbody>
        </table>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import { useRouter } from "vue-router";
import { storeToRefs } from "pinia";
import api from "@/services/api";
import { useAuthStore } from "@/stores/auth";
import type { Task } from "@/types/mission";
import type { Device } from "@/types/device";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";

const router = useRouter();
const authStore = useAuthStore();
const { permissions } = storeToRefs(authStore);
const devices = ref<Device[]>([]);
const tasks = ref<Task[]>([]);
const loading = ref(false);
const filters = reactive({ status: "", deviceId: null as number | null });
const canManageTask = () => permissions.value.includes("task.manage");

const loadData = async () => {
    loading.value = true;
    try {
        const [dRes, tRes] = await Promise.all([
            api.get("/devices"),
            api.get("/tasks", { params: { status: filters.status || undefined } })
        ]);
        const dData = dRes.data?.data ?? dRes.data;
        devices.value = Array.isArray(dData) ? dData : dData?.records ?? [];
        
        const tData = tRes.data?.data ?? tRes.data;
        tasks.value = Array.isArray(tData) ? tData : tData?.records ?? [];
    } finally {
        loading.value = false;
    }
};

const loadTasks = async () => {
     try {
        const { data } = await api.get("/tasks", { 
            params: { 
                status: filters.status || undefined,
                deviceId: filters.deviceId || undefined
            } 
        });
        const list = data.data ?? data;
        tasks.value = Array.isArray(list) ? list : list?.records ?? [];
     } catch (error) {
        console.warn("加载任务列表失败", error);
        tasks.value = [];
     }
};

const startTask = async (task: Task) => {
    await api.post(`/tasks/${task.id}/start`);
    loadTasks();
};

const cancelTask = async (task: Task) => {
    if (!confirm(`确认取消任务 #${task.id} 吗？`)) return;
    await api.post(`/tasks/${task.id}/cancel`);
    loadTasks();
};

const openMonitor = (id: number) => {
    router.push({ name: 'TaskMonitor', params: { id } });
};

// Utils
const deviceLabel = (id?: number | null) => {
    if (!id) return "-";
    const d = devices.value.find(x => x.id === id);
    return d ? (d.name || d.serialNumber) : id;
};

const formatDate = (v?: string | null) => v ? new Date(v).toLocaleString() : "-";

const statusLabel = (s?: string) => {
    if (s === 'CREATED') return '未开始';
    if (s === 'RUNNING') return '执行中';
    if (s === 'COMPLETED') return '已完成';
    if (s === 'FAILED') return '失败';
    if (s === 'CANCELLED') return '已取消';
    return s || '-';
};

const statusTone = (s?: string) => {
    if (s === 'RUNNING') return 'positive';
    if (s === 'COMPLETED') return 'neutral';
    if (s === 'FAILED' || s === 'CANCELLED') return 'danger';
    return 'neutral';
};

onMounted(loadData);
</script>

<style scoped>
.task-list-page { display: flex; flex-direction: column; gap: 24px; }
.toolbar { display: flex; justify-content: space-between; align-items: flex-start; }
.toolbar h1 { margin: 0 0 8px 0; color: #e6f0ff; font-size: 24px; }
.toolbar p { margin: 0; color: var(--sp-text-muted); font-size: 14px; }
.toolbar__actions { display: flex; gap: 12px; }

.panel {
    background: rgba(9, 16, 28, 0.6);
    border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 12px;
    padding: 24px;
    display: flex; flex-direction: column; gap: 16px;
}
.panel__header { display: flex; justify-content: space-between; align-items: center; }
.panel__header h2 { margin: 0; color: #e6f0ff; font-size: 18px; }

.filter-row { display: flex; gap: 12px; }
.filter-row select {
    background: rgba(0, 0, 0, 0.2);
    border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 6px;
    padding: 6px 12px;
    color: #e6f0ff;
}

.table { width: 100%; border-collapse: collapse; }
.table th { text-align: left; padding: 12px; border-bottom: 1px solid rgba(0,121,254,0.2); color: var(--sp-text-muted); font-size: 12px;}
.table td { padding: 12px; border-bottom: 1px solid rgba(0,121,254,0.1); color: #e6f0ff; font-size: 14px; }
.action-cell { display: flex; gap: 8px; }
.table__muted { text-align: center; color: var(--sp-text-muted); }
.table__row { cursor: pointer; transition: background-color 0.2s; }
.table__row:hover { background-color: rgba(0, 121, 254, 0.05); }

.font-bold { font-weight: 600; }

.btn {
  height: 36px; padding: 0 16px; border-radius: 8px; font-size: 13px; font-weight: 600;
  cursor: pointer; display: inline-flex; align-items: center; justify-content: center;
}
.btn--primary { background: var(--sp-primary); border: none; color: white; }
.btn--ghost { background: transparent; border: 1px solid rgba(0,121,254,0.3); color: #e6f0ff; }
.btn--danger { background: #ff4d4f; border: none; color: white; }
.btn--sm { height: 28px; padding: 0 12px; font-size: 12px; }
</style>
