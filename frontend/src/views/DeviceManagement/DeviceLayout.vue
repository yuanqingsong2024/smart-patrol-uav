<template>
  <AppShell title="设备管理">
    <div class="device-page">
      <section class="device-header">
        <div>
          <div class="device-eyebrow">设备资产中心</div>
          <h1>飞行器管理</h1>
          <p>维护飞行器、机场与厂商信息，处理绑定、维护与异常反馈。</p>
        </div>
        <div class="device-header__actions">
          <button class="btn btn--ghost" type="button">导出清单</button>
          <button class="btn btn--ghost" type="button">同步设备</button>
          <button class="btn btn--primary" type="button" @click="emitRefresh">刷新全部</button>
        </div>
      </section>

      <section class="device-tabs">
        <RouterLink
          to="/devices/aircraft"
          class="device-tab"
          active-class="is-active"
        >
          飞行器管理
        </RouterLink>
        <RouterLink
          to="/devices/dock"
          class="device-tab"
          active-class="is-active"
        >
          机场管理
        </RouterLink>
        <RouterLink
          to="/devices/vendor"
          class="device-tab"
          active-class="is-active"
        >
          厂商管理
        </RouterLink>
        <RouterLink
          to="/devices/binding"
          class="device-tab"
          active-class="is-active"
        >
          关联设备
        </RouterLink>
        <RouterLink
          to="/devices/maintenance"
          class="device-tab"
          active-class="is-active"
        >
          维护计划
        </RouterLink>
        <RouterLink
          to="/devices/issues"
          class="device-tab"
          active-class="is-active"
        >
          异常反馈
        </RouterLink>
      </section>

      <RouterView />
    </div>
  </AppShell>
</template>

<script setup lang="ts">
import { provide, ref } from "vue";
import AppShell from "@/layouts/AppShell.vue";

// 提供一个全局刷新事件总线，让子组件可以监听
const refreshKey = ref(0);
provide('deviceRefreshKey', refreshKey);

const emitRefresh = () => {
  refreshKey.value++;
};
</script>

<style scoped>
.device-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.device-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 16px;
}

.device-eyebrow {
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--sp-primary);
  margin-bottom: 8px;
}

.device-header h1 {
  font-size: 24px;
  font-weight: 700;
  color: #e6f0ff;
  margin: 0 0 8px;
}

.device-header p {
  font-size: 14px;
  color: var(--sp-text-muted);
  max-width: 600px;
  margin: 0;
  line-height: 1.5;
}

.device-header__actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.device-tabs {
  display: flex;
  align-items: center;
  gap: 4px;
  border-bottom: 1px solid rgba(0, 121, 254, 0.2);
  padding-bottom: 1px;
  overflow-x: auto;
}

.device-tab {
  padding: 10px 16px;
  background: transparent;
  border: none;
  border-radius: 8px 8px 0 0;
  color: var(--sp-text-muted);
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
  text-decoration: none;
  white-space: nowrap;
}

.device-tab:hover {
  color: #e6f0ff;
  background: rgba(0, 121, 254, 0.05);
}

.device-tab.is-active {
  color: #e6f0ff;
  background: rgba(0, 121, 254, 0.15);
  box-shadow: inset 0 -2px 0 var(--sp-primary);
}

.btn {
  height: 36px;
  padding: 0 16px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.btn--ghost {
  background: transparent;
  border: 1px solid rgba(0, 121, 254, 0.3);
  color: #e6f0ff;
}

.btn--ghost:hover {
  border-color: rgba(0, 121, 254, 0.6);
  background: rgba(0, 121, 254, 0.1);
}

.btn--primary {
  background: var(--sp-primary);
  border: 1px solid var(--sp-primary);
  color: #fff;
  box-shadow: 0 2px 8px rgba(0, 121, 254, 0.3);
}

.btn--primary:hover {
  background: #0060cb;
  border-color: #0060cb;
}
</style>
