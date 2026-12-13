package com.example.dedus.order.notification;

public enum NotificationType {
    DIAGNOSIS_COMPLETED("Результаты диагностики готовы",
            "Диагностика завершена. Посмотрите предложение и примите решение о ремонте."),
    PROPOSAL_CHANGED("Условия ремонта изменились",
            "Инженер обновил предложение. Ознакомьтесь с новыми условиями перед принятием решения."),
    REPAIR_COMPLETED("Устройство готово к выдаче",
            "Ремонт завершён. Вы можете забрать устройство в сервисном центре.");

    final String subject;
    final String text;

    NotificationType(String subject, String text) {
        this.subject = subject;
        this.text = text;
    }
}
