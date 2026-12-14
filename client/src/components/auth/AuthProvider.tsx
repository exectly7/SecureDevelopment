import {type ReactNode, useCallback, useEffect, useRef, useState} from "react";
import {AuthContext, type Session} from "../../hooks/auth/useAuth.ts";
import {getCurrentUser} from "../../scripts/auth/getCurrentUser.ts";
import {logout, refreshSession, withSessionLock} from "../../scripts/auth/session.ts";
import HttpError from "../../scripts/fetch/httpError.ts";

export default function AuthProvider({children}: {children: ReactNode}) {
    const [session, setSession] = useState<Session | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const current = useRef<Session | null>(null);
    const pending = useRef<Promise<Session> | null>(null);

    const getSession = useCallback(() => current.current, []);

    const saveSession = useCallback((next: Session | null) => {
        current.current = next;
        setSession(next);
        setError("");
    }, []);

    const refresh = useCallback((previous: Session | null) => {
        if (previous !== current.current) {
            if (current.current && previous?.user.id === current.current.user.id) {
                return Promise.resolve(current.current);
            }
            return Promise.reject(new HttpError("Сессия завершена", 401));
        }
        if (pending.current) return pending.current;

        pending.current = withSessionLock(async () => {
            const {token, expiresIn} = await refreshSession();
            const user = await getCurrentUser(token);
            if (!user.emailVerified || (previous && user.id !== previous.user.id)) {
                throw new HttpError("Сессия завершена", 401);
            }

            const next = {token, user, expiresAt: Date.now() + expiresIn * 1000};
            if (current.current !== previous) throw new HttpError("Сессия завершена", 401);
            saveSession(next);
            return next;
        }).catch((error: unknown) => {
            if (error instanceof HttpError && error.status === 401) {
                if (current.current === previous) saveSession(null);
            } else if (current.current === previous) {
                saveSession(null);
                setError("Не удалось восстановить сессию");
            }
            throw error;
        }).finally(() => {
            pending.current = null;
            setLoading(false);
        });

        return pending.current;
    }, [saveSession]);

    useEffect(() => {
        refresh(null).catch(() => {});
    }, [refresh]);

    useEffect(() => {
        if (!session) return;

        const timer = setTimeout(() => {
            refresh(session).catch(() => {});
        }, session.expiresAt - Date.now());
        return () => clearTimeout(timer);
    }, [session, refresh]);

    useEffect(() => {
        if (!session) return;

        async function checkRoles() {
            if (!session || pending.current) return;
            try {
                const user = await getCurrentUser(session.token);
                if (current.current !== session || pending.current) return;
                const roles = session.user.roles;
                if (user.roles.length !== roles.length || user.roles.some(role => !roles.includes(role))) {
                    saveSession({...session, user});
                }
            } catch (error) {
                if (error instanceof HttpError && error.status === 401) {
                    await refresh(session).catch(() => {});
                }
            }
        }

        window.addEventListener("focus", checkRoles);
        return () => window.removeEventListener("focus", checkRoles);
    }, [session, refresh, saveSession]);

    function clearSession() {
        saveSession(null);
    }

    async function handleLogout() {
        try {
            await withSessionLock(logout);
            saveSession(null);
        } catch {
            setError("Не удалось выйти. Попробуйте ещё раз.");
        }
    }

    if (loading) return <p>Загрузка...</p>;

    const auth = {session, getSession, login: saveSession, logout: handleLogout, refresh, clearSession};

    return (
        <AuthContext value={auth}>
            {error && <p role="alert">{error}</p>}
            {children}
        </AuthContext>
    )
}
