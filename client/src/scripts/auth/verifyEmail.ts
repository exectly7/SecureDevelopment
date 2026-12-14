import {sendUnauthorizedRequest} from "../fetch/unauthorizedRequest.ts";

export type VerifyEmailData = {
    email: string
    code: string
    password: string
}

export async function verifyEmail(data: VerifyEmailData) {
    await sendUnauthorizedRequest("/api/auth/verify-email", {body: JSON.stringify(data)});
}
