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
}

export const repairStatusLabels: Record<RepairStatus, string> = {
    DIAGNOSING: "Диагностика",
    WAITING_FOR_CLIENT: "Ожидает вашего решения",
    REPAIRING: "В ремонте",
    READY_FOR_PICKUP: "Можно забрать",
    COMPLETED: "Завершён",
};

export const ordersPageSize = 50;
export const maxOrderId = 2 ** 31 - 1;
export const maxOrdersPage = Math.floor(maxOrderId / ordersPageSize);

export function getOrdersPage(params: URLSearchParams) {
    const value = params.get("page") ?? "0";
    const page = Number(value);
    return /^[0-9]+$/.test(value) && page <= maxOrdersPage ? page : 0;
}