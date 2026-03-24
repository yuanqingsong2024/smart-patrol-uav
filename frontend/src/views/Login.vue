<template>
  <div class="login">
    <div class="login__bg"></div>
    <img class="login__fx" src="@/assets/prototype/login/login-fx.svg" alt="" />
    <div class="login__panel-wrap">
      <form class="login__panel" @submit.prevent="submit">
        <div class="login__title">
          <div class="login__title-text">
            用户登录 <span>USER LOGIN</span>
          </div>
          <img
            class="login__title-bar"
            src="@/assets/prototype/login/login-title-bar.svg"
            alt=""
          />
        </div>
        <label class="login__field">
          <span class="login__icon login__icon--blue"></span>
          <input v-model="form.username" type="text" placeholder="请输入账号" />
        </label>
        <label class="login__field">
          <span class="login__icon login__icon--orange"></span>
          <input v-model="form.password" type="password" placeholder="请输入密码" />
        </label>
        <div class="login__options">
          <label class="login__remember">
            <input v-model="remember" type="checkbox" />
            <span>记住密码</span>
          </label>
          <button type="button" class="login__forgot">忘记密码？</button>
        </div>
        <div class="login__slider" :class="{ 'login__slider--verified': sliderVerified }">
          <div
            ref="sliderTrackRef"
            class="login__slider-track"
            :class="{ 'login__slider-track--dragging': dragging, 'login__slider-track--verified': sliderVerified }"
          >
            <div class="login__slider-progress" :style="{ width: `${progressWidth}px` }"></div>
            <input
              v-model="sliderValue"
              class="login__slider-range"
              type="range"
              min="0"
              :max="SLIDER_MAX"
              step="1"
              @input="handleSliderInput"
              @change="handleSliderChange"
              @mousedown="dragging = true"
              @mouseup="dragging = false"
              @touchstart="dragging = true"
              @touchend="dragging = false"
            />
            <button
              type="button"
              class="login__slider-thumb"
              :class="{ 'login__slider-thumb--verified': sliderVerified }"
              :style="{ transform: `translateX(${dragX}px)` }"
              @dragstart.prevent
              tabindex="-1"
            >
              <span class="login__slider-thumb-icon">{{ sliderVerified ? '✓' : '»' }}</span>
            </button>
            <span>{{ sliderText }}</span>
          </div>
          <div class="login__slider-hint">{{ sliderHint }}</div>
        </div>
        <button class="login__submit" type="submit" :disabled="loading || !sliderVerified">
          {{ loading ? "登录中..." : "登录" }}
        </button>
        <p v-if="error" class="login__error">{{ error }}</p>
        <img class="login__divider" src="@/assets/prototype/login/login-divider.png" alt="" />
      </form>
      <div class="login__tip">
        <div class="login__tip-box">
          <p>请输入系统分配的账号与密码完成登录</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import { useRouter, useRoute } from "vue-router";
import api, { normalizeApiErrorMessage } from "@/services/api";
import { useAuthStore } from "@/stores/auth";

const router = useRouter();
const route = useRoute();
const authStore = useAuthStore();
const loading = ref(false);
const error = ref("");
const remember = ref(false);
const sliderTrackRef = ref<HTMLDivElement | null>(null);
const sliderVerified = ref(false);
const dragging = ref(false);
const sliderValue = ref(0);

const THUMB_BASE_OFFSET = 6;
const THUMB_WIDTH = 46;
const SLIDER_MAX = 100;
const SLIDER_VERIFY_THRESHOLD = 98;

type ApiErrorPayload = {
  code?: number;
  message?: string;
  detail?: unknown;
  response?: {
    data?: {
      code?: number;
      message?: string;
      detail?: unknown;
      data?: {
        message?: string;
        detail?: unknown;
      };
    };
  };
};

const form = reactive({
  username: "",
  password: ""
});

const getMaxDrag = () => {
  const trackWidth = sliderTrackRef.value?.clientWidth ?? 0;
  return Math.max(trackWidth - THUMB_WIDTH - THUMB_BASE_OFFSET * 2, 0);
};

const dragX = computed(() => {
  const max = getMaxDrag();
  if (max <= 0) {
    return 0;
  }
  return (sliderValue.value / SLIDER_MAX) * max;
});

const progressWidth = computed(() => dragX.value + THUMB_WIDTH + THUMB_BASE_OFFSET);

const sliderText = computed(() => {
  if (sliderVerified.value) {
    return "验证通过，请点击登录";
  }
  if (dragging.value) {
    return "继续拖动到最右侧完成验证";
  }
  return "按住滑块向右滑动进行验证";
});

