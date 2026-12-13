# Использование генеративного ИИ

Генеративный ИИ использован для заполнения поля CONTRIBUTIONS.md

## Настройка CI для бэкенда

- Участник: M1
- Задача: Настроить CI в GitHub.
- Использование ИИ: ChatGPT предложил черновик workflow с Java 21, PostgreSQL 17 и запуском Gradle.
- В проект вошло: workflow, который запускает `./gradlew --no-daemon build` для pull request в `main` и при push в `main`.
- Проверка человеком: просмотрел конфигурацию, проверил работоспособность локально при собирающемся проекте, ошибку при ошибке компиляции в проекте
- Связанный результат: [конфигурация CI](.github/workflows/ci.yml)

## Ранняя отмена заявки

- M1 использовал Codex для реализации [отмены заявки до завершения диагностики](server/dedus/src/main/java/com/example/dedus/order/RepairOrderService.java) и написания [двух тестов](server/dedus/src/test/java/com/example/dedus/order/RepairOrderApiTests.java).
- Codex запустил серверные тесты на PostgreSQL, все прошли. Проверка человеком проведена, исправлена архитектура, не соответствующая стилю проекта.
