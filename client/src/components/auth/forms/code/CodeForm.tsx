import {useState} from "react";
import CodeInput from "./CodeInput.tsx";
import "../AuthForm.css";
import useCode from "../../../../hooks/auth/useCode.ts";
import AuthErrorLabel from "../AuthErrorLabel.tsx";

export default function CodeForm({email}: { email: string }) {
    const [code, setCode] = useState("");
    const {submit, state} = useCode();

    function handleSendCode() {
        submit
    }

    return (
        <form className="auth-form" onSubmit={handleSendCode}>
            <p className="auth-form__label">Проверьте почту {email}</p>

            <CodeInput value={code} setValue={setCode}></CodeInput>

            <AuthErrorLabel state={state}/>

            <button className="auth-form__submit-button"
                    disabled={code.length === 0}>Зарегистрироваться
            </button>

            <div className="auth-form__link-block">
            </div>
        </form>
    )
}