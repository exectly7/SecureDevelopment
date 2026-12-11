import {sendUnauthorizedRequest} from "../api/request.ts";

export type VerifyEmailData = {
    email: string
    code: string
}

export async function verifyEmail(data: VerifyEmailData) {
    await sendUnauthorizedRequest("/api/auth/verify-email", data);
}

