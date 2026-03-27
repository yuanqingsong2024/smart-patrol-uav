<template>
  <div class="device-subpage">
    <section class="panel device-section">
      <div class="panel__header">
        <h2>异常反馈</h2>
        <span class="table__muted">共 {{ issues.length }} 条</span>
      </div>
      <form class="form-grid" @submit.prevent="createIssue">
        <label class="form-row">
          目标类型
          <select v-model="issueForm.targetType">
            <option value="DEVICE">设备</option>
            <option value="DOCK">机场</option>
          </select>
        </label>
        <label class="form-row">
          目标对象
          <select v-model.number="issueForm.targetId">
            <option :value="null">未选择</option>
            <option v-for="target in issueTargets" :key="target.id" :value="target.id">
              {{ issueForm.targetType === "DEVICE" ? targetLabel(target, "device") : targetLabel(target, "dock") }}
            </option>
          </select>
        </label>
        <label class="form-row">
          异常标题
          <input v-model.trim="issueForm.title" type="text" placeholder="例如：无法起飞" />
        </label>
        <label class="form-row">
          风险级别
          <select v-model="issueForm.level">
            <option value="LOW">低</option>
            <option value="MEDIUM">中</option>
            <option value="HIGH">高</option>
          </select>
        </label>
        <label class="form-row">
          说明
          <textarea v-model.trim="issueForm.description" placeholder="描述异常情况" />
        </label>
        <div>
          <button class="btn btn--primary" type="submit" :disabled="issueSubmitting">
            {{ issueSubmitting ? "提交中..." : "提交异常" }}
          </button>
        </div>
        <p v-if="issueError" class="form-error">{{ issueError }}</p>
      </form>
      <div class="panel__header" style="margin-top: 16px;">
        <h3>异常列表</h3>
      </div>
      <StateLoading v-if="issueLoading" message="正在加载异常..." />
      <StateEmpty v-else-if="issues.length === 0" title="暂无异常" description="异常会在此处展示。" />
      <table v-else class="table">
        <thead>
          <tr>
            <th>ID</th>
            <th>目标</th>
            <th>标题</th>
            <th>级别</th>
            <th>状态</th>
            <th>上报时间</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="issue in issues" :key="issue.id">
            <td>{{ issue.id }}</td>
            <td>{{ issueTargetLabel(issue) }}</td>
            <td>{{ issue.title }}</td>
            <td>
              <StatusBadge :text="issueLevelLabel(issue.level)" :tone="issueLevelTone(issue.level)" />
            </td>
            <td>
              <StatusBadge :text="issueStatusLabel(issue.status)" :tone="issueStatusTone(issue.status)" />
            </td>
            <td>{{ formatDate(issue.reportedAt) }}</td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, inject, watch } from "vue";
import api from "@/services/api";
import StateEmpty from "@/components/StateEmpty.vue";
import StateLoading from "@/components/StateLoading.vue";
import StatusBadge from "@/components/StatusBadge.vue";
import type { Device, Dock, Issue } from "@/types/device";

const refreshKey = inject('deviceRefreshKey', ref(0));

const devices = ref<Device[]>([]);
const docks = ref<Dock[]>([]);
const issues = ref<Issue[]>([]);

const issueLoading = ref(false);
const issueError = ref("");
const issueSubmitting = ref(false);

const issueForm = reactive({
  targetType: "DEVICE",
  targetId: null as number | null,
  title: "",
  level: "MEDIUM",
  description: ""
});

const issueTargets = computed(() => {
  return issueForm.targetType === "DEVICE" ? devices.value : docks.value;
});

const formatDate = (dateString?: string | null) => {
  if (!dateString) return "-";
  return new Date(dateString).toLocaleString();
};

const targetLabel = (item: any, type: string) => {
  if (type === "device") return item.name || item.serialNumber;
  return item.name;
};

const issueTargetLabel = (issue: Issue) => {
  const list = issue.targetType === "DEVICE" ? devices.value : docks.value;
  const item = list.find((x: any) => x.id === issue.targetId);
  if (!item) return `${issue.targetType}:${issue.targetId}`;
  return targetLabel(item, issue.targetType.toLowerCase());
};

