export type RepairStatus =
    | "DIAGNOSING"
    | "WAITING_FOR_CLIENT"
    | "REPAIRING"
    | "READY_FOR_PICKUP"
    | "COMPLETED";

export interface Order {
    id: number;
    clientId: number;
    model: string;
    description: string;
    status: RepairStatus;
    createdAt: string; // ISO-дата
};