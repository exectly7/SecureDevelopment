import {register, type RegisterData} from "../../scripts/auth/register.ts";
import {useState} from "react";
import HttpError from "../../scripts/fetch/httpError.ts";
import type {FetchState} from "./fetchState.ts";


export default function useRegister() {
    const [state, setState] = useState<FetchState>({status: 'idle'});

    async function submit(data: RegisterData) {
        setState({status: 'pending'});

        try {
            await register(data)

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
                        errorMessage = "Проверьте почту и пароль";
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
