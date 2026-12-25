# Состояние сессии

## Tunnel Lifecycle Race Fix (26.12.2026)

OBSERVED: в `ZifraApp.kt` подписки `settingsStore.settings` и `authRepository.session` переведены на `Lifecycle.State.CREATED`, чтобы исключить гонку между `BootCompletedReceiver` и остановленной за lockscreen `MainActivity` (ранее замороженный `STARTED`-коллектор с устаревшим `session=false` останавливал только что поднятый `DeviceTunnelService` через 72 мс). Проверки: `:app:testOfficialDebugUnitTest :app:assembleOfficialDebug :app:lintOfficialDebug` (`BUILD SUCCESSFUL in 2m 44s`).

## Tunnel Dispatcher Deadlock & Prelogin Handoff Fix (26.12.2026)

OBSERVED: выделен независимый `OkHttp Dispatcher(maxRequestsPerHost = 32)` для `TunnelRelayEngine` в `DeviceTunnelService.kt`, повышен лимит общего `OkHttpClient`, добавлен ранний запуск `DeviceTunnelController.sync` в `AuthRepository.installSessionLocked`. Проверки: `:app:testOfficialDebugUnitTest :app:assembleOfficialDebug :app:lintOfficialDebug` (`BUILD SUCCESSFUL in 3m 21s`).

## Full Optimization & 25-Test Instrumented Sweep (26.12.2026)

OBSERVED: крипто-вызовы `AndroidKeystore` в `SecureSessionStore.kt` и `WorkManager`-планировщики в `ZifraApp.kt` перенесены на `Dispatchers.IO`, устранены 2 `ModifierParameter` (`OnboardingScreen.kt`) и warning компилятора (`EiosScreen.kt`). Итог: Gradle `43 suites / 241 tests / 0 failed`, `0` код-варнингов в `lintOfficialDebug`, R8 `officialRelease` ок, 8 instrumented-сьютов на `ZifraLiveQA36` (`OK (25 tests)` за `101.573s`), установлен на `00201353Y005691`.

## R8 ProGuard + EIOS-only Notifications UI (26.12.2026)

OBSERVED: добавлены `-keep` правила R8 для `@JavascriptInterface` (`TurnstileSolver`), скрыты недоступные Telegram-действия при `telegramLinked == false` в `ProfileSubScreens.kt`, добавлен `tunnel_ticket` в `TelegramExchangeRequest`. Проверено: `43 suites / 241 tests / 0 failed / 0 skipped`, `assembleOfficialDebug`, R8 `assembleOfficialRelease` (`30 842 921` Б), `lintOfficialDebug` (`BUILD SUCCESSFUL`), `install -r` на `00201353Y005691` с автозапуском обоих FGS, `graphify update` (`3709 nodes, 11074 edges`).

## Mandatory Auth Gate + Fixed Group + Conditional Subgroup (26.12.2026)

OBSERVED: реализованы жёсткий маршрут `Intro -> Onboarding -> AuthGate` (`defaultDemoMode=false`, удалён `Локальный вход (debug)`), полное удаление выбора/переключения группы во всех экранах, а также автоматический пост-логин выбор подгруппы только при `hasSubgroups == true` (`/api/groups` `group_meta` или `subgroup in 1..2` в парах). Проверки: `:app:testOfficialDebugUnitTest :app:assembleOfficialDebug :app:assembleOfficialDebugAndroidTest :app:lintOfficialDebug` (`BUILD SUCCESSFUL`), `emulator-5554` (`ZifraLiveQA36`) 5 сьютов (`OK (20 tests)` in `173.819s`), установка на `00201353Y005691` (`Success`), `graphify update` (`3707 nodes, 11076 edges`).

## Phone egress tunnel (25.12.2026, до релиза)

