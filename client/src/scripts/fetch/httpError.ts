export default class HttpError extends Error {
    status: number;

    constructor(message: string, status: number = 400) {
        super(message);
        this.name = 'HttpError';
        this.status = status;
    }
}

export function getRequestErrorMessage(error: unknown, fallback: string): string {
    if (error instanceof HttpError && error.status === 401) {
        return "Войдите в аккаунт";
    }

    return fallback;
}