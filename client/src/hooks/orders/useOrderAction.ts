import {useState} from "react";
import useAuthorizedRequest from "../fetch/useAuthorizedRequest.ts";
import HttpError, {getRequestErrorMessage} from "../../scripts/fetch/httpError.ts";

export default function useOrderAction(onConflict?: () => void) {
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
            if (onConflict && error instanceof HttpError && [403, 404, 409].includes(error.status)) {
                onConflict();
                return;
            }

            let message = "Не удалось выполнить запрос. Проверьте состояние заказа.";
            if (error instanceof HttpError) {
                if (error.status === 400) message = "Проверьте введённые данные";
                if (error.status === 403) message = "Нет доступа к этой операции";
                if (error.status === 404) message = "Клиент не найден. Выберите клиента заново.";
            }
            setError(getRequestErrorMessage(error, message));
        } finally {
            setPending(false);
        }
    }

    return {submit, pending, error};
}
