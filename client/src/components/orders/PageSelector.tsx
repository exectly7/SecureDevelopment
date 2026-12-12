type PageSelectorProps = {
    page: number;
}

export default function PageSelector({page}: PageSelectorProps) {
    return (
        <p>{page}</p>
    )
}