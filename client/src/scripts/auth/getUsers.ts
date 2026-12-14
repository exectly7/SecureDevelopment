import type {CurrentUser} from "../../model/user.ts";
import {sendAuthorizedRequest} from "../fetch/authorizedRequest.ts";

export async function getUsers(token: string, email: string, page: number, signal: AbortSignal) {
    const query = new URLSearchParams({email, page: String(page)});
    const response = await sendAuthorizedRequest(`/api/user?${query}`, token, {method: "GET", signal});
    return await response.json() as CurrentUser[];
}
