import type {OrderDetails, RepairDecision} from "../../model/order.ts";
import {cancelOrder, decideRepair} from "../../scripts/orders/orderActions.ts";
import useOrderAction from "../../hooks/orders/useOrderAction.ts";

type OrderActionsProps = {
    order: OrderDetails;
    onChange: (order: OrderDetails) => void;
    onConflict: () => void;
}

export default function OrderActions({order, onChange, onConflict}: OrderActionsProps) {
    const {submit, pending, error} = useOrderAction(onConflict);
    const {id, status, proposal, proposalVersion} = order;

    async function handleCancel() {
        if (!window.confirm(`Отменить заказ #${id}?`)) return;

        const updated = await submit(token => cancelOrder(token, id));
        if (updated) onChange(updated);
    }

    async function handleDecision(decision: RepairDecision) {
        if (proposalVersion === null) return;

        const question = decision === "ACCEPT" ? "Согласиться на ремонт" : "Отказаться от ремонта";
        if (!window.confirm(`${question} по заказу #${id}?`)) return;

        const updated = await submit(token => decideRepair(token, id, decision, proposalVersion));
        if (updated) onChange(updated);
    }

    if (order.decision || (status !== "DIAGNOSING" && status !== "WAITING_FOR_CLIENT")) return null;

    if (status === "WAITING_FOR_CLIENT" && (!proposal?.diagnosis?.trim() || !proposal.estimatedDays || !proposalVersion)) {
        return <p>Инженер уточняет условия ремонта.</p>;
    }

    return (
        <>
            <div className="order-actions">
                {status === "DIAGNOSING" ? (
                    <button disabled={pending} onClick={handleCancel}>Отменить заказ</button>
                ) : (
                    <>
                        <button className="order-actions__primary" disabled={pending}
                                onClick={() => handleDecision("ACCEPT")}>Согласиться на ремонт</button>
                        <button disabled={pending} onClick={() => handleDecision("DECLINE")}>Отказаться от ремонта</button>
                    </>
                )}
            </div>
            {error && <p role="alert" className="order-details-page__error-label">{error}</p>}
        </>
    )
}
