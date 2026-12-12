import {sendUnauthorizedRequest} from "../fetch/unauthorizedRequest.ts";

export type ResendCodeData = {
    email: string,
}

export async function resendCode(data: ResendCodeData) {
    const response = await sendUnauthorizedRequest("/api/auth/resend-verification-code", {body: JSON.stringify(data)});

    return await response.json();
}