import "./ProfileInfo.css"
import {Link} from "react-router";
import useAuth from "../../hooks/auth/useAuth.ts";

export default function ProfileInfo() {
    const {session, logout} = useAuth();

    return (
        <div className="profile-info">
            {session ? (
                <>
                    {session.user.roles.includes("CLIENT") &&
                        <Link to="/orders" className="profile-info__button">Мои заказы</Link>}
                    <Link to="/profile" className="profile-info__button">Профиль</Link>
                    <button type="button" onClick={logout}>Выйти</button>
                </>
            ) : (
                <Link to="/login" className="profile-info__button">Войти</Link>
            )}
        </div>
    )
}
