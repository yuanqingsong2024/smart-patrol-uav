<template>
  <div class="media-list">
    <div class="toolbar">
        <div class="filters">
            <select v-model="filters.type" class="input-sm">
                <option value="">全部类型</option>
                <option value="VIDEO">视频</option>
                <option value="IMAGE">图片</option>
                <option value="REPORT">报告</option>
                <option value="DOCK_MEDIA">机场文件</option>
            </select>
            <input v-model="filters.keyword" placeholder="搜索文件" class="input-sm" />
            <button class="btn btn--primary btn--sm" @click="loadData">查询</button>
        </div>
        <div class="actions">
            <label class="btn btn--secondary btn--sm upload-btn">
                <input type="file" @change="handleFileSelect" accept="image/*,video/*" />
                <span>+ 上传媒体</span>
            </label>
            <button class="btn btn--danger btn--sm" :disabled="selection.size === 0" @click="batchDelete">
                删除 ({{ selection.size }})
            </button>
        </div>
    </div>

    <StateLoading v-if="loading" message="加载媒体资源..." />
    <table v-else class="table">
        <thead>
            <tr>
                <th width="40"><input type="checkbox" :checked="isAllSelected" @change="toggleSelectAll" /></th>
                <th>文件名</th>
                <th>类型</th>
                <th>大小</th>
                <th>状态</th>
                <th>上传时间</th>
                <th width="120">操作</th>
            </tr>
        </thead>
        <tbody>
            <tr v-for="item in list" :key="item.id">
                <td><input type="checkbox" :checked="selection.has(item.id)" @change="toggleSelect(item)" /></td>
                <td class="font-medium">
                    <div class="file-name" :title="item.name">
                        <span class="file-icon">{{ getIcon(item.type) }}</span>
                        {{ item.name }}
                    </div>
                </td>
                <td>{{ item.type }}</td>
                <td class="muted">{{ formatSize(item.size) }}</td>
                <td><StatusBadge :text="item.status" :tone="statusTone(item.status)" /></td>
                <td class="muted">{{ formatTime(item.createdAt) }}</td>
                <td>
                    <button class="btn-link" @click="preview(item)">预览</button>
                    <button class="btn-link text-danger" @click="remove(item)">删除</button>
                </td>
            </tr>
            <tr v-if="list.length === 0"><td colspan="7" class="text-center muted">暂无媒体文件</td></tr>
        </tbody>
    </table>

    <MediaPreview
      v-if="previewItem && previewUrl"
      :item="previewItem"
      :url="previewUrl"
      @close="closePreview"
    />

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
import { ref, reactive, computed, onMounted } from "vue";
import api from "@/services/api";
import type { MediaItem } from "@/types/media";
import StatusBadge from "@/components/StatusBadge.vue";
import StateLoading from "@/components/StateLoading.vue";
import MediaPreview from "./MediaPreview.vue";

const emit = defineEmits(['upload']);

const list = ref<MediaItem[]>([]);
const loading = ref(false);
const page = ref(1);
const size = ref(20);
const total = ref(0);
const selection = ref<Set<number>>(new Set());
const previewItem = ref<MediaItem | null>(null);
const previewUrl = ref("");

const filters = reactive({ type: "", keyword: "" });

const loadData = async () => {
    loading.value = true;
    try {
        const { data } = await api.get("/media", {
             params: { 
                 type: filters.type || undefined, 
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
        selection.value = new Set();
    } finally {
        loading.value = false;
    }
};

const handleFileSelect = (e: Event) => {
    const input = e.target as HTMLInputElement;
    if (input.files && input.files[0]) emit('upload', input.files[0]);
    input.value = '';
};

const batchDelete = async () => {
    if (!confirm(`确认删除选中的 ${selection.value.size} 个文件吗？`)) return;
    try {
        await Promise.all(Array.from(selection.value).map(id => api.delete(`/media/${id}`)));
        loadData();
    } catch (error) {
        console.warn("批量删除媒体失败", error);
    }
};

const preview = async (item: MediaItem) => {
    try {
        const { data } = await api.get(`/media/${item.id}/preview`);
        if (data.data?.url) {
          previewItem.value = item;
          previewUrl.value = data.data.url;
        }
    } catch { alert('无法预览'); }
};

const closePreview = () => {
  previewItem.value = null;
  previewUrl.value = "";
};

const remove = async (item: MediaItem) => {
    if(!confirm(`确认删除 ${item.name}?`)) return;
    await api.delete(`/media/${item.id}`);
    loadData();
};

const toggleSelect = (item: MediaItem) => {
    const s = new Set(selection.value);
    if (s.has(item.id)) {
        s.delete(item.id);
    } else {
        s.add(item.id);
    }
    selection.value = s;
};

const toggleSelectAll = () => {
      if (isAllSelected.value) { selection.value = new Set(); }
      else { selection.value = new Set(list.value.map(i => i.id)); }
};

const isAllSelected = computed(() => list.value.length > 0 && list.value.every(i => selection.value.has(i.id)));

const changePage = (p: number) => { page.value = p; loadData(); };

const formatSize = (bytes: number) => {
    if (bytes === 0) return '0 B';
    const k = 1024, sizes = ['B', 'KB', 'MB', 'GB'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(1)) + ' ' + sizes[i];
};
const formatTime = (t: string) => new Date(t).toLocaleDateString();
const statusTone = (s: string) => s === 'AVAILABLE' ? 'positive' : s === 'FAILED' ? 'danger' : 'warning';
const getIcon = (t: string) => t === 'VIDEO' ? '🎬' : t === 'IMAGE' ? '🖼️' : '📄';

onMounted(loadData);
defineExpose({ refresh: loadData });
</script>

<style scoped>
.media-list { display: flex; flex-direction: column; gap: 16px; height: 100%; }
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
.file-name { display: flex; align-items: center; gap: 6px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; max-width: 240px; }
.file-icon { opacity: 0.8; }
.text-danger { color: #ff4d4f; }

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
.btn--danger { background: rgba(255, 77, 79, 0.2); border: 1px solid rgba(255, 77, 79, 0.4); color: #ff4d4f; }
.btn--sm { height: 28px; font-size: 12px; padding: 0 12px; }
.btn-link { background: none; border: none; font-size: 12px; cursor: pointer; color: var(--sp-primary); padding: 0 4px; }
.btn-link:hover { text-decoration: underline; }
</style>
