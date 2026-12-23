# Development API & Mock Environment Guide

Разработка **Zifra 42 Android** полностью возможна **без доступа к production backend и реальным данным студентов**.

## 1. Разделение окружений

| Окружение | Назначение | Данные |
|---|---|---|
| `development` (debug + Demo Mode) | Обычная разработка UI, графиков, 3D-онбординга, тестов | Встроенные синтетические данные (`DemoData`, `DemoScheduleRepository`) |
| `staging` (локальный mock / тестовый сервер) | Проверка HTTP-клиента, ошибок сети, парсеров и refresh-цикла | Синтетические JSON-ответы по контракту `meponqq/zifra42-api-docs` |
| `production` | Официальное приложение | Реальные запросы к `https://zifra42.dpdns.org` согласно [`API_TERMS_OF_SERVICE.md`](../API_TERMS_OF_SERVICE.md) |

## 2. Локальная разработка в Demo Mode

1. Скопируйте `.env.example` в `.env`:
   ```powershell
   Copy-Item .env.example .env
   ```
2. Для UI-разработки оставьте placeholder-значения (`https://api.example.invalid/`). Debug-сборка скомпилируется и запустится без ошибок.
3. В приложении откройте Профиль / Вход и выберите локальный **Демо-вход** (доступен только в `BuildConfig.DEBUG`).
4. Доступны синтетические данные группы `ИС-251`:
   - расписание дня и недели, параллельные подгруппы, замены;
   - официальная сетка звонков и заметки к парам;
   - оценки, задания, курсы и демо-чаты;
   - встроенный двухстраничный demo PDF (`assets/demo/lecture_04.pdf`);
   - экран `Галерея` для быстрой проверки дизайн-токенов и компонентов.

## 3. Синтетические API-фикстуры и JVM-тесты

Сетевые ошибки (`401`, `403 group_forbidden`, `403 eios_required`, `429`, `5xx`, таймауты), парсинг ЭИОС-чата/оценок и single-flight ротация токенов покрываются локальными фейковыми реализациями `ZifraApi` в `app/src/test/`:

- `core/auth/SessionRefreshTest.kt`
- `core/data/RemoteScheduleRepositoryTest.kt`
- `core/data/EiosRepositoryTest.kt`
- `feature/eios/EiosAnalyticsMathTest.kt`

## 4. Публичный OpenAPI-контракт

Машиночитаемое описание публичных клиентских endpoints доступно в отдельном открытом репозитории [`meponqq/zifra42-api-docs`](https://github.com/meponqq/zifra42-api-docs) (`openapi.yaml`, OpenAPI 3.1). Вы можете запустить любой локальный mock-сервер (например, Prism / WireMock) по этой схеме и указать его HTTPS URL в вашем локальном `.env` (`ZIFRA_API_BASE_URL`).

## 5. Что запрещено

- Не используйте реальные учетные записи студентов в тестах, Issues или Pull Requests.
- Не коммитьте `.env`, `local.properties`, ключи подписи (`*.jks`) и дампы ответов с личными данными.
