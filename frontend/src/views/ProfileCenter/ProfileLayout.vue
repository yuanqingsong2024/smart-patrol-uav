<template>
  <AppShell title="个人中心">
    <div class="profile-layout">
      <nav class="sub-nav">
        <router-link :to="{ name: 'MessageList' }" class="nav-item" active-class="active">消息中心</router-link>
        <router-link :to="{ name: 'UserProfile' }" class="nav-item" active-class="active">个人资料</router-link>
        <router-link :to="{ name: 'ChangePassword' }" class="nav-item" active-class="active">安全设置</router-link>
      </nav>
      <div class="content-area">
        <RouterView />
      </div>
    </div>
  </AppShell>
</template>

<script setup lang="ts">
import AppShell from "@/layouts/AppShell.vue";
</script>

<style scoped>
.profile-layout {
  display: flex;
  flex-direction: column;
  gap: 16px;
  height: 100%;
}
.sub-nav {
  display: flex;
  gap: 24px;
  border-bottom: 1px solid rgba(0, 121, 254, 0.2);
  padding-bottom: 0;
}
.nav-item {
  color: var(--sp-text-muted);
  text-decoration: none;
  font-size: 14px;
  font-weight: 500;
  padding: 8px 12px;
  border-bottom: 2px solid transparent;
  transition: all 0.2s;
}
.nav-item:hover {
  color: #e6f0ff;
}
.nav-item.active {
  color: var(--sp-primary);
  border-bottom-color: var(--sp-primary);
}
.content-area {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}
</style>
