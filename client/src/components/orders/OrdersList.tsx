import type {Order} from "../../model/order.ts";
import "./OrdersList.css";
import OrderListItem from "./OrderListItem.tsx";

type OrdersListProps = {
    orders: Order[];
    page: number;
}

export default function OrdersList({orders, page}: OrdersListProps) {
    const orderNodes = orders.map((order) => (
        <OrderListItem key={order.id} order={order} page={page}/>
    ))

    return (
        <div className="orders-list">
            {orderNodes}
        </div>
    )
}