const sliderHint = computed(() => {
  if (sliderVerified.value) {
    return "滑块验证已完成";
  }
  return "请拖动滑块进行验证";
});

const submit = async () => {
  error.value = "";
  if (!sliderVerified.value) {
    error.value = "请先完成滑块验证";
    return;
  }
  loading.value = true;
  try {
    const response = await api.post("/auth/login", form);
    const data = response.data?.data ?? response.data;
    authStore.setSession({
      token: data.token,
      user: data.user,
      permissions: data.permissions ?? []
    });
    await router.replace(resolveSafeRedirect(route.query.redirect) || "/");
  } catch (err) {
    resetSlider();
    error.value = resolveLoginError(err);
  } finally {
    loading.value = false;
  }
};

onMounted(async () => {
  if (!authStore.isAuthenticated) {
    return;
  }
  await router.replace(resolveSafeRedirect(route.query.redirect) || "/");
});

const handleSliderInput = (event: Event) => {
  error.value = "";
  const target = event.target;
  if (!(target instanceof HTMLInputElement)) {
    return;
  }
  const nextValue = Number(target.value);
  sliderValue.value = Number.isFinite(nextValue) ? clamp(nextValue, 0, SLIDER_MAX) : 0;
  sliderVerified.value = sliderValue.value >= SLIDER_VERIFY_THRESHOLD;
};

const handleSliderChange = () => {
  dragging.value = false;
  if (!sliderVerified.value) {
    sliderValue.value = 0;
  } else {
    sliderValue.value = SLIDER_MAX;
  }
};

const resetSlider = () => {
  dragging.value = false;
  sliderVerified.value = false;
  sliderValue.value = 0;
};

const clamp = (value: number, min: number, max: number) => Math.min(Math.max(value, min), max);

const resolveLoginError = (err: unknown) => {
  const payload = err as ApiErrorPayload;
  const code = payload?.response?.data?.code ?? payload?.code;
  const message = normalizeApiErrorMessage(
    payload?.response?.data?.message ??
      payload?.response?.data?.data?.message ??
      payload?.message,
    "用户名或密码不正确"
  );

  if (code === 1006) {
    return "登录失败次数过多，请稍后再试";
  }
  if (message.trim()) {
    if (message === "Invalid credentials") {
      return "用户名或密码不正确";
    }
    return message;
  }
  return "用户名或密码不正确";
};

onBeforeUnmount(() => undefined);

const resolveSafeRedirect = (redirect: unknown): string | null => {
  if (typeof redirect !== "string") {
    return null;
  }
  const value = redirect.trim();
  if (!value.startsWith("/")) {
    return null;
  }
  if (value.startsWith("//") || value.includes("://") || value.startsWith("/\\")) {
    return null;
  }
  return value;
};
</script>

<style scoped>
.login {
  min-height: 100vh;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 24px;
  background: #060b16;
  color: #ffffff;
  font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
  overflow: hidden;
}

.login__bg {
  position: absolute;
  inset: 0;
  background-image: url("@/assets/prototype/login/login-bg.jpg");
  background-size: cover;
  background-position: center;
  filter: brightness(0.65);
  z-index: 0;
}

.login__fx {
  position: absolute;
  inset: -10%;
  width: 120%;
  height: 120%;
  opacity: 0.55;
  z-index: 1;
  pointer-events: none;
  mix-blend-mode: screen;
}

.login__panel-wrap {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 28px;
  width: min(760px, 100%);
}

.login__panel {
  flex: 1;
  min-width: 320px;
  max-width: 440px;
  padding: 34px 32px 28px;
  background: rgba(5, 12, 26, 0.86);
  border: 1px solid rgba(3, 180, 245, 0.45);
  box-shadow: 0 0 30px rgba(3, 180, 245, 0.2), inset 0 0 20px rgba(3, 180, 245, 0.2);
  border-radius: 12px;
  display: grid;
  gap: 18px;
}

.login__title {
  display: grid;
  gap: 8px;
}

.login__title-text {
  font-size: 20px;
  color: #03b4f5;
  letter-spacing: 0.02em;
}

.login__title-text span {
  font-size: 14px;
  margin-left: 6px;
  opacity: 0.8;
}

.login__title-bar {
  width: 240px;
  height: auto;
}

.login__field {
  display: flex;
  align-items: center;
  gap: 12px;
  border: 1px solid rgba(3, 180, 245, 0.4);
  background: rgba(7, 18, 36, 0.85);
  padding: 10px 12px;
  border-radius: 6px;
  box-shadow: inset 0 0 10px rgba(3, 180, 245, 0.08);
}

