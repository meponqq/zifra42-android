# Состояние сессии

Дата: 23.12.2026. Актуальная сборка `meponqq/zifra42-android` (ветка `main`).

## Что сделано

1. **P1-P5 паритет с Mini App, производительность и чистый lint:**
   - **BellsSheet и 3D-звонки:** удалена лишняя кнопка «Звук звонка» и код
     `AudioTrack` / `BellWaveBars`; в `PhoneScreenCanvas` шторка звонков
     переработана в воздушный borderless-стиль, часы колледжа рассчитываются
     из `selected.end - minsLeft`, а `PhoneRaycast` обновлён под новую
     разметку. В `CalendarSheet` добавлены быстрые кнопки `Сегодня`/`Завтра`.
   - **Schedule и дизайн-система:** смягчены `GraphiteDark.border` / `divider`,
     убрана яркая specular-рамка у `ZifraCard`, колонка времени сужена до
     `60.dp`, неактивные вложенные карточки сделаны плоскими, между
     параллельными активными подгруппами добавлен отступ `6.dp`, добавлена
     6-дневная полоса `DayStrip` без горизонтальной прокрутки, компактный
     скользящий `ZifraSegmentedControl`, снижена тень дока, уплотнена шкала
     `ZifraTypography`.
   - **ЭИОС и Auth:** в `EiosScreen` добавлена карточка «Что делать сегодня»,
     цветовая кодировка GPA, адаптивный unread badge, сохранение открытого
     чата при открытии PDF, выравнивание сводки по верхней линии. В
     `AuthScreen` переведён glow на `drawWithCache` (отключён для Graphite),
     добавлен guard на IME action, `KeyboardType.Text` и `semantics`.
   - **PDF и lint-гигиена:** `MaterialViewer` переведён на ленивый
     `PdfDocumentSession` (`PdfRenderer` + `LruCache(5)`) и `Dispatchers.IO`;
     в `widget_schedule.xml` цвет статуса заменён на `#F4F4F5` и вынесены
     `@string` ресурсы; добавлен `tools:targetApi="s"` в
     `widget_schedule_info.xml`; `createBitmap`, `mutableIntStateOf`,
     `mutableFloatStateOf`; иконки перенесены из `mipmap-anydpi-v26` в
     `mipmap-anydpi`; снят лишний `@OptIn`.
2. **Round 2 визуальная полировка по свежим скриншотам:**
   - `ScheduleCards.kt`: акцент-полоса `isCurrent` вписана внутрь скруглений
     (`vPad = 14.dp`/`20.dp`, `barInset = 1.dp`, `barW = 3.dp`), смягчена
     внутренняя рамка (`0.24f..0.10f`).
   - `ScheduleSheets.kt`: увеличен вертикальный воздух у строки перемены
     перед активной `4-й парой` (`vertical = 6.dp` / `5.dp`).
   - `EiosScreen.kt`: заголовки `Средний балл` и `Посещаемость` выровнены
     по `Alignment.Top` (`VerticalDivider` `60.dp`).
   - `PhoneScreenCanvas.kt`: статичные часы `10:15` заменены на расчётные
     `selected.end - minsLeft`.
   - `OnboardingScreen.kt`: нижняя подсказка на шаге 2/4 меняется в
     зависимости от `showBells`.
3. **Автоматические двухканальные релизы (Beta + Stable):**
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

- **OBSERVED (`task-1423`):** `assembleDebug :app:testDebugUnitTest
  :app:lintDebug :app:connectedDebugAndroidTest` -> `BUILD SUCCESSFUL in 1m 51s`.
  - JVM unit-тесты: **64/64 PASS** (`15` suites, `0` fail, `0` err).
  - Instrumented (`emulator-5582`): **12/12 PASS** (2
    `AppStressInstrumentedTest`, 2 `RoomScheduleCacheTest`, 3
    `OnboardingScreenUiTest`, 5 `ScheduleScreenUiTest`).
  - Lint: **`0 errors, 3 warnings, 0 hints`** (только внешние уведомления о
    новых версиях Gradle `9.9.4` и Kotlin `2.5.0`).
  - APK (debug, universal): **`52 266 114` байт**, SHA-256
    **`e25f86605aca02578f1aeee642304a5396e244bd9d858cc33f3c4abfdd606622`**.
- **OBSERVED (`task-1428`):** визуальный QA Round 2 + live телеметрия на
  `emulator-5582`:
  - `COLD` start `3964ms`, `HOT` relaunch `104ms`.
  - `BG_LOG_LINES=0` (5 с в фоне), `ERR_LOG_LINES=0`.
  - `Activities: 1`, `AppContexts: 5`, `TOTAL PSS: 142123 KB`,
    `Native Heap: 17585 KB`.
  - `gfxinfo`: `514` frames, `109` janky (`21.21%`), `50p 32ms`, `90p 57ms`,
    `95p 109ms`, `99p 300ms` (SwiftShader).
  - Пересняты и визуально проверены все 8 скриншотов + временная проверка
    светлой темы Graphite.

## Непроверенное и блокеры

- **UNKNOWN:** аппаратный GPU/батарея/release R8/TalkBack/launcher widget на
  физическом устройстве; публикация подписанного ABI-split релиза (требует
  keystore-секретов в GitHub Secrets).
- **BLOCKED:** серверные `/api/app-auth/*` и реальные ответы `/api/eios/*`.
