import {sendAuthorizedRequest} from "../fetch/authorizedRequest.ts";
import type {OrderDetails} from "../../model/order.ts";

export async function getOrder(token: string, id: number, signal?: AbortSignal) {
    const response = await sendAuthorizedRequest(`/api/orders/${id}`, token, {method: "GET", signal});
    return await response.json() as OrderDetails;
}
