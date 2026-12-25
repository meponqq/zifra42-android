# AGENTS.md: Android-клиент Zifra 42

Инструкция для разработчиков и AI-агентов перед работой в `android_app`.

## Начни здесь

1. [docs/HANDOFF.md](docs/HANDOFF.md) - краткое текущее состояние.
2. [docs/SESSION_STATE.md](docs/SESSION_STATE.md) - последние сборки, тесты и
   метрики.
3. [ROADMAP.md](ROADMAP.md) - актуальный чек-лист.
4. [docs/DESIGN.md](docs/DESIGN.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md),
   [docs/FEATURE_PARITY.md](docs/FEATURE_PARITY.md),
   [docs/KNOWN_ISSUES.md](docs/KNOWN_ISSUES.md),
   [docs/RELEASE.md](docs/RELEASE.md).
5. `git status --short` перед правками.

## Проект

Публичный нативный Android-клиент Zifra 42 (`meponqq/zifra42-android`, ветка
`main`). Закрытый Rust-бэкенд, Telegram-бот и секреты остаются в приватном
`meponqq/zifra42bot`. Публичный API: `https://zifra42.dpdns.org/`.

Текущая версия по умолчанию: `0.9.2` (`versionCode 1`); CI-сборки
передают `-PoverrideVersionName` и `-PoverrideVersionCode`.

Варианты сборки: `official`, `community`, `dev`. Для тестов и lint указывайте
вариант явно. Актуальная проверка виджетов и ограничения в `docs/WIDGET.md`.

## Что работает

- **Чистый монохромный Graphite по умолчанию (`#09090B` / `#131317` / `#F4F4F5`, без синего градиента и без `ambientGlow`)**, 6 палитр (`Графит`, `Камень`, `Шалфей`, `Ember`, `Rosé Pine`, `Catppuccin`), 4 темы (`DARK`, `LIGHT`, `AMOLED`, `SYSTEM`), статические TrueType-шрифты `Onest`/`Manrope`/`Inter`/`Montserrat`, реальный логотип `Ц42`.
- **3D-онбординг 1:1 с Mini App:** Google Filament `1.82.0`
  (`assets/intro/cockpit.glb`), фон `#0D0E11` на шагах 1..3 и цвет палитры
  на шаге 4, 3-slot direct `ByteBuffer` ring, on-demand `Choreographer`,
  `pause()`/`resume()`, async preload на `Dispatchers.IO`,
  `PhoneScreenCanvas` (единая шторка звонков/деталей над полной 6-дневной
  лентой, чистый ЭИОС 1:1 с `appScreens.ts`), `PhoneRaycast`,
  `DeviceTiltSensor` (`ON_RESUME`/`ON_PAUSE`).
- **Расписание и `BellsSheet`:** день/неделя, свайпы с `VelocityTracker`,
  6-дневная полоса `DayStrip` без прокрутки, `HorizontalPager`-календарь
  (240 месяцев) с быстрыми кнопками `Сегодня`/`Завтра`, `BellsSheet` 1:1 с
  `BellsModal.svelte` (borderless `bell-now` строка, мои пары сегодня /
  `Все 6 звонков колледжа`, большие перемены с `Coffee`), личные заметки
  (`LessonNotesStore`), экспорт `.ics`, Room `2.8.5` кэш (TTL 30 дней).
- **Нативные функции и производительность:** `ZifraMotionPolicy`
  (`HIGH`/`BALANCED`/`LOW_POWER`), `ZifraHaptics`, `repeatOnLifecycle` для
  таймеров/тикеров, 4 канала уведомлений + WorkManager (5/10/15/30 мин,
  «Отложить на 5 мин»), `OngoingLessonNotifier`, `ScheduleChangeDetector`,
  `MaterialViewer` (ленивый `PdfDocumentSession` + `LruCache(5)`,
  `detectTransformGestures`, `ACTION_VIEW`), Home Screen AppWidget в чистом
  Graphite (`ZifraScheduleWidgetProvider`), 4 app shortcuts,
  `profileinstaller:1.4.1`, opt-in `-PreleaseAbiSplits=true`.
