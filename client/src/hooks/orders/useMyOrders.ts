import type {Order} from "../../model/order.ts";
import {useContext, useEffect, useState} from "react";
import {AuthContext} from "../../components/auth/AuthProvider.tsx";
import {getMyOrders} from "../../scripts/orders/getMyOrders.ts";
import HttpError from "../../scripts/fetch/httpError.ts";

// TODO: create generic class for that and think about sovmestimost with fetchState
type OrdersState =
    | {status: "loading"}
    | {status: "success"; orders: Order[]}
    | {status: "error"; message: string};

// TODO: refactor somehow??
export default function useMyOrders(page = 0) {
    const token = useContext(AuthContext)?.token ?? null;
    const [state, setState] = useState<OrdersState>({status: "loading"});

    useEffect(() => {
        let ignore = false;
        setState({status: "loading"});

        getMyOrders(token, page)
            .then((orders) => {
                if (!ignore) setState({status: "success", orders});
            })
            .catch((error: unknown) => {
                if (ignore) return;

                const message = error instanceof HttpError && error.status === 401
                    ? "Войдите в аккаунт"
                    : "Не удалось загрузить заявки";

                setState({status: "error", message});
            });

        return () => {
            ignore = true;
        };
    }, [token, page]);

    return state;
}
