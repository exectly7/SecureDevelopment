import {useEffect, useState} from "react";
import {Navigate} from "react-router";
import useAuth from "../hooks/auth/useAuth.ts";
import useAuthorizedRequest from "../hooks/fetch/useAuthorizedRequest.ts";
import {type CurrentUser, roleLabels, type StaffRole, staffRoles} from "../model/user.ts";
import {changeRole} from "../scripts/auth/changeRole.ts";
import {getCurrentUser} from "../scripts/auth/getCurrentUser.ts";
import {getUsers} from "../scripts/auth/getUsers.ts";
import {getRequestErrorMessage} from "../scripts/fetch/httpError.ts";
import "./StaffPage.css";

export default function UserRolesPage() {
    const {session} = useAuth();

    if (!session) return <Navigate to="/login" replace/>;
    if (!session.user.roles.includes("SUPERUSER")) return <Navigate to="/profile" replace/>;

    return <RoleEditor key={session.user.id}/>;
}

function RoleEditor() {
    const {getSession, login} = useAuth();
    const authorizedRequest = useAuthorizedRequest();
    const [query, setQuery] = useState("");
    const [email, setEmail] = useState("");
    const [page, setPage] = useState(0);
    const [revision, setRevision] = useState(0);
    const [users, setUsers] = useState<CurrentUser[] | null>(null);
    const [pending, setPending] = useState(false);
    const [error, setError] = useState("");

    useEffect(() => {
        const controller = new AbortController();
        const {signal} = controller;
        authorizedRequest(token => getUsers(token, email, page, signal))
            .then(result => {
                if (!signal.aborted) setUsers(result);
            })
            .catch(error => {
                if (!signal.aborted) setError(getRequestErrorMessage(error, "Не удалось загрузить пользователей"));
            });
        return () => controller.abort();
    }, [authorizedRequest, email, page, revision]);

    function load(nextPage: number, filter = email) {
        setError("");
        setUsers(null);
        setEmail(filter);
        setPage(nextPage);
        setRevision(value => value + 1);
    }

    async function handleRole(user: CurrentUser, role: StaffRole) {
        const revoke = user.roles.includes(role);
        const verb = revoke ? "Отозвать" : "Назначить";
        if (pending || !window.confirm(`${verb} роль «${roleLabels[role]}» для ${user.email}?`)) return;

        setPending(true);
        setError("");
        try {
            await authorizedRequest(token => changeRole(token, String(user.id), role, revoke ? "revoke" : "grant"));
            load(page);
            if (getSession()?.user.id === user.id) {
                const updated = await authorizedRequest(token => getCurrentUser(token));
                const current = getSession();
                if (current?.user.id === updated.id) login({...current, user: updated});
            }
        } catch (error) {
            setError(getRequestErrorMessage(error, "Не удалось обновить роли. Проверьте данные аккаунта."));
        } finally {
            setPending(false);
        }
    }

    return (
        <div className="staff-page">
            <h1>Управление ролями</h1>
            <form className="intake-row" onSubmit={event => {
                event.preventDefault();
                load(0, query.trim());
            }}>
                <input type="search" aria-label="Поиск по почте" placeholder="Почта или часть адреса"
                       value={query} maxLength={320} onChange={event => setQuery(event.target.value)}/>
                <button disabled={pending}>Найти</button>
            </form>
            {error && <p role="alert">{error}</p>}
            {!users && !error && <p>Загрузка...</p>}
            {users?.length === 0 && <p>На этой странице нет пользователей</p>}
            {users?.map(user => (
                <section key={user.id}>
                    <h2>{user.email} [{user.id}]</h2>
                    <p>{user.roles.map(role => roleLabels[role]).join(", ")}</p>
                    {!user.emailVerified ? <p>Почта не подтверждена</p> : (
                        <div className="intake-row">
                            {staffRoles.map(role => {
                                const revoke = user.roles.includes(role);
                                return (
                                    <button key={role} className={revoke ? "role-revoke" : "role-grant"}
                                            disabled={pending} onClick={() => handleRole(user, role)}>
                                        {revoke ? "Отозвать" : "Назначить"} роль «{roleLabels[role]}»
                                    </button>
                                )
                            })}
                        </div>
                    )}
                </section>
            ))}
            {(page > 0 || users?.length === 10) && (
                <nav className="intake-row">
                    {page > 0 && <button disabled={pending} onClick={() => load(page - 1)}>← Назад</button>}
                    <p>Страница {page + 1}</p>
                    {users?.length === 10 && <button disabled={pending} onClick={() => load(page + 1)}>Далее →</button>}
                </nav>
            )}
        </div>
    )
}
