<template>
  <div class="plan-list-page">
    <section class="toolbar">
      <div>
        <h1>计划管理</h1>
        <p>创建巡检计划并提交审核。</p>
      </div>
      <div class="toolbar__actions">
         <button class="btn btn--primary" type="button" @click="toggleCreateForm">
            {{ showCreateForm ? '取消创建' : '新建计划' }}
         </button>
         <button class="btn btn--ghost" type="button" @click="loadData">刷新</button>
      </div>
    </section>

    <!-- Create Plan Form -->
    <section class="panel" v-if="showCreateForm">
        <div class="panel__header"><h2>新建计划</h2></div>
        <form class="form-grid" @submit.prevent="createPlan">
            <div class="form-row">
                <label>名称</label>
                <input v-model.trim="form.name" required placeholder="计划名称" />
            </div>
            <div class="form-row">
                <label>关联设备</label>
                <select v-model.number="form.deviceId">
                    <option :value="null">未选择</option>
                    <option v-for="device in devices" :key="device.id" :value="device.id">
                        {{ device.name || device.serialNumber }}
                    </option>
                </select>
            </div>
            <div class="form-row">
                <label>航线ID</label>
                <input v-model.number="form.routeId" type="number" placeholder="输入航线ID" />
            </div>
            <div class="form-row">
                <label>预计开始</label>
                <input v-model="form.scheduledAt" type="datetime-local" />
            </div>
            <div class="form-row full-width">
                <label>说明</label>
                <input v-model.trim="form.description" placeholder="备注说明" />
            </div>
            <div class="conflict-box" v-if="createConflicts.length > 0">
                <strong>检测到排期冲突</strong>
                <ul>
                    <li v-for="item in createConflicts" :key="item.scheduleId">
                        {{ formatDate(item.runAt) }}：{{ item.conflicts?.map(c => `计划#${c.planId} ${c.reason}`).join('；') }}
                    </li>
                </ul>
            </div>
            <div class="form-actions">
                <button class="btn btn--primary" type="submit" :disabled="submitting">提交</button>
                <button class="btn btn--ghost" type="button" @click="previewCreateConflicts">预览冲突</button>
            </div>
        </form>
    </section>

    <section class="panel">
        <div class="panel__header">
            <h2>计划列表</h2>
             <div class="filter-row">
                <select v-model="filters.status" @change="loadPlans">
                    <option value="">全部状态</option>
                    <option value="DRAFT">草稿</option>
                    <option value="SUBMITTED">待审核</option>
                    <option value="APPROVED">已通过</option>
                    <option value="REJECTED">已驳回</option>
                </select>
            </div>
        </div>

        <StateLoading v-if="loading" message="加载中..." />
        <table v-else class="table">
            <thead>
                <tr>
                    <th>名称</th>
                    <th>状态</th>
                    <th>设备</th>
                    <th>航线</th>
                    <th>排期</th>
                    <th>操作</th>
                </tr>
            </thead>
            <tbody>
                <tr v-for="plan in plans" :key="plan.id">
                    <td>{{ plan.name }}</td>
                    <td><StatusBadge :text="planStatusLabel(plan.status)" :tone="planStatusTone(plan.status)" /></td>
                    <td>{{ deviceLabel(plan.deviceId) }}</td>
                    <td>{{ plan.routeId || '-' }}</td>
                    <td>{{ formatDate(plan.scheduledAt) }}</td>
                    <td class="action-cell">
                        <button class="btn btn--ghost btn--sm" @click="openDetail(plan)">详情</button>
                     <button 
                             class="btn btn--primary btn--sm" 
                             v-if="plan.status === 'DRAFT'"
                             @click="submitPlan(plan)"
                         >
                            提交
                        </button>
                        <button 
                            class="btn btn--warning btn--sm" 
                            v-if="plan.status === 'SUBMITTED'"
                            @click="openReview(plan)"
                        >
                            审核
                        </button>
                    </td>
                </tr>
                <tr v-if="plans.length === 0">
                    <td colspan="6" class="table__muted">暂无计划</td>
                </tr>
            </tbody>
        </table>
    </section>

    <!-- Detail/Review Dialog Placeholder (Simplified) -->
    <div v-if="selectedPlan" class="dialog-overlay" @click.self="selectedPlan = null">
        <div class="dialog">
            <h3>{{ selectedPlan.name }}</h3>
            <div class="detail-list">
                 <div>状态: {{ planStatusLabel(selectedPlan.status) }}</div>
                 <div>说明: {{ selectedPlan.description || '无' }}</div>
            </div>

            <!-- Review Actions -->
             <div v-if="selectedPlan.status === 'SUBMITTED' && isReviewing" class="review-area">
                <textarea v-model="rejectReason" placeholder="驳回原因..." rows="3"></textarea>
                <div class="dialog-actions">
                    <button class="btn btn--primary" @click="approvePlan(selectedPlan)">通过</button>
                     <button class="btn btn--danger" @click="rejectPlan(selectedPlan)">驳回</button>
                </div>
             </div>
             <div v-else class="dialog-actions">
                 <button class="btn btn--ghost" @click="selectedPlan = null">关闭</button>
             </div>
        </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import api from "@/services/api";
