import {Navigate} from "react-router";
import useAuth from "../hooks/auth/useAuth.ts";
import {roleLabels} from "../model/user.ts";
import ChangePasswordForm from "../components/auth/forms/ChangePasswordForm.tsx";
import "./ProfilePage.css";

export default function ProfilePage() {
    const {session} = useAuth();
    if (!session) return <Navigate to="/login" replace/>;

    const {user} = session;

    return (
        <div className="profile-page">
            <h1>Профиль</h1>
            <p>{user.email}</p>
            <p>Номер аккаунта — {user.id}</p>
            <p>{user.roles.map(role => roleLabels[role]).join(", ")}</p>
            <h2>Смена пароля</h2>
            <ChangePasswordForm/>
        </div>
    )
}
