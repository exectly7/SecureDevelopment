import {useCallback, useContext} from "react";
import {AuthContext, type AuthState} from "../../components/auth/AuthProvider.tsx";
import HttpError from "../../scripts/fetch/httpError.ts";
import {sendAuthorizedRequest} from "../../scripts/fetch/authorizedRequest.ts";

export default function useAuthorizedRequest() {
    const auth = useContext(AuthContext);
    const token = parseAuth(auth);

    return useCallback(async (url: string, init: RequestInit) => {
        if (!token) {
            return Promise.reject(new HttpError("Войдите в аккаунт", 401));
        }

        return sendAuthorizedRequest(url, token, init);
    }, [token]);
}

function parseAuth(auth: AuthState | null) {
    if (auth === null) {
        throw new Error("useLogin must be used inside AuthProvider");
    }

    return auth.token;
}