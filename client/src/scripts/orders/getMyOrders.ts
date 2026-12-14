import {sendAuthorizedRequest} from "../fetch/authorizedRequest.ts";
import type {Order} from "../../model/order.ts";

export async function getMyOrders(token: string | null, page = 0, signal?: AbortSignal) {
    const response = await sendAuthorizedRequest(`/api/orders?page=${page}`, token, {method: "GET", signal});
    return await response.json() as Order[];
}