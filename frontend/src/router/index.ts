import type { RouteRecordRaw } from "vue-router";
import { createRouter, createWebHashHistory } from "vue-router";
import Dashboard from "@/views/Dashboard.vue";
import Login from "@/views/Login.vue";
import Forbidden from "@/views/Forbidden.vue";
import NotFound from "@/views/NotFound.vue";
// Devices import removed as it is now lazy loaded with sub routes
// Route and Task management imports removed as they are lazy loaded
// MediaLibrary import removed as it is now lazy loaded
// CustomerManagement import removed as it is now lazy loaded
// SystemManagement import removed as it is now lazy loaded with sub routes
// Personnel import removed as it is now lazy loaded with sub routes
// ProfileCenter import removed as it is now lazy loaded
// AlgorithmManagement import removed as it is now lazy loaded
import Reports from "@/views/Reports.vue";
import Statistics from "@/views/Statistics.vue";

export const routes: RouteRecordRaw[] = [
  {
    path: "/login",
    name: "Login",
    component: Login
  },
  {
    path: "/",
    name: "Dashboard",
    component: Dashboard,
    meta: { requiresAuth: true, permission: "dashboard.view" }
  },
  {
    path: "/devices",
    name: "Devices",
    component: () => import("@/views/DeviceManagement/DeviceLayout.vue"),
    meta: { requiresAuth: true, permission: "device.view" },
    redirect: { name: "AircraftList" },
    children: [
      {
        path: "aircraft",
        name: "AircraftList",
        meta: { requiresAuth: true, permission: "device.view" },
        component: () => import("@/views/DeviceManagement/Aircraft/AircraftList.vue")
      },
      {
        path: "dock",
        name: "DockList",
        meta: { requiresAuth: true, permission: "device.view" },
        component: () => import("@/views/DeviceManagement/Dock/DockList.vue")
      },
      {
        path: "vendor",
        name: "VendorList",
        meta: { requiresAuth: true, permission: "device.view" },
        component: () => import("@/views/DeviceManagement/Vendor/VendorList.vue")
      },
      {
        path: "binding",
        name: "Binding",
        meta: { requiresAuth: true, permission: "device.view" },
        component: () => import("@/views/DeviceManagement/Binding/DeviceBinding.vue")
      },
      {
        path: "maintenance",
        name: "MaintenancePlans",
        meta: { requiresAuth: true, permission: "device.view" },
        component: () => import("@/views/DeviceManagement/Maintenance/MaintenancePlans.vue")
      },
      {
        path: "issues",
        name: "IssueFeedback",
        meta: { requiresAuth: true, permission: "device.view" },
        component: () => import("@/views/DeviceManagement/Issue/IssueFeedback.vue")
      }
    ]
  },
  {
    path: "/routes",
    name: "RouteManagement",
    component: () => import("@/views/RouteManagement/RouteLayout.vue"),
    meta: { requiresAuth: true },
    redirect: { name: "RouteList" },
    children: [
      {
        path: "list",
        name: "RouteList",
        component: () => import("@/views/RouteManagement/RouteList.vue")
      },
      {
        path: ":id",
        name: "RouteDetail",
        component: () => import("@/views/RouteManagement/RouteDetail.vue")
      }
    ]
  },
  {
    path: "/missions",
    name: "TaskManagement",
    component: () => import("@/views/TaskManagement/TaskLayout.vue"),
    meta: { requiresAuth: true },
    redirect: { name: "TaskList" },
    children: [
      {
        path: "plans",
        name: "PlanList",
        meta: { requiresAuth: true, permission: "plan.view" },
        component: () => import("@/views/TaskManagement/PlanList.vue")
      },
      {
        path: "tasks",
        name: "TaskList",
        meta: { requiresAuth: true, permission: "task.view" },
        component: () => import("@/views/TaskManagement/TaskList.vue")
      },
      {
        path: "tasks/:id/monitor",
        name: "TaskMonitor",
        meta: { requiresAuth: true, permission: "task.view" },
        component: () => import("@/views/TaskManagement/Monitor/TaskMonitor.vue")
      }
    ]
  },
  {
    path: "/media",
    name: "MediaLibrary",
    component: () => import("@/views/MediaLibrary/MediaLayout.vue"),
    meta: { requiresAuth: true, permission: "media.view" }
  },
  {
    path: "/customers",
    name: "CustomerManagement",
    component: () => import("@/views/CustomerManagement/CustomerLayout.vue"),
    meta: { requiresAuth: true, permission: "customer.view" },
    redirect: { name: "CustomerList" },
    children: [
      {
        path: "list",
        name: "CustomerList",
        meta: { requiresAuth: true, permission: "customer.view" },
        component: () => import("@/views/CustomerManagement/CustomerList.vue")
      },
      {
        path: "requests",
        name: "RequestList",
        meta: { requiresAuth: true, permission: "customer.view" },
        component: () => import("@/views/CustomerManagement/RequestList.vue")
      }
    ]
  },
  {
    path: "/personnel",
    name: "Personnel",
    component: () => import("@/views/PersonnelManagement/PersonnelLayout.vue"),
    meta: { requiresAuth: true, permission: "pilot.view" },
    redirect: { name: "PilotList" },
    children: [
      {
        path: "list",
        name: "PilotList",
        meta: { requiresAuth: true, permission: "pilot.view" },
        component: () => import("@/views/PersonnelManagement/PilotList.vue")
      },
      {
        path: ":id",
        name: "PilotDetail",
        meta: { requiresAuth: true, permission: "pilot.view" },
        component: () => import("@/views/PersonnelManagement/PilotDetail.vue")
      }
    ]
  },
  {
    path: "/system",
    name: "SystemManagement",
    component: () => import("@/views/SystemManagement/SystemLayout.vue"),
    meta: { requiresAuth: true },
    redirect: { name: "OrganizationList" },
    children: [
      {
        path: "orgs",
        name: "OrganizationList",
        meta: { requiresAuth: true, permission: "org.manage" },
        component: () => import("@/views/SystemManagement/OrganizationList.vue")
      },
      {
        path: "users",
        name: "UserList",
        meta: { requiresAuth: true, permission: "user.manage" },
        component: () => import("@/views/SystemManagement/UserList.vue")
      },
      {
        path: "roles",
        name: "RoleList",
        meta: { requiresAuth: true, permission: "role.manage" },
        component: () => import("@/views/SystemManagement/RoleList.vue")
      },
      {
        path: "logs",
        name: "LogList",
        meta: { requiresAuth: true, permission: "log.view" },
        component: () => import("@/views/SystemManagement/LogList.vue")
      }
    ]
  },
  {
    path: "/algorithms",
    name: "AlgorithmManagement",
    component: () => import("@/views/AlgorithmManagement/AlgorithmLayout.vue"),
    meta: { requiresAuth: true, permission: "algo.view" },
    redirect: { name: "InstanceList" },
    children: [
      {
        path: "instances",
        name: "InstanceList",
        meta: { requiresAuth: true, permission: "algo.view" },
        component: () => import("@/views/AlgorithmManagement/InstanceList.vue")
      },
      {
        path: "libraries",
        name: "LibraryList",
        meta: { requiresAuth: true, permission: "algo.view" },
        component: () => import("@/views/AlgorithmManagement/LibraryList.vue")
      },
      {
        path: "templates",
        name: "TemplateList",
        meta: { requiresAuth: true, permission: "algo.view" },
        component: () => import("@/views/AlgorithmManagement/TemplateList.vue")
      }
    ]
  },
  {
    path: "/reports",
    name: "Reports",
    component: Reports,
    meta: { requiresAuth: true, permission: "report.view" }
  },
  {
    path: "/statistics",
    name: "Statistics",
    component: Statistics,
    meta: { requiresAuth: true, permission: "report.view" }
  },
  {
    path: "/profile",
    name: "ProfileCenter",
    component: () => import("@/views/ProfileCenter/ProfileLayout.vue"),
    meta: { requiresAuth: true, permission: "profile.view" },
    redirect: { name: "MessageList" },
    children: [
      {
        path: "messages",
        name: "MessageList",
        meta: { requiresAuth: true, permission: "profile.view" },
        component: () => import("@/views/ProfileCenter/MessageList.vue")
      },
      {
        path: "info",
        name: "UserProfile",
        meta: { requiresAuth: true, permission: "profile.update" },
        component: () => import("@/views/ProfileCenter/UserProfile.vue")
      },
      {
        path: "security",
        name: "ChangePassword",
        meta: { requiresAuth: true, permission: "profile.password" },
        component: () => import("@/views/ProfileCenter/ChangePassword.vue")
      }
    ]
  },
  {
    path: "/403",
    name: "Forbidden",
    component: Forbidden
  },
  {
    path: "/:pathMatch(.*)*",
    name: "NotFound",
    component: NotFound
  }
];

export const router = createRouter({
  history: createWebHashHistory(),
  routes
});
