<template>
  <div v-if="tasks.length" class="upload-progress">
    <div class="progress-header">上传列表 ({{ tasks.length }})</div>
    <div class="task-list">
        <div v-for="t in tasks" :key="t.id" class="task-item">
            <div class="task-info">
                <span class="name">{{ t.name }}</span>
                <span class="status">{{ statusText(t.status, t.percent) }}</span>
            </div>
            <div class="progress-bar">
                <div class="progress-fill" :class="t.status" :style="{ width: t.percent + '%' }"></div>
            </div>
        </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { UploadTask } from "@/types/media";
defineProps<{ tasks: UploadTask[] }>();

const statusText = (status: UploadTask['status'], percent: number) => {
  if (status === 'done') return '完成';
  if (status === 'error') return '失败';
  if (status === 'preparing') return '准备上传';
  if (status === 'processing') return '服务端处理中';
  return `${percent}%`;
};
</script>

<style scoped>
.upload-progress {
    position: fixed; bottom: 24px; right: 24px; width: 320px;
    background: #1a2233; border: 1px solid rgba(0,121,254,0.3);
    border-radius: 8px; box-shadow: 0 4px 12px rgba(0,0,0,0.5);
    z-index: 1000; overflow: hidden;
}
.progress-header {
    background: rgba(0,121,254,0.2); padding: 8px 12px;
    font-size: 13px; font-weight: 600; color: #fff;
}
.task-list { max-height: 200px; overflow-y: auto; padding: 8px; display: flex; flex-direction: column; gap: 8px; }
.task-item { display: flex; flex-direction: column; gap: 4px; }
.task-info { display: flex; justify-content: space-between; font-size: 12px; color: #ccc; }
.name { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 200px; }
.progress-bar { height: 4px; background: rgba(255,255,255,0.1); border-radius: 2px; overflow: hidden; }
.progress-fill { height: 100%; background: var(--sp-primary); transition: width 0.3s; }
.progress-fill.preparing { background: #4f7cff; }
.progress-fill.processing { background: #faad14; }
.progress-fill.done { background: #52c41a; }
.progress-fill.error { background: #ff4d4f; }
</style>
