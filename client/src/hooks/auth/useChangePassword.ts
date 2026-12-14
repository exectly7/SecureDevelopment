import useAuth from "./useAuth.ts";
import {useState} from "react";
import useAuthorizedRequest from "../fetch/useAuthorizedRequest.ts";
import {changePassword, type ChangePasswordData} from "../../scripts/auth/changePassword.ts";
import HttpError from "../../scripts/fetch/httpError.ts";
import type {FetchState} from "./fetchState.ts";

export default function useChangePassword() {
    const [state, setState] = useState<FetchState>({status: 'idle'});
    const {clearSession} = useAuth();
    const authorizedRequest = useAuthorizedRequest();

    async function submit(data: ChangePasswordData) {
        setState({status: 'pending'});

        try {
            await authorizedRequest(token => changePassword(token, data));
            clearSession();
            return true;
        } catch (error) {
            let message = "Не удалось изменить пароль";
            if (error instanceof HttpError) {
                if (error.status === 400) message = "Проверьте требования к паролю";
                if (error.status === 403) message = "Проверьте текущий пароль";
            }
            setState({status: 'error', message});
        }
    }

    return {submit, state};
}
