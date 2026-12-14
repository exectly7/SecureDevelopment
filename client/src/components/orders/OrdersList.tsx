import type {Order} from "../../model/order.ts";
import "./OrdersList.css";
import OrderListItem from "./OrderListItem.tsx";

type OrdersListProps = {
    orders: Order[];
    page: number;
    basePath?: string;
}

export default function OrdersList({orders, page, basePath}: OrdersListProps) {
    const orderNodes = orders.map((order) => (
        <OrderListItem key={order.id} order={order} page={page} basePath={basePath}/>
    ))

    return (
        <div className="orders-list">
            {orderNodes}
        </div>
    )
}