import {type SubmitEvent, useState} from "react";
import type {OrderIntake} from "../../model/order.ts";

type IntakeFormProps = {
    initial?: OrderIntake;
    pending: boolean;
    onSave: (intake: OrderIntake) => void;
}

export default function IntakeForm({initial, pending, onSave}: IntakeFormProps) {
    const [model, setModel] = useState(initial?.model ?? "");
    const [description, setDescription] = useState(initial?.description ?? "");
    const changed = model.trim() !== initial?.model || description.trim() !== initial?.description;
    const complete = model.trim().length > 0 && description.trim().length > 0;
    const canSave = changed && complete && !pending;

    function handleSubmit(event: SubmitEvent<HTMLFormElement>) {
        event.preventDefault();
        if (!canSave) return;

        onSave({model: model.trim(), description: description.trim()});
    }

    return (
        <form className="intake-form" onSubmit={handleSubmit}>
            <label htmlFor="model">Модель устройства</label>
            <input id="model" maxLength={120} required disabled={pending}
                   value={model} onChange={event => setModel(event.target.value)}/>
            <label htmlFor="description">Описание проблемы</label>
            <textarea id="description" rows={4} maxLength={255} required disabled={pending}
                      value={description} onChange={event => setDescription(event.target.value)}/>
            <button className="intake-primary" disabled={!canSave}>
                {initial ? "Сохранить изменения" : "Создать заказ"}
            </button>
        </form>
    )
}
