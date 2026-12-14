import HttpError from "./httpError.ts";

export async function sendAuthorizedRequest(url: string, token: string | null, init: RequestInit = {}) {
    if (!token) {
        throw new HttpError("no auth token provided", 401);
    }

    const {method = "POST", headers: inputHeaders, ...options} = init;

    const headers = validateHeaders(inputHeaders);
    headers.set("Authorization", `Bearer ${token}`);

    const response = await fetch(url, {method, headers, ...options});

    if (!response.ok) {
        throw new HttpError("request incorrect", response.status);
    }

    return response;
}

function validateHeaders(input: HeadersInit | undefined) {
    const headers = new Headers(input);
    if (!headers.has("Content-Type")) {
        headers.set("Content-Type", "application/json");
    }

    return headers;
}

