import {useState} from "react";
import {Link, Navigate, useNavigate, useParams, useSearchParams} from "react-router";
import QueueList from "../../components/orders/QueueList.tsx";
import OrderPhotos from "../../components/orders/OrderPhotos.tsx";
import OrderSearch from "../../components/orders/OrderSearch.tsx";
import ClientPicker from "../../components/orders/ClientPicker.tsx";
import EditOrder from "../../components/orders/EditOrder.tsx";
import IntakeForm from "../../components/orders/IntakeForm.tsx";
import useAuth from "../../hooks/auth/useAuth.ts";
import useOrderAction from "../../hooks/orders/useOrderAction.ts";
import useOrderRequest from "../../hooks/orders/useOrderRequest.ts";
import {getOrdersPage, type OrderIntake, parseOrderId, type RepairClient} from "../../model/order.ts";
import {createOrder} from "../../scripts/orders/adminOrders.ts";
import {getOrder} from "../../scripts/orders/getOrder.ts";
import "../StaffPage.css";

export default function AdminOrdersPage() {
    const {session} = useAuth();
    const {orderId} = useParams();
    const [params] = useSearchParams();
    const page = getOrdersPage(params);

    if (!session) return <Navigate to="/login" replace/>;
    if (!session.user.roles.includes("ADMIN")) return <Navigate to="/profile" replace/>;

    return (
        <div className="staff-page" key={session.user.id}>
            <h1>Приёмка</h1>
            {orderId ? (
                <>
                    <Link to={`/admin/orders?page=${page}`}>← К приёмке</Link>
                    <ExistingOrder key={orderId} id={parseOrderId(orderId)}/>
                </>
            ) : (
                <>
                    <OrderSearch basePath="/admin/orders"/>
                    <NewOrder/>
                    <h2>Заказы на диагностике</h2>
                    <QueueList queue="intake" page={page}/>
                </>
            )}
        </div>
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
            <OrderPhotos order={state.data.id} editable/>
        </>
    )
}
