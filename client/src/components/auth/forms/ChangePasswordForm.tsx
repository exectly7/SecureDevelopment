import {type SubmitEvent, useState} from "react";
import useChangePassword from "../../../hooks/auth/useChangePassword.ts";
import AuthFormField from "./AuthFormField.tsx";
import AuthErrorLabel from "./AuthErrorLabel.tsx";
import {getPasswordChecks} from "./register/validateRegisterPassword.ts";
import RegisterPasswordChecker from "./register/RegisterPasswordChecker.tsx";
import "./AuthForm.css";

export default function ChangePasswordForm() {
    const [currentPassword, setCurrentPassword] = useState("");
    const [newPassword, setNewPassword] = useState("");
    const [repeat, setRepeat] = useState("");
    const {submit, state} = useChangePassword();

    const checks = getPasswordChecks(newPassword, repeat);
    checks.push({
        id: "different",
        label: "Новый пароль отличается от текущего",
        passed: newPassword !== currentPassword,
    });
    const canSubmit = currentPassword.length > 0 && checks.every(check => check.passed)
        && state.status !== "pending";

    async function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault();
        if (!canSubmit) return;

        if (await submit({currentPassword, newPassword})) {
            setCurrentPassword("");
            setNewPassword("");
            setRepeat("");
        }
    }

    return (
        <form className="auth-form" onSubmit={handleSubmit}>
            <AuthFormField label="Текущий пароль" type="password" value={currentPassword} setValue={setCurrentPassword}/>
            <AuthFormField label="Новый пароль" type="password" value={newPassword} setValue={setNewPassword}/>
            <AuthFormField label="Повторите новый пароль" type="password" value={repeat} setValue={setRepeat}/>
            {newPassword && <RegisterPasswordChecker checks={checks}/>}
            <AuthErrorLabel state={state}/>
            <p>После смены пароля войдите заново.</p>
            <button className="auth-form__submit-button" disabled={!canSubmit}>Изменить пароль</button>
        </form>
    )
}
