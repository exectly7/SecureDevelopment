import {sendAuthorizedRequest} from "../fetch/authorizedRequest.ts";
import type {Order} from "../../model/order.ts";

export async function getMyOrders(token: string | null, page = 0) {
    const response = await sendAuthorizedRequest(`/api/orders?page=${page}`, token);
    return await response.json() as Order[];
}