export type RepairStatus =
    | "DIAGNOSING"
    | "WAITING_FOR_CLIENT"
    | "REPAIRING"
    | "READY"
    | "CANCELLED";

export interface Order {
    id: number;
    clientId: number;
    model: string;
    description: string;
    status: RepairStatus;
    createdAt: string; // ISO-дата
}

export type OrderIntake = Pick<Order, "model" | "description">;

export type RepairClient = {
    id: number;
    email: string;
}

export type RepairDecision = "ACCEPT" | "DECLINE";

export interface ProposalItem {
    id: number;
    description: string;
    quantity: number;
    price: number;
}

export type CatalogItem = Omit<ProposalItem, "quantity">;
export type EngineerQueue = "diagnostics" | "waiting" | "repairs";

export interface RepairProposal {
    diagnosis: string | null;
    estimatedDays: number | null;
    repairWorks: ProposalItem[];
    components: ProposalItem[];
    totalPrice: number;
}

export interface OrderDetails extends Order {
    proposal: RepairProposal | null;
    proposalVersion: number | null;
    decision: RepairDecision | null;
}

export const repairStatusLabels: Record<RepairStatus, string> = {
    DIAGNOSING: "На диагностике",
    WAITING_FOR_CLIENT: "Ожидает вашего решения",
    REPAIRING: "В ремонте",
    READY: "Можно забрать",
    CANCELLED: "Отменён",
};

export const ordersPageSize = 50;
export const maxOrderId = 2 ** 31 - 1;
export const maxOrdersPage = Math.floor(maxOrderId / ordersPageSize);

export function parseOrderId(value: string) {
    const id = Number(value);
    return /^[1-9][0-9]*$/.test(value) && id <= maxOrderId ? id : null;
}

export function getOrdersPage(params: URLSearchParams) {
    const value = params.get("page") ?? "0";
    const page = Number(value);
    return /^[0-9]+$/.test(value) && page <= maxOrdersPage ? page : 0;
}
