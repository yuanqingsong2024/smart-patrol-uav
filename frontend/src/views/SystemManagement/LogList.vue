<template>
  <div class="log-page">
    <div class="tabs">
        <button class="tab-btn" :class="{ active: logType === 'operation' }" @click="logType = 'operation'">操作日志</button>
        <button class="tab-btn" :class="{ active: logType === 'login' }" @click="logType = 'login'">登录日志</button>
    </div>

    <!-- Operation Logs -->
    <section v-if="logType === 'operation'" class="panel">
        <div class="panel__header">
            <div class="filter-row">
                 <input v-model="opFilters.operatorId" placeholder="操作人ID" class="input-sm" />
                 <input v-model="opFilters.keyword" placeholder="关键字" class="input-sm" />
                 <select v-model="opFilters.result" class="input-sm">
                    <option value="">全部结果</option>
                    <option value="SUCCESS">成功</option>
                    <option value="FAILED">失败</option>
                 </select>
                 <button class="btn btn--primary btn--sm" @click="loadOpLogs">查询</button>
            </div>
            <button class="btn btn--ghost btn--sm" @click="exportOpLogs">导出</button>
        </div>

        <StateLoading v-if="opLoading" message="加载日志..." />
        <table v-else class="table">
            <thead>
                <tr>
                    <th>时间</th>
                    <th>操作人</th>
                    <th>动作</th>
                    <th>目标</th>
                    <th>结果</th>
                    <th>详情</th>
                </tr>
            </thead>
            <tbody>
                <tr v-for="log in opLogs" :key="log.id">
                    <td>{{ formatTime(log.createdAt) }}</td>
                    <td>{{ log.operatorId || 'System' }}</td>
                    <td class="font-medium">{{ log.action }}</td>
                    <td>{{ log.targetId || '-' }}</td>
                    <td><span :class="resultClass(log.result)">{{ log.result }}</span></td>
                    <td class="muted">{{ log.details || '-' }}</td>
                </tr>
                <tr v-if="opLogs.length === 0"><td colspan="6" class="text-center muted">无数据</td></tr>
            </tbody>
        </table>
         <div class="pagination" v-if="opTotal > 0">
             <span class="page-info">共 {{ opTotal }} 条</span>
             <div class="page-ctrl">
                <button class="btn-icon" :disabled="opPage <= 1" @click="changeOpPage(opPage - 1)">←</button>
                <span>{{ opPage }}</span>
                <button class="btn-icon" :disabled="opPage * logSize >= opTotal" @click="changeOpPage(opPage + 1)">→</button>
             </div>
        </div>
    </section>

    <!-- Login Logs -->
    <section v-if="logType === 'login'" class="panel">
        <div class="panel__header">
            <div class="filter-row">
                 <input v-model="loginFilters.userId" placeholder="用户ID" class="input-sm" />
                 <input v-model="loginFilters.ip" placeholder="IP地址" class="input-sm" />
                 <button class="btn btn--primary btn--sm" @click="loadLoginLogs">查询</button>
            </div>
             <button class="btn btn--ghost btn--sm" @click="exportLoginLogs">导出</button>
        </div>

        <StateLoading v-if="loginLoading" message="加载日志..." />
        <table v-else class="table">
            <thead>
                <tr>
                    <th>时间</th>
                    <th>用户ID</th>
                    <th>IP</th>
                    <th>设备/位置</th>
                    <th>结果</th>
                </tr>
            </thead>
            <tbody>
                <tr v-for="log in loginLogs" :key="log.id">
                    <td>{{ formatTime(log.createdAt) }}</td>
                    <td>{{ log.userId }}</td>
                    <td>{{ log.ip }}</td>
                    <td class="muted">{{ log.device }} {{ log.location }}</td>
                    <td><span :class="resultClass(log.result)">{{ log.result }}</span></td>
                </tr>
                 <tr v-if="loginLogs.length === 0"><td colspan="5" class="text-center muted">无数据</td></tr>
            </tbody>
        </table>
         <div class="pagination" v-if="loginTotal > 0">
             <span class="page-info">共 {{ loginTotal }} 条</span>
             <div class="page-ctrl">
                <button class="btn-icon" :disabled="loginPage <= 1" @click="changeLoginPage(loginPage - 1)">←</button>
                <span>{{ loginPage }}</span>
                <button class="btn-icon" :disabled="loginPage * logSize >= loginTotal" @click="changeLoginPage(loginPage + 1)">→</button>
             </div>
        </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch } from "vue";
