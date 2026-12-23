# Zifra 42 - Android

Нативный Android-клиент учебного сервиса Zifra 42. Публичный репозиторий
содержит только клиент; закрытый Rust-бэкенд и Telegram-бот остаются в
`meponqq/zifra42bot`.

> В debug-сборке доступен синтетический demo-режим с пометкой «демо».
> Release-сборка без серверной авторизации показывает честный экран входа.

## Стек

| Слой | Технология |
|---|---|
| Язык и UI | Kotlin 2.4.21, Jetpack Compose, Material 3 Expressive |
| Навигация | Navigation 3 (`ZifraBottomNavigation` / `ZifraNavigationRail`) |
| Архитектура | MVVM + Repository + UDF, StateFlow, Coroutines, ручной `AppContainer` |
| Сеть и кэш | Retrofit 3, OkHttp 5, `kotlinx.serialization`, Room 2.8.5 (TTL 30 дней) |
| Хранилища | DataStore Preferences (`SettingsStore`, `LessonNotesStore`), Keystore AES-GCM |
| 3D и медиа | Google Filament 1.82.0 (`cockpit.glb`, Apache-2.0), `PdfRenderer` + `LruCache(5)` |
| Релизы | GitHub Actions (авто-Beta на `main` + Stable по тегу `v*`), SHA-256 `AppUpdater` |
| Backend | `https://zifra42.dpdns.org/` |

## Возможности

- **Дизайн Graphite 1:1 с Mini App:** строгий монохром (`#F2F2F5` / `#18181B`),
  6 палитр, 4 темы (`DARK`, `LIGHT`, `AMOLED`, `SYSTEM`), статические TTF
  `Onest` / `Manrope` / `Inter` / `Montserrat`, реальный логотип `Ц42`.
- **3D-онбординг:** 4 интерактивных шага на Filament `cockpit.glb`,
  монохромная сцена на шагах 1..3, аналитический raycast по экрану, поворот
  корпуса и обзор 360°, синхронные звонки и чистый предпросмотр ЭИОС.
- **Расписание:** день/неделя, свайпы с `VelocityTracker`, 6-дневная полоса
  `DayStrip`, `HorizontalPager`-календарь (240 месяцев) с `Сегодня`/`Завтра`,
  `BellsSheet` 1:1 с `BellsModal.svelte` (мои пары сегодня / все 6 звонков,
  живые часы колледжа), личные заметки к парам, экспорт `.ics`.
- **Нативные функции:** 4 канала уведомлений, WorkManager-напоминания
  (5/10/15/30 мин, «Отложить на 5 мин»), живое уведомление текущей пары,
  `MaterialViewer` (ленивый `PdfRenderer` + `LruCache(5)`, изображения, zoom,
  download, Share, `ACTION_VIEW`), Home Screen AppWidget в монохромном
  Graphite, 4 app shortcuts, `profileinstaller:1.4.1`,
  opt-in `-PreleaseAbiSplits=true`.
- **Энергоэффективность:** `ZifraMotionPolicy` (`HIGH`/`BALANCED`/`LOW_POWER`),
  `repeatOnLifecycle` для таймеров и тикеров, `pause()`/`resume()` для
  Filament, `ON_RESUME`/`ON_PAUSE` для датчика наклона.
- **Автообновление и диагностика:** переключатель каналов `Релиз` / `Бета`
  в профиле, потоковая проверка SHA-256 и установка через `FileProvider`;
  прозрачная анонимная телеметрия устройства (`TelemetryDiagnosticsSheet`) с
  отключением, копированием JSON и очисткой буфера.

## Сборка и тесты

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Проверено на `emulator-5582`: **71/71 JVM-тест** (`17` suites), **12/12
instrumented-тестов**, `lintDebug`: `0 errors, 3 warnings, 0 hints`.

## Как выглядит

| 3D-онбординг | Главная (Graphite) | Расписание звонков |
|---|---|---|
| ![3D-онбординг](docs/screenshots/onboarding-intro.png) | ![Главная Graphite](docs/screenshots/home-dark.png) | ![Звонки](docs/screenshots/bells-sheet.png) |

Остальные свежие снимки: [звонки в 3D](docs/screenshots/onboarding-group.png),
[ЭИОС в 3D](docs/screenshots/onboarding-eios.png),
[палитры в 3D](docs/screenshots/onboarding-appearance.png),
[ЭИОС](docs/screenshots/eios-dark.png),
[профиль](docs/screenshots/profile-dark.png),
[экран входа](docs/screenshots/auth-screen.png),
[уведомление](docs/screenshots/reminder-notification.png),
[просмотрщик PDF](docs/screenshots/material-viewer-page1.png).

## Документация

- [AGENTS.md](AGENTS.md) - правила разработки и стек.
- [docs/HANDOFF.md](docs/HANDOFF.md) - краткая передача проекта.
- [docs/SESSION_STATE.md](docs/SESSION_STATE.md) - результаты сборок и тестов.
- [docs/UI_REVIEW.md](docs/UI_REVIEW.md) - визуальный QA.
- [ROADMAP.md](ROADMAP.md) - план и чек-лист.
- [docs/FEATURE_PARITY.md](docs/FEATURE_PARITY.md),
  [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md),
  [docs/DESIGN.md](docs/DESIGN.md),
  [docs/DECISIONS.md](docs/DECISIONS.md),
  [docs/KNOWN_ISSUES.md](docs/KNOWN_ISSUES.md),
  [docs/RELEASE.md](docs/RELEASE.md).

## Лицензия

GPL-3.0-only ([LICENSE](LICENSE)). Google Filament `1.82.0` - Apache-2.0.
Шрифты - OFL-1.1 (`third_party/fonts/`, `third_party/manrope/`).
