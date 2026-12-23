# Сопоставление API и Android-клиента

Источник истины по публичным endpoints: `api_docs/openapi.yaml` (пока только
`/api/health`). Источник истины по фактическим маршрутам: закрытый
`server_rs/src/main.rs` и обработчики `schedule.rs`, `eios.rs`. Android не
вызывает путь, которого нет в этих файлах.

## Аутентификация

Mini App присылает `X-Telegram-Init-Data` (или `X-Session-Token`), который
проверяет Rust. Нативное приложение не может честно сгенерировать
`initData`: для этого нужен официальный Telegram Login SDK и серверный
`/api/app-auth/*`, которых сейчас нет. Текущий Android-клиент:

- держит в памяти `sessionToken: String?` (сейчас `null`);
- добавляет к личным запросам заголовок `X-Session-Token`;
- при `401` возвращает `LoadFailureKind.NOT_AUTHENTICATED`, при `403` -
  `EIOS_REQUIRED`, без подмены фиктивным ответом;
- не логирует заголовок и тело.

Будущий гибрид описан в `api_docs/docs/APP_AUTH_DRAFT.md`: Telegram Login
for Android ID token либо логин/пароль ЭИОС, затем собственные access/refresh
токены. Ни один `/api/app-auth/*` пока не реализован, поэтому в публичном
OpenAPI его нет.

## Расписание

| Метод | Параметры/ответ | Android-вызов | Статус |
|---|---|---|---|
| `GET /api/health` | health JSON | `ZifraApi.health` | DTO и метод есть; на новом экране не используется. Ранее проверен реальным запросом; после редизайна не перепроверялся |
| `GET /api/groups` | `all_groups`, `default_group`, `schedule_access_required`, `group_meta` | `ZifraApi.groups(token)` -> `ScheduleRepository.availableGroups` | DTO частичный (`group_meta` игнорируется), требует `X-Session-Token`; без сессии не вызывается |
| `GET /api/bells` | `{bells:[{pair,start,end,break_after,next_start}]}` | `ZifraApi.bells(token)` -> `toDomain()` | DTO/маппер реализованы; remote кэширует один раз; без сессии не вызывается |
| `GET /api/schedule` | `group`, `date`, `subgroup`, `force=0/1`; ответ `ScheduleDayDto` | `RemoteScheduleRepository.loadDay` | DTO и обработка статусов готовы; реальный ответ не проверен без сессии |
| `GET /api/week` | `group`, `date`, `subgroup`, `force=0/1`; ответ `WeekDto` | `RemoteScheduleRepository.loadWeek` | DTO/маппер готовы; неделя в demo проверена, реальный ответ BLOCKED |
| `GET /api/schedule/access` | GET/POST проверка допуска | не вызывается | TODO, если понадобится strict-mode UX |
| `POST /api/share/prepare` | Telegram inline share | не вызывается | TODO; Android использует системный Sharesheet для текста |
| `GET /api/week.ics` | ICS-файл | не вызывается | TODO (экспорт в календарь) |

Проверка DTO: `ScheduleDayDto.toDomain` учитывает `pair`/`num`, `time`,
`resolved_teacher`/`teacher`/`raw_teacher`, `classroom`/`room`/`cabinet`,
`data_available`, `eios_required`, `pending_confirmation`,
`academic_status`, `is_substitution`/`substitution`, `is_cancelled`.

Особенности сервера, важные для клиента:

- `handle_schedule` может вернуть HTTP 200 с `eios_required=true` и пустым
  `items`; это не свободный день.
- `pending_confirmation=true && data_available=false` - «уточняем», а не
  «пар нет».
- `is_offline=true` означает данные из снимка, а не свежий ответ.
- `schedule_login_required` в legacy-ветке смотрит наличие EIOS-привязки
  Telegram-пользователя; без identity глобальный middleware не пропустит
  запрос.
- `force=1` ограничен серверным rate-limit; клиент не должен долбить API.

## ЭИОС (не подключено в Android)

Эти маршруты существуют в Rust, но клиент их пока не вызывает; для них нет
ViewModel/Repository. Они перечислены как карта следующего этапа, а не как
готовая интеграция.

| Группа | Реальные пути | Что требуется |
|---|---|---|
| Вход | `POST /api/eios/auth`, `/api/eios/logout` | серверная нативная сессия; текущий обработчик требует Telegram identity |
| Журнал/оценки | `GET /api/eios/data`, `/api/eios/marks` | реальный ответ, owner EIOS; demo-карточки не являются подключением |
| Дедлайны | `GET /api/eios/deadlines` | deadlines + availability/partial/stale |
| Курсы | `GET /api/eios/courses`, `/api/eios/course_details` | список и детали |
| Материалы | `GET /api/eios/download`, `/api/eios/course_file` | безопасный поток/скачивание, токен только на сервере |
| Задания | `GET /api/eios/discipline_tasks`, `/api/eios/posts` | детали, вложения |
| Отправка | `POST /api/eios/answer`, `/api/eios/upload` | только после реального auth и подтверждения; не в demo |
| Чат | `/api/eios/chat/threads`, `/messages`, `/send`, `/read`, `/react`, `/edit`, `/delete`, `/upload`, `/stream` | ViewModel + SSE; сейчас нет |
| Доп. | `GET /api/eios/curators`, `/api/eios/rooms`, `/api/eios/percentile` | по приоритету |

Антифича: `/api/eios/auto_pass_plan` намеренно возвращает
`graded_autopass_retired`; автоматическое решение/отправка тестов не
реализуется.

## Публичный OpenAPI

`api_docs/openapi.yaml` описывает только `/api/health` и `HealthResponse`.
`APP_AUTH_DRAFT.md` - черновик, не контракт. Android-код может иметь DTO
для внутренних/реальных endpoints, но публичная документация не должна
обещать их как доступные, пока backend не готов. После серверной реализации
нужно обновить OpenAPI, а затем Android-клиент, не наоборот.

## Ошибки и retry

| Ситуация | `LoadFailureKind` | UI |
|---|---|---|
| Нет токена | NOT_AUTHENTICATED | «Нужен вход» с повтором, без выдуманных данных |
| HTTP 401 | NOT_AUTHENTICATED | то же |
| HTTP 403 / `eios_required` | EIOS_REQUIRED | «Нужен вход в ЭИОС» |
| HTTP 429 | RATE_LIMITED | понятное сообщение, без автоматического шквала запросов |
| HTTP 5xx | SERVER | ошибка с кнопкой «Повторить» |
| timeout | TIMEOUT | ошибка; при наличии кэша - старая лента и баннер |
| IOException | NETWORK | ошибка/офлайн-баннер |
| неожиданный JSON | INVALID_RESPONSE | ошибка с retry |

`CancellationException` всегда пробрасывается. После `401` один refresh
будет добавлен только вместе с настоящим auth; сейчас refresh отсутствует.
