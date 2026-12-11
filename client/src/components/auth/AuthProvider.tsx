import {createContext, type ReactNode, useState} from "react";

export type AuthState = {
    token: string | null;
    login: (token: string) => void;
    logout: () => void;
}

export const AuthContext = createContext<AuthState | null>(null);

export default function AuthProvider({children}: {children: ReactNode}) {
    const [token, setToken] = useState<string | null>(null);

    function handleLogin(token: string) {
        setToken(token);
    }

    function handleLogout() {
        setToken(null);
    }

    return (
        <AuthContext value={{token: token, login: handleLogin, logout: handleLogout}}>
            {children}
        </AuthContext>
    )
}