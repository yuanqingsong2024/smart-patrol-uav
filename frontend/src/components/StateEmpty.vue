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
    title: "暂无数据",
    description: "当前没有可显示的内容。"
  }
);
</script>

<style scoped>
.state {
  padding: 24px;
  border-radius: 12px;
  background: rgba(8, 14, 26, 0.6);
  border: 1px dashed rgba(0, 121, 254, 0.3);
  text-align: center;
  color: #9fb1cc;
}
</style>
