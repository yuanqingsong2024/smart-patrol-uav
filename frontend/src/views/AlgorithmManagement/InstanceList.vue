<template>
  <div class="instance-page">
    <div class="list-panel" :class="{ 'with-detail': !!selectedInstance }">
        <section class="panel">
            <div class="panel__header">
                <h2>算法实例</h2>
                <div class="header-actions">
                    <div class="filter-inline">
                        <select v-model="filters.status" class="input-sm">
                            <option value="">所有状态</option>
                            <option value="RUNNING">运行中</option>
                            <option value="STOPPED">已停止</option>
                        </select>
                        <input v-model="filters.keyword" placeholder="搜索实例" class="input-sm" />
                        <button class="btn btn--primary btn--sm" @click="loadData">查询</button>
                    </div>
                    <button class="btn btn--primary btn--sm" @click="toggleForm">新建实例</button>
                </div>
            </div>

             <!-- Instance Form -->
            <form v-if="showForm" class="algo-form panel-inner" @submit.prevent="save">
                <!-- Simplified Form Fields -->
                <div class="form-grid">
                    <div class="form-row">
                        <label>实例名称</label>
                        <input v-model="form.name" required />
                    </div>
                    <div class="form-row">
                        <label>算法库</label>
                         <select v-model.number="form.libraryId" required>
                            <option v-for="l in libraryOptions" :key="l.id" :value="l.id">{{ l.name }}</option>
                        </select>
                    </div>
                    <div class="form-row">
                        <label>项目ID</label>
                        <input v-model="form.projectId" />
                    </div>
                     <div class="form-row">
                        <label>区域ID</label>
                        <input v-model="form.regionId" />
                    </div>
                     <div class="form-row full-width">
                        <label>参数 (JSON)</label>
                        <textarea v-model="form.params" placeholder='{}' rows="2"></textarea>
                    </div>
                </div>
                <div class="form-actions">
                    <button class="btn btn--primary btn--sm" type="submit">保存</button>
                    <button class="btn btn--ghost btn--sm" type="button" @click="resetForm">取消</button>
                </div>
            </form>

            <StateLoading v-if="loading" message="加载实例..." />
            <table v-else class="table">
                <thead>
                    <tr>
                        <th>名称</th>
                        <th>项目/区域</th>
                        <th>状态</th>
                        <th>灰度</th>
                        <th width="140">操作</th>
                    </tr>
                </thead>
                <tbody>
                    <tr v-for="item in list" :key="item.id" :class="{ active: selectedInstance?.id === item.id }" @click="selectInstance(item)">
                        <td class="font-medium">{{ item.name }}</td>
                        <td>{{ item.projectId || '-' }} / {{ item.regionId || '-' }}</td>
                        <td>
                            <StatusBadge :text="item.status" :tone="statusTone(item.status)" />
                        </td>
                        <td>{{ item.trafficPercent }}%</td>
                        <td>
                            <button class="btn-link" @click.stop="toggleStatus(item)">
                                {{ item.status === 'RUNNING' ? '停止' : '启动' }}
                            </button>
                            <button class="btn-link" @click.stop="edit(item)">编辑</button>
                             <button class="btn-link text-danger" @click.stop="rollback(item)">回滚</button>
                        </td>
                    </tr>
                </tbody>
            </table>
        </section>
    </div>

    <!-- Right Side Detail Panel -->
    <div v-if="selectedInstance" class="detail-panel">
        <section class="panel">
             <div class="panel__header">
                <h2>实例监控: {{ selectedInstance.name }}</h2>
                <button class="close-btn" @click="selectedInstance = null">×</button>
            </div>
            
            <div class="health-card" :class="healthStatus.status === 'ERROR' ? 'error' : 'ok'">
                <div class="health-row">
                    <span>运行状态</span>
                    <strong>{{ healthStatus.status || '未知' }}</strong>
                </div>
                <div class="health-row">
                    <span>告警级别</span>
                    <strong>{{ healthStatus.alertLevel || '正常' }}</strong>
                </div>
                <div class="health-row">
                    <span>最后心跳</span>
                    <span>{{ formatTime(healthStatus.lastHeartbeat) }}</span>
                </div>
                 <div class="health-msg">{{ healthStatus.message }}</div>
            </div>

            <div class="panel__header spacer"><h3>配置下发</h3></div>
            <div class="config-box">
                <input v-model="config.version" placeholder="目标版本" class="input-sm" />
                <input v-model.number="config.trafficPercent" type="number" placeholder="灰度%" class="input-sm" />
                <button class="btn btn--primary btn--sm" @click="pushConfig">下发</button>
            </div>

             <div class="panel__header spacer"><h3>心跳日志</h3></div>
             <div class="log-list">
                 <div v-for="l in healthLogs" :key="l.id" class="log-item">
                     <span class="time">{{ formatTime(l.heartbeatAt) }}</span>
                     <span :class="l.status === 'ERROR' ? 'text-danger' : 'text-success'">{{ l.status }}</span>
                     <span class="msg">{{ l.message }}</span>
                 </div>
             </div>
        </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch } from "vue";