import type { Plan } from "@/types/mission";
import type { Device } from "@/types/device";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";

const devices = ref<Device[]>([]);
const plans = ref<Plan[]>([]);
const loading = ref(false);
const submitting = ref(false);
const showCreateForm = ref(false);
const createConflicts = ref<Array<{ scheduleId: string; runAt?: string | null; conflicts?: Array<{ planId?: number; reason?: string }> }>>([]);

const filters = reactive({ status: "" });
const form = reactive({
    name: "",
    deviceId: null as number | null,
    routeId: null as number | null,
    scheduledAt: "",
    description: ""
});

// Dialog
const selectedPlan = ref<Plan | null>(null);
const isReviewing = ref(false);
const rejectReason = ref("");

const loadData = async () => {
    loading.value = true;
    try {
        const [dRes, pRes] = await Promise.all([
            api.get("/devices"),
            api.get("/plans", { params: { status: filters.status || undefined } })
        ]);
        const dData = dRes.data?.data ?? dRes.data;
        devices.value = Array.isArray(dData) ? dData : dData?.records ?? [];
        
        const pData = pRes.data?.data ?? pRes.data;
        plans.value = Array.isArray(pData) ? pData : pData?.records ?? [];
    } finally {
        loading.value = false;
    }
};

const loadPlans = async () => {
     try {
        const { data } = await api.get("/plans", { params: { status: filters.status || undefined } });
        const list = data.data ?? data;
        plans.value = Array.isArray(list) ? list : list?.records ?? [];
     } catch (error) {
        console.warn("加载计划列表失败", error);
        plans.value = [];
     }
};

const createPlan = async () => {
    submitting.value = true;
    try {
        const created = await api.post("/plans", {
            name: form.name,
            deviceId: form.deviceId,
            routeId: form.routeId,
            scheduledAt: form.scheduledAt ? new Date(form.scheduledAt).toISOString() : null,
            description: form.description
        });
        const createdPlan = created.data?.data ?? created.data;
        const conflictItems = await fetchConflictItems(createdPlan.id);
        if (conflictItems.length > 0) {
            createConflicts.value = conflictItems;
            alert("检测到计划冲突，请先调整时间或设备后再提交。当前计划已保存为草稿。");
            await loadPlans();
            return;
        }
        showCreateForm.value = false;
          // reset form
        form.name = ""; form.deviceId = null; form.routeId = null; form.scheduledAt = ""; form.description = "";
        createConflicts.value = [];
        loadPlans();
    } finally {
        submitting.value = false;
    }
};

const previewCreateConflicts = async () => {
    if (!form.name || !form.deviceId || !form.routeId) {
        alert("请先填写名称、设备和航线后再预览冲突。");
        return;
    }
    submitting.value = true;
    try {
        const created = await api.post("/plans", {
            name: form.name,
            deviceId: form.deviceId,
            routeId: form.routeId,
            scheduledAt: form.scheduledAt ? new Date(form.scheduledAt).toISOString() : null,
            description: form.description
        });
        const createdPlan = created.data?.data ?? created.data;
        createConflicts.value = await fetchConflictItems(createdPlan.id);
        if (createConflicts.value.length === 0) {
            alert("未检测到冲突，可继续提交。该计划已保存为草稿。");
        }
        await loadPlans();
    } finally {
        submitting.value = false;
    }
};

const submitPlan = async (plan: Plan) => {
    const conflictItems = await fetchConflictItems(plan.id);
    if (conflictItems.length > 0) {
        selectedPlan.value = plan;
        isReviewing.value = false;
        createConflicts.value = conflictItems;
        alert("当前计划存在排期冲突，已阻止提交。请先调整。")
        return;
    }
    await api.post(`/plans/${plan.id}/submit`);
    loadPlans();
};  

const fetchConflictItems = async (planId: number) => {
    try {
        const { data } = await api.get(`/plans/${planId}/schedule`);
        const payload = data.data ?? data;
        const items = payload?.items ?? [];
        return items.filter((item: any) => item.status === "conflict");
    } catch {
        return [];
    }
};

