import {useState} from "react";
import useAuthorizedRequest from "../fetch/useAuthorizedRequest.ts";
import HttpError, {getRequestErrorMessage} from "../../scripts/fetch/httpError.ts";

export default function useOrderAction(onConflict: () => void) {
    const authorizedRequest = useAuthorizedRequest();
    const [pending, setPending] = useState(false);
    const [error, setError] = useState("");

    async function submit<T>(request: (token: string) => Promise<T>) {
        if (pending) return;

        setPending(true);
        setError("");
        try {
            return await authorizedRequest(request);
        } catch (error) {
            if (error instanceof HttpError && [403, 404, 409].includes(error.status)) {
                onConflict();
                return;
            }

            const fallback = error instanceof HttpError && error.status === 400
                ? "Проверьте введённые данные"
                : "Не удалось выполнить запрос. Проверьте состояние заказа.";
            setError(getRequestErrorMessage(error, fallback));
        } finally {
            setPending(false);
        }
    }

    return {submit, pending, error};
}
