import {type SubmitEvent, useState} from "react";
import type {CatalogItem, OrderDetails, ProposalItem} from "../../model/order.ts";
import {getCatalogs, publishProposal} from "../../scripts/orders/engineerOrders.ts";
import useOrderAction from "../../hooks/orders/useOrderAction.ts";
import useOrderRequest from "../../hooks/orders/useOrderRequest.ts";
import ProposalItems from "./ProposalItems.tsx";

type ProposalFormProps = {
    order: OrderDetails;
    onPublished: () => void;
    onConflict: () => void;
}

type Catalogs = {
    works: CatalogItem[];
    components: CatalogItem[];
}

function loadCatalogs(token: string, _orderId: number, signal: AbortSignal) {
    return getCatalogs(token, signal);
}

export default function ProposalForm(props: ProposalFormProps) {
    const state = useOrderRequest(loadCatalogs, props.order.id, "Не удалось загрузить каталоги");

    if (state.status === "loading") return <p>Загрузка каталогов...</p>;
    if (state.status === "error") return <p role="alert">{state.message}</p>;

    return <ProposalEditor {...props} catalogs={state.data}/>;
}

function currentPrices(items: ProposalItem[] = [], catalog: CatalogItem[]) {
    return items.map(item => {
        const current = catalog.find(entry => entry.id === item.id);
        return current ? {...current, quantity: item.quantity} : item;
    });
}

function toPosition({id, quantity}: ProposalItem) {
    return {id, quantity};
}

function ProposalEditor({order, catalogs, onPublished, onConflict}: ProposalFormProps & {catalogs: Catalogs}) {
    const {proposal} = order;
    const [diagnosis, setDiagnosis] = useState(proposal?.diagnosis ?? "");
    const [days, setDays] = useState(String(proposal?.estimatedDays ?? ""));
    const [price, setPrice] = useState(String(proposal?.totalPrice ?? ""));
    const [works, setWorks] = useState(() => currentPrices(proposal?.repairWorks, catalogs.works));
    const [components, setComponents] = useState(() => currentPrices(proposal?.components, catalogs.components));
    const {submit, pending, error} = useOrderAction(onConflict);

    const items = [...works, ...components];
    const minimum = items.reduce((sum, item) => sum + item.price * item.quantity, 0);
    const totalPrice = price === "" ? minimum : Number(price);
    const validPrice = Number.isSafeInteger(totalPrice) && totalPrice >= minimum;
    const missingItem = works.some(work => !catalogs.works.some(item => item.id === work.id))
        || components.some(part => !catalogs.components.some(item => item.id === part.id));
    const canSubmit = diagnosis.trim().length > 0 && validPrice && !missingItem && !pending;

    async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault();
        if (!canSubmit) return;

        const data = {
            diagnosis: diagnosis.trim(),
            estimatedDays: Number(days),
            totalPrice,
            repairWorks: works.map(toPosition),
            components: components.map(toPosition),
        };
        const published = await submit(token => publishProposal(token, order.id, data));
        if (published) onPublished();
    }

    return (
        <form onSubmit={handleSubmit}>
            <fieldset className="intake-form" disabled={pending}>
                <label htmlFor="diagnosis">Результаты диагностики</label>
                <textarea id="diagnosis" rows={3} maxLength={2000} required value={diagnosis}
                          onChange={event => setDiagnosis(event.target.value)}/>
                <ProposalItems title="Работы" catalog={catalogs.works} items={works} setItems={setWorks}/>
                <ProposalItems title="Комплектующие" catalog={catalogs.components}
                               items={components} setItems={setComponents}/>
                <label htmlFor="days">Срок ремонта в днях</label>
                <input type="number" id="days" required min={1} max={2147483647}
                       value={days} onChange={event => setDays(event.target.value)}/>
                <label htmlFor="price">Итоговая стоимость, ₽</label>
                <input type="number" id="price" min={minimum} placeholder={String(minimum)}
                       value={price} onChange={event => setPrice(event.target.value)}/>
                <p>Сумма работ и комплектующих — {minimum} ₽</p>
                {!validPrice && <p role="alert">Проверьте итоговую стоимость и количество позиций.</p>}
                {error && <p role="alert">{error}</p>}
                <button className="intake-primary" disabled={!canSubmit}>
                    {proposal ? "Обновить предложение" : "Отправить предложение"}
                </button>
            </fieldset>
        </form>
    )
}
