<template>
  <div class="message-page">
    <section class="panel">
      <div class="panel__header">
        <h2>消息中心</h2>
        <div class="filter-inline">
             <select v-model="filters.status" class="input-sm">
                <option value="">全部</option>
                <option value="unread">未读</option>
                <option value="read">已读</option>
             </select>
             <button class="btn btn--primary btn--sm" @click="loadData">查询</button>
        </div>
      </div>

      <StateLoading v-if="loading" message="加载消息..." />
      <table v-else class="table">
        <thead>
          <tr>
            <th>状态</th>
            <th>标题</th>
            <th>时间</th>
            <th width="120">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in list" :key="item.id">
            <td><StatusBadge :text="statusLabel(item.status)" :tone="statusTone(item.status)" /></td>
            <td class="font-medium">{{ item.title }}</td>
             <td class="muted">{{ formatTime(item.createdAt) }}</td>
            <td>
               <button class="btn-link" @click="view(item)">查看</button>
               <button v-if="item.status !== 'read'" class="btn-link" @click="markRead(item)">标为已读</button>
            </td>
          </tr>
          <tr v-if="list.length === 0"><td colspan="4" class="text-center muted">无消息</td></tr>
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

    <!-- Message Detail -->
    <div v-if="selectedMessage" class="detail-overlay">
        <div class="detail-card">
            <h3>{{ selectedMessage.title }}</h3>
            <div class="meta">
                <span>{{ formatTime(selectedMessage.createdAt) }}</span>
                <StatusBadge :text="statusLabel(selectedMessage.status)" :tone="statusTone(selectedMessage.status)" />
            </div>
            <div class="content">{{ selectedMessage.content || '无内容' }}</div>
            <div class="actions">
                <button class="btn btn--primary btn--sm" @click="selectedMessage = null">关闭</button>
            </div>
        </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import api from "@/services/api";
import type { UserMessage } from "@/types/profile";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";

const list = ref<UserMessage[]>([]);
const loading = ref(false);
const page = ref(1);
const size = ref(20);
const total = ref(0);
const selectedMessage = ref<UserMessage | null>(null);

const filters = reactive({ status: "" });

const loadData = async () => {
    loading.value = true;
    try {
        const { data } = await api.get("/messages", {
            params: {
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

const view = async (item: UserMessage) => {
    try {
        const { data } = await api.get(`/messages/${item.id}`);
        selectedMessage.value = data.data ?? item;
        if (item.status === 'unread') markRead(item);
    } catch { 
        selectedMessage.value = item; 
    }
};

const markRead = async (item: UserMessage) => {
    try {
        await api.post(`/messages/${item.id}/read`);
        item.status = 'read';
    } catch (error) {
        console.warn("标记消息已读失败", error);
    }
};

const changePage = (p: number) => { page.value = p; loadData(); };
const statusLabel = (s: string) => (s === 'read' ? '已读' : '未读');
const statusTone = (s: string) => (s === 'read' ? 'neutral' : 'warning');
const formatTime = (t?: string) => t ? new Date(t).toLocaleString() : '-';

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
.panel__header { display: flex; justify-content: space-between; align-items: center; }
.panel__header h2 { margin: 0; color: #e6f0ff; font-size: 18px; }
.filter-inline { display: flex; gap: 8px; }

.input-sm {
    background: rgba(0, 0, 0, 0.2); border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 4px; padding: 4px 8px; color: #e6f0ff; font-size: 13px; height: 28px;
}

.table { width: 100%; border-collapse: collapse; }
.table th { text-align: left; padding: 12px; border-bottom: 1px solid rgba(0,121,254,0.2); color: var(--sp-text-muted); font-size: 12px;}
.table td { padding: 10px 12px; border-bottom: 1px solid rgba(0,121,254,0.1); color: #e6f0ff; font-size: 13px; }
.text-center { text-align: center; }
.muted { color: var(--sp-text-muted); }
.font-medium { font-weight: 500; }

.btn {
  height: 32px; padding: 0 16px; border-radius: 6px; font-size: 13px; font-weight: 600;
  cursor: pointer; display: inline-flex; align-items: center; justify-content: center;
}
.btn--primary { background: var(--sp-primary); border: none; color: white; }
.btn--sm { height: 28px; font-size: 12px; padding: 0 12px; }
.btn-link { background: none; border: none; font-size: 12px; cursor: pointer; color: var(--sp-primary); padding: 0 4px; }
.btn-link:hover { text-decoration: underline; }

.pagination { display: flex; justify-content: space-between; align-items: center; padding-top: 8px; border-top: 1px solid rgba(0,121,254,0.2); margin-top: auto;}
.page-info { font-size: 12px; color: var(--sp-text-muted); }
.page-ctrl { display: flex; gap: 8px; align-items: center; color: #fff; font-size: 13px; }
.btn-icon { background: none; border: 1px solid rgba(0,121,254,0.3); color: #fff; border-radius: 4px; cursor: pointer; width: 24px; height: 24px; padding: 0;}

.detail-overlay {
    position: fixed; top: 0; left: 0; width: 100%; height: 100%;
    background: rgba(0,0,0,0.6); z-index: 1000;
    display: flex; align-items: center; justify-content: center;
}
.detail-card {
    width: 500px;
    background: #0f172a; border: 1px solid rgba(0,121,254,0.3);
    border-radius: 12px; padding: 24px;
    display: flex; flex-direction: column; gap: 16px;
}
.detail-card h3 { margin: 0; color: #fff; font-size: 18px; }
.detail-card .meta { display: flex; gap: 12px; font-size: 13px; color: var(--sp-text-muted); align-items: center; }
.detail-card .content { background: rgba(255,255,255,0.05); padding: 12px; border-radius: 8px; color: #ddd; line-height: 1.5; min-height: 100px; }
.detail-card .actions { display: flex; justify-content: flex-end; }
</style>
