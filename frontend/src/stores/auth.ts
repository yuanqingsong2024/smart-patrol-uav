import { defineStore } from "pinia";

const TOKEN_KEY = "sp_token";
const USER_KEY = "sp_user";
const PERMISSIONS_KEY = "sp_permissions";

type AuthUser = {
  userId: string;
  name: string;
};

type SessionPayload = {
  token: string;
  user: AuthUser;
  permissions: string[];
};

const readJson = <T>(key: string, fallback: T): T => {
  const raw = localStorage.getItem(key);
  if (!raw) {
    return fallback;
  }
  try {
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
};

export const useAuthStore = defineStore("auth", {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) ?? "",
    user: readJson<AuthUser | null>(USER_KEY, null),
    permissions: readJson<string[]>(PERMISSIONS_KEY, [])
  }),
  getters: {
    isAuthenticated: (state) => Boolean(state.token),
    displayName: (state) => state.user?.name ?? "未登录"
  },
  actions: {
    setSession(payload: SessionPayload) {
      this.token = payload.token;
      this.user = payload.user;
      this.permissions = payload.permissions;
      localStorage.setItem(TOKEN_KEY, payload.token);
      localStorage.setItem(USER_KEY, JSON.stringify(payload.user));
      localStorage.setItem(PERMISSIONS_KEY, JSON.stringify(payload.permissions));
    },
    clearSession() {
      this.token = "";
      this.user = null;
      this.permissions = [];
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
      localStorage.removeItem(PERMISSIONS_KEY);
    },
    hasPermission(code: string) {
      return this.permissions.includes(code);
    }
  }
});
