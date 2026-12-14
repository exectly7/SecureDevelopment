import {useSearchParams} from "react-router";
import useMyOrders from "../../hooks/orders/useMyOrders.ts";
import {getOrdersPage} from "../../model/order.ts";
import PageSelector from "../../components/orders/PageSelector.tsx";
import OrdersList from "../../components/orders/OrdersList.tsx";
import "./MyOrdersPage.css";

export default function MyOrdersPage() {
    const [searchParams] = useSearchParams();
    const page = getOrdersPage(searchParams);
    const state = useMyOrders(page);

    return (
        <div className="my-orders-page__wrapper">
            <h1 className="my-orders-page__caption">Мои заказы</h1>
            {state.status === "loading" && <p className="my-orders-page__loading-label">Загрузка...</p>}
            {state.status === "error" && <p className="my-orders-page__error-label">{state.message}</p>}
            {state.status === "success" && (
                <>
                    {state.data.length === 0
                        ? <p>{page === 0 ? "У вас пока нет заказов" : "На этой странице нет заказов"}</p>
                        : <OrdersList orders={state.data} page={page}/>}
                    <PageSelector page={page} count={state.data.length}/>
                </>
            )}
        </div>
    )
}
