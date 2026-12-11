import {type SubmitEvent, useState} from "react";
import CodeInput from "./CodeInput.tsx";
import "../AuthForm.css";
import useVerifyEmail from "../../../../hooks/auth/useVerifyEmail.ts";
import AuthErrorLabel from "../AuthErrorLabel.tsx";
import {Link, useNavigate} from "react-router";
import useResendCode from "../../../../hooks/auth/useResendCode.ts";

export default function CodeForm({email}: { email: string }) {
    const [digits, setDigits] = useState<string[]>(["", "", "", "", "", ""]);
    const {submit: submitVerify, state: verifyState} = useVerifyEmail(); // todo: change to arrays
    const {submit: resendCode, state: resendState} = useResendCode(); // todo: change to arrays
    const navigate = useNavigate();

    async function handleSendCode(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault();

        const code = digits.join('');

        let isSuccessful = await submitVerify({email, code});

        if (isSuccessful) {
            navigate(`/login`, { replace: true });
        }
    }

    async function handleResendCode() {
        await resendCode({email});
    }

    return (
        <form className="auth-form" onSubmit={handleSendCode}>
            <p className="auth-form__label">Проверьте почту {email}</p>

            <CodeInput digits={digits} setDigits={setDigits}></CodeInput>

            <AuthErrorLabel state={verifyState}/>
            <AuthErrorLabel state={resendState}/>

            <button className="auth-form__submit-button"
                    disabled={digits.some(digit => digit === "")}>Подтвердить почту
            </button>

            <div className="auth-form__link-block">
                <button onClick={handleResendCode} className="auth-form__side-button">Отправить код повторно</button>
            </div>
        </form>
    )
}