import {useCallback, useState} from "react";
import {Link, Navigate, useParams, useSearchParams} from "react-router";
import useAuth from "../../hooks/auth/useAuth.ts";
import useOrderAction from "../../hooks/orders/useOrderAction.ts";
import useOrderRequest from "../../hooks/orders/useOrderRequest.ts";
import {type EngineerQueue, getOrdersPage, parseOrderId} from "../../model/order.ts";
import {completeRepair, getQueue} from "../../scripts/orders/engineerOrders.ts";
import {getOrder} from "../../scripts/orders/getOrder.ts";
import OrderSearch from "../../components/orders/OrderSearch.tsx";
import OrdersList from "../../components/orders/OrdersList.tsx";
import PageSelector from "../../components/orders/PageSelector.tsx";
import OrderSummary from "../../components/orders/OrderSummary.tsx";
import ProposalForm from "../../components/orders/ProposalForm.tsx";
import "../StaffPage.css";
import "./MyOrdersPage.css";
import "./OrderDetailsPage.css";
import "./EngineerOrdersPage.css";

type EngineerOrdersProps = {
    queue: EngineerQueue;
}

export default function EngineerOrdersPage({queue}: EngineerOrdersProps) {
    const {session} = useAuth();
    const {orderId} = useParams();
    const [params] = useSearchParams();
    const page = getOrdersPage(params);

    if (!session) return <Navigate to="/login" replace/>;
    if (!session.user.roles.includes("ENGINEER")) return <Navigate to="/profile" replace/>;

    return (
        <div className="staff-page engineer-orders" key={session.user.id}>
            <h1>Ремонт</h1>
            {orderId ? (
                <>
                    <Link to={`/engineer/${queue}?page=${page}`}>← К списку заказов</Link>
                    <EngineerOrder key={orderId} id={parseOrderId(orderId)}/>
                </>
            ) : (
                <>
                    <OrderSearch basePath={`/engineer/${queue}`}/>
                    <nav className="intake-row">
                        <Link to="/engineer/diagnostics" aria-current={queue === "diagnostics" ? "page" : undefined}>
                            Диагностика
                        </Link>
                        <Link to="/engineer/repairs" aria-current={queue === "repairs" ? "page" : undefined}>
                            В ремонте
                        </Link>
                    </nav>
                    <QueueList queue={queue} page={page}/>
                </>
            )}
        </div>
    )
}

function QueueList({queue, page}: EngineerOrdersProps & {page: number}) {
    const load = useCallback((token: string, page: number, signal: AbortSignal) => {
        return getQueue(token, queue, page, signal);
    }, [queue]);
    const state = useOrderRequest(load, page, "Не удалось загрузить заказы");

    if (state.status === "loading") return <p>Загрузка...</p>;
    if (state.status === "error") return <p role="alert">{state.message}</p>;

    return (
        <>
            {!state.data.length && <p>На этой странице нет заказов</p>}
            <OrdersList orders={state.data} page={page} basePath={`/engineer/${queue}`}/>
            <PageSelector page={page} count={state.data.length}/>
        </>
    )
}

function EngineerOrder({id}: {id: number | null}) {
    const state = useOrderRequest(getOrder, id, "Не удалось загрузить заказ");
    const [editing, setEditing] = useState(false);
    const [message, setMessage] = useState("");

    function reload(message: string) {
        if (state.status !== "success") return;
        setEditing(false);
        setMessage(message);
        state.reload();
    }

    function handleConflict() {
        reload("Не удалось сохранить изменения. Проверьте состояние заказа.");
    }

    const {submit, pending, error} = useOrderAction(handleConflict);

    if (state.status === "loading") return <p>Загрузка...</p>;
    if (state.status === "error") return <p role="alert">{state.message}</p>;

    const {data: order, update} = state;
    const canEdit = !order.decision && (order.status === "DIAGNOSING" || order.status === "WAITING_FOR_CLIENT");

    async function handleComplete() {
        if (!window.confirm(`Завершить ремонт по заказу №${order.id}?`)) return;

        const updated = await submit(token => completeRepair(token, order.id));
        if (updated) update(updated);
    }

    return (
        <>
            {message && <p role="status">{message}</p>}
            <OrderSummary order={order} engineer/>
            {canEdit && !editing && (
                <button className="intake-primary" onClick={() => {
                    setMessage("");
                    setEditing(true);
                }}>
                    {order.proposal ? "Изменить предложение" : "Заполнить диагностику"}
                </button>
            )}
            {canEdit && editing && (
                <ProposalForm order={order} onConflict={handleConflict}
                              onPublished={() => reload("Предложение сохранено")}/>
            )}
            {order.status === "REPAIRING" && (
                <button className="intake-primary" disabled={pending} onClick={handleComplete}>Завершить ремонт</button>
            )}
            {error && <p role="alert">{error}</p>}
        </>
    )
}
