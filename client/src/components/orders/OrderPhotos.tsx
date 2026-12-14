import {useEffect, useState} from "react";
import useAuthorizedRequest from "../../hooks/fetch/useAuthorizedRequest.ts";
import useOrderRequest from "../../hooks/orders/useOrderRequest.ts";
import {addPhoto, getAlbum, getPhoto} from "../../scripts/orders/photos.ts";
import HttpError from "../../scripts/fetch/httpError.ts";
import "./OrderPhotos.css";

function Photo({order, id, index}: {order: number, id: string, index: number}) {
    const request = useAuthorizedRequest();
    const [url, setUrl] = useState("");
    const [failed, setFailed] = useState(false);

    useEffect(() => {
        const controller = new AbortController();
        const {signal} = controller;
        let src = "";
        request(token => getPhoto(token, order, id, signal)).then(blob => {
            if (signal.aborted) return;
            src = URL.createObjectURL(blob);
            setUrl(src);
        }).catch(() => {
            if (!signal.aborted) setFailed(true);
        });

        return () => {
            controller.abort();
            if (src) URL.revokeObjectURL(src);
        };
    }, [order, id, request]);

    if (failed) return <p>Фото #{index} недоступно</p>;
    if (!url) return <p>Загрузка...</p>;

    return (
        <a href={url} target="_blank" rel="noreferrer">
            <img src={url} alt={`Состояние устройства при приёмке, фото #${index}`}/>
        </a>
    )
}

export default function OrderPhotos({order, editable = false}: {order: number, editable?: boolean}) {
    const album = useOrderRequest(getAlbum, order, "Не удалось загрузить фотографии");
    const request = useAuthorizedRequest();
    const [pending, setPending] = useState(false);
    const [error, setError] = useState("");

    if (album.status === "loading") return null;
    if (album.status === "error") return <p role="alert">{album.message}</p>;

    const {enabled, photos} = album.data;
    const {reload} = album;
    if (!enabled) return editable || photos.length ? <p>Хранилище фотографий не подключено</p> : null;
    if (!editable && !photos.length) return null;

    async function upload(files: File[]) {
        if (pending || !files.length) return;
        if (files.length + photos.length > 6) return setError("К заказу можно приложить до шести фотографий");
        if (files.some(file => !["image/jpeg", "image/png"].includes(file.type) || file.size > 5 * 1024 * 1024)) {
            return setError("Выберите JPEG или PNG до 5 МБ каждый");
        }

        setError("");
        setPending(true);
        try {
            for (const file of files) {
                await request(token => addPhoto(token, order, file));
            }
        } catch (error) {
            if (error instanceof HttpError && error.status === 409) {
                setError("Приёмка закрыта или лимит фотографий исчерпан");
            } else {
                setError("Не все фотографии загружены. Проверьте файлы и повторите попытку.");
            }
        } finally {
            setPending(false);
            reload();
        }
    }

    return (
        <section>
            <h2>Фото при приёмке</h2>
            <div className="order-photos">
                {photos.map((id, i) => <Photo key={id} order={order} id={id} index={i + 1}/>)}
            </div>
            {editable && photos.length < 6 && (
                <label>До 6 фото в формате JPEG или PNG, до 5 МБ и 16 Мп каждое
                    <input type="file" accept="image/jpeg,image/png" multiple disabled={pending} onChange={event => {
                        const files = Array.from(event.target.files ?? []);
                        event.target.value = "";
                        void upload(files);
                    }}/>
                </label>
            )}
            {pending && <p role="status">Загружаем фотографии...</p>}
            {error && <p role="alert">{error}</p>}
        </section>
    )
}
