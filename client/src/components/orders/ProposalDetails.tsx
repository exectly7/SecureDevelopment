import type {ProposalItem, RepairProposal} from "../../model/order.ts";

const currency = new Intl.NumberFormat("ru-RU", {style: "currency", currency: "RUB", maximumFractionDigits: 0});

function ProposalTable({title, items}: {title: string, items: ProposalItem[]}) {
    if (!items.length) return null;

    return (
        <table className="proposal-table">
            <thead>
                <tr>
                    <th>{title}</th>
                    <th>Цена</th>
                    <th>Количество</th>
                    <th>Сумма</th>
                </tr>
            </thead>
            <tbody>
                {items.map(item => (
                    <tr key={item.id}>
                        <td>{item.description}</td>
                        <td>{currency.format(item.price)}</td>
                        <td>{item.quantity}</td>
                        <td>{currency.format(item.price * item.quantity)}</td>
                    </tr>
                ))}
            </tbody>
        </table>
    )
}

const days = new Intl.NumberFormat("ru-RU", {style: "unit", unit: "day", unitDisplay: "long"});

export default function ProposalDetails({proposal}: {proposal: RepairProposal}) {
    return (
        <>
            <h2>Результаты диагностики</h2>
            <p>{proposal.diagnosis}</p>
            <ProposalTable title="Работы" items={proposal.repairWorks}/>
            <ProposalTable title="Комплектующие" items={proposal.components}/>
            <p className="proposal-total">Итого {currency.format(proposal.totalPrice)}</p>
            {proposal.estimatedDays && <p>Срок ремонта — {days.format(proposal.estimatedDays)}</p>}
        </>
    )
}
