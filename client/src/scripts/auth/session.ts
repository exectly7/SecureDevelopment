import {sendUnauthorizedRequest} from "../fetch/unauthorizedRequest.ts";
import type {LoginResponse} from "./login.ts";

const headers = {"X-Requested-With": "XMLHttpRequest"};

// Вкладки одного сайта используют общую cookie. Обновляем её по очереди.
export function withSessionLock<T>(request: () => Promise<T>): Promise<T> {
    return navigator.locks.request("auth-session", request);
}

export async function refreshSession() {
    const response = await sendUnauthorizedRequest("/api/auth/refresh", {headers});
    return await response.json() as LoginResponse;
}

export async function logout() {
    await sendUnauthorizedRequest("/api/auth/logout", {headers});
}