const approvePlan = async (plan: Plan) => {
    await api.post(`/plans/${plan.id}/approve`);
    selectedPlan.value = null;
    loadPlans();
};

const rejectPlan = async (plan: Plan) => {
    if (!rejectReason.value) return;
    await api.post(`/plans/${plan.id}/reject`, { reason: rejectReason.value });
    selectedPlan.value = null;
    loadPlans();
};

const toggleCreateForm = () => showCreateForm.value = !showCreateForm.value;

const openDetail = (plan: Plan) => {
    selectedPlan.value = plan;
    isReviewing.value = false;
};

const openReview = (plan: Plan) => {
    selectedPlan.value = plan;
    isReviewing.value = true;
    rejectReason.value = "";
};

// Utils
const deviceLabel = (id?: number | null) => {
    if (!id) return "-";
    const d = devices.value.find(x => x.id === id);
    return d ? (d.name || d.serialNumber) : id;
};

const formatDate = (v?: string | null) => v ? new Date(v).toLocaleString() : "-";

const planStatusLabel = (s?: string) => {
    if (s === 'DRAFT') return '草稿';
    if (s === 'SUBMITTED') return '待审核';
    if (s === 'APPROVED') return '已通过';
    if (s === 'REJECTED') return '已驳回';
    return s || '-';
};

const planStatusTone = (s?: string) => {
    if (s === 'APPROVED') return 'positive';
    if (s === 'SUBMITTED') return 'warning';
    if (s === 'REJECTED') return 'danger';
    return 'neutral';
};

onMounted(loadData);
</script>

<style scoped>
.plan-list-page { display: flex; flex-direction: column; gap: 24px; }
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

.form-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 16px; }
.full-width { grid-column: 1 / -1; }
.form-row { display: flex; flex-direction: column; gap: 6px; font-size: 13px; color: var(--sp-text-muted); }
.form-row input, .form-row select {
  background: rgba(0, 0, 0, 0.2);
  border: 1px solid rgba(0, 121, 254, 0.2);
  border-radius: 6px;
  padding: 8px 12px;
  color: #e6f0ff;
}

.table { width: 100%; border-collapse: collapse; }
.table th { text-align: left; padding: 12px; border-bottom: 1px solid rgba(0,121,254,0.2); color: var(--sp-text-muted); font-size: 12px;}
.table td { padding: 12px; border-bottom: 1px solid rgba(0,121,254,0.1); color: #e6f0ff; font-size: 14px; }
.action-cell { display: flex; gap: 8px; }
.table__muted { text-align: center; color: var(--sp-text-muted); }

.dialog-overlay {
    position: fixed; inset: 0; background: rgba(0,0,0,0.7);
    display: flex; align-items: center; justify-content: center; z-index: 1000;
}
.dialog {
    background: #0f172a; border: 1px solid rgba(0,121,254,0.3);
    border-radius: 12px; padding: 24px; width: 400px; max-width: 90%;
    color: #e6f0ff;
}
.dialog h3 { margin-top: 0; }
.detail-list { margin: 16px 0; display: grid; gap: 8px; }
.review-area { margin-top: 16px; display: flex; flex-direction: column; gap: 12px; }
.review-area textarea {
    background: rgba(0,0,0,0.2); border: 1px solid rgba(0,121,254,0.2);
    color: #e6f0ff; padding: 8px; border-radius: 6px;
}
.dialog-actions { display: flex; justify-content: flex-end; gap: 12px; margin-top: 24px; }

.conflict-box {
    grid-column: 1 / -1;
    padding: 12px 14px;
    border-radius: 10px;
    background: rgba(255, 77, 79, 0.12);
    border: 1px solid rgba(255, 77, 79, 0.2);
    color: #ffd4d4;
}

.conflict-box strong {
    display: block;
    margin-bottom: 8px;
}

.conflict-box ul {
    margin: 0;
    padding-left: 18px;
}

.conflict-box li {
    line-height: 1.6;
}

.btn {
  height: 36px; padding: 0 16px; border-radius: 8px; font-size: 13px; font-weight: 600;
  cursor: pointer; display: inline-flex; align-items: center; justify-content: center;
}
.btn--primary { background: var(--sp-primary); border: none; color: white; }
.btn--ghost { background: transparent; border: 1px solid rgba(0,121,254,0.3); color: #e6f0ff; }
.btn--warning { background: #faad14; border: none; color: black; }
.btn--danger { background: #ff4d4f; border: none; color: white; }
.btn--sm { height: 28px; padding: 0 12px; font-size: 12px; }
</style>
