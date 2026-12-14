import {useEffect, useRef, useState} from "react";
import HttpError from "../../scripts/fetch/httpError.ts";
import {login, type LoginData} from "../../scripts/auth/login.ts";
import {getCurrentUser} from "../../scripts/auth/getCurrentUser.ts";
import type {FetchState} from "./fetchState.ts";
import {withSessionLock} from "../../scripts/auth/session.ts";
import useAuth from "./useAuth.ts";

export default function useLogin() {
    const [state, setState] = useState<FetchState>({status: 'idle'});
    const pending = useRef<AbortController | null>(null);
    const auth = useAuth();

    useEffect(() => {
        return () => pending.current?.abort();
    }, []);

    async function submit(data: LoginData) {
        if (pending.current) return;

        const controller = new AbortController();
        pending.current = controller;
        setState({status: 'pending'});

        try {
            const {token, expiresIn} = await withSessionLock(() => login(data, controller.signal));
            const expiresAt = Date.now() + expiresIn * 1000;
            const user = await getCurrentUser(token, controller.signal);
            if (controller.signal.aborted) return;

            if (!user.emailVerified) {
                setState({status: 'idle'});
                return "verify";
            }

            auth.login({token, user, expiresAt});
            setState({status: 'success'});
            return "success";
        } catch (error) {
            if (controller.signal.aborted) return;

            if (error instanceof HttpError && error.status === 403) {
                setState({status: 'idle'});
                return "verify";
            }

            if (error instanceof HttpError && error.status === 429) {
                setState({status: "error", message: "Слишком много попыток. Попробуйте позже."});
                return;
            }

            const message = error instanceof HttpError && [400, 401].includes(error.status)
                ? "Проверьте почту и пароль"
                : "Не удалось войти в аккаунт";
            setState({status: 'error', message});
        } finally {
            pending.current = null;
        }
    }

    return {submit, state};
}
