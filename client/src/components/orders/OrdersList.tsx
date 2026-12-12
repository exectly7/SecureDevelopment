import type {Order} from "../../model/order.ts";
import PageSelector from "./PageSelector.tsx";
import OrderListItem from "./OrderListItem.tsx";

type OrdersListProps = {
    orders: Order[];
}

export default function OrdersList({orders}: OrdersListProps) {
    const orderNodes = orders.map((order) => (
        <OrderListItem key={order.id} order={order}/>
    ))

    return (
        <div className="orders-list">
            {orderNodes}
        </div>
    )
}