OBSERVED: реализованы `DeviceTunnelApi` (state only), `DeviceTunnelRepository`, `DeviceTunnelProtocol`, read-only `DeviceTunnelSubScreen` в профиле (статус, последний контакт, проверка, текст об обязательной связи). Пользовательский toggle и `phoneTunnelEnabled` удалены по требованию владельца; backend `enable/disable` удалены (404), смена телефона только через выход и новый вход. `phone_offline` остаётся отдельным `LoadFailureKind.PHONE_OFFLINE` с кэш-fallback и сообщением; `EiosRepository`/`EiosSnapshot` показывают баннер офлайн-телефона. Сервис на `specialUse` FGS для API 34+, network callback, 401 refresh, 409 stop, фон без `isAppStarted`, запуск из Boot/FCM/`MY_PACKAGE_REPLACED`. Проверки: JVM `168/0/0/0` (32 suites), `assembleDevDebug` ok, APK `53 733 076` Б SHA-256 `9034b78ff4a803830c78ce93a76e035bc0322d224d6207e4890b23e7777e0464`; эмулятор `emulator-5556`: вход, online, read-only экран, logout cleanup; `pm clear` выполнен. Не проверено: физический телефон (не в ADB), реальный reboot, FCM wake (dev flavor), визуальный экран `Офлайн` (серверный код проверен). Полный контекст - в корневом `docs/SESSION_HANDOFF.md` egress18.

Релизная подготовка `v0.11.0` от 24.12.2026 поверх `dee29fe`.
OBSERVED: разгружена главная (`ScheduleLiveHeroCard` без повтора дисциплины, однострочный `ScheduleChangesBanner`,
убрано повторное `в HH:mm` в `LessonCard`), переработаны 4 адаптивных виджета Graphite (`4×1`, `4×2`, `4×3`, `2×2`:
многослойный градиент `#0E0F13-#15171E`, акцент-полоса, статус-бейдж, круглая кнопка обновления, живой прогресс пары,
вложенная поверхность списка), обновлены скриншоты (`WidgetRenderTest`, `WidgetHostTest`, `ScheduleScreenUiTest#captureCleanHomePreview` 3/3),
медиа-обложка, видеообзор и презентация.
Ниже сохранена история предыдущих сборок. [Виджет и уведомления](WIDGET.md).

Дата: 23.12.2026. Актуальная сборка `meponqq/zifra42-android` (ветка `main`).

## Что сделано

0. **Релиз `v0.7.0`: полный журнал ЭИОС с календарём предмета и Profile Hub 1:1 с Mini App:**
   - **ЭИОС Оценки (`EiosRepository.kt`, `DisciplineCalendar.kt`, `EiosScreen.kt`):** фильтр нулей (`0`) через `normalizeEiosMark`, парсинг русских/ISO дат (`parseRussianOrLooseIsoDate`), вычисление среднего балла предмета (из `gpa`/`average`/оценок), разбор `recent_grades`, `debts`, `rating`, честные пороги цвета посещаемости (`>=85` success, `>=70` warning, `<70` error), карточка «Что делать сегодня», «Последние оценки» + шторка «Вся история», подвкладки `Все | Пропуски | Долги`, раскрываемые карточки предметов с `FlowRow` реальных оценок и интерактивным `DisciplineCalendarSection`.
   - **Profile Hub и серверный слой (`ZifraApi.kt`, `ProfileBackendRepository.kt`, `ProfileSubScreens.kt`, `ProfileScreen.kt`):** Hub 1:1 с `ProfileView.svelte` (кнопка `Новости` с unread-бейджем + 5 подэкранов: `Уведомления` с живой синхронизацией 5 флагов Telegram-бота, дней `Пн-Сб`, пресетов `Пн-Пт`/`Пн-Сб` и «Тест в Telegram» + локальные настройки Android; `Новости и обновления` с автоматическим fallback на GitHub Releases; `Учебный календарь` `/api/academic_calendar`; `Оформление и тема`; `Приложение и безопасность`).
   - **Проверки:** `99/99` JVM (`22` suites), lint `0 errors / 0 warnings`, `DASH_HITS=0`, `HARDCODED_HITS=0`.

