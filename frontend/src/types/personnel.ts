export type Pilot = {
    id: number;
    name: string;
    status: string;
    licenseNo?: string | null;
    licenseType?: string | null;
    licenseStatus?: string | null;
    validFrom?: string | null;
    validTo?: string | null;
};

export type Assignment = {
    id: number;
    pilotId: number;
    taskId: number;
    deviceId: number;
    startAt?: string | null;
    endAt?: string | null;
    status?: string | null;
};

export type FlightRecord = {
    id: number;
    pilotId: number;
    taskId: number;
    deviceId: number;
    routeId?: number | null;
    startAt?: string | null;
    endAt?: string | null;
    flightTimeMinutes?: number | null;
    flightDistanceKm?: number | null;
    result?: string | null;
};

export type PilotStats = {
    flightCount?: number;
    flightTimeTotal?: number;
    flightDistanceTotal?: number;
    taskCompletionRate?: number;
};
