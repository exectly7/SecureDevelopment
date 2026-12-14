import {sendAuthorizedRequest} from "../fetch/authorizedRequest.ts";

export async function getAlbum(token: string, order: number, signal: AbortSignal) {
    const response = await sendAuthorizedRequest(`/api/orders/${order}/photos`, token, {method: "GET", signal});
    return await response.json() as {enabled: boolean, photos: string[]};
}

export async function getPhoto(token: string, order: number, id: string, signal: AbortSignal) {
    const response = await sendAuthorizedRequest(`/api/orders/${order}/photos/${id}`, token, {method: "GET", signal});
    return response.blob();
}

export async function addPhoto(token: string, order: number, file: File) {
    await sendAuthorizedRequest(`/api/orders/${order}/photos`, token, {
        headers: {"Content-Type": file.type},
        body: file,
    });
}