.login__icon {
  width: 36px;
  height: 36px;
  background-size: contain;
  background-repeat: no-repeat;
  background-position: center;
  flex-shrink: 0;
}

.login__icon--blue {
  background-image: url("@/assets/prototype/login/login-icon-blue.png");
}

.login__icon--orange {
  background-image: url("@/assets/prototype/login/login-icon-orange.png");
}

.login__field input {
  flex: 1;
  background: transparent;
  border: none;
  color: #ffffff;
  font-size: 14px;
  outline: none;
}

.login__field input::placeholder {
  color: rgba(255, 255, 255, 0.6);
}

.login__options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.7);
}

.login__remember {
  display: flex;
  align-items: center;
  gap: 6px;
}

.login__remember input {
  accent-color: #03b4f5;
}

.login__forgot {
  background: none;
  border: none;
  color: rgba(255, 255, 255, 0.65);
  cursor: pointer;
  font-size: 12px;
  padding: 0;
}

.login__slider {
  background: rgba(9, 18, 34, 0.9);
  border: 1px solid rgba(3, 180, 245, 0.4);
  border-radius: 6px;
  padding: 6px;
  display: grid;
  gap: 6px;
}

.login__slider--verified {
  border-color: rgba(84, 214, 128, 0.65);
  box-shadow: inset 0 0 16px rgba(84, 214, 128, 0.16);
}

.login__slider-track {
  position: relative;
  height: 38px;
  border-radius: 4px;
  background: linear-gradient(90deg, rgba(3, 180, 245, 0.2), rgba(3, 180, 245, 0.06));
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.75);
  font-size: 13px;
  overflow: hidden;
  user-select: none;
}

.login__slider-track--dragging {
  box-shadow: inset 0 0 0 1px rgba(3, 180, 245, 0.4);
}

.login__slider-track--verified {
  color: #dff9e7;
  background: linear-gradient(90deg, rgba(84, 214, 128, 0.28), rgba(84, 214, 128, 0.08));
}

.login__slider-progress {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  border-radius: 4px;
  background: linear-gradient(90deg, rgba(3, 180, 245, 0.4), rgba(3, 180, 245, 0.14));
  pointer-events: none;
}

.login__slider-range {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  opacity: 0;
  cursor: pointer;
  z-index: 2;
}

.login__slider-thumb {
  position: absolute;
  left: 6px;
  top: 4px;
  width: 46px;
  height: 30px;
  border-radius: 4px;
  background: linear-gradient(180deg, #0b4d7a, #0f7cc0);
  box-shadow: 0 0 12px rgba(3, 180, 245, 0.5);
  border: none;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  cursor: grab;
  touch-action: none;
  pointer-events: none;
  z-index: 1;
}

.login__slider-thumb:active {
  cursor: grabbing;
}

.login__slider-thumb--verified {
  background: linear-gradient(180deg, #24a864, #39c976);
  box-shadow: 0 0 12px rgba(84, 214, 128, 0.45);
}

.login__slider-thumb-icon {
  font-size: 16px;
  font-weight: 700;
}

.login__slider-hint {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #ff9900;
  padding-left: 6px;
}

.login__slider-hint::before {
  content: "!";
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  border: 1px solid #ff9900;
  color: #ff9900;
  font-size: 11px;
}

.login__submit {
  height: 44px;
  background: linear-gradient(180deg, #0bb3f5, #0a74c7);
  border: none;
  border-radius: 6px;
  color: #fff;
  font-size: 15px;
  letter-spacing: 0.16em;
  cursor: pointer;
}

.login__submit:disabled {
  opacity: 0.7;
  cursor: default;
}

.login__error {
  margin: 0;
  font-size: 12px;
  color: #f56c6c;
}

.login__divider {
  margin-top: 6px;
  width: 100%;
  opacity: 0.9;
}

.login__tip {
  width: 180px;
  align-self: stretch;
  display: flex;
  align-items: flex-start;
}

.login__tip-box {
  background: rgba(5, 16, 34, 0.75);
  border: 1px solid rgba(3, 180, 245, 0.4);
  padding: 14px 12px;
  font-size: 12px;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.7);
  box-shadow: inset 0 0 14px rgba(3, 180, 245, 0.2);
}

@media (max-width: 880px) {
  .login__panel-wrap {
    flex-direction: column;
    align-items: stretch;
  }

  .login__tip {
    width: 100%;
  }
}
</style>
