import {Route, Routes} from "react-router";
import HomePage from "./pages/HomePage.tsx";
import CommonLayout from "./pages/CommonLayout.tsx";
import RegisterPage from "./pages/auth/RegisterPage.tsx";
import AuthLayout from "./pages/auth/AuthLayout.tsx";
import LoginPage from "./pages/auth/LoginPage.tsx";
import CodePage from "./pages/auth/CodePage.tsx";
import ForgetPage from "./pages/auth/ForgetPage.tsx";
import AuthProvider from "./components/auth/AuthProvider.tsx";
import MyOrdersPage from "./pages/orders/MyOrdersPage.tsx";
import OrderDetailsPage from "./pages/orders/OrderDetailsPage.tsx";
import AdminOrdersPage from "./pages/orders/AdminOrdersPage.tsx";
import ProfilePage from "./pages/ProfilePage.tsx";

function App() {
    return (
        <AuthProvider>
            <Routes>
                <Route element={<CommonLayout/>}>
                    <Route index element={<HomePage/>}/>
                    <Route path="profile" element={<ProfilePage/>}/>
                    <Route path="admin/orders/:orderId?" element={<AdminOrdersPage/>}/>
                    <Route path="orders" element={<MyOrdersPage/>}/>
                    <Route path="orders/:orderId" element={<OrderDetailsPage/>}/>
                </Route>
                <Route element={<AuthLayout/>}>
                    <Route path="login" element={<LoginPage/>}/>
                    <Route path="register" element={<RegisterPage/>}/>
                    <Route path="code" element={<CodePage/>}/>
                    <Route path="forget" element={<ForgetPage/>}/>
                </Route>
            </Routes>
        </AuthProvider>
    )
}

export default App
