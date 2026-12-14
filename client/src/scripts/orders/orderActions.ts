import {sendAuthorizedRequest} from "../fetch/authorizedRequest.ts";
import type {OrderDetails, RepairDecision} from "../../model/order.ts";

export async function cancelOrder(token: string, id: number) {
    const response = await sendAuthorizedRequest(`/api/orders/${id}/cancel`, token);
    return await response.json() as OrderDetails;
}

export async function decideRepair(token: string, id: number, decision: RepairDecision, proposalVersion: number) {
    const response = await sendAuthorizedRequest(`/api/orders/${id}/decision`, token, {
        body: JSON.stringify({decision, proposalVersion}),
    });
    return await response.json() as OrderDetails;
}
