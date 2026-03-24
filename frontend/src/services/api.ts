import axios from "axios";
import type { AxiosResponse } from "axios";

type ApiEnvelope = {
  success?: boolean;
  code?: number;
  message?: string;
  detail?: unknown;
  data?: {
    message?: string;
    detail?: unknown;
  };
};

type BusinessApiError = Error & {
  code?: number;
  detail?: unknown;
  response?: AxiosResponse<ApiEnvelope>;
  isBusinessError: true;
};

const clearAuthStorage = () => {
  localStorage.removeItem("sp_token");
  localStorage.removeItem("sp_user");
  localStorage.removeItem("sp_permissions");
};

/**
 * 将认证失效统一收口到登录页，避免后端以 200 + success=false 返回时前端仍保留脏会话状态。
 */
const redirectToLogin = () => {
  clearAuthStorage();
  const currentPath = `${window.location.pathname}${window.location.search}${window.location.hash}`;
  if (!window.location.hash.startsWith("#/login")) {
    const redirect = encodeURIComponent(currentPath);
    window.location.href = `/#/login?redirect=${redirect}`;
  }
};

const IMAGE_INPUT_UNSUPPORTED_PATTERN = /Cannot read\s+"[^"]+"\s*\(this model does not support image input\)/i;

/**
 * 将底层模型能力报错转换为用户可理解的提示，避免把内部实现细节直接暴露到界面。
 */
export const normalizeApiErrorMessage = (message: unknown, fallback = "请求失败") => {
  if (typeof message !== "string") {
    return fallback;
  }

  const trimmed = message.trim();
  if (!trimmed) {
    return fallback;
  }

  if (IMAGE_INPUT_UNSUPPORTED_PATTERN.test(trimmed)) {
    return "当前模型不支持图片输入，请改用支持图片识别的模型，或移除图片后重试。";
  }

  return trimmed;
};

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? "/api",
  timeout: 15000
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("sp_token");
  if (token) {
    config.headers = config.headers ?? {};
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => {
    const data = response.data as ApiEnvelope;
    if (data && data.success === false) {
      if (data.code === 1000 || data.code === 1002) {
        redirectToLogin();
      }
      const normalizedMessage = normalizeApiErrorMessage(data.message, "请求失败");
      const businessError: BusinessApiError = Object.assign(new Error(normalizedMessage), {
        code: data.code,
        detail: data.detail ?? data.data?.detail,
        response,
        isBusinessError: true as const
      });
      return Promise.reject(businessError);
    }
    return response;
  },
  (error) => {
    const status = error?.response?.status;
    if (status === 401) {
      redirectToLogin();
    }
    return Promise.reject(error);
  }
);

export default api;
