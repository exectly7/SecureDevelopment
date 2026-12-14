import {type SubmitEvent, useCallback, useState} from "react";
import useOrderRequest from "../../hooks/orders/useOrderRequest.ts";
import {getClients} from "../../scripts/orders/adminOrders.ts";
import {maxOrdersPage, ordersPageSize, type RepairClient} from "../../model/order.ts";

type ClientPickerProps = {
    onSelect: (client: RepairClient) => void;
    currentId?: number;
}

export default function ClientPicker({onSelect, currentId}: ClientPickerProps) {
    const [email, setEmail] = useState("");
    const [query, setQuery] = useState<string | null>(null);

    function handleSearch(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault();
        setQuery(email.trim());
    }

    function handleEmailChange(value: string) {
        setEmail(value);
        setQuery(null);
    }

    function showAll() {
        setEmail("");
        setQuery("");
    }

    return (
        <div className="client-picker">
            <form onSubmit={handleSearch}>
                <label htmlFor="client-email">Электронная почта клиента</label>
                <div className="intake-row">
                    <input id="client-email" type="email" maxLength={320} value={email} required
                           onChange={event => handleEmailChange(event.target.value)}/>
                    <button>Найти</button>
                    <button type="button" onClick={showAll}>Все клиенты</button>
                </div>
            </form>
            {query !== null && <ClientList key={query} email={query} onSelect={onSelect} currentId={currentId}/>}
        </div>
    )
}

function ClientList({email, onSelect, currentId}: ClientPickerProps & {email: string}) {
    const [page, setPage] = useState(0);
    const loadClients = useCallback((token: string, page: number, signal: AbortSignal) => {
        return getClients(token, email, page, signal);
    }, [email]);
    const state = useOrderRequest(loadClients, page, "Не удалось загрузить клиентов");

    if (state.status === "loading") return <p>Загрузка...</p>;
    if (state.status === "error") return <p role="alert">{state.message}</p>;

    const hasNext = state.data.length === ordersPageSize && page < maxOrdersPage;

    return (
        <>
            {state.data.length === 0 && <p>Клиенты не найдены</p>}
            {state.data.map(client => (
                <button key={client.id} disabled={currentId === client.id} onClick={() => onSelect(client)}>
                    {client.email} · №{client.id}
                </button>
            ))}
            {(page > 0 || hasNext) && (
                <div className="intake-row">
                    <button disabled={!page} onClick={() => setPage(page - 1)}>Назад</button>
                    <span>Страница {page + 1}</span>
                    <button disabled={!hasNext} onClick={() => setPage(page + 1)}>Далее</button>
                </div>
            )}
        </>
    )
}
