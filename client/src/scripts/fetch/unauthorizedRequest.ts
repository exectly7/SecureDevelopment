import HttpError from "./httpError.ts";

export async function sendUnauthorizedRequest(url: string, init: RequestInit = {}) {
    const {method = "POST", headers: inputHeaders, ...options} = init;

    const headers = validateHeaders(inputHeaders);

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

