import {type SubmitEvent, useState} from "react";
import {Link, Navigate, useNavigate, useParams} from "react-router";
import ClientPicker from "../../components/orders/ClientPicker.tsx";
import EditOrder from "../../components/orders/EditOrder.tsx";
import IntakeForm from "../../components/orders/IntakeForm.tsx";
import useAuth from "../../hooks/auth/useAuth.ts";
import useOrderAction from "../../hooks/orders/useOrderAction.ts";
import useOrderRequest from "../../hooks/orders/useOrderRequest.ts";
import {type OrderIntake, parseOrderId, type RepairClient} from "../../model/order.ts";
import {createOrder} from "../../scripts/orders/adminOrders.ts";
import {getOrder} from "../../scripts/orders/getOrder.ts";
import "./AdminOrdersPage.css";

export default function AdminOrdersPage() {
    const {session} = useAuth();
    const {orderId} = useParams();

    if (!session) return <Navigate to="/login" replace/>;
    if (!session.user.roles.includes("ADMIN")) return <Navigate to="/profile" replace/>;

    return (
        <div className="admin-orders" key={session.user.id}>
            <h1>Приёмка</h1>
            {orderId ? (
                <>
                    <Link to="/admin/orders">← К приёмке</Link>
                    <ExistingOrder key={orderId} id={parseOrderId(orderId)}/>
                </>
            ) : (
                <>
                    <OrderSearch/>
                    <NewOrder/>
                </>
            )}
        </div>
    )
}

function OrderSearch() {
    const [orderNumber, setOrderNumber] = useState("");
    const navigate = useNavigate();
    const id = parseOrderId(orderNumber.trim());

    function handleSearch(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault();
        if (id) navigate(`/admin/orders/${id}`);
    }

    return (
        <form onSubmit={handleSearch}>
            <label htmlFor="order-number">Номер заказа</label>
            <div className="intake-row">
                <input id="order-number" inputMode="numeric" value={orderNumber}
                       onChange={event => setOrderNumber(event.target.value)}/>
                <button disabled={!id}>Открыть заказ</button>
            </div>
        </form>
    )
}

function NewOrder() {
    const [client, setClient] = useState<RepairClient | null>(null);
    const {submit, pending, error} = useOrderAction();
    const navigate = useNavigate();

    async function handleCreate(intake: OrderIntake) {
        if (!client) return;

        const order = await submit(token => createOrder(token, client.id, intake));
        if (order) navigate(`/admin/orders/${order.id}`);
    }

    return (
        <>
            <h2>Новый заказ</h2>
            {client ? (
                <div className="intake-row">
                    <p>{client.email} · №{client.id}</p>
                    <button disabled={pending} onClick={() => setClient(null)}>Выбрать другого</button>
                </div>
            ) : (
                <ClientPicker onSelect={setClient}/>
            )}
            {client && <IntakeForm pending={pending} onSave={handleCreate}/>}
            {error && <p role="alert">{error}</p>}
        </>
    )
}

function ExistingOrder({id}: {id: number | null}) {
    const state = useOrderRequest(getOrder, id, "Не удалось загрузить заказ");

    if (state.status === "loading") return <p>Загрузка...</p>;
    if (state.status === "error") return <p role="alert">{state.message}</p>;
    if (state.data.status !== "DIAGNOSING") return <p>Приёмка завершена. Изменения недоступны.</p>;

    return (
        <>
            {state.refreshed && <p role="alert">Изменения не сохранены. Проверьте данные заказа и клиента.</p>}
            <EditOrder order={state.data} onConflict={state.reload}/>
        </>
    )
}
