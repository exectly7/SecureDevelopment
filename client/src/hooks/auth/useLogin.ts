import {useContext, useState} from "react";
import HttpError from "../../scripts/fetch/httpError.ts";
import {login, type LoginData} from "../../scripts/auth/login.ts";
import type {FetchState} from "./fetchState.ts";
import {AuthContext, type AuthState} from "../../components/auth/AuthProvider.tsx";

export default function useLogin() {
    const [state, setState] = useState<FetchState>({status: 'idle'});
    const auth = useContext(AuthContext);

    const saveToken = parseAuth(auth);

    async function submit(data: LoginData) {
        setState({status: 'pending'});

        try {
            const {token} = await login(data);

            saveToken(token);

            setState({status: 'success'});
            return true;
        } catch (err) {
            let errorMessage = 'Непредвиденная ошибка, попробуйте снова';

            if (err instanceof HttpError) {
                switch (err.status) {
                    case 400:
                        errorMessage = "Проверьте почту и пароль";
                        break;
                    default:
                        break;
                }
            }

            setState({status: 'error', message: errorMessage});
        }
    }

    return {submit, state};
}

function parseAuth(auth: AuthState | null) {
    if (auth === null) {
        throw new Error("useLogin must be used inside AuthProvider");
    }

    return auth.login;
}