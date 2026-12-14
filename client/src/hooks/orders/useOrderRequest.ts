import {useCallback, useEffect, useState} from "react";
import useAuth from "../auth/useAuth.ts";
import useAuthorizedRequest from "../fetch/useAuthorizedRequest.ts";
import HttpError, {getRequestErrorMessage} from "../../scripts/fetch/httpError.ts";

type OrderRequest<T> = (token: string, value: number, signal: AbortSignal) => Promise<T>;

type Result<T> = {
    load: (signal: AbortSignal) => Promise<T> | undefined;
} & (
    | {status: "success"; data: T}
    | {status: "error"; message: string}
);

export default function useOrderRequest<T>(request: OrderRequest<T>, value: number | null, fallback: string) {
    const userId = useAuth().session?.user.id;
    const authorizedRequest = useAuthorizedRequest();
    const load = useCallback((signal: AbortSignal) => {
        if (userId && value !== null) return authorizedRequest(token => request(token, value, signal));
    }, [request, userId, value, authorizedRequest]);
    const [revision, setRevision] = useState(0);
    const [result, setResult] = useState<Result<T> | null>(null);

    if (result && result.load !== load) setResult(null);

    useEffect(() => {
        const controller = new AbortController();
        const {signal} = controller;

        load(signal)
            ?.then((data) => {
                if (!signal.aborted) setResult({load, status: "success", data});
            })
            .catch((error: unknown) => {
                if (signal.aborted) return;

                let message = getRequestErrorMessage(error, fallback);
                if (error instanceof HttpError) {
                    if (error.status === 403) message = "Нет доступа к заказам";
                    if (error.status === 404) message = "Заказ не найден";
                }

                setResult({load, status: "error", message});
            });

        return () => controller.abort();
    }, [load, fallback, revision]);

    if (!userId) return {status: "error", message: "Войдите в аккаунт"} as const;
    if (value === null) return {status: "error", message: "Заказ не найден"} as const;
    if (result?.load !== load) return {status: "loading"} as const;

    if (result.status === "error") return result;

    function update(data: T) {
        setResult({load, status: "success", data});
    }

    function reload() {
        setResult(null);
        setRevision(previous => previous + 1);
    }

    return {...result, update, reload, refreshed: revision > 0};
}
