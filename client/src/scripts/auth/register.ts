import {sendUnauthorizedRequest} from "../fetch/unauthorizedRequest.ts";

// type RegisterResponse = {
//     token: string;
//     tokenType: string;
//     expiresIn: number;
// }

export type RegisterData = {
    email: string
    password: string
}

export async function register(data: RegisterData) {
     await sendUnauthorizedRequest("/api/auth/register", {body: JSON.stringify(data)});

    // return await response.json() as RegisterResponse;
}

