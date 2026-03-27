<template>
  <div class="password-page">
    <section class="panel">
      <div class="panel__header">
        <h2>修改密码</h2>
      </div>

      <form class="panel-inner" @submit.prevent="save">
        <div class="form-row">
            <label>当前密码</label>
            <input v-model="form.oldPassword" type="password" required placeholder="请输入当前密码" />
        </div>
        <div class="form-row">
            <label>新密码</label>
            <input v-model="form.newPassword" type="password" required placeholder="请输入新密码" />
        </div>
        <div class="form-row">
            <label>确认新密码</label>
            <input v-model="form.confirmPassword" type="password" required placeholder="请再次输入新密码" />
        </div>
        
        <div class="form-actions">
           <button class="btn btn--primary" type="submit" :disabled="submitting">确认修改</button>
           <button class="btn btn--ghost" type="button" @click="resetForm">重置</button>
        </div>
      </form>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from "vue";
import api from "@/services/api";

const submitting = ref(false);
const form = reactive({ oldPassword: "", newPassword: "", confirmPassword: "" });

const resetForm = () => { form.oldPassword = ""; form.newPassword = ""; form.confirmPassword = ""; };

const save = async () => {
    if (form.newPassword !== form.confirmPassword) {
        alert('两次输入的新密码不一致'); return;
    }
    submitting.value = true;
    try {
        await api.post("/profile/password", {
             oldPassword: form.oldPassword, newPassword: form.newPassword
        });
        alert('密码修改成功，建议重新登录');
        resetForm();
    } catch {
        alert('密码修改失败，请检查旧密码是否正确');
    } finally {
        submitting.value = false;
    }
};
</script>

<style scoped>
/* Reuse styles from UserProfile for consistency */
.panel {
    background: rgba(9, 16, 28, 0.6);
    border: 1px solid rgba(0, 121, 254, 0.2);
    border-radius: 12px;
    padding: 20px;
    display: flex; flex-direction: column; gap: 16px;
    height: 100%; max-width: 600px;
}
.panel__header h2 { margin: 0; color: #e6f0ff; font-size: 18px; }

.panel-inner { display: flex; flex-direction: column; gap: 20px; padding-top: 20px; }

.form-row { display: flex; flex-direction: column; gap: 6px; }
.form-row label { font-size: 13px; color: var(--sp-text-muted); font-weight: 500; }
.form-row input {
    background: rgba(0,0,0,0.3); border: 1px solid rgba(0,121,254,0.3);
    color: #fff; padding: 10px; border-radius: 6px; font-size: 14px;
}
.form-row input:focus { border-color: var(--sp-primary); outline: none; }

.form-actions { display: flex; gap: 12px; margin-top: 10px; }

.btn {
  height: 36px; padding: 0 20px; border-radius: 6px; font-size: 14px; font-weight: 600;
  cursor: pointer; display: inline-flex; align-items: center; justify-content: center;
}
.btn--primary { background: var(--sp-primary); border: none; color: white; }
.btn--ghost { background: transparent; border: 1px solid rgba(0,121,254,0.3); color: #e6f0ff; }
</style>
