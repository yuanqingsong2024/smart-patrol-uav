<template>
  <AppShell title="资源/媒体库">
    <div class="media-layout">
        <!-- KPI Cards -->
        <div class="kpi-grid">
           <div class="kpi-card">
              <div class="kpi-value">{{ summary.activeStreams }}</div>
              <div class="kpi-label">活跃直播</div>
           </div>
           <div class="kpi-card">
              <div class="kpi-value">{{ summary.recordings }}</div>
              <div class="kpi-label">录制文件</div>
           </div>
           <div class="kpi-card">
              <div class="kpi-value">{{ summary.totalSize }}</div>
              <div class="kpi-label">总存储</div>
           </div>
        </div>

        <!-- Main Content -->
        <div class="content-panel">
            <div class="tabs">
                <button class="tab-btn" :class="{ active: tab === 'media' }" @click="tab = 'media'">媒体资源</button>
                <button class="tab-btn" :class="{ active: tab === 'waypoint' }" @click="tab = 'waypoint'">航线文件</button>
            </div>
            
            <div class="tab-content">
                <MediaList v-if="tab === 'media'" ref="mediaListRef" @upload="(f) => handleUpload(f, 'media')" />
                <WaypointList v-if="tab === 'waypoint'" ref="waypointListRef" @upload="(f) => handleUpload(f, 'waypoint')" />
            </div>
        </div>

        <UploadProgress :tasks="uploads" />
    </div>
  </AppShell>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import AppShell from "@/layouts/AppShell.vue";
import MediaList from "./MediaList.vue";
import WaypointList from "./WaypointList.vue";
import UploadProgress from "./UploadProgress.vue";
import api from "@/services/api";
import type { UploadTask } from "@/types/media";

const tab = ref<'media' | 'waypoint'>('media');
const summary = reactive({ activeStreams: 0, recordings: 0, totalSize: '0 GB' });
const uploads = ref<UploadTask[]>([]);
const mediaListRef = ref();
const waypointListRef = ref();

const formatStorageSize = (bytes?: number | null) => {
    if (bytes == null || Number.isNaN(bytes) || bytes <= 0) {
        return '0 GB';
    }
    const units = ['B', 'KB', 'MB', 'GB', 'TB'];
    let value = bytes;
    let index = 0;
    while (value >= 1024 && index < units.length - 1) {
        value /= 1024;
        index += 1;
    }
    const digits = index <= 1 ? 0 : 1;
    return `${value.toFixed(digits)} ${units[index]}`;
};

const loadSummary = async () => {
    try {
        const { data } = await api.get("/media/summary");
        if (data.data) {
             summary.activeStreams = data.data.activeStreams || 0;
             summary.recordings = data.data.recordings || 0;
             summary.totalSize = formatStorageSize(data.data.totalBytes);
        }
    } catch (error) {
        console.warn("加载媒体概览失败", error);
    }
};

const handleUpload = async (file: File, type: 'media' | 'waypoint') => {
    const id = `${Date.now()}`;
    const task: UploadTask = { id, name: file.name, percent: 0, target: type, status: 'preparing' };
    uploads.value.push(task);

    try {
        const url = type === 'media' ? '/media/upload/credentials' : '/pilot/waypoint-files/credentials';
        const payload = {
            fileName: file.name, size: file.size, contentType: file.type,
            mediaType: type === 'media' ? 'VIDEO' : undefined
        };
        
        const { data } = await api.post(url, payload);
        const { uploadId, signature } = data.data;
        updateTask(id, 0, 'uploading');

        // Perform actual upload (simplified)
        const form = new FormData();
        form.append('file', file);
        form.append('uploadId', uploadId);
        if (signature) form.append('signature', signature);
        
        await api.post("/media/upload", form, {
             headers: { "Content-Type": "multipart/form-data" },
              onUploadProgress: (e) => {
                  if (e.total) {
                      const percent = Math.min(99, Math.floor((e.loaded / e.total) * 100));
                      updateTask(id, percent, 'uploading');
                  }
              }
        });

        // Confirm
        const confirmUrl = type === 'media' ? '/pilot/media/upload/result' : '/pilot/waypoint-files/upload/result';
        updateTask(id, 99, 'processing');
        await api.post(confirmUrl, { uploadId, status: 'ok' });

        updateTask(id, 100, 'done');
        if (type === 'media') mediaListRef.value?.refresh();
        else waypointListRef.value?.refresh();

    } catch (error) {
        console.warn("上传文件失败", error);
        updateTask(id, 0, 'error', 'Upload failed');
    }

    setTimeout(() => {
        uploads.value = uploads.value.filter(t => t.id !== id);
    }, 3000);
};

const updateTask = (id: string, percent: number, status?: UploadTask['status'], error?: string) => {
    const t = uploads.value.find(x => x.id === id);
    if (t) {
        t.percent = percent;
        if (status) t.status = status;
        if (error) t.error = error;
    }
};

onMounted(loadSummary);
</script>

<style scoped>
.media-layout { display: flex; flex-direction: column; gap: 16px; height: 100%; }

.kpi-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; min-height: 80px; }
.kpi-card {
    background: linear-gradient(135deg, rgba(9, 16, 28, 0.8) 0%, rgba(0, 56, 117, 0.2) 100%);
    border: 1px solid rgba(0, 121, 254, 0.3);
    border-radius: 12px; padding: 16px;
    display: flex; flex-direction: column; justify-content: center;
}
.kpi-value { font-size: 24px; font-weight: 700; color: #fff; text-shadow: 0 0 10px rgba(0,121,254,0.5); }
.kpi-label { font-size: 13px; color: var(--sp-text-muted); margin-top: 4px; }

.content-panel {
    flex: 1; background: rgba(9, 16, 28, 0.6);
    border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 12px; padding: 20px;
    display: flex; flex-direction: column; gap: 16px;
    min-height: 0;
}

.tabs { display: flex; gap: 16px; border-bottom: 1px solid rgba(0,121,254,0.2); }
.tab-btn {
    background: none; border: none; color: var(--sp-text-muted); padding: 8px 12px; cursor: pointer;
    font-size: 14px; position: relative;
    border-bottom: 2px solid transparent;
}
.tab-btn.active { color: #e6f0ff; border-bottom-color: var(--sp-primary); font-weight: 500; }

.tab-content { flex: 1; min-height: 0; overflow-y: auto; }
</style>
