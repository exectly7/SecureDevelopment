import {Link, useParams, useSearchParams} from "react-router";
import {getOrdersPage, parseOrderId} from "../../model/order.ts";
import {getOrder} from "../../scripts/orders/getOrder.ts";
import useOrderRequest from "../../hooks/orders/useOrderRequest.ts";
import useAuth from "../../hooks/auth/useAuth.ts";
import OrderActions from "../../components/orders/OrderActions.tsx";
import OrderSummary from "../../components/orders/OrderSummary.tsx";
import "./MyOrdersPage.css";
import "./OrderDetailsPage.css";

export default function OrderDetailsPage() {
    const {orderId = ""} = useParams();
    const [searchParams] = useSearchParams();
    const page = getOrdersPage(searchParams);
    const user = useAuth().session?.user;
    const state = useOrderRequest(getOrder, parseOrderId(orderId), "Не удалось загрузить заказ");
    const isOwner = state.status === "success" && user?.roles.includes("CLIENT") && user.id === state.data.clientId;

    return (
        <div className="order-details-page__wrapper">
            <Link to={`/orders?page=${page}`}>← Мои заказы</Link>
            {state.status === "loading" && <p>Загрузка...</p>}
            {state.status === "error" && <p className="order-details-page__error-label">{state.message}</p>}
            {state.status === "success" && (
                <>
                    {state.refreshed && <p role="status">Заказ изменился. Проверьте обновлённые данные.</p>}
                    <OrderSummary order={state.data}/>
                    {isOwner && <OrderActions order={state.data} onChange={state.update} onConflict={state.reload}/>}
                </>
            )}
        </div>
    )
}
