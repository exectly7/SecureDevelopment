import "./HomeHero.css";
import {Link} from "react-router";
import useAuth from "../../hooks/auth/useAuth.ts";

export default function HomeHero() {
    const {session} = useAuth();

    return (
        <div className="home-hero__wrapper">
        <div className="home-hero">
            <h1 className="home-hero__caption">Почини меня, Нолик!</h1>
            <p className="home-hero__text">Ремонтная мастерская нового поколения: быстрая диагностика без лишней мороки. Гарантированный возврат средств при наличии проблем.</p>
            <div className="home-hero__button-wrapper">
                {session ? (
                    <Link to="/profile" className="home-hero__button home__button-register">Открыть профиль</Link>
                ) : (
                    <>
                        <Link to="/login" className="home-hero__button home__button-login">Войти в аккаунт</Link>
                        <Link to="/register" className="home-hero__button home__button-register">Зарегистрироваться</Link>
                    </>
                )}
            </div>
        </div>
        </div>
    )
}