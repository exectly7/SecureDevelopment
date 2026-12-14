import {useState} from "react";
import {Navigate} from "react-router";
import useAuth from "../hooks/auth/useAuth.ts";
import useAuthorizedRequest from "../hooks/fetch/useAuthorizedRequest.ts";
import {roleLabels, type StaffRole, staffRoles} from "../model/user.ts";
import {changeRole, type RoleAction} from "../scripts/auth/changeRole.ts";
import {getCurrentUser} from "../scripts/auth/getCurrentUser.ts";
import HttpError, {getRequestErrorMessage} from "../scripts/fetch/httpError.ts";
import "./StaffPage.css";

function isUserId(value: string) {
    return /^[1-9][0-9]{0,18}$/.test(value) && BigInt(value) <= 9223372036854775807n;
}

function roleError(error: unknown) {
    if (error instanceof HttpError) {
        if (error.status === 403) return "Нет прав для управления ролями";
        if (error.status === 404) return "Аккаунт не найден";
        if (error.status === 400) return "Проверьте номер аккаунта и роль";
    }

    return getRequestErrorMessage(error, "Не удалось изменить роль. Попробуйте ещё раз.");
}

export default function UserRolesPage() {
    const {session} = useAuth();

    if (!session) return <Navigate to="/login" replace/>;
    if (!session.user.roles.includes("SUPERUSER")) return <Navigate to="/profile" replace/>;

    return <RoleEditor key={session.user.id}/>;
}

function RoleEditor() {
    const {session, getSession, login} = useAuth();
    const authorizedRequest = useAuthorizedRequest();
    const [userId, setUserId] = useState("");
    const [pending, setPending] = useState(false);
    const [message, setMessage] = useState("");
    const [error, setError] = useState("");
    const valid = isUserId(userId);

    function handleUserChange(value: string) {
        setUserId(value.trim());
        setMessage("");
        setError("");
    }

    async function reloadOwnRoles() {
        const session = getSession();
        if (!session || String(session.user.id) !== userId) return;

        try {
            const user = await authorizedRequest(token => getCurrentUser(token));
            const current = getSession();
            if (current?.user.id === user.id) login({...current, user});
        } catch {
            setError("Обновите страницу, чтобы увидеть свои роли.");
        }
    }

    async function handleRole(role: StaffRole, action: RoleAction) {
        if (!valid || pending) return;

        const verb = action === "grant" ? "Назначить" : "Отозвать";
        if (!window.confirm(`${verb} роль «${roleLabels[role]}» для аккаунта №${userId}?`)) return;

        setPending(true);
        setError("");
        setMessage("");
        try {
            await authorizedRequest(token => changeRole(token, userId, role, action));
            const result = action === "grant" ? "назначена" : "отозвана";
            setMessage(`Аккаунт №${userId}. Роль «${roleLabels[role]}» ${result}.`);

            await reloadOwnRoles();
        } catch (error) {
            setError(roleError(error));
        } finally {
            setPending(false);
        }
    }

    return (
        <div className="staff-page">
            <h1>Управление ролями</h1>
            <label htmlFor="account-number">Номер аккаунта из профиля пользователя</label>
            <input id="account-number" inputMode="numeric" value={userId} disabled={pending}
                   onChange={event => handleUserChange(event.target.value)}/>
            {userId && !valid && <p role="alert">Проверьте номер аккаунта</p>}
            {session && userId === String(session.user.id) &&
                <p>Ваши роли — {session.user.roles.map(role => roleLabels[role]).join(", ")}</p>}
            {staffRoles.map(role => (
                <div className="intake-row" role="group" aria-label={roleLabels[role]} key={role}>
                    <p>{roleLabels[role]}</p>
                    <button disabled={!valid || pending} onClick={() => handleRole(role, "grant")}>Назначить</button>
                    <button disabled={!valid || pending} onClick={() => handleRole(role, "revoke")}>Отозвать</button>
                </div>
            ))}
            {message && <p role="status">{message}</p>}
            {error && <p role="alert">{error}</p>}
        </div>
    )
}
