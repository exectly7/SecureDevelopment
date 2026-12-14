import {Link} from "react-router";
import {type Order, repairStatusLabels} from "../../model/order.ts";

type OrderListItemProps = {
    order: Order;
    page: number;
    basePath?: string;
}

export default function OrderListItem({order, page, basePath = "/orders"}: OrderListItemProps) {
    return (
        <Link className="order-list__item-wrapper" to={`${basePath}/${order.id}?page=${page}`}>
            <h2 className="order-list__item-model-label">№{order.id} · {order.model}</h2>
            <p>{basePath !== "/orders" && order.status === "WAITING_FOR_CLIENT" ? "Ожидает решения клиента" : repairStatusLabels[order.status]}</p>
            <p className="order-list__item-description-label">{order.description}</p>
        </Link>
    )
}
