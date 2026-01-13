import type { RouteRecordRaw } from "vue-router";
import Dashboard from "@/views/Dashboard.vue";

export const routes: RouteRecordRaw[] = [
  {
    path: "/",
    name: "Dashboard",
    component: Dashboard
  }
];
