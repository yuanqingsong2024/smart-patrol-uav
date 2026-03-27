<template>
  <div class="state">
    <span class="spinner" />
    <span>{{ message }}</span>
  </div>
</template>

<script setup lang="ts">
withDefaults(defineProps<{ message?: string }>(), {
  message: "加载中..."
});
</script>

<style scoped>
.state {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 12px 16px;
  border-radius: 999px;
  background: rgba(8, 14, 26, 0.7);
  border: 1px solid rgba(0, 121, 254, 0.3);
  color: #b5c6e0;
}

.spinner {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  border: 2px solid rgba(0, 213, 255, 0.25);
  border-top-color: #00d5ff;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
