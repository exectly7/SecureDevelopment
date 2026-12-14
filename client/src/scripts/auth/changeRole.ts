import type {StaffRole} from "../../model/user.ts";
import {sendAuthorizedRequest} from "../fetch/authorizedRequest.ts";

export type RoleAction = "grant" | "revoke";

export async function changeRole(token: string, userId: string, role: StaffRole, action: RoleAction) {
    await sendAuthorizedRequest(`/api/user/${userId}/roles/${role}`, token, {
        method: action === "grant" ? "PUT" : "DELETE",
    });
}
