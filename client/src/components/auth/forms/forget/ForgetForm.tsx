import {type SubmitEvent, useState} from "react";
import {Link} from "react-router";
import AuthFormField from "../AuthFormField.tsx";
import CodeInput from "../code/CodeInput.tsx";
import {getPasswordChecks} from "../register/validateRegisterPassword.ts";
import RegisterPasswordChecker from "../register/RegisterPasswordChecker.tsx";
import {requestPasswordReset, resetPassword} from "../../../../scripts/auth/resetPassword.ts";
import HttpError from "../../../../scripts/fetch/httpError.ts";
import "../AuthForm.css";

export default function ForgetForm() {
    const [email, setEmail] = useState("");
    const [digits, setDigits] = useState(["", "", "", "", "", ""]);
    const [password, setPassword] = useState("");
    const [repeat, setRepeat] = useState("");
    const [step, setStep] = useState<"email" | "code" | "done">("email");
    const [pending, setPending] = useState(false);
    const [error, setError] = useState("");
    const checks = getPasswordChecks(password, repeat);
    const valid = step === "email" ? !!email.trim() : checks.every(check => check.passed) && !digits.includes("");

    async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault();
        if (pending || !valid) return;

        setPending(true);
        setError("");
        try {
            if (step === "email") {
                await requestPasswordReset(email);
                setStep("code");
            } else {
                await resetPassword({email, code: digits.join(""), password});
                setStep("done");
            }
        } catch (error) {
            if (error instanceof HttpError && error.status === 429) {
                setError("Слишком много попыток. Попробуйте позже.");
            } else if (error instanceof HttpError && error.status === 400) {
                setError(step === "email" ? "Проверьте почту" : "Проверьте код и новый пароль");
            } else {
                setError("Не удалось сбросить пароль. Попробуйте ещё раз.");
            }
        } finally {
            setPending(false);
        }
    }

    if (step === "done") return <p>Пароль изменён. <Link to="/login">Войти</Link></p>;

    return (
        <form className="auth-form" onSubmit={handleSubmit}>
            {step === "email" ? (
                <AuthFormField value={email} setValue={setEmail} label="Электронная почта" type="email"/>
            ) : (
                <>
                    <p>Если почта {email} подтверждена, на неё придёт код. Он действует 10 минут.</p>
                    <CodeInput digits={digits} setDigits={setDigits}/>
                    <AuthFormField value={password} setValue={setPassword} label="Новый пароль" type="password"/>
                    <AuthFormField value={repeat} setValue={setRepeat} label="Повторите пароль" type="password"/>
                    <RegisterPasswordChecker checks={checks}/>
                    <button type="button" className="auth-form__side-button" disabled={pending} onClick={() => {
                        setStep("email");
                        setError("");
                        setDigits(["", "", "", "", "", ""]);
                        setPassword("");
                        setRepeat("");
                    }}>Запросить код заново</button>
                </>
            )}
            {error && <p role="alert">{error}</p>}
            <button className="auth-form__submit-button" disabled={pending || !valid}>
                {step === "email" ? "Получить код" : "Сохранить пароль"}
            </button>
            <Link to="/login" className="auth-form__link">Вернуться ко входу</Link>
        </form>
    )
}
