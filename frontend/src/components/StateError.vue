<template>
  <div class="state">
    <strong>{{ title }}</strong>
    <p>{{ description }}</p>
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{ title?: string; description?: string }>(),
  {
    title: "加载失败",
    description: "请稍后重试。"
  }
);
</script>

<style scoped>
.state {
  padding: 24px;
  border-radius: 12px;
  background: rgba(255, 107, 107, 0.12);
  border: 1px solid rgba(255, 107, 107, 0.35);
  color: #ff9fa1;
}
</style>
