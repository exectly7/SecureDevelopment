import {useCallback} from "react";
import type {EngineerQueue} from "../../model/order.ts";
import {getQueue} from "../../scripts/orders/engineerOrders.ts";
import useOrderRequest from "../../hooks/orders/useOrderRequest.ts";
import OrdersList from "./OrdersList.tsx";
import PageSelector from "./PageSelector.tsx";

export default function QueueList({queue, page}: {queue: EngineerQueue | "intake", page: number}) {
    const load = useCallback((token: string, page: number, signal: AbortSignal) => {
        return getQueue(token, queue, page, signal);
    }, [queue]);
    const state = useOrderRequest(load, page, "Не удалось загрузить заказы");

    if (state.status === "loading") return <p>Загрузка...</p>;
    if (state.status === "error") return <p role="alert">{state.message}</p>;

    return (
        <>
            {!state.data.length && <p>На этой странице нет заказов</p>}
            <OrdersList orders={state.data} page={page} basePath={queue === "intake" ? "/admin/orders" : `/engineer/${queue}`}/>
            <PageSelector page={page} count={state.data.length}/>
        </>
    )
}
