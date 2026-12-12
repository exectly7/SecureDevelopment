import type {Order} from "../../model/order.ts";

type OrderListItemProps = {
    order: Order;
}

export default function OrderListItem({order}: OrderListItemProps) {
    return (
        <div className="order-list__item-wrapper">
            <h2 className="order-list__item-model-label">{order.model}</h2>
            <p className="order-list__item-description-label">{order.description}</p>
        </div>
    )
}