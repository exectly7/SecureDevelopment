import {useState} from "react";
import HttpError from "../../scripts/fetch/httpError.ts";
import type {FetchState} from "./fetchState.ts";
import {verifyEmail, type VerifyEmailData} from "../../scripts/auth/verifyEmail.ts";



export default function useVerifyEmail() {
    const [state, setState] = useState<FetchState>({status: 'idle'});

    async function submit(data: VerifyEmailData) {
        setState({status: 'pending'});

        try {
            await verifyEmail(data)

            setState({status: 'success'});
            return true;
        } catch (err) {
            let errorMessage = 'Непредвиденная ошибка, попробуйте снова';

            if (err instanceof HttpError) {
                switch (err.status) {
                    case 429:
                        errorMessage = "Слишком много попыток. Попробуйте позже.";
                        break;
                    case 400:
                        errorMessage = "Проверьте код";
                        break;
                    default:
                        break;
                }
            }

            setState({status: 'error', message: errorMessage});
        }
    }

    return {submit, state};
}
