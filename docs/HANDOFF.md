# HANDOFF: передача Android-проекта

Начни с [AGENTS.md](../AGENTS.md), затем [SESSION_STATE.md](SESSION_STATE.md),
[UI_REVIEW.md](UI_REVIEW.md) и [ROADMAP.md](../ROADMAP.md).

## Актуальное состояние

Публичный нативный Android-клиент Zifra 42 (`meponqq/zifra42-android`, ветка
`main`). Старые теги, 17 pre-rewrite прогонов GitHub Actions и устаревшие
скриншоты удалены; документация очищена до актуального состояния.

## Что работает

- **Дизайн-система:** чистый монохромный Graphite (`#F2F2F5` / `#18181B`,
  без голубого оттенка), 6 палитр, 4 темы (`DARK`/`LIGHT`/`AMOLED`/`SYSTEM`),
  настоящие TTF `Onest` (+ Manrope/Inter/Montserrat), логотип `Ц42`,
  `ZifraMotionPolicy`, `ZifraHaptics`.
- **3D-онбординг 1:1 с Mini App:** Google Filament `1.82.0` (`cockpit.glb`),
  монохромная сцена `#0D0E11` на шагах 1..3 и цвет палитры на шаге 4,
  единая шторка звонков/деталей над полной 6-дневной лентой, чистый ЭИОС
  с единой карточкой GPA/посещаемости, `pause()`/`resume()`, async preload.
- **Расписание:** день/неделя, свайпы с `VelocityTracker`, 6-дневная полоса
  `DayStrip`, `HorizontalPager`-календарь с `Сегодня`/`Завтра`,
  `BellsSheet` 1:1 с `BellsModal.svelte` (мои пары/все 6 звонков, часы
  колледжа, без кнопки звука звонка), заметки (`LessonNotesStore`), экспорт
  `.ics`, Room-кэш (TTL 30 дней).
- **Нативные функции:** 4 канала уведомлений + WorkManager (5/10/15/30 мин),
  `OngoingLessonNotifier`, `ScheduleChangeDetector`, `MaterialViewer`
  (ленивый `PdfRenderer` + `LruCache(5)`, `detectTransformGestures`,
  `ACTION_VIEW`), Home Screen AppWidget в чистом Graphite, 4 app shortcuts,
  `profileinstaller:1.4.1`, `-PreleaseAbiSplits=true`.
- **Авторелизы, телеметрия и безопасность:** `.github/workflows/release.yml`
  (авто-Beta на `push` в `main` + Stable по чистому тегу `v*` /
  `workflow_dispatch`), `codeql.yml`, `CODEOWNERS`, Issue Forms,
  `CODE_OF_CONDUCT.md`, Private Vulnerability Reporting, Dependabot alerts &
  security updates, Discussions, защита `main`; `AppUpdater` (SHA-256 + host
  allowlist); `core/telemetry/AppTelemetry.kt` + `TelemetryDiagnosticsSheet`.

## Главный блокер

Серверные `/api/app-auth/*` ещё не активированы на бэкенде. В release
отображается экран входа; debug demo-данные явно помечены «демо».
