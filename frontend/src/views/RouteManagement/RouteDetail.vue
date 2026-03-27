<template>
  <div class="route-detail-page">
    <div class="back-link">
      <button class="btn btn--ghost btn--sm" @click="goBack">← 返回列表</button>
    </div>

    <!-- 航线头部信息 -->
    <section class="panel" v-if="route">
      <div class="panel__header">
        <div>
            <h2>{{ route.name }}</h2>
            <div class="meta-row">
                <span class="badge">ID: {{ route.id }}</span>
                <span class="badge">类型: {{ route.type || '通用' }}</span>
                <span class="badge">项目: {{ route.projectId || '默认' }}</span>
            </div>
        </div>
        <div class="header-actions">
           <button class="btn btn--primary" @click="runSimulation" :disabled="simulationLoading">
                {{ simulationLoading ? '预演中...' : '开始预演' }}
           </button>
           <button class="btn btn--ghost" @click="downloadReport" :disabled="!simulation || reportLoading">
                导出报告
           </button>
        </div>
      </div>
      <p class="description">{{ route.description || '暂无描述' }}</p>
    </section>

    <div class="content-grid">
        <!-- 左侧：航点列表 -->
        <section class="panel list-panel">
            <div class="panel__header">
                <h3>航点清单</h3>
                <span class="table__muted">{{ waypoints.length }} 个航点</span>
            </div>
            <StateLoading v-if="waypointLoading" message="加载航点..." />
            <div v-else class="waypoint-list">
                <div 
                    v-for="wp in waypoints" 
                    :key="wp.id" 
                    class="waypoint-card"
                    :class="{ 'waypoint-card--active': activeWaypointId === wp.id }"
                    @click="activeWaypointId = wp.id"
                >
                    <div class="wp-header">
                        <span class="wp-idx">#{{ wp.idx }}</span>
                        <span class="wp-action">{{ wp.action || '无动作' }}</span>
                    </div>
                    <div class="wp-coords">
                        {{ formatCoord(wp.latitude) }}, {{ formatCoord(wp.longitude) }}
                    </div>
                    <div class="wp-stats">
                        H: {{ formatNumber(wp.altitude) }}m · V: {{ formatNumber(wp.speed) }}m/s
                    </div>
                </div>
            </div>
        </section>

        <!-- 右侧：预演与地图 -->
        <section class="panel map-panel">
             <div class="panel__header">
                <h3>预演分析</h3>
            </div>
            
            <!-- 预演结果摘要 -->
            <div class="simulation-summary" v-if="simulation">
                 <div class="summary-card">
                    <label>总里程</label>
                    <value>{{ formatNumber(simulation.totalDistance) }} km</value>
                 </div>
                 <div class="summary-card">
                    <label>预计时长</label>
                    <value>{{ formatNumber(simulation.totalTime) }} min</value>
                 </div>
                 <div class="summary-card">
                    <label>预计耗电</label>
                    <value>{{ formatNumber(simulation.batteryUsage) }} %</value>
                 </div>
                 <div class="summary-card">
                    <label>风险等级</label>
                    <value :class="riskClass(simulation.riskLevel)">{{ riskLabel(simulation.riskLevel) }}</value>
                 </div>
            </div>
            <StateEmpty v-else title="暂无预演数据" description="点击上方“开始预演”进行分析。" />

            <div class="map-placeholder">
                <p>地图组件占位</p>
                <div v-if="playback.playing" class="playback-indicator">
                    正在回放: {{ playback.progress }}%
                </div>
            </div>

            <div class="playback-controls">
                <button class="btn btn--ghost btn--sm" @click="togglePlayback">
                    {{ playback.playing ? '暂停' : '播放轨迹' }}
                </button>
                <input type="range" v-model.number="playback.progress" min="0" max="100" />
            </div>
        </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted } from "vue";
import { useRoute, useRouter } from "vue-router";
import api from "@/services/api";
import type { Route, Waypoint, Simulation } from "@/types/mission";
import StateLoading from "@/components/StateLoading.vue";
import StateEmpty from "@/components/StateEmpty.vue";

const routeParams = useRoute();
const router = useRouter();
const routeId = Number(routeParams.params.id);

const route = ref<Route | null>(null);
const waypoints = ref<Waypoint[]>([]);
const simulation = ref<Simulation | null>(null);
const activeWaypointId = ref<number | null>(null);

const loading = ref(false);
const waypointLoading = ref(false);
const simulationLoading = ref(false);
const reportLoading = ref(false);

const playback = reactive({
    playing: false,
    progress: 0
});
let playbackTimer: number | null = null;

const loadRouteStart = async () => {
    loading.value = true;
    try {
        const { data } = await api.get(`/routes/${routeId}`);
        route.value = data.data ?? data;
    } catch {
        // error
    } finally {
        loading.value = false;
    }
};

const loadWaypoints = async () => {
    waypointLoading.value = true;
    try {
        const { data } = await api.get(`/routes/${routeId}/waypoints`);
        const list = data.data ?? data;
        waypoints.value = Array.isArray(list) ? list : list?.records ?? [];
    } finally {
        waypointLoading.value = false;
    }
};

const loadSimulation = async () => {
    try {
        const { data } = await api.get(`/routes/${routeId}/simulation/latest`);
        simulation.value = data.data ?? data;
    } catch {
        simulation.value = null;
    }
};

