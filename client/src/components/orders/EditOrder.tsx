import {useState} from "react";
import type {Order, OrderIntake, RepairClient} from "../../model/order.ts";
import {changeClient, updateIntake} from "../../scripts/orders/adminOrders.ts";
import useOrderAction from "../../hooks/orders/useOrderAction.ts";
import ClientPicker from "./ClientPicker.tsx";
import IntakeForm from "./IntakeForm.tsx";

type EditOrderProps = {
    order: Order;
    onConflict: () => void;
}

export default function EditOrder({order, onConflict}: EditOrderProps) {
    const [saved, setSaved] = useState(order);
    const [selecting, setSelecting] = useState(false);
    const [message, setMessage] = useState("");
    const {submit, pending, error} = useOrderAction(onConflict);

    function toggleClientPicker() {
        setMessage("");
        setSelecting(!selecting);
    }

    async function handleSave(intake: OrderIntake) {
        setMessage("");
        const updated = await submit(token => updateIntake(token, saved.id, intake));
        if (updated) {
            setSaved(updated);
            setMessage("Данные приёмки сохранены");
        }
    }

    async function handleClient(client: RepairClient) {
        if (!window.confirm(`Передать заказ #${saved.id} клиенту ${client.email}?`)) return;

        setMessage("");
        const updated = await submit(token => changeClient(token, saved.id, client.id));
        if (updated) {
            setSaved(updated);
            setSelecting(false);
            setMessage("Владелец заказа изменён");
        }
    }

    return (
        <>
            <h2>Заказ #{saved.id}</h2>
            <div className="intake-row">
                <p>Клиент [{saved.clientId}]</p>
                <button disabled={pending} onClick={toggleClientPicker}>
                    {selecting ? "Отменить выбор" : "Сменить владельца"}
                </button>
            </div>
            {selecting && (
                <fieldset disabled={pending}>
                    <ClientPicker currentId={saved.clientId} onSelect={handleClient}/>
                </fieldset>
            )}
            <IntakeForm initial={saved} pending={pending || selecting} onSave={handleSave}/>
            {message && <p role="status">{message}</p>}
            {error && <p role="alert">{error}</p>}
        </>
    )
}
