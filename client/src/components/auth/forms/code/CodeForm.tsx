import {type SubmitEvent, useEffect, useState} from "react";
import AuthFormField from "../AuthFormField.tsx";
import CodeInput from "./CodeInput.tsx";
import "../AuthForm.css";
import useVerifyEmail from "../../../../hooks/auth/useVerifyEmail.ts";
import AuthErrorLabel from "../AuthErrorLabel.tsx";
import {useNavigate} from "react-router";
import useResendCode from "../../../../hooks/auth/useResendCode.ts";

export default function CodeForm({email, initialPassword}: {email: string, initialPassword?: string}) {
    const [password, setPassword] = useState(initialPassword ?? "");
    const [digits, setDigits] = useState<string[]>(["", "", "", "", "", ""]);
    const [seconds, setSeconds] = useState(0);
    const {submit: submitVerify, state: verifyState} = useVerifyEmail();
    const {submit: resendCode, state: resendState} = useResendCode();
    const navigate = useNavigate();
    const pending = verifyState.status === "pending" || resendState.status === "pending";

    async function handleSendCode(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault();
        if (pending || digits.includes("")) return;

        if (await submitVerify({email, password, code: digits.join("")})) {
            navigate("/login", {replace: true});
        }
    }

    useEffect(() => {
        if (seconds === 0) return;

        const timer = setTimeout(() => setSeconds(seconds - 1), 1000);
        return () => clearTimeout(timer);
    }, [seconds]);

    async function handleResendCode() {
        if (pending || seconds > 0) return;

        if (await resendCode({email})) {
            setSeconds(60);
        }
    }

    return (
        <form className="auth-form" onSubmit={handleSendCode}>
            <p className="auth-form__label">Проверьте почту {email}</p>
            <CodeInput digits={digits} setDigits={setDigits}/>
            {!initialPassword && <AuthFormField value={password} setValue={setPassword} label="Пароль" type="password"/>}
            <AuthErrorLabel state={verifyState}/>
            <AuthErrorLabel state={resendState}/>
            <button className="auth-form__submit-button" disabled={pending || password.length < 8 || digits.includes("")}>
                Подтвердить почту
            </button>
            <button type="button" className="auth-form__side-button" disabled={pending || seconds > 0}
                    onClick={handleResendCode}>
                {seconds > 0 ? `Повторить через ${seconds} с` : "Отправить код повторно"}
            </button>
        </form>
    )
}
