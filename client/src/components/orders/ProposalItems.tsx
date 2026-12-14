import {type Dispatch, type SetStateAction} from "react";
import type {CatalogItem, ProposalItem} from "../../model/order.ts";

type ProposalItemsProps = {
    title: string;
    catalog: CatalogItem[];
    items: ProposalItem[];
    setItems: Dispatch<SetStateAction<ProposalItem[]>>;
}

export default function ProposalItems({title, catalog, items, setItems}: ProposalItemsProps) {
    const available = catalog.filter(item => !items.some(selected => selected.id === item.id));

    function addItem(id: number) {
        const item = available.find(item => item.id === id);
        if (item) setItems([...items, {...item, quantity: 1}]);
    }

    function changeQuantity(id: number, quantity: number) {
        setItems(items.map(item => item.id === id ? {...item, quantity} : item));
    }

    return (
        <div className="proposal-items">
            <h2>{title}</h2>
            {items.map(item => (
                <div className="intake-row" key={item.id}>
                    <p>
                        {item.description} · {item.price} ₽
                        {!catalog.some(entry => entry.id === item.id) &&
                            <span role="alert"> Удалите позицию, её больше нет в каталоге.</span>}
                    </p>
                    <input type="number" min={1} max={2147483647} required
                           aria-label={`Количество: ${item.description}`} value={item.quantity || ""}
                           onChange={event => changeQuantity(item.id, Number(event.target.value))}/>
                    <button type="button" onClick={() => setItems(items.filter(row => row.id !== item.id))}>
                        Удалить
                    </button>
                </div>
            ))}
            {available.length > 0 && (
                <select aria-label={title} value="" onChange={event => addItem(Number(event.target.value))}>
                    <option value="" disabled>Добавить позицию</option>
                    {available.map(item => (
                        <option key={item.id} value={item.id}>{item.description} · {item.price} ₽</option>
                    ))}
                </select>
            )}
            {!catalog.length && <p>Каталог пуст</p>}
        </div>
    )
}