1. **Релиз `v0.6.0`: `Цифра 42`, фикс UI по реальным скриншотам с телефона и оптимизация под 120 Гц:**
   - **Имя приложения:** `app_name` изменено на `Цифра 42`, `widget_schedule_name` на `Расписание · Цифра 42`.
   - **Schedule (`ScheduleScreen.kt`, `ZifraComponents.kt`):** свайп-сдвиг `translationX` снят с внешнего `LazyColumn` и перенесён на контейнеры контента дня/недели (шапка, дата, `DayStrip` и сводка больше не уезжают за край). В `TopBrandRow` добавлен pill-выбор группы, текстовая кнопка `Сегодня` (когда выбрана не сегодняшняя дата) и унифицированные `ZifraToolbarButton` (звонки, поиск, стрелки, поделиться).
   - **Реальный ЭИОС (`EiosRepository.kt`, `EiosScreen.kt`):** `RealChatSheet` заменён на полноэкранный edge-to-edge `RealChatDialog` (`repeatOnLifecycle(STARTED)` 12s polling, автор над пузырьком, кликабельные вложения внутри пузырька, `BasicTextField`-композер); исправлены `initialsFromTitle("ИИ-251") -> "ИИ"`, превью сообщений только с вложением (`"Автор: Вложение"`), реальные поля курсов (`items_total`, `progress_count`, `progress_pct`, `tests`) и развёртка `data.course` + `progress_items` в `parseEiosCourseDetailsJson`; `RealTaskSheet` переведён на `ZifraButton` / `ZifraTextField`; 100%-ные курсы подсвечены `colors.success` с галочкой.
   - **Оптимизация нагрева на 120 Гц:** `LessonProgressBar` переведён с `1000ms` на `15_000ms` (`30_000ms` в `LOW_POWER`), `LiveBreathingDot` смягчён (`2400ms` + пауза `2200ms`), `DeviceTiltSensor` переведён с `SENSOR_DELAY_GAME` на `SENSOR_DELAY_UI` (deadband `0.008f`), в `InteractivePhoneStage` добавлен `60 FPS` frame pacing (`16ms`) и убран `generateMipmaps` с каждого кадра (`MinFilter.LINEAR`).
   - **Проверки:** `94/94` JVM (`21` suite), `12/12` instrumented (`ZifraAndroidQA`, `emulator-5582`: Stress 2/2, Room 2/2, Onboarding 3/3, Schedule 5/5), lint `0 errors / 0 warnings`, `DASH_HITS=0`, `HARDCODED_HITS=0`.

1. **Релиз `v0.5.0`: интерактивный ЭИОС, `401` auto-refresh, `MaterialSource.Remote`, фон ЭИОС и 12-factor env:**
   - **Auto-refresh JWT:** `SessionRefreshInterceptor` + `AuthRepository.refreshAccessTokenSingleFlight` (`Mutex`), один retry на `401` без повтора `/api/app-auth/*`, `X-Session-Token` добавлен в `redactHeader`.
   - **Сетевой просмотр материалов:** `MaterialSource.Remote` с проверкой HTTPS и совпадения хоста `BuildConfig.API_BASE_URL`, стриминг-лимит `25 МБ`, atomic rename, кэш по SHA-256.
   - **Интерактивный ЭИОС:** `RealChatSheet` (polling `8s`, `markChatRead`, отправка, вложения), `RealTaskSheet` (описание, вложения, отправка ответа), `RealCourseSheet` (разделы, отметка изученного, файлы).
   - **Фоновые уведомления ЭИОС:** `EiosUpdateWorker` + `EiosUpdateDetector` (оценки, дедлайны, unread delta, без спама при первом запуске).
   - **12-factor / fail-closed конфигурация:** все URL, бот-username, GitHub repo и deep-link scheme вынесены из кода в env / `.env` / GitHub Actions Variables (`HARDCODED_HITS=0`, `Release`-сборка падает при placeholder-значениях); в `AndroidManifest.xml` подключены `${deepLinkScheme}` и `autoVerify="true"` App Links; в `server_rs/src/app_auth.rs` `GET /.well-known/assetlinks.json` работает fail-closed (`404`, если env не заданы).
   - **Проверки:** `94/94` JVM (`21` suite), `12/12` instrumented (`emulator-5582`), lint `0 errors / 3 warnings`, `DASH_HITS=0`, `HARDCODED_HITS=0`; Rust `cargo test app_auth` `7/7`.

