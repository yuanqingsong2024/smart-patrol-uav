<template>
  <div class="preview-overlay" @click.self="emit('close')">
    <section class="preview-card">
      <div class="preview-header">
        <h3>{{ item.name }}</h3>
        <button class="btn btn--ghost btn--sm" type="button" @click="emit('close')">关闭</button>
      </div>

      <div class="preview-body">
        <img v-if="isImage" :src="url" :alt="item.name" class="preview-image" />
        <video v-else-if="isVideo" :src="url" class="preview-video" controls autoplay />
        <div v-else class="preview-empty">该资源类型暂不支持内嵌预览</div>
      </div>

      <div class="preview-meta">
        <span>类型：{{ item.type }}</span>
        <span>大小：{{ formattedSize }}</span>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from "vue";
import type { MediaItem } from "@/types/media";

const props = defineProps<{
  item: MediaItem;
  url: string;
}>();

const emit = defineEmits<{
  close: [];
}>();

const isImage = computed(() => props.item.type === "IMAGE");
const isVideo = computed(() => props.item.type === "VIDEO");

const formattedSize = computed(() => {
  const bytes = props.item.size;
  if (!bytes) {
    return "0 B";
  }
  const units = ["B", "KB", "MB", "GB"];
  let value = bytes;
  let index = 0;
  while (value >= 1024 && index < units.length - 1) {
    value /= 1024;
    index += 1;
  }
  return `${value.toFixed(1)} ${units[index]}`;
});
</script>

<style scoped>
.preview-overlay {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.6);
  z-index: 60;
  display: grid;
  place-items: center;
}

.preview-card {
  width: min(960px, calc(100vw - 32px));
  max-height: calc(100vh - 48px);
  background: rgba(9, 16, 28, 0.96);
  border: 1px solid rgba(0, 121, 254, 0.25);
  border-radius: 12px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.preview-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.preview-header h3 {
  margin: 0;
  font-size: 16px;
  color: #e6f0ff;
}

.preview-body {
  flex: 1;
  min-height: 320px;
  display: grid;
  place-items: center;
  border: 1px solid rgba(0, 121, 254, 0.15);
  border-radius: 8px;
  overflow: hidden;
  background: rgba(0, 0, 0, 0.25);
}

.preview-image,
.preview-video {
  width: 100%;
  max-height: 70vh;
  object-fit: contain;
}

.preview-empty {
  font-size: 13px;
  color: var(--sp-text-muted);
}

.preview-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: var(--sp-text-muted);
}

.btn {
  height: 28px;
  padding: 0 12px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.btn--ghost {
  background: transparent;
  border: 1px solid rgba(0, 121, 254, 0.3);
  color: #e6f0ff;
}
</style>