const runSimulation = async () => {
    simulationLoading.value = true;
    try {
        const { data } = await api.post(`/routes/${routeId}/simulate`, { policy: "CACHE" });
        simulation.value = data.data ?? data;
    } finally {
        simulationLoading.value = false;
    }
};

const downloadReport = async () => {
    reportLoading.value = true;
    try {
        const { data } = await api.get(`/routes/${routeId}/report`);
        const payload = data.data ?? data;
        const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" });
        const link = document.createElement("a");
        link.href = URL.createObjectURL(blob);
        link.download = `route-report-${routeId}.json`;
        link.click();
    } finally {
        reportLoading.value = false;
    }
};

const goBack = () => router.push({ name: 'RouteList' });

const togglePlayback = () => {
    playback.playing = !playback.playing;
    if (playback.playing) {
        playbackTimer = window.setInterval(() => {
            if (playback.progress >= 100) playback.progress = 0;
            playback.progress += 1;
        }, 100);
    } else {
        if (playbackTimer) clearInterval(playbackTimer);
    }
};

onMounted(() => {
    loadRouteStart();
    loadWaypoints();
    loadSimulation();
});

onUnmounted(() => {
    if (playbackTimer) clearInterval(playbackTimer);
});

// Helpers
const formatNumber = (v?: number) => v?.toFixed(2) ?? '-';
const formatCoord = (v?: number) => v?.toFixed(6) ?? '-';
const riskLabel = (l?: string) => {
    if (l === 'HIGH') return '高风险';
    if (l === 'MEDIUM') return '中风险';
    if (l === 'LOW') return '低风险';
    return '未知';
};
const riskClass = (l?: string) => {
    if (l === 'HIGH') return 'text-danger';
    if (l === 'MEDIUM') return 'text-warning';
    if (l === 'LOW') return 'text-success';
    return '';
};
</script>

<style scoped>
.route-detail-page {
    display: flex;
    flex-direction: column;
    gap: 16px;
    height: 100%; 
}
.back-link { margin-bottom: -8px; }

.panel {
  background: rgba(9, 16, 28, 0.6);
  border: 1px solid rgba(0, 121, 254, 0.2);
  border-radius: 12px;
  padding: 20px;
  display: flex;
  flex-direction: column;
}
.panel__header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}
.panel__header h2, .panel__header h3 {
    margin: 0;
    color: #e6f0ff;
}
.meta-row {
    display: flex;
    gap: 8px;
    margin-top: 8px;
}
.badge {
    background: rgba(255,255,255,0.1);
    color: var(--sp-text-muted);
    font-size: 12px;
    padding: 2px 8px;
    border-radius: 4px;
}
.description {
    color: var(--sp-text-muted);
    font-size: 14px;
    margin: 0;
}
.header-actions {
    display: flex;
    gap: 8px;
}

.content-grid {
    display: grid;
    grid-template-columns: 320px 1fr;
    gap: 16px;
    flex: 1;
    min-height: 0; 
}

.list-panel {
    overflow: hidden; 
}
.waypoint-list {
    overflow-y: auto;
    display: flex;
    flex-direction: column;
    gap: 8px;
    padding-right: 4px;
}
.waypoint-card {
    background: rgba(0,0,0,0.2);
    border: 1px solid rgba(0,121,254,0.1);
    border-radius: 8px;
    padding: 12px;
    cursor: pointer;
    transition: all 0.2s;
}
.waypoint-card:hover, .waypoint-card--active {
    background: rgba(0,121,254,0.1);
    border-color: rgba(0,121,254,0.4);
}
.wp-header {
    display: flex;
    justify-content: space-between;
    font-size: 13px;
    font-weight: 600;
    margin-bottom: 4px;
    color: #e6f0ff;
}
.wp-coords {
    font-family: monospace;
    font-size: 12px;
    color: var(--sp-text-muted);
}
.wp-stats {
    font-size: 12px;
    color: var(--sp-text-muted);
    margin-top: 4px;
}

.map-panel {
    position: relative;
    gap: 16px;
}
.simulation-summary {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 12px;
    margin-bottom: 16px;
}
.summary-card {
    background: rgba(255,255,255,0.05);
    padding: 12px;
    border-radius: 8px;
    text-align: center;
}
.summary-card label {
    display: block;
    font-size: 12px;
    color: var(--sp-text-muted);
    margin-bottom: 4px;
}
.summary-card value {
    font-size: 18px;
    font-weight: 600;
    color: #e6f0ff;
}
.text-danger { color: #ff4d4f; }
.text-warning { color: #faad14; }
.text-success { color: #52c41a; }

.map-placeholder {
    flex: 1;
    background: #000;
    border-radius: 8px;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-direction: column;
    color: #666;
    min-height: 300px;
}
.playback-controls {
    display: flex;
    gap: 12px;
    align-items: center;
    padding: 12px 0 0 0;
}
.playback-controls input {
    flex: 1;
}

.btn {
  height: 32px;
  padding: 0 16px;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.btn--primary {
  background: var(--sp-primary);
  border: none;
  color: white;
}
.btn--ghost {
  background: transparent;
  border: 1px solid rgba(0, 121, 254, 0.3);
  color: #e6f0ff;
}
.btn--sm {
    height: 28px;
    font-size: 12px;
}
.table__muted {
    font-size: 13px;
    color: var(--sp-text-muted);
}
</style>
