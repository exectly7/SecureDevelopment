import {sendAuthorizedRequest} from "../fetch/authorizedRequest.ts";
import type {CatalogItem, EngineerQueue, Order, OrderDetails, ProposalItem} from "../../model/order.ts";

export async function getQueue(token: string, queue: EngineerQueue | "intake", page: number, signal: AbortSignal) {
    const response = await sendAuthorizedRequest(`/api/orders/${queue}?page=${page}`, token, {method: "GET", signal});
    return await response.json() as Order[];
}

async function getCatalog(token: string, catalog: "works" | "components", signal: AbortSignal) {
    const response = await sendAuthorizedRequest(`/api/${catalog}`, token, {method: "GET", signal});
    return await response.json() as CatalogItem[];
}

export async function getCatalogs(token: string, signal: AbortSignal) {
    const [works, components] = await Promise.all([
        getCatalog(token, "works", signal),
        getCatalog(token, "components", signal),
    ]);
    return {works, components};
}

export type ProposalData = {
    diagnosis: string;
    estimatedDays: number;
    totalPrice: number;
    repairWorks: Pick<ProposalItem, "id" | "quantity">[];
    components: Pick<ProposalItem, "id" | "quantity">[];
}

export async function publishProposal(token: string, id: number, data: ProposalData) {
    await sendAuthorizedRequest(`/api/orders/${id}/proposal`, token, {
        method: "PUT",
        body: JSON.stringify(data),
    });
    return true;
}

export async function completeRepair(token: string, id: number) {
    const response = await sendAuthorizedRequest(`/api/orders/${id}/complete`, token);
    return await response.json() as OrderDetails;
}
