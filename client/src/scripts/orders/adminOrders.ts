import {sendAuthorizedRequest} from "../fetch/authorizedRequest.ts";
import type {Order, OrderIntake, RepairClient} from "../../model/order.ts";

export async function getClients(token: string, email: string, page: number, signal: AbortSignal) {
    const params = new URLSearchParams({page: String(page)});
    if (email) params.set("email", email);

    const response = await sendAuthorizedRequest(`/api/orders/clients?${params}`, token, {method: "GET", signal});
    return await response.json() as RepairClient[];
}

export async function createOrder(token: string, clientId: number, intake: OrderIntake) {
    const response = await sendAuthorizedRequest("/api/orders", token, {
        body: JSON.stringify({clientId, ...intake}),
    });
    return await response.json() as Order;
}

export async function updateIntake(token: string, id: number, intake: OrderIntake) {
    const response = await sendAuthorizedRequest(`/api/orders/${id}/intake`, token, {
        method: "PUT",
        body: JSON.stringify(intake),
    });
    return await response.json() as Order;
}

export async function changeClient(token: string, id: number, clientId: number) {
    const response = await sendAuthorizedRequest(`/api/orders/${id}/client`, token, {
        method: "PUT",
        body: JSON.stringify({clientId}),
    });
    return await response.json() as Order;
}
