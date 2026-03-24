import type { Pinia } from "pinia";
import type { Router } from "vue-router";
import { useAuthStore } from "@/stores/auth";

export const setupRouterGuards = (router: Router, pinia: Pinia) => {
  const authStore = useAuthStore(pinia);

  router.beforeEach((to) => {
    if (to.name === "Login" && authStore.isAuthenticated) {
      return { name: "Dashboard" };
    }

    if (to.meta.requiresAuth && !authStore.isAuthenticated) {
      return { name: "Login", query: { redirect: to.fullPath } };
    }

    if (to.meta.permission && !authStore.hasPermission(String(to.meta.permission))) {
      return { name: "Forbidden" };
    }

    return true;
  });
};
