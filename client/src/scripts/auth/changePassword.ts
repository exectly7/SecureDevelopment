import {sendAuthorizedRequest} from "../fetch/authorizedRequest.ts";

export type ChangePasswordData = {
    currentPassword: string;
    newPassword: string;
}

export async function changePassword(token: string, data: ChangePasswordData) {
    await sendAuthorizedRequest("/api/auth/change-password", token, {body: JSON.stringify(data)});
}
