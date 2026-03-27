export type Organization = {
    id: number;
    name: string;
    parentId?: number | null;
    status: string;
    createdAt?: string | null;
    updatedAt?: string | null;
};

export type Project = {
    id: number;
    name: string;
    orgId: number;
    status: string;
    createdAt?: string | null;
    updatedAt?: string | null;
};

export type User = {
    id: number;
    username: string; // Add username as it is common
    name?: string | null;
    email?: string | null;
    phone?: string | null;
    orgId?: number | null;
    status: string;
    roles?: Role[]; // Associated roles
    createdAt?: string | null;
    updatedAt?: string | null;
};

export type Role = {
    id: number;
    name: string;
    code?: string | null;
    description?: string | null;
    permissions?: string[] | null; // Array of permission strings
    createdAt?: string | null;
    updatedAt?: string | null;
};

export type OperationLog = {
    id: number;
    action: string;
    operatorId?: string | number | null;
    targetId?: string | number | null;
    result: string;
    details?: string | null;
    ip?: string | null;
    createdAt?: string | null;
};

export type LoginLog = {
    id: number;
    userId: string | number;
    ip: string;
    device?: string | null;
    location?: string | null;
    result: string;
    createdAt?: string | null;
};

export type RoleTemplate = {
    code: string;
    name: string;
    permissions: string[];
    inherits?: string[];
};
