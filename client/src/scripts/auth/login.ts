import {sendUnauthorizedRequest} from "../fetch/unauthorizedRequest.ts";

export type LoginResponse = {
    token: string;
    tokenType: string;
    expiresIn: number;
}

export type LoginData = {
    email: string
    password: string
}

export async function login(data: LoginData, signal: AbortSignal) {
    const response = await sendUnauthorizedRequest("/api/auth/login", {body: JSON.stringify(data), signal});

    return await response.json() as LoginResponse;
}

