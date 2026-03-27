export type Device = {
    id: number;
    serialNumber: string;
    name?: string | null;
    status?: string | null;
    batteryLevel?: number | null;
};

export type Dock = {
    id: number;
    name: string;
    code?: string | null;
    status?: string | null;
    vendorId?: number | null;
    location?: string | null;
    description?: string | null;
};

export type Vendor = {
    id: number;
    name: string;
    code?: string | null;
    status?: string | null;
    contact?: string | null;
    phone?: string | null;
    description?: string | null;
};

export type Binding = {
    id: number;
    deviceId: number;
    dockId: number;
    status: string;
    boundAt?: string | null;
    unboundAt?: string | null;
    note?: string | null;
};

export type MaintenancePlan = {
    id: number;
    targetType: string;
    targetId: number;
    title: string;
    scheduledAt?: string | null;
    status?: string | null;
    description?: string | null;
};

export type MaintenanceRecord = {
    id: number;
    planId?: number | null;
    targetType: string;
    targetId: number;
    performedAt?: string | null;
    engineer?: string | null;
    result?: string | null;
    notes?: string | null;
};

export type Issue = {
    id: number;
    targetType: string;
    targetId: number;
    title: string;
    level?: string | null;
    status?: string | null;
    description?: string | null;
    reportedAt?: string | null;
};