import api from "@/services/api";
import type { AlgorithmInstance, InstanceHealth, HealthLog, AlgorithmLibrary } from "@/types/algorithm";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";

const list = ref<AlgorithmInstance[]>([]);
const libraryOptions = ref<AlgorithmLibrary[]>([]);
const loading = ref(false);
const showForm = ref(false);
const selectedInstance = ref<AlgorithmInstance | null>(null);

const filters = reactive({ status: "", keyword: "" });
const form = reactive({ 
    id: null as number | null, name: "", libraryId: null as number | null, 
    projectId: "", regionId: "", params: "" 
});

const healthStatus = ref<Partial<InstanceHealth>>({});
const healthLogs = ref<HealthLog[]>([]);
const config = reactive({ version: "", trafficPercent: 100 });

const loadLibraries = async () => {
    try {
        const { data } = await api.get("/algorithm/libraries");
        libraryOptions.value = data.data?.records ?? [];
    } catch (error) {
        console.warn("加载算法库失败", error);
        libraryOptions.value = [];
    }
};

const loadData = async () => {
    loading.value = true;
    try {
        const { data } = await api.get("/algorithm/instances", {
            params: {
                keyword: filters.keyword || undefined,
                status: filters.status || undefined,
            }
        });
         const payload = data.data ?? {};
        list.value = Array.isArray(payload) ? payload : payload.records ?? [];
    } finally {
        loading.value = false;
    }
};

const save = async () => {
    try {
        const payload = { ...form, params: form.params ? JSON.parse(form.params) : null };
        if (form.id) await api.put(`/algorithm/instances/${form.id}`, payload);
        else await api.post("/algorithm/instances", payload);
        resetForm(); loadData();
    } catch { alert('保存失败，请检查参数格式'); }
};

const toggleStatus = async (item: AlgorithmInstance) => {
    const action = item.status === 'RUNNING' ? 'stop' : 'start';
    await api.post(`/algorithm/instances/${item.id}/${action}`);
    loadData();
    if (selectedInstance.value?.id === item.id) refreshHealth(item.id);
};

const edit = (item: AlgorithmInstance) => {
    form.id = item.id; form.name = item.name; form.libraryId = item.libraryId || null;
    form.projectId = item.projectId || ""; form.regionId = item.regionId || "";
    form.params = JSON.stringify(item.params || {});
    showForm.value = true;
};

const rollback = async (item: AlgorithmInstance) => {
    if(!confirm("确认回滚?")) return;
    await api.post(`/algorithm/instances/${item.id}/rollback`);
    loadData();
};

const selectInstance = (item: AlgorithmInstance) => {
    selectedInstance.value = item;
    config.trafficPercent = item.trafficPercent || 100;
};

const refreshHealth = async (id: number) => {
    try {
        const { data } = await api.get(`/algorithm/instances/${id}/health`);
        healthStatus.value = data.data || {};
        // Mock Logs
        healthLogs.value = [
            { id: 1, instanceId: id, status: 'OK', message: 'Heartbeat normal', heartbeatAt: new Date().toISOString() },
            { id: 2, instanceId: id, status: 'OK', message: 'Heartbeat normal', heartbeatAt: new Date(Date.now()-5000).toISOString() }
        ];
    } catch (error) {
        console.warn("刷新实例健康状态失败", error);
        healthStatus.value = {};
        healthLogs.value = [];
    }
};

const pushConfig = async () => {
    if (!selectedInstance.value) return;
    try {
        await api.post(`/algorithm/instances/${selectedInstance.value.id}/config`, { ...config });
        alert('配置已下发');
        loadData();
    } catch { alert('下发失败'); }
};

watch(selectedInstance, (v) => {
    if (v) refreshHealth(v.id);
});

const toggleForm = () => { resetForm(); showForm.value = !showForm.value; };
const resetForm = () => {
    showForm.value = false;
    form.id = null; form.name = ""; form.libraryId = null; form.projectId = ""; form.regionId = ""; form.params = "";
};

