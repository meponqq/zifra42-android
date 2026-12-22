# Публичный API: что уже использует каркас

Базовый URL production: `https://zifra42.dpdns.org/`.

## `GET /api/health`

Публичный health-check без авторизации.

Пример ответа:

```json
{"status":"ok","engine":"rust_axum_v1","time":"2026-12-23T06:22:37+07:00"}
```

Клиентский DTO: `HealthResponse`. Любой `status != "ok"` считается ошибкой
подключения, а не успехом.

Более подробный контракт — в отдельном публичном репозитории
[`zifra42-api-docs`](https://github.com/meponqq/zifra42-api-docs).
Секреты, заголовки авторизации и серверные проверки в публичную
документацию не попадают.

