export type MessageStatus = 'unread' | 'read';

export type UserMessage = {
    id: string | number;
    title: string;
    status: MessageStatus;
    content?: string;
    createdAt?: string;
};

export type UserProfile = {
    name: string;
    email: string;
    phone: string;
};
