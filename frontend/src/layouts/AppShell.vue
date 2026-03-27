<template>
  <div class="shell">
    <aside class="shell__aside">
      <div class="shell__brand">
        <div class="shell__logo">SP</div>
        <div>
          <div class="shell__brand-title">Smart Patrol</div>
          <div class="shell__brand-sub">无人机巡检平台</div>
        </div>
      </div>
      <nav class="shell__nav">
        <RouterLink class="shell__link" to="/">首页大屏</RouterLink>
        <RouterLink class="shell__link" to="/devices">设备管理</RouterLink>
        <RouterLink class="shell__link" to="/personnel">人员管理</RouterLink>
        <RouterLink class="shell__link" to="/missions/plans">计划管理</RouterLink>
        <RouterLink class="shell__link" to="/routes/list">航线预演</RouterLink>
        <RouterLink class="shell__link" to="/media">媒体资源</RouterLink>
        <RouterLink class="shell__link" to="/customers">客户管理</RouterLink>
        <RouterLink class="shell__link" to="/missions/tasks">任务管理</RouterLink>
        <RouterLink class="shell__link" to="/system">系统管理</RouterLink>
        <RouterLink class="shell__link" to="/algorithms">算法管理</RouterLink>
        <RouterLink class="shell__link" to="/statistics">数据统计</RouterLink>
        <RouterLink class="shell__link" to="/reports">报表统计</RouterLink>
        <RouterLink class="shell__link" to="/profile">个人中心</RouterLink>
      </nav>
    </aside>
    <div class="shell__content">
      <header class="shell__header">
        <div class="shell__breadcrumb">
          <span>当前位置</span>
          <strong>{{ title || "控制台" }}</strong>
        </div>
        <div class="shell__user">
          <span class="shell__user-name">{{ displayName }}</span>
          <button class="shell__logout" type="button" @click="logout">退出</button>
        </div>
      </header>
      <main class="shell__main">
        <slot />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from "vue";
import { useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import api from "@/services/api";

defineProps<{ title?: string }>();

const router = useRouter();
const authStore = useAuthStore();
const displayName = computed(() => authStore.displayName);

const logout = async () => {
  try {
    await api.post("/auth/logout");
  } catch {
    // ignore logout errors
  } finally {
    authStore.clearSession();
    await router.replace({ name: "Login" });
  }
};
</script>

<style scoped>
.shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 220px 1fr;
  background: var(--sp-bg);
}

.shell__aside {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding: 24px 16px;
  background: linear-gradient(180deg, rgba(9, 16, 28, 0.98), rgba(10, 18, 32, 0.98));
  border-right: 1px solid rgba(0, 121, 254, 0.25);
  box-shadow: inset -10px 0 30px rgba(0, 0, 0, 0.25);
}

.shell__brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 12px;
  border-radius: 14px;
  background: rgba(0, 121, 254, 0.1);
  border: 1px solid rgba(0, 121, 254, 0.25);
}

.shell__logo {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  font-weight: 700;
  letter-spacing: 0.4px;
  background: rgba(0, 121, 254, 0.2);
  color: #e6f0ff;
  box-shadow: inset 0 0 12px rgba(0, 213, 255, 0.35);
}

.shell__brand-title {
  font-weight: 700;
  color: #e6f0ff;
}

.shell__brand-sub {
  font-size: 12px;
  color: var(--sp-text-muted);
}

.shell__nav {
  display: grid;
  gap: 6px;
}

.shell__link {
  text-decoration: none;
  color: var(--sp-text);
  font-weight: 600;
  padding: 10px 14px;
  border-radius: 12px;
  background: rgba(9, 16, 28, 0.6);
  border: 1px solid transparent;
  transition: all 0.2s ease;
}

.shell__link.router-link-active {
  background: rgba(0, 121, 254, 0.2);
  color: #e6f0ff;
  border-color: rgba(0, 213, 255, 0.5);
  box-shadow: inset 0 0 14px rgba(0, 213, 255, 0.2);
}

.shell__link:hover {
  color: #e6f0ff;
  border-color: rgba(0, 121, 254, 0.35);
}

.shell__content {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.shell__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 28px;
  border-bottom: 1px solid rgba(0, 121, 254, 0.2);
  background: rgba(9, 16, 28, 0.85);
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.35);
  gap: 16px;
}

.shell__user {
  display: flex;
  align-items: center;
  gap: 12px;
}

.shell__user-name {
  font-size: 13px;
  color: var(--sp-text-muted);
}

.shell__logout {
  border: 1px solid rgba(0, 121, 254, 0.35);
  background: rgba(9, 16, 28, 0.8);
  border-radius: 999px;
  padding: 6px 14px;
  cursor: pointer;
  font-size: 13px;
  color: #e6f0ff;
}

.shell__main {
  flex: 1;
  padding: 24px 28px 48px;
}

.shell__breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--sp-text-muted);
  font-size: 12px;
  letter-spacing: 0.1em;
  text-transform: uppercase;
}

.shell__breadcrumb strong {
  color: #e6f0ff;
  font-weight: 600;
}

@media (max-width: 1024px) {
  .shell {
    grid-template-columns: 1fr;
  }

  .shell__aside {
    flex-direction: row;
    flex-wrap: wrap;
    justify-content: center;
  }
}
</style>