1. **Релиз `v0.4.0`: клиент `/api/eios/*` и автоподстановка группы:**
   - В `ZifraApi.kt` добавлены `GET api/eios/data`, `api/eios/deadlines`,
     `api/eios/courses` и `api/eios/chat/threads` (с `X-Session-Token`).
   - Создан `core/data/EiosRepository.kt` с чистыми парсерами
     (`parseEiosDataJson`, `parseEiosDeadlinesJson`, `parseEiosCoursesJson`,
     `parseEiosChatThreadsJson`) и параллельной загрузкой с soft-fail
     вторичных вкладок; добавлено 6 unit-тестов в `EiosRepositoryTest.kt`.
   - В `AuthSession` / `PersistedSessionData` добавлено поле `group`;
     `AuthRepository` сохраняет его при входе/refresh, а `ZifraApp`
     автоматически выставляет группу пользователя при пустой настройке.
   - `EiosScreen.kt` рендерит реальные оценки, задания, курсы и чаты при
     наличии сессии с access-токеном (loading skeleton, error retry,
     unlinked CTA и кнопка обновления в заголовке), сохраняя demo и locked
     режимы.
   - В `server_rs/` реализованы и проверены локально (`cargo check`,
     `cargo test app_auth` 6/6) `/api/app-auth/*`, `/app-auth/callback`,
     `/api/app-telemetry` и `/start android_auth_<state>` (ждёт сборки под
     Linux/WSL и деплоя на `shield`).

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
3. **Аудит багов (12 фиксов), flagship motion/3D (7 апгрейдов), телеметрия и OSS-безопасность:**
   - **Безопасность, гонки и утечки:** `PdfDocumentSession` (`ReentrantLock` +
     eager `pageCount`), `sanitizeMaterialFileName` / `sanitizeUpdateFileName`
     + HTTPS GitHub host allowlist + `Mutex` в `AppUpdater` (`Dispatchers.Main`),
     `refreshSession()` и персистентный Telegram `state` в `AuthRepository`,
     `MainActivity.onCreate` guard `savedInstanceState == null`, переиспользование
     `ZifraApplication.container` в виджете (без утечки `RoomDatabase`),
     раздельные `dayLoadJob`/`weekLoadJob` + подписка на `authRepository.session`,
     `date.atStartOfDay(zone).plusMinutes(...)` в `LessonReminders`/`ScheduleIcs`,
     `ExistingWorkPolicy.KEEP` и `enqueueUniqueWork` для snooze, минутный тикер
     `OngoingLessonNotifier`, ожидание DataStore в `ZifraApp` (без вспышки 3D),
     `AuthRoute` overlay без сброса `backStack`, фикс утечки Filament `Engine`
     в `doFrame()`/`init` и 50 Гц датчика наклона через `Animatable`.
   - **Анимации и 3D-взаимодействие:** `Modifier.zifraPressScale`,
     compositor-only док-пилюля (squash-and-stretch + 1dp rim), 1:1 трекинг
     `ZifraSegmentedControl` в ЭИОС, направленные spring-переходы `NavDisplay` /
     `DAY` / `WeekCalendar`, lifecycle-safe `LiveBreathingDot` и `ZifraSkeleton`,
     `BellsSheet` `animateContentSize` + animated chevron, верхний 1dp rim у
     `ZifraBottomSheet`, 3D-наклон + монохромный specular sheen на
     `LiveAppearancePreview`, `0ms` одиночный тап и прерываемый 360°-спин в
     Filament, нейтральный титановый свет `0xFFE6E6E9` для Graphite,
     `AnimatedContent` фильтров ЭИОС и compositor-прогресс-бары.
   - **Телеметрия и диагностика:** `core/telemetry/AppTelemetry.kt`
     (случайный UUID `installId`, ring-buffer `50` событий, фильтр секретов/PII,
     отправка не чаще раза за сессию на `api/app-telemetry` без ретраев),
     переключатель и `TelemetryDiagnosticsSheet` в профиле.
   - **GitHub OSS & Security:** `.github/workflows/codeql.yml`,
     `CODEOWNERS`, YAML Issue Forms, `CODE_OF_CONDUCT.md`, обновлённые
     `CONTRIBUTING.md`/`SECURITY.md`/PR-шаблон, `setup-java@v5`; включены
     Private Vulnerability Reporting, Dependabot alerts & security updates,
     Discussions, `delete_branch_on_merge`, защита `main` (`Build`, 1 approval,
     `code_owner`, linear).
