import {sendAuthorizedRequest} from "../fetch/authorizedRequest.ts";
import type {CurrentUser} from "../../model/user.ts";

export async function getCurrentUser(token: string, signal?: AbortSignal) {
    const response = await sendAuthorizedRequest("/api/user/me", token, {method: "GET", signal});
    return await response.json() as CurrentUser;
}
