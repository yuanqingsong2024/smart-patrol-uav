<template>
  <div class="waypoint-list">
    <div class="toolbar">
        <div class="filters">
            <select v-model="filters.favorite" class="input-sm">
                <option :value="null">所有文件</option>
                <option :value="true">已收藏</option>
            </select>
            <input v-model="filters.keyword" placeholder="搜索航线文件" class="input-sm" />
            <button class="btn btn--primary btn--sm" @click="loadData">查询</button>
        </div>
        <div class="actions">
            <label class="btn btn--secondary btn--sm upload-btn">
                <input type="file" @change="handleFileSelect" accept=".kmz,.kml,.wpml" />
                <span>+ 上传航线</span>
            </label>
        </div>
    </div>

    <StateLoading v-if="loading" message="加载航线文件..." />
    <table v-else class="table">
        <thead>
            <tr>
                <th>文件名</th>
                <th>大小</th>
                <th>状态</th>
                <th>收藏</th>
                <th>上传时间</th>
                <th width="120">操作</th>
            </tr>
        </thead>
        <tbody>
            <tr v-for="item in list" :key="item.id">
                <td class="font-medium">
                    <div class="file-name" :title="item.name">📍 {{ item.name }}</div>
                </td>
                <td class="muted">{{ formatSize(item.size) }}</td>
                <td><StatusBadge :text="item.status" :tone="statusTone(item.status)" /></td>
                <td>
                    <button class="fav-btn" :class="{ active: item.favorite }" @click="toggleFavorite(item)">
                        {{ item.favorite ? '★' : '☆' }}
                    </button>
                </td>
                <td class="muted">{{ formatTime(item.uploadedAt || item.createdAt) }}</td>
                <td>
                    <button class="btn-link" @click="download(item)">下载</button>
                    <!-- <button class="btn-link text-danger" @click="remove(item)">删除</button> -->
                </td>
            </tr>
            <tr v-if="list.length === 0"><td colspan="6" class="text-center muted">暂无航线文件</td></tr>
        </tbody>
    </table>

     <div class="pagination" v-if="total > 0">
         <span class="page-info">共 {{ total }} 条</span>
         <div class="page-ctrl">
            <button class="btn-icon" :disabled="page <= 1" @click="changePage(page - 1)">←</button>
            <span>{{ page }}</span>
            <button class="btn-icon" :disabled="page * size >= total" @click="changePage(page + 1)">→</button>
         </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import api from "@/services/api";
import type { WaypointFile } from "@/types/media";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";

const emit = defineEmits(['upload']);

const list = ref<WaypointFile[]>([]);
const loading = ref(false);
const page = ref(1);
const size = ref(20);
const total = ref(0);

const filters = reactive({ favorite: null as boolean | null, keyword: "" });

const loadData = async () => {
    loading.value = true;
    try {
        const { data } = await api.get("/pilot/waypoint-files", {
             params: { 
                 favorite: filters.favorite, 
                 keyword: filters.keyword || undefined,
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

const handleFileSelect = (e: Event) => {
    const input = e.target as HTMLInputElement;
    if (input.files && input.files[0]) emit('upload', input.files[0]);
    input.value = '';
};

const toggleFavorite = async (item: WaypointFile) => {
    try {
        await api.post("/pilot/waypoint-files/collect", { ids: [item.id], favorite: !item.favorite });
        item.favorite = !item.favorite;
    } catch (error) {
        console.warn("切换航点文件收藏状态失败", error);
    }
};

const download = async (item: WaypointFile) => {
    try {
         const { data } = await api.get(`/pilot/waypoint-files/${item.id}/download-location`);
         if (data.data?.url) window.open(data.data.url, "_blank");
    } catch { alert('下载链接获取失败'); }
};

const changePage = (p: number) => { page.value = p; loadData(); };

const formatSize = (bytes: number) => {
    if (bytes === 0) return '0 B';
    const k = 1024, sizes = ['B', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i];
};
const formatTime = (t: string) => new Date(t).toLocaleDateString();
const statusTone = (s: string) => s === 'AVAILABLE' ? 'positive' : 'warning';

onMounted(loadData);
defineExpose({ refresh: loadData });
</script>

<style scoped>
.waypoint-list { display: flex; flex-direction: column; gap: 16px; height: 100%; }
.toolbar { display: flex; justify-content: space-between; align-items: center; }
.filters { display: flex; gap: 8px; }
.actions { display: flex; gap: 8px; }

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
.file-name { display: flex; align-items: center; gap: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 300px; }
.text-danger { color: #ff4d4f; }

.fav-btn { background: none; border: none; font-size: 16px; cursor: pointer; color: var(--sp-text-muted); }
.fav-btn.active { color: #e6a23c; }

.upload-btn { position: relative; overflow: hidden; display: inline-flex; align-items: center; cursor: pointer; }
.upload-btn input { position: absolute; opacity: 0; width: 100%; height: 100%; cursor: pointer; }

.pagination { display: flex; justify-content: space-between; align-items: center; margin-top: auto; padding-top: 8px; border-top: 1px solid rgba(0,121,254,0.2); }
.page-info { font-size: 12px; color: var(--sp-text-muted); }
.page-ctrl { display: flex; gap: 8px; align-items: center; color: #fff; font-size: 13px; }
.btn-icon { background: none; border: 1px solid rgba(0,121,254,0.3); color: #fff; border-radius: 4px; cursor: pointer; width: 24px; height: 24px; padding: 0;}

.btn {
  height: 32px; padding: 0 16px; border-radius: 6px; font-size: 13px; font-weight: 600;
  cursor: pointer; display: inline-flex; align-items: center; justify-content: center;
}
.btn--primary { background: var(--sp-primary); border: none; color: white; }
.btn--secondary { background: rgba(0, 121, 254, 0.2); border: 1px solid rgba(0,121,254,0.4); color: #fff; }
.btn--sm { height: 28px; font-size: 12px; padding: 0 12px; }
.btn-link { background: none; border: none; font-size: 12px; cursor: pointer; color: var(--sp-primary); padding: 0 4px; }
.btn-link:hover { text-decoration: underline; }
</style>
