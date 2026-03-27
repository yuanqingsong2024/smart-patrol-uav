export type LibraryStatus = 'ACTIVE' | 'INACTIVE';
export type AlgorithmLibrary = {
    id: number;
    name: string;
    vendor?: string;
    version?: string;
    status: LibraryStatus;
    dependencies?: string[];
    createdAt?: string;
    updatedAt?: string;
};

export type InstanceStatus = 'RUNNING' | 'STOPPED' | 'ERROR';
export type AlgorithmInstance = {
    id: number;
    name: string;
    libraryId?: number;
    status: InstanceStatus;
    projectId?: string;
    regionId?: string;
    version?: string;
    trafficPercent?: number;
    params?: Record<string, unknown> | null;
    createdAt?: string;
    updatedAt?: string;
};

export type AlertTemplate = {
    id: number;
    code: string;
    name: string;
    level: 'LOW' | 'MEDIUM' | 'HIGH';
    reason: string;
    status: LibraryStatus;
    createdAt?: string;
};

export type HealthLog = {
    id: number;
    instanceId: number;
    status: string; // 'OK', 'ERROR'
    message?: string;
    heartbeatAt: string;
    createdAt?: string;
};

export type InstanceHealth = {
    instanceId: number;
    status: string;
    alertLevel: string;
    alertReason: string;
    lastHeartbeat: string;
    message: string;
};