- **Двухканальные авторелизы и обновления:** `.github/workflows/release.yml`
  (авто-Beta `v<next-minor>.0-beta.<run_number>` на `push` в `main` + Stable по
  чистому тегу `v*` или `workflow_dispatch`), переключатель `Релиз` / `Бета`
  в профиле и `AppUpdater` с обязательной потоковой проверкой SHA-256.
- **Архив тестов 23.12.2026:** **71/71 JVM-тест** (`17` suites), **12/12
  instrumented-тестов** на `emulator-5582`, lint `0 errors, 3 warnings,
  0 hints` (только уведомления о новых версиях Gradle/Kotlin).
- **Телеметрия и Open-Source безопасность:** `core/telemetry/AppTelemetry.kt`
  (анонимный UUID `installId`, ring-buffer 50 событий, фильтр секретов/PII,
  `TelemetryDiagnosticsSheet`), `codeql.yml`, `CODEOWNERS`, YAML Issue Forms,
  `CODE_OF_CONDUCT.md`, Private Vulnerability Reporting, Dependabot alerts &
  security updates, Discussions и защита `main`.

## Обязательные правила

1. Никаких секретов, токенов, паролей, keystore и `local.properties` в Git.
2. Не подделывать Telegram `initData`. Авторизация только через серверный
   поток (`/api/app-auth/*` сейчас ожидает активации на бэкенде).
3. Demo-данные строго под `BuildConfig.DEBUG`; в release-сборке недоступны (рабочие экраны не замусорены метками «Демо»).
4. Без длинных тире `U+2013` / `U+2014` в `.kt`, `.xml`, `.md`, `.yml`.
5. Лицензия GPL-3.0-only; `.agents/` не коммитить; без JS/WebView/Three.js.
6. Не заявлять непроверенные устройства/метрики.
7. Продакшн, бэкенд `server_rs/` и корневой репозиторий `d:\zifra42bot`
   из задач Android не трогать.

## Стек и команды

| Компонент | Версия |
|---|---|
| AGP / Gradle / Kotlin | `9.5.3` / `9.9.4` / `2.4.21` |
| Compose BOM / Material 3 | `2026.12.00` / `1.5.0` |
| Navigation 3 / Room / KSP | `1.2.2` / `2.8.5` / `2.3.16` |
| Retrofit / OkHttp / Coroutines | `3.0.0` / `5.5.1` / `1.11.0` |
| DataStore / WorkManager / Filament | `1.3.0` / `2.12.0` / `1.82.0` |
| `profileinstaller` | `1.4.1` |
| `compileSdk` / `targetSdk` / `minSdk` | `37.2` / `37` / `26` |

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat --no-daemon :app:assembleOfficialDebug :app:testOfficialDebugUnitTest :app:lintOfficialDebug
```

PNG с AVD снимать в `/sdcard` и забирать через `adb pull` (не PowerShell `>`).

## Архив проверок 23.12.2026

- APK (debug, universal): `52 229 950` байт, SHA-256
  `ccdd1a2acbd6fd985fa54ed622d3f26d26069b7a35e4fdacf57da5c67fa2bdd7`.
- `testDebugUnitTest`: `71/71 PASS` (`17` suites).
- `connectedDebugAndroidTest` (`emulator-5582`): `12/12 PASS` (2
  `AppStressInstrumentedTest`, 2 `RoomScheduleCacheTest`, 3
  `OnboardingScreenUiTest`, 5 `ScheduleScreenUiTest`).
- `lintDebug`: `0 errors, 3 warnings, 0 hints`.
- Live AVD телеметрия: `COLD 3104ms..3363ms`, `HOT 89ms`, `BG_LOG_LINES=0`,
  `ERR_LOG_LINES=0`, `Activities: 1`, `TOTAL PSS: 147109 KB`.
- Свежие скриншоты: `onboarding-intro.png`, `onboarding-group.png`,
  `onboarding-eios.png`, `onboarding-appearance.png`, `home-dark.png`,
  `bells-sheet.png`, `eios-dark.png`, `profile-dark.png`.
