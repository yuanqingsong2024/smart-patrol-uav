export type Route = {
    id: number;
    name: string;
    type?: string | null;
    projectId?: string | null;
    description?: string | null;
    createdAt?: string | null;
    updatedAt?: string | null;
};

export type Waypoint = {
    id: number;
    routeId: number;
    idx: number;
    latitude: number;
    longitude: number;
    altitude: number;
    speed: number;
    action?: string | null;
};

export type Simulation = {
    routeId: number;
    totalDistance: number;
    totalTime: number;
    batteryUsage: number;
    riskScore: number;
    riskLevel: string;
    createdAt?: string | null;
};

export type Plan = {
    id: number;
    name: string;
    status: string;
    deviceId?: number | null;
    routeId?: number | null;
    scheduledAt?: string | null;
    description?: string | null;
};

export type PlanApproval = {
    id: number;
    action?: string | null;
    fromStatus?: string | null;
    toStatus?: string | null;
    reviewer?: string | null;
    reason?: string | null;
    reviewedAt?: string | null;
    createdAt?: string | null;
};

export type ScheduleItem = {
    scheduleId: string;
    runAt?: string | null;
    windowStart?: string | null;
    windowEnd?: string | null;
    status?: string | null;
    conflicts?: Array<{ type: string; targetId?: number; reason?: string }>;
};

export type Task = {
    id: number;
    name: string;
    status: string;
    planId?: number | null;
    deviceId?: number | null;
    startedAt?: string | null;
    completedAt?: string | null;
    createdAt?: string | null;
};

export type TaskSummary = {
    id?: number;
    status?: string;
    progress?: number;
    planId?: number | null;
    deviceId?: number | null;
    createdAt?: string | null;
    startedAt?: string | null;
    completedAt?: string | null;
};

export type TaskTrack = {
    taskId?: number;
    totalPoints?: number;
    returnedPoints?: number;
    points?: Array<{
        latitude?: number | null;
        longitude?: number | null;
        altitude?: number | null;
        batteryLevel?: number | null;
        recordedAt?: string | null;
    }>;
};

export type StatusAudit = {
    id: string;
    action: string;
    beforeStatus?: string;
    afterStatus?: string;
    operator?: string;
    source?: string;
    reportedAt?: string | null;
    createdAt?: string | null;
};

export type CommandAudit = {
    id: string;
    command: string;
    note?: string;
    status?: string;
    timestamp?: string | null;
};

export type Telemetry = {
    id: number;
    taskId: number;
    deviceId?: number | null;
    latitude?: number | null;
    longitude?: number | null;
    altitude?: number | null;
    batteryLevel?: number | null;
    recordedAt?: string | null;
};

export type StreamInfo = {
    type: string;
    status: string;
    url?: string | null;
    latencyMs?: number | null;
};

export type AiEvent = {
    id: string;
    label: string;
    confidence?: number | null;
    timestamp?: string | null;
};
