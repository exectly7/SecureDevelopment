import useMyOrders from "../../hooks/orders/useMyOrders.ts";
import {useSearchParams} from "react-router";
import PageSelector from "../../components/orders/PageSelector.tsx";
import OrdersList from "../../components/orders/OrdersList.tsx";

export default function MyOrdersPage() {
    const [searchParams] = useSearchParams();
    let page = Number(searchParams.get('page'));

    if (!page || page < 0 || Number.isSafeInteger(page)) {
        page = 0; // TODO: check, not sure
    }

    const state = useMyOrders(page);

    return (
        <div className="my-orders-page__wrapper">
            <h1 className="my-orders-page__caption">Мои заказы</h1>
            {state.status === "loading" && <p className="my-orders-page__loading-label">Загрузка...</p>}
            {state.status === "error" && <p className="my-orders-page__error-label">{state.message}</p>}

            {state.status === "success" &&
                (
                    <>
                        <OrdersList orders={state.orders}/>
                        <PageSelector page={page}/>
                    </>
                )
            }
        </div>
    )
}