import {Link, useParams, useSearchParams} from "react-router";
import {getOrdersPage, maxOrderId, repairStatusLabels} from "../../model/order.ts";
import {getOrder} from "../../scripts/orders/getOrder.ts";
import useOrderRequest from "../../hooks/orders/useOrderRequest.ts";
import "./MyOrdersPage.css";
import "./OrderDetailsPage.css";

export default function OrderDetailsPage() {
    const {orderId = ""} = useParams();
    const [searchParams] = useSearchParams();
    const page = getOrdersPage(searchParams);
    const id = /^[1-9][0-9]*$/.test(orderId) && Number(orderId) <= maxOrderId ? Number(orderId) : null;
    const state = useOrderRequest(getOrder, id, "Не удалось загрузить заказ");

    return (
        <div className="order-details-page__wrapper">
            <Link to={`/orders?page=${page}`}>← Мои заказы</Link>
            {state.status === "loading" && <p>Загрузка...</p>}
            {state.status === "error" && <p className="order-details-page__error-label">{state.message}</p>}
            {state.status === "success" && (
                <>
                    <h1>Заказ №{state.data.id} · {state.data.model}</h1>
                    <time dateTime={state.data.createdAt}>
                        {new Date(state.data.createdAt).toLocaleString("ru-RU")}
                    </time>
                    <p>{repairStatusLabels[state.data.status]}</p>
                    <h2>Описание проблемы</h2>
                    <p>{state.data.description}</p>
                </>
            )}
        </div>
    )
}
