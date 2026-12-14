import "./ProfileInfo.css"
import {Link} from "react-router";
import {useContext} from "react";
import {AuthContext} from "../auth/AuthProvider.tsx";

export default function ProfileInfo() {
    const auth = useContext(AuthContext);

    return (
        <div className="profile-info">
            {auth?.token ? (
                <>
                    <Link to="/orders" className="profile-info__button">Мои заказы</Link>
                    <button type="button" onClick={auth.logout}>Выйти</button>
                </>
            ) : (
                <Link to="/login" className="profile-info__button">Войти</Link>
            )}
        </div>
    )
}
