import type {FetchState} from "../../../hooks/auth/fetchState.ts";

export default function AuthErrorLabel({state}: { state: FetchState }) {
    return (
        <>
            {state.status === "error" && <label className="auth-form__error-message">{state.message}</label>}
        </>
    )
}