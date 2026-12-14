import {Link} from "react-router";
import {maxOrdersPage, ordersPageSize} from "../../model/order.ts";

type PageSelectorProps = {
    page: number;
    count: number;
}

export default function PageSelector({page, count}: PageSelectorProps) {
    const hasNext = count === ordersPageSize && page < maxOrdersPage;
    if (page === 0 && !hasNext) return null;

    return (
        <nav className="page-selector" aria-label="Страницы заказов">
            {page > 0 && <Link to={`?page=${page - 1}`}>← Назад</Link>}
            <span>Страница {page + 1}</span>
            {hasNext && <Link to={`?page=${page + 1}`}>Далее →</Link>}
        </nav>
    )
}
