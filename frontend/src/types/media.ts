export type MediaType = 'VIDEO' | 'IMAGE' | 'REPORT' | 'DOCK_MEDIA';
export type MediaStatus = 'AVAILABLE' | 'UPLOADING' | 'FAILED' | 'DELETED';

export type MediaItem = {
    id: number;
    name: string;
    type: MediaType;
    status: MediaStatus;
    size: number;
    source?: string;
    path: string;
    projectId?: string;
    taskId?: string;
    createdAt: string;
    updatedAt?: string;
};

export type WaypointFile = {
    id: number;
    name: string;
    size: number;
    status: MediaStatus;
    path: string;
    projectId?: string;
    favorite: boolean;
    uploadedAt?: string;
    createdAt: string;
};

export type UploadTask = {
    id: string;
    name: string;
    percent: number;
    target: 'media' | 'waypoint';
    status: 'preparing' | 'uploading' | 'processing' | 'done' | 'error';
    error?: string;
};
