import {createContext, useContext} from "react";
import type {CurrentUser} from "../../model/user.ts";

export type Session = {
    token: string;
    user: CurrentUser;
    expiresAt: number;
}

type AuthState = {
    session: Session | null;
    getSession: () => Session | null;
    login: (session: Session) => void;
    logout: () => void;
    clearSession: () => void;
    refresh: (previous: Session) => Promise<Session>;
}

export const AuthContext = createContext<AuthState | null>(null);

export default function useAuth() {
    const auth = useContext(AuthContext);
    if (!auth) throw new Error("useAuth must be used inside AuthProvider");

    return auth;
}
