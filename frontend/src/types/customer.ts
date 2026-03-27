export type CustomerStatus = 'active' | 'inactive';
export type RequestPriority = 'low' | 'medium' | 'high';
export type RequestStatus = 'open' | 'in_progress' | 'closed';

export type Customer = {
    id: number;
    customerId?: number;
    name: string;
    contact?: string;
    phone?: string;
    status: CustomerStatus;
    createdAt?: string;
    updatedAt?: string;
};

export type CustomerRequest = {
    id: number;
    requestId?: number;
    customerId: string | number;
    description: string;
    priority: RequestPriority;
    status: RequestStatus;
    createdAt?: string;
    updatedAt?: string;
};
