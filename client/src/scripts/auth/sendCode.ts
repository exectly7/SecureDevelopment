import {sendUnauthorizedRequest} from "../api/request.ts";

type ResendCodeData = {

}

export async function resendCode(data: ResendCodeData) {
    const response = await sendUnauthorizedRequest("/api/auth/resend-verification-code", data);

    return await response.json();
}