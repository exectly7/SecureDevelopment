import Header, {type LinkButton} from "../components/common/Header.tsx";
import Footer from "../components/common/Footer.tsx";
import AppContainer from "../components/common/AppContainer.tsx";
import {Outlet} from "react-router";
import useAuth from "../hooks/auth/useAuth.ts";
import "./CommonLayout.css";

export default function CommonLayout() {
    const {session} = useAuth();
    const links: LinkButton[] = [];

    if (session?.user.roles.includes("CLIENT")) {
        links.push({label: "Мои заказы", url: "/orders"});
    }

    if (session?.user.roles.includes("ADMIN")) {
        links.push({label: "Приёмка", url: "/admin/orders"});
    }

    if (session?.user.roles.includes("ENGINEER")) {
        links.push({label: "Ремонт", url: "/engineer/diagnostics"});
    }

    if (session?.user.roles.includes("SUPERUSER")) {
        links.push({label: "Роли", url: "/roles"});
    }

    return (
        <>
            <div className="common-layout">
                <Header buttons={links}/>
                <div className="common-layout__app-wrapper">
                    <AppContainer>
                        <Outlet/>
                    </AppContainer>
                </div>
            </div>
            <Footer/>
        </>
    )
}
