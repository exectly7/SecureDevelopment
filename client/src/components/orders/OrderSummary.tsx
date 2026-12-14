import {type OrderDetails, repairStatusLabels} from "../../model/order.ts";
import OrderPhotos from "./OrderPhotos.tsx";
import ProposalDetails from "./ProposalDetails.tsx";

export default function OrderSummary({order, engineer = false}: {order: OrderDetails, engineer?: boolean}) {
    const waiting = engineer && order.status === "WAITING_FOR_CLIENT";

    return (
        <>
            <h1>Заказ №{order.id} · {order.model}</h1>
            <time dateTime={order.createdAt}>{new Date(order.createdAt).toLocaleString("ru-RU")}</time>
            <p>{waiting ? "Ожидает решения клиента" : repairStatusLabels[order.status]}</p>
            <h2>Описание проблемы</h2>
            <p>{order.description}</p>
            <OrderPhotos key={order.id} order={order.id}/>
            {order.proposal && <ProposalDetails proposal={order.proposal}/>}
            {order.decision === "ACCEPT" && <p>Ремонт согласован</p>}
            {order.decision === "DECLINE" && <p>{engineer ? "Клиент отказался от ремонта" : "Вы отказались от ремонта"}</p>}
        </>
    )
}