import api from "@/services/api";
import type { OperationLog, LoginLog } from "@/types/system";
import StateLoading from "@/components/StateLoading.vue";

const logType = ref<'operation' | 'login'>('operation');
const logSize = ref(20);

// Operation Logs
const opLogs = ref<OperationLog[]>([]);
const opLoading = ref(false);
const opPage = ref(1);
const opTotal = ref(0);
const opFilters = reactive({ operatorId: "", keyword: "", result: "" });

// Login Logs
const loginLogs = ref<LoginLog[]>([]);
const loginLoading = ref(false);
const loginPage = ref(1);
const loginTotal = ref(0);
const loginFilters = reactive({ userId: "", ip: "" });

const loadOpLogs = async () => {
    opLoading.value = true;
    try {
        const { data } = await api.get("/logs/operation", {
            params: { ...opFilters, page: opPage.value, size: logSize.value }
        });
        const payload = data.data ?? {};
        if (Array.isArray(payload)) {
             opLogs.value = payload; opTotal.value = payload.length;
        } else {
             opLogs.value = payload.items ?? payload.records ?? [];
             opTotal.value = payload.total ?? 0;
        }
    } finally {
        opLoading.value = false;
    }
};

const loadLoginLogs = async () => {
    loginLoading.value = true;
    try {
        const { data } = await api.get("/logs/login", {
             params: { ...loginFilters, page: loginPage.value, size: logSize.value }
        });
         const payload = data.data ?? {};
        if (Array.isArray(payload)) {
             loginLogs.value = payload; loginTotal.value = payload.length;
        } else {
             loginLogs.value = payload.items ?? payload.records ?? [];
             loginTotal.value = payload.total ?? 0;
        }
    } finally {
        loginLoading.value = false;
    }
};

const exportOpLogs = () => { /* Implement export */ alert("导出中..."); };
const exportLoginLogs = () => { /* Implement export */ alert("导出中..."); };

const changeOpPage = (p: number) => { opPage.value = p; loadOpLogs(); };
const changeLoginPage = (p: number) => { loginPage.value = p; loadLoginLogs(); };

// Watch tab change to load data
watch(logType, (val) => {
    if (val === 'operation' && opLogs.value.length === 0) loadOpLogs();
    if (val === 'login' && loginLogs.value.length === 0) loadLoginLogs();
});

const formatTime = (t?: string | null) => t ? new Date(t).toLocaleString() : '-';
const resultClass = (r: string) => {
    if (r === 'SUCCESS') return 'text-success';
    if (r === 'FAILED') return 'text-danger';
    return '';
};

onMounted(() => {
    loadOpLogs();
});
</script>

<style scoped>
.log-page { display: flex; flex-direction: column; gap: 16px; height: 100%; }
.tabs { display: flex; gap: 4px; border-bottom: 1px solid rgba(0,121,254,0.2); }
.tab-btn {
    background: none; border: none; color: var(--sp-text-muted); padding: 8px 16px; cursor: pointer;
    font-size: 14px; border-bottom: 2px solid transparent;
}
.tab-btn.active { color: #e6f0ff; border-bottom-color: var(--sp-primary); font-weight: 500; }

.panel {
    background: rgba(9, 16, 28, 0.6); border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 12px; padding: 20px; flex: 1; display: flex; flex-direction: column; gap: 16px; min-height: 0;
}
.panel__header { display: flex; justify-content: space-between; align-items: center; }
.filter-row { display: flex; gap: 8px; }

.input-sm {
    background: rgba(0, 0, 0, 0.2); border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 4px; padding: 4px 8px; color: #e6f0ff; font-size: 13px; height: 28px;
}

.table { width: 100%; border-collapse: collapse; overflow-y: auto; }
.table th { text-align: left; padding: 12px; border-bottom: 1px solid rgba(0,121,254,0.2); color: var(--sp-text-muted); font-size: 12px;}
.table td { padding: 8px 12px; border-bottom: 1px solid rgba(0,121,254,0.1); color: #e6f0ff; font-size: 13px; }
.text-center { text-align: center; }
.muted { color: var(--sp-text-muted); }
.font-medium { font-weight: 500; }
.text-success { color: #52c41a; }
.text-danger { color: #ff4d4f; }

.pagination { display: flex; justify-content: space-between; align-items: center; margin-top: auto; padding-top: 8px; border-top: 1px solid rgba(0,121,254,0.2); }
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
.btn--sm { height: 28px; font-size: 12px; padding: 0 12px; }
</style>
