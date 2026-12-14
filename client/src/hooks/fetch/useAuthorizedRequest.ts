import {useCallback} from "react";
import useAuth from "../auth/useAuth.ts";
import HttpError from "../../scripts/fetch/httpError.ts";

export default function useAuthorizedRequest() {
    const {getSession, refresh} = useAuth();

    return useCallback(async <T>(request: (token: string) => Promise<T>) => {
        const session = getSession();
        if (!session) throw new HttpError("Войдите в аккаунт", 401);

        try {
            return await request(session.token);
        } catch (error) {
            if (!(error instanceof HttpError) || error.status !== 401) throw error;

            const next = await refresh(session);
            return request(next.token);
        }
    }, [getSession, refresh]);
}
