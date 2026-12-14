import "../AuthForm.css";
import {Link} from "react-router";
import {type SubmitEvent, useState} from "react";
import CodeForm from "../code/CodeForm.tsx";
import AuthFormField from "../AuthFormField.tsx";
import useRegister from "../../../../hooks/auth/useRegister.ts";
import RegisterPasswordInput from "./RegisterPasswordInput.tsx";
import {getPasswordChecks} from "./validateRegisterPassword.ts";
import RegisterPasswordChecker from "./RegisterPasswordChecker.tsx";
import AuthErrorLabel from "../AuthErrorLabel.tsx";

export default function RegisterForm() {
    const [confirming, setConfirming] = useState(false);
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [passwordRepeat, setPasswordRepeat] = useState("");

    const [showPasswords, setShowPasswords] = useState(false);

    const {submit, state} = useRegister();

    const passwordChecks = getPasswordChecks(password, passwordRepeat);
    const isPasswordValid = passwordChecks.filter(check => !check.passed).length === 0;

    async function handleRegister(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault();

        if (!isPasswordValid || state.status === "pending") {
            return;
        }

        if (await submit({email, password})) setConfirming(true);
    }

    if (confirming) return <CodeForm email={email} initialPassword={password}/>;

    return (
        <form className="auth-form" onSubmit={handleRegister}>
            <AuthFormField value={email} setValue={setEmail} label="Электронная почта" type="email"></AuthFormField>

            <RegisterPasswordInput password={password} passwordRepeat={passwordRepeat} setPassword={setPassword}
                                   setPasswordRepeat={setPasswordRepeat} showPassword={showPasswords}/>

            <label>
                <input className="auth-form__checkbox" type="checkbox"
                       checked={showPasswords} onChange={(e) => setShowPasswords(e.target.checked)}/>
                Показать пароли
            </label>

            <RegisterPasswordChecker checks={passwordChecks}/>

            <AuthErrorLabel state={state}/>

            <button className="auth-form__submit-button"
                    disabled={!isPasswordValid || state.status === "pending"}>Зарегистрироваться
            </button>

            <div className="auth-form__link-block">
                <Link to="/login" className="auth-form__link">Уже есть аккаунт?</Link>
            </div>
        </form>
    )
}