const issueLevelLabel = (level?: string | null) => {
  switch (level) {
    case "LOW": return "低";
    case "MEDIUM": return "中";
    case "HIGH": return "高";
    default: return level;
  }
};

const issueLevelTone = (level?: string | null) => {
  switch (level) {
    case "LOW": return "success";
    case "MEDIUM": return "warning";
    case "HIGH": return "critical";
    default: return "neutral";
  }
};

const issueStatusLabel = (status?: string | null) => {
  return status === "OPEN" ? "待处理" : "已关闭";
};

const issueStatusTone = (status?: string | null) => {
  return status === "OPEN" ? "warning" : "success";
};

const fetchData = async () => {
    issueLoading.value = true;
    try {
        const [dRes, dockRes, iRes] = await Promise.all([
            api.get("/devices"),
            api.get("/docks"),
            api.get("/issues") // Assuming endpoint
        ]);
        devices.value = dRes.data?.items ?? (Array.isArray(dRes.data) ? dRes.data : []);
        docks.value = dockRes.data?.items ?? (Array.isArray(dockRes.data) ? dockRes.data : []);
        issues.value = iRes.data?.items ?? (Array.isArray(iRes.data) ? iRes.data : []);
    } catch (e: any) {
        // console.error(e);
    } finally {
        issueLoading.value = false;
    }
};

const createIssue = async () => {
    if (!issueForm.title || !issueForm.targetId) {
        issueError.value = "请完善信息";
        return;
    }
    issueSubmitting.value = true;
    issueError.value = "";
    try {
        await api.post("/issues", { ...issueForm });
        issueForm.title = "";
        issueForm.description = "";
        await fetchData();
    } catch (e: any) {
        issueError.value = e.message || "创建失败";
    } finally {
        issueSubmitting.value = false;
    }
};

watch(refreshKey, () => {
  fetchData();
});

onMounted(() => {
  fetchData();
});
</script>

<style scoped>
.device-subpage {
  display: flex;
  flex-direction: column;
  gap: 24px;
}
.panel {
  background: rgba(9, 16, 28, 0.6);
  border: 1px solid rgba(0, 121, 254, 0.2);
  border-radius: 12px;
  padding: 24px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}
.panel__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.panel__header h2 {
  font-size: 18px;
  font-weight: 600;
  color: #e6f0ff;
  margin: 0;
}
.panel__header h3 {
  font-size: 16px;
  font-weight: 600;
  color: #e6f0ff;
  margin: 0;
}
.table__muted {
  font-size: 13px;
  color: var(--sp-text-muted);
}
.form-grid {
  display: grid;
  gap: 16px;
}
.form-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  color: var(--sp-text-muted);
}
.form-row input,
.form-row select,
.form-row textarea {
  background: rgba(0, 0, 0, 0.2);
  border: 1px solid rgba(0, 121, 254, 0.2);
  border-radius: 6px;
  padding: 8px 12px;
  color: #e6f0ff;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
}
.form-row input:focus,
.form-row select:focus,
.form-row textarea:focus {
  border-color: var(--sp-primary);
}
.form-error {
  color: #ff4d4f;
  font-size: 13px;
  margin: 0;
}
.table {
  width: 100%;
  border-collapse: collapse;
}
.table th {
  text-align: left;
  font-size: 12px;
  color: var(--sp-text-muted);
  padding: 12px 16px;
  border-bottom: 1px solid rgba(0, 121, 254, 0.2);
}
.table td {
  padding: 12px 16px;
  color: #e6f0ff;
  font-size: 14px;
  border-bottom: 1px solid rgba(0, 121, 254, 0.1);
}
.table tr:last-child td {
  border-bottom: none;
}
.btn {
  height: 36px;
  padding: 0 16px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s ease;
  white-space: nowrap;
}
.btn--primary {
  background: var(--sp-primary);
  border: 1px solid var(--sp-primary);
  color: #fff;
  box-shadow: 0 2px 8px rgba(0, 121, 254, 0.3);
}
.btn--primary:hover {
  background: #0060cb;
  border-color: #0060cb;
}
.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
