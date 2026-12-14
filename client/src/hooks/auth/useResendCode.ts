import {useState} from "react";
import HttpError from "../../scripts/fetch/httpError.ts";
import type {FetchState} from "./fetchState.ts";
import {resendCode, type ResendCodeData} from "../../scripts/auth/resendCode.ts";



export default function useResendCode() {
    const [state, setState] = useState<FetchState>({status: 'idle'});

    async function submit(data: ResendCodeData) {
        setState({status: 'pending'});

        try {
            await resendCode(data)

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
                        errorMessage = "Проверьте адрес почты";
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
