import {type SubmitEvent, useState} from "react";
import {useNavigate} from "react-router";
import {parseOrderId} from "../../model/order.ts";

export default function OrderSearch({basePath}: {basePath: string}) {
    const [orderNumber, setOrderNumber] = useState("");
    const navigate = useNavigate();
    const id = parseOrderId(orderNumber.trim());

    function handleSearch(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault();
        if (id) navigate(`${basePath}/${id}`);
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
