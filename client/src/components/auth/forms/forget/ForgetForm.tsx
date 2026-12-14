import AuthFormField from "../AuthFormField.tsx";
import {useState} from "react";
import "../AuthForm.css";

export default function ForgetForm() {
    const [email, setEmail] = useState("");

    return (
        <form className="auth-form">
            <AuthFormField value={email} setValue={setEmail} label="Электронная почта" type="email"></AuthFormField>
            {/*<AuthErrorLabel state={state}/>*/}

            <button className="auth-form__submit-button">Восстановить пароль</button>
        </form>
    )
}