4. **Автоматические двухканальные релизы (Beta + Stable):**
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
   - **OBSERVED:** опубликованы стабильный релиз `v0.1.0` и auto-Beta пререлизы;
     удалены все 17 старых pre-rewrite прогонов GitHub Actions (`EXIT=0`).
   - Удалены `docs/screenshots/graphite-refinement/` (46 файлов) и 6
     устаревших PNG (`gallery-dark`, `home-amoled`, `home-light`,
     `profile-reminder-settings`, `splash-graphite`, `tablet-home`).
   - Документация очищена до актуального состояния.
4. **Дожим всех клиентских пунктов roadmap (`v0.2.0`) и безопасность CodeQL:**
   - **CodeQL (`5f6cac6`):** 3 открытых high/error алерта
     `java/android/implicit-pendingintents` закрыты заменой fallback `Intent()`
     на явный `Intent(context, MainActivity::class.java)`; `codeql.yml`
     обновлён до `github/codeql-action/*@v4`; `code-scanning/alerts?state=open` = `0`.
   - **Избранные группы:** `favoriteGroups` в `UserSettings`/`SettingsStore`
     (до 12 групп, dedupe/trim), секция «Избранные» и звезда в
     `GroupPickerSheet`.
   - **Поиск по расписанию:** `ScheduleSearch.kt` (многословный поиск по
     предмету/преподавателю/кабинету/заменам), `ScheduleSearchSheet`,
     `ensureWeekLoaded()` в `ScheduleViewModel`, кнопка поиска в
     `ScheduleSummaryRow`.
   - **Прямой импорт в системный календарь:** `lessonEpochRangeMillis` и
     `ScheduleIcs.buildCalendarInsertIntent` (`CalendarContract.Events`),
     кнопка в `LessonActions`.
   - **Блокировка биометрией / PIN:** `BiometricGate.kt` (системные API,
     `USE_BIOMETRIC`, без новых зависимостей), тумблер в `ProfileScreen`,
     `BiometricLockOverlay` в `ZifraApp` (30 с grace period).
   - **Двухпанельный планшетный режим (`>= 840dp`):** извлечён
     `LessonDetailContent`, master-detail `Row` в `ScheduleScreenContent`.

## Результаты проверок (23.12.2026)