const formatTime = (t?: string) => t ? new Date(t).toLocaleString() : '-';
const statusTone = (s: string) => s === 'RUNNING' ? 'positive' : s === 'ERROR' ? 'danger' : 'neutral';

onMounted(() => {
    loadLibraries();
    loadData();
});
</script>

<style scoped>
.instance-page { display: flex; gap: 16px; height: 100%; overflow: hidden; }
.list-panel { flex: 1; min-width: 0; display: flex; flex-direction: column; transition: all 0.3s; }
.list-panel.with-detail { flex: 2; }
.detail-panel { flex: 1; min-width: 320px; display: flex; flex-direction: column; animation: slideIn 0.3s; }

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
.panel__header.spacer { margin-top: 16px; margin-bottom: 8px; font-size: 14px; border-bottom: 1px solid rgba(0,121,254,0.1); padding-bottom: 8px;}
.panel__header.spacer h3 { margin: 0; font-size: 14px; color: var(--sp-primary); }

.header-actions { display: flex; gap: 12px; align-items: center; }
.filter-inline { display: flex; gap: 8px; }

.input-sm {
    background: rgba(0, 0, 0, 0.2); border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 4px; padding: 4px 8px; color: #e6f0ff; font-size: 13px; height: 28px;
}
.panel-inner { background: rgba(255,255,255,0.03); padding: 16px; border-radius: 8px; }
.form-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 12px; margin-bottom: 12px; }
.form-row { display: flex; flex-direction: column; gap: 4px; }
.form-row.full-width { grid-column: span 2; }
.form-row label { font-size: 12px; color: var(--sp-text-muted); }
.form-row input, .form-row select, .form-row textarea {
    background: rgba(0,0,0,0.3); border: 1px solid rgba(0,121,254,0.3);
    color: #fff; padding: 6px; border-radius: 4px; font-size: 13px;
}
.form-actions { display: flex; justify-content: flex-end; gap: 8px; }

.table { width: 100%; border-collapse: collapse; overflow-y: auto;}
.table th { text-align: left; padding: 10px; border-bottom: 1px solid rgba(0,121,254,0.2); color: var(--sp-text-muted); font-size: 12px; white-space: nowrap;}
.table td { padding: 10px; border-bottom: 1px solid rgba(0,121,254,0.1); color: #e6f0ff; font-size: 13px; white-space: nowrap;}
.table tr { cursor: pointer; transition: background 0.2s; }
.table tr:hover { background: rgba(0, 121, 254, 0.1); }
.table tr.active { background: rgba(0, 121, 254, 0.2); border-left: 2px solid var(--sp-primary); }

.font-medium { font-weight: 500; }
.text-danger { color: #ff4d4f; }

.health-card { padding: 12px; border-radius: 8px; background: rgba(0,0,0,0.2); border-left: 4px solid #52c41a; display: flex; flex-direction: column; gap: 8px; }
.health-card.error { border-left-color: #ff4d4f; }
.health-row { display: flex; justify-content: space-between; font-size: 13px; color: #ccc; }
.health-msg { font-size: 12px; color: var(--sp-text-muted); margin-top: 4px; }

.config-box { display: flex; gap: 8px; }
.log-list { flex: 1; overflow-y: auto; display: flex; flex-direction: column; gap: 6px; }
.log-item { display: flex; justify-content: space-between; font-size: 12px; padding: 4px 0; border-bottom: 1px solid rgba(255,255,255,0.05); }
.log-item .time { color: var(--sp-text-muted); }
.log-item .msg { max-width: 140px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.text-success { color: #52c41a; }

.close-btn { background: none; border: none; font-size: 20px; color: var(--sp-text-muted); cursor: pointer; }

.btn {
  height: 32px; padding: 0 16px; border-radius: 6px; font-size: 13px; font-weight: 600;
  cursor: pointer; display: inline-flex; align-items: center; justify-content: center;
}
.btn--primary { background: var(--sp-primary); border: none; color: white; }
.btn--ghost { background: transparent; border: 1px solid rgba(0,121,254,0.3); color: #e6f0ff; }
.btn-link { background: none; border: none; font-size: 12px; cursor: pointer; color: var(--sp-primary); padding: 0 4px; }
.btn-link:hover { text-decoration: underline; }
.btn--sm { height: 28px; font-size: 12px; padding: 0 12px; }

@keyframes slideIn { from { opacity: 0; transform: translateX(20px); } to { opacity: 1; transform: translateX(0); } }
</style>
