# Карта репозиториев

Владелец: GitHub `meponqq`.

| Репозиторий | Доступ | Назначение |
|---|---|---|
| [`zifra42-android`](https://github.com/meponqq/zifra42-android) | Public | Kotlin/Compose-клиент, CI, дизайн-система, публичные заготовки |
| [`zifra42-api-docs`](https://github.com/meponqq/zifra42-api-docs) | Public | Публичный контракт API для клиентов, без секретов и внутренней логики |
| [`zifra42bot`](https://github.com/meponqq/zifra42bot) | Private | Rust-бэкенд, бот, админка, серверная логика и ops |

Инфраструктура пока остаётся в закрытом `zifra42bot`: отдельный репозиторий
под неё создавать без реальной необходимости не нужно. Если в будущем
появится отдельный публичный Android SDK/библиотека, он станет отдельным
репозиторием, а не веткой приложения.

## Правила публичного репозитория

- Ветка `main` защищена; изменения — через PR, CI обязан пройти.
- В публичный Git не попадают ключи подписи, `local.properties`, FCM
  `google-services.json`, keystore, cookie, токены, `initData`, EIOS-логины
  и экспорты базы.
- Один и тот же `applicationId` и один и тот же ключ подписи используются
  для GitHub Releases и RuStore. `versionCode` увеличивается перед каждым
  обновлением.
- Вход в Android-приложение — отдельный дизайн в
  [`zifra42-api-docs`](https://github.com/meponqq/zifra42-api-docs/blob/main/docs/APP_AUTH_DRAFT.md):
  официальный Telegram Login SDK + server-side проверка ID token. ЭИОС-логин
  не является способом входа.
- В GitHub Releases кладём APK/AAB, `SHA256SUMS.txt`, changelog и исходники
  тега. Сам ключ подписи и пароли в GitHub не загружаем.