- **OBSERVED (`task-1861` + `task-1870`):** `:app:assembleDebug
  :app:assembleRelease :app:testDebugUnitTest :app:lintDebug` и
  `:app:connectedDebugAndroidTest` -> `BUILD SUCCESSFUL`.
  - JVM unit-тесты: **77/77 PASS** (`18` suites, `0` fail, `0` err; добавлены
    `ScheduleSearchTest`, проверки `lessonEpochRangeMillis` и
    `favoriteGroupsFromStored`).
  - R8 Release (`app-release-unsigned.apk`): **29 606 319 байт**
    (SHA-256 `17e7869e6258391ddbd806dabe2406966cd2ef32386a5bd2db3bb70d199d37f1`),
    `minifyReleaseWithR8`, `shrinkResources`, `lintVitalRelease` и
    `compileReleaseArtProfile` прошли без ошибок.
  - Instrumented (`emulator-5582`): **12/12 PASS** (2
    `AppStressInstrumentedTest`, 2 `RoomScheduleCacheTest`, 3
    `OnboardingScreenUiTest`, 5 `ScheduleScreenUiTest`).
  - Lint: **`0 errors, 3 warnings, 0 hints`** (только внешние уведомления о
    новых версиях Gradle `9.9.4` и Kotlin `2.5.0`; предупреждение
    `ModifierParameter` в `LessonDetailContent` устранено).
  - Live телеметрия (`task-1629` / `task-1646`, до фич `v0.2.0`):
    `COLD` start `3104ms..3363ms`, `HOT` relaunch `89ms`,
    `BG_LOG_LINES=0` (5 с в фоне), `ERR_LOG_LINES=0`, `Activities: 1`,
    `AppContexts: 5`, `TOTAL PSS: 147109 KB`, `Native Heap: 20157 KB`.

## Непроверенное и блокеры

- **UNKNOWN:** аппаратный GPU/батарея/сильная биометрия `AndroidKeyStore`/TalkBack/launcher
  widget на физическом устройстве.
- **BLOCKED:** серверные `/api/app-auth/*`, `/api/eios/*` и `/api/app-telemetry`.

## Релиз v0.3.0: подпись, supply-chain и усиленная безопасность (23.12.2026)

- **Upload keystore (вне git):** `RSA-4096 / PKCS12`, права NTFS только для
  владельца; все 4 секрета загружены в `meponqq/zifra42-android`.
- **Android security:** `network_security_config.xml` (запрет cleartext,
  системные корни доверия), `ConnectionSpec.MODERN_TLS`, `redactHeader` в
  OkHttp (`Authorization`, `Cookie`, `Set-Cookie`, `X-Auth-Token`),
  `WindowSecurity.kt` (`FLAG_SECURE` всегда при `privacyScreenEnabled`, в
  release автоматически на `showAuth` и `locked`).
- **UI/UX:** выделенный раздел «Безопасность и приватность» в `ProfileScreen`,
  исправлена демо-подпись группы (`ИС-251 · Вся группа · демо`), карточка
  результата поиска с рамкой, `zifraPressScale` и бейджем совпавшего поля.
- **GitHub Actions (Node 24 + SLSA):** `checkout@v7`, `setup-gradle@v6`,
  `upload-artifact@v7`, `action-gh-release@v3`, динамическая SemVer база для
  auto-Beta (`v0.3.0-beta.<run>`), `trap 'rm -f /tmp/upload.jks' EXIT`,
  `actions/attest-build-provenance@v4`.
- **OBSERVED (`task-2038` + `task-2043`):**
  - `app-arm64-v8a-release.apk` (signed R8): `9 737 790` байт (`9.29 МБ`),
    SHA-256 `5222d38e4289e5d86a3a752c95a85a076a57394368d7cd97bcad5abc05d3a4d7`.
  - `app-armeabi-v7a-release.apk` (signed R8): `8 076 840` байт (`7.70 МБ`),
    SHA-256 `63ec0a70f1dc4fd236402b92945d51b7d78ba66e0d728e4adedbd3ab402a2546`.
  - `app-universal-release.apk` (signed R8): `29 635 395` байт (`28.26 МБ`),
    SHA-256 `1f6bc64d11177acec4367eddd3fb155bfc858246608c62e9ba612bbc521feda9`.
  - JVM: **77/77 PASS** (`18` suites); Instrumented (`emulator-5582`):
    **12/12 PASS**; Lint: **`0 errors, 3 warnings`**; `ERR_LOG_LINES=0`.
  - Пересняты и визуально проверены `auth-screen.png`, `home-dark.png`,
    `profile-dark.png`, а также карточки `qa-search.png` и `qa-security.png`.
