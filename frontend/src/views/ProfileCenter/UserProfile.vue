<template>
  <div class="profile-page">
    <section class="panel">
      <div class="panel__header">
        <h2>个人资料</h2>
      </div>

      <form class="panel-inner" @submit.prevent="save">
        <div class="form-row">
            <label>姓名</label>
            <input v-model="form.name" required placeholder="请输入您的姓名" />
        </div>
        <div class="form-row">
            <label>邮箱</label>
            <input v-model="form.email" placeholder="email@example.com" />
        </div>
        <div class="form-row">
            <label>手机号</label>
            <input v-model="form.phone" placeholder="请输入手机号" />
        </div>
        
        <div class="form-actions">
           <button class="btn btn--primary" type="submit" :disabled="submitting">保存更改</button>
           <button class="btn btn--ghost" type="button" @click="loadData">重置</button>
        </div>
      </form>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from "vue";
import api from "@/services/api";

const submitting = ref(false);
const form = reactive({ name: "", email: "", phone: "" });

const loadData = async () => {
    try {
        const { data } = await api.get("/profile");
        const p = data.data ?? {};
        form.name = p.name ?? "";
        form.email = p.email ?? "";
        form.phone = p.phone ?? "";
    } catch (error) {
        console.warn("加载个人资料失败", error);
    }
};

const save = async () => {
    submitting.value = true;
    try {
        await api.put("/profile", form);
        alert('资料已保存');
    } catch {
        alert('保存失败');
    } finally {
        submitting.value = false;
    }
};

onMounted(loadData);
</script>

<style scoped>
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
