# HANDOFF: состояние Android-проекта

Релиз `v0.11.0` от 24.12.2026: разгруженная главная (без повторов заголовка и времени),
многослойные адаптивные виджеты Graphite (`4×1`, `4×2`, `4×3`, `2×2`) с живым прогрессом пары,
монохромный Android 16 Live Update (`promoted=true`, `API 36.1`), переключатели `44×26`,
единый `ScheduleCache.freshestDay()`, проверка подписи `apksigner` в `release.yml` и обновлённая презентация.
Старые отчёты ниже относятся к предыдущим сборкам. [Виджет и уведомления](WIDGET.md).

Начни с [README.md](../README.md), [AGENTS.md](../AGENTS.md), [CONTRIBUTING.md](../CONTRIBUTING.md), [ROADMAP.md](../ROADMAP.md) и [docs/DEVELOPMENT_API.md](DEVELOPMENT_API.md).

## Актуальное состояние

Публичный нативный Android-клиент **Цифра 42** (`meponqq/zifra42-android`, ветка `main`, лицензия **GPL-3.0-only**). Серверная часть и Telegram-бот находятся в отдельном закрытом репозитории.

## Что работает

- **Дизайн-система:** Graphite (`#F2F2F5` / `#18181B`), 6 палитр, 4 темы, статические TTF, логотип `Ц42`, планшетный режим.
- **3D-онбординг:** Google Filament `1.82.0` (`cockpit.glb`), энергосберегающий `ZifraMotionPolicy`.
- **Расписание:** день/неделя, свайпы (без лишних стрелок дней), `DayStrip`, `HorizontalPager`-календарь, `BellsSheet`, поиск, избранные группы, заметки, экспорт `.ics`, Room-кэш (TTL 30 дней), привязка не-администраторов к своей группе из ЭИОС.
- **ЭИОС:** мгновенное открытие из кэша и поэтапная дозагрузка вкладок, графики `Canvas` (балл по предметам, динамика и распределение), поиск/сортировка предметов, калькулятор «до 4,50», каталог преподавателей и студентов в чате, задания, комнаты, курсы, `MaterialViewer` (PDF/изображения).
- **Уведомления и новости:** App-First SSE-канал + скрываемая плашка + in-process режим без плашки, сводки (`07:40` / `Вс 18:00`), новости и релизы с комментариями/реакциями.
- **Community Builds и Fork Attribution:** 3 flavor-варианта (`official`, `community`, `dev`) с раздельной установкой (`ru.zifra42.app`, `.community`, `.dev`), 12 полей `BuildConfig`/`BuildIdentity`, защита `AppUpdater` от перезаписи форков официальными APK, обновлённый экран «О приложении», `BUILDING.md`, `FORKING.md` и `NOTICE` (GPL-3.0 Section 7(b)).
- **Open Source инфраструктура:** `GOVERNANCE.md`, `CONTRIBUTING.md` (DCO 1.1 + AI-политика), `CODE_OF_CONDUCT.md`, `API_TERMS_OF_SERVICE.md`, `PRIVACY.md`, 5 Issue Forms, полный PR-шаблон, `.github/CODEOWNERS`, `docs/DEVELOPMENT_API.md`, fork-safe `Android CI` + `Dependency Review` + `CodeQL`.
- **Авторизация:** Telegram-бот (`autoVerify` App Links) и ЭИОС, короткоживущий access JWT, single-flight ротация refresh-токена с `refreshMutex.withLock`.

## Проверка

Локально: `115/115` JVM-тестов (`24` suites), `lintDebug`: `0 errors, 0 warnings`, `DASH_HITS=0`, `HARDCODED_HITS=0`.
