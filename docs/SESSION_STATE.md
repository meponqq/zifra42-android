# Состояние сессии

Дата: 23.12.2026. Актуальная сборка `meponqq/zifra42-android` (ветка `main`).

## Что сделано

1. **Чистый монохромный Graphite и 1:1 паритет с Mini App:**
   - `ZifraColors.kt`: `scheduleAccent` возвращает чистый `accent` для
     `GRAPHITE` (`#F2F2F5` / `#18181B`, без голубого оттенка); остальные 5
     палитр сохраняют `lerp(accent, textPrimary, 0.22f)` для прохождения
     WCAG AA (`>= 4.5`).
   - `ZifraIcons.kt`: добавлены `VolumeUp` и `Coffee`, переведены `MenuBook`
     и `EventNote` на `AutoMirrored`.
   - `PhoneScreenCanvas.kt` и `InteractivePhoneStage.kt`: `GRAPHITE` accent
     исправлен на `#F4F4F5` / `#18181B`, `glow` смягчён до `#16181F`,
     `emissiveFactor` снижен до `1.02f`, `beamColor` монохромный на шагах
     1..3; `drawEiosScreen` пересобран 1:1 с `appScreens.ts` (иконки
     `refresh`/`exit`, единая карточка GPA/посещаемости `4.62`/`72%`, чипы
     фильтров, карточки предметов с оценками `4.62`/`3.40`/`4.10`);
     демо-звонки синхронизированы с `CollegeTime`.
   - `OnboardingScreen.kt`: фон `#0D0E11` на шагах 1..3, убран голубой
     верхний градиент, убраны 2 лишних чипа на шаге 3.
   - `ScheduleSheets.kt` + `ScheduleScreen.kt`: `BellsSheet` пересобран 1:1
     с `BellsModal.svelte` (borderless `bell-now` строка, мои пары сегодня /
     `Все 6 звонков колледжа`, большие перемены с иконкой `Coffee`, кнопка
     `Звук звонка` с specular-градиентом и 4-bar wave анимацией).
2. **Автоматические двухканальные релизы (Beta + Stable):**
   - `app/build.gradle.kts`: дефолт `0.1.0-beta.1` + поддержка
     `-PoverrideVersionName` и `-PoverrideVersionCode`.
   - `.github/workflows/release.yml`: авто-Beta pre-release на `push` в
     `main` (`paths-ignore: docs/**, **.md, .gitignore`,
     `v0.1.0-beta.<run_number>`, `prerelease: true`, `make_latest: false`),
     Stable по чистому тегу `v*` (`make_latest: true`), `workflow_dispatch`
     с выбором `beta`/`stable`.
   - `UserSettings.kt`, `SettingsStore.kt`, `AppUpdater.kt`,
     `AppUpdaterTest.kt`, `ProfileScreen.kt`: переключатель каналов
     `Релиз` / `Бета` в профиле, `selectReleaseCandidate` с unit-тестами,
     бейдж канала и кнопка «Переключиться на бету» при отсутствии стабильных
     релизов.
3. **Очистка репозитория и CI:**
   - **OBSERVED:** локальных и удалённых git-тегов `0`.
   - **OBSERVED (`task-1120`):** удалены все 17 старых pre-rewrite прогонов
     GitHub Actions (`EXIT=0`).
   - Удалены `docs/screenshots/graphite-refinement/` (46 файлов) и 6
     устаревших PNG (`gallery-dark`, `home-amoled`, `home-light`,
     `profile-reminder-settings`, `splash-graphite`, `tablet-home`).
   - Документация очищена до актуального состояния.

## Результаты проверок (23.12.2026)

- **OBSERVED (`task-1145`):** `assembleDebug :app:testDebugUnitTest
  :app:lintDebug :app:connectedDebugAndroidTest` -> `BUILD SUCCESSFUL in 1m 36s`.
  - JVM unit-тесты: **64/64 PASS** (`15` suites, `0` fail, `0` err).
  - Instrumented (`emulator-5582`): **12/12 PASS** (2
    `AppStressInstrumentedTest`, 2 `RoomScheduleCacheTest`, 3
    `OnboardingScreenUiTest`, 5 `ScheduleScreenUiTest`).
  - Lint: `0 errors, 9 warnings, 2 hints` (`UnusedAttribute` API 31+ и 2
    `HardcodedText` в `widget_schedule.xml` безвредны).
  - APK (debug, universal): **`51 485 015` байт**, SHA-256
    **`aa7557500b19f4db9acc925a90cd1862353715e6056d85772c9a2e877ec36766`**.
- **OBSERVED (`task-1150`):** `COLD` start `3784ms`; `logcat AndroidRuntime:E
  Filament:E` -> `ERR_LOG_LINES=0`; пересняты и визуально проверены все 8
  актуальных скриншотов + нижняя часть профиля (`Канал обновлений`).
- **OBSERVED (стресс-тест памяти предыдущей сборки, `task-955`):**
  `BG_LOG_LINES=0` за 5 с в фоне, HOT relaunch `164ms`,
  `Activities: 1 -> 1`, `AppContexts: 5 -> 5`, `gfxinfo` jank `28.52%`,
  `99p 150ms`.

## Непроверенное и блокеры

- **UNKNOWN:** аппаратный GPU/батарея/release R8/TalkBack/launcher widget на
  физическом устройстве; публикация подписанного ABI-split релиза (требует
  keystore-секретов в GitHub Secrets).
- **BLOCKED:** серверные `/api/app-auth/*` и реальные ответы `/api/eios/*`.
