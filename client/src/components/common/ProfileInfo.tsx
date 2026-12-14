import "./ProfileInfo.css"
import {Link} from "react-router";
import useAuth from "../../hooks/auth/useAuth.ts";

export default function ProfileInfo() {
    const {session, logout} = useAuth();

    function handleLogout() {
        if (window.confirm("Выйти из аккаунта?")) logout();
    }

    return (
        <div className="profile-info">
            {session ? (
                <>
                    <Link to="/profile" className="profile-info__button">Профиль</Link>
                    <button type="button" onClick={handleLogout}>Выйти</button>
                </>
            ) : (
                <Link to="/login" className="profile-info__button">Войти</Link>
            )}
        </div>
    )
}
