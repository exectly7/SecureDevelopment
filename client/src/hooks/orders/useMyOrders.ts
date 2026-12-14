import {getMyOrders} from "../../scripts/orders/getMyOrders.ts";
import useOrderRequest from "./useOrderRequest.ts";

export default function useMyOrders(page = 0) {
    return useOrderRequest(getMyOrders, page, "Не удалось загрузить заказы");
}
