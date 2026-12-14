import {sendUnauthorizedRequest} from "../fetch/unauthorizedRequest.ts";
import type {VerifyEmailData} from "./verifyEmail.ts";

export async function requestPasswordReset(email: string) {
    await sendUnauthorizedRequest("/api/auth/forgot-password", {body: JSON.stringify({email})});
}

export async function resetPassword(data: VerifyEmailData) {
    await sendUnauthorizedRequest("/api/auth/reset-password", {body: JSON.stringify(data)});
}
