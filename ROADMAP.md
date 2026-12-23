# Zifra 42 Android: ROADMAP

Актуальный чек-лист на 23.12.2026.

## Готово и проверено

- [x] Чистый монохромный Graphite (`#F2F2F5` / `#18181B`, без голубого
  оттенка), 6 палитр, 4 темы, статические TTF `Onest`/`Manrope`/`Inter`/
  `Montserrat`, реальный логотип `Ц42`.
- [x] 3D-онбординг 1:1 с Mini App на Google Filament `1.82.0` (`cockpit.glb`):
  монохромная сцена `#0D0E11` на шагах 1..3, единая шторка над полной
  6-дневной лентой, синхронные с `CollegeTime` звонки, чистый ЭИОС 1:1 с
  `appScreens.ts`, raycast, `DeviceTiltSensor`, 3-slot `ByteBuffer` ring,
  `pause()`/`resume()`, async preload на `Dispatchers.IO`.
- [x] Главный экран расписания: день/неделя, группа/подгруппа, свайпы с
  `VelocityTracker`, 6-дневная полоса `DayStrip` без горизонтальной
  прокрутки, `HorizontalPager`-календарь (240 месяцев) с быстрыми кнопками
  `Сегодня` / `Завтра`, карточки всех состояний без двойных рамок,
  аккуратно вписанная акцент-полоса `isCurrent`, отступ `6.dp` между
  параллельными активными подгруппами, прогресс, копирование кабинета,
  заметки (`LessonNotesStore`), экспорт `.ics`.
- [x] `BellsSheet` 1:1 с `BellsModal.svelte`: borderless `bell-now` строка,
  мои пары сегодня / `Все 6 звонков колледжа`, большие перемены с `Coffee`,
  без лишней кнопки звука звонка; в 3D-онбординге шторка звонков тоже
  borderless с расчётным временем колледжа (`selected.end - minsLeft`).
- [x] Room `2.8.5` офлайн-кэш (TTL 30 дней) с очисткой в профиле.
- [x] Нативные уведомления: 4 канала, WorkManager (5/10/15/30 мин),
  «Отложить на 5 мин», `OngoingLessonNotifier`, `ScheduleChangeDetector`.
- [x] `MaterialViewer`: ленивый `PdfDocumentSession` (`PdfRenderer` +
  `LruCache(5)` вместо загрузки всех страниц в память) и локальные
  изображения, `detectTransformGestures`, double tap, download, ShareSheet,
  `ACTION_VIEW` (`Dispatchers.IO`).
- [x] Home Screen AppWidget в чистом монохромном Graphite, 4 app shortcuts,
  `profileinstaller:1.4.1`, opt-in `-PreleaseAbiSplits=true`,
  `ZifraMotionPolicy`, `ZifraHaptics`, `repeatOnLifecycle` для таймеров и
  тикеров, уплотнённая типографика `ZifraTypography`.
- [x] Паритет ЭИОС (demo) и формы входа: карточка «Что делать сегодня»,
  цветовая кодировка GPA, адаптивный unread badge, сохранение открытого
  чата при просмотре PDF; `AuthScreen` с `drawWithCache`, IME-guard,
  `KeyboardType.Text` и `semantics`.
- [x] Двухканальные авторелизы GitHub (Beta на `push` в `main` + Stable по
  тегу `v*` / `workflow_dispatch`), переключатель `Релиз` / `Бета` в
  профиле, `AppUpdater` с обязательной проверкой SHA-256.
- [x] P1-P5 + аудит багов (12 фиксов утечек/гонок/безопасности + 3 CodeQL
  `PendingIntent` фикса) + 7 motion/3D апгрейдов + приватная телеметрия
  (`core/telemetry/` + `TelemetryDiagnosticsSheet`): 94/94 JVM (`21` suites),
  12/12 instrumented, lint `0 errors, 3 warnings, 0 hints` (только уведомления
  о новых версиях Gradle/Kotlin), R8 `assembleRelease` PASS (`29.6 МБ`), live
  AVD проверка (`BG_LOG_LINES=0`, `ERR_LOG_LINES=0`, `Activities: 1`,
  `COLD 3104ms..3363ms`, `HOT 89ms`).
- [x] Поиск по расписанию (`ScheduleSearch.kt` + `ScheduleSearchSheet`),
  избранные группы (`favoriteGroups` в DataStore + звезда в
  `GroupPickerSheet`), прямой импорт пары в системный календарь
  (`CalendarContract` через `ScheduleIcs.buildCalendarInsertIntent`),
  биометрическая блокировка (`BiometricGate.kt` + `AndroidKeyStore`
  `CryptoObject` + `BiometricLockOverlay`), защита экрана (`FLAG_SECURE`),
  `network_security_config.xml`, `ConnectionSpec.MODERN_TLS`, redaction
  секретных заголовков OkHttp и двухпанельный планшетный режим (`>= 840dp`).
- [x] Релизная подпись и supply-chain безопасность: upload keystore
  (`RSA-4096 / PKCS12`) настроен в GitHub Secrets, подписанные R8 ABI-split
  APK (`arm64-v8a` ~`9.3 МБ`, `armeabi-v7a` ~`7.7 МБ`, `universal`
  ~`28.3 МБ`), Node 24 workflows (`checkout@v7`, `setup-gradle@v6`,
  `upload-artifact@v7`, `action-gh-release@v3`), динамическая SemVer база
  для auto-Beta и SLSA provenance (`actions/attest-build-provenance@v4`).
- [x] Open-source & Security настройка GitHub (`meponqq/zifra42-android`):
  `codeql.yml` (Action v4, `0` открытых алертов), `CODEOWNERS`, YAML Issue
  Forms, `CODE_OF_CONDUCT.md`, обновлённые `CONTRIBUTING.md`, `SECURITY.md`,
  PR-шаблон, `setup-java@v5`, Private Vulnerability Reporting, Dependabot
  alerts & security updates, Discussions, защита `main` (`Build`, 1 approval,
  `code_owner`, linear).
- [x] Реальное подключение `/api/eios/{data,deadlines,courses,chat/threads}`
  на клиенте (`EiosRepository.kt`, реальные секции в `EiosScreen.kt` с
  loading/error/unlinked/refresh и soft-fail вторичных вкладок),
  автоподстановка группы из `AuthSession.group` (`SecureSessionStore`,
  `AuthRepository`, `ZifraApp`) и `6` JVM-тестов `EiosRepositoryTest.kt`.
- [x] Интерактивный ЭИОС (`RealChatSheet` с 8s polling и отправкой,
  `RealTaskSheet` с отправкой ответа и вложениями, `RealCourseSheet` с
  разделами, отметкой изученного и файлами), `MaterialSource.Remote`
  (HTTPS host check, 25 МБ лимит, atomic rename, SHA-256 кэш), авто-refresh
  JWT при `401` (`SessionRefreshInterceptor` + `Mutex` single-flight),
  фоновые уведомления ЭИОС (`EiosUpdateWorker` + `EiosUpdateDetector`),
  12-factor env-конфигурация (fail-closed в `Release`, GitHub Variables,
  `.env.example`, zero hardcoded domains/handles/fingerprints) и
  `autoVerify` App Links + fail-closed `/.well-known/assetlinks.json` в
  `server_rs`.
- [x] Очистка репозитория: удалены 17 старых прогонов CI, устаревшие
  скриншоты и историческая археология в документации.

- [x] Серверные `/api/app-auth/*`, `/app-auth/callback`,
  `/.well-known/assetlinks.json`, `/api/app-telemetry` и
  `/start android_auth_<state>` развёрнуты на `shield` (включая
  автоудаление сообщения входа в Telegram после логина или замену на главное
  меню через 60 с).
- [x] Релиз `v0.6.0` (по итогам живого QA на CMF by Nothing Phone 2 Pro,
  Android 16, `120 Гц`): переименование приложения в `Цифра 42`, фикс свайпа
  расписания (сдвигается только контейнер пар, не шапка и не `DayStrip`),
  аккуратная шапка с pill-переключателем группы, кнопкой `Сегодня` и
  `ZifraToolbarButton`, полноэкранный `RealChatDialog` с `repeatOnLifecycle`
  polling, корректный парсинг реальных курсов ЭИОС (`items_total`,
  `progress_items`, тесты курса), превью вложений без пустого `:` и
  термальная оптимизация под 120 Гц (`LessonProgressBar` `15s`/`30s`,
  `LiveBreathingDot`, `SENSOR_DELAY_UI`, 60 FPS pacing в Filament 3D).

- [x] Релиз `v0.7.0` (паритет ЭИОС-журнала и Профиля с Mini App):
  фильтрация нулей (`0`) в оценках и расчёт среднего балла предмета, честные
  пороги цвета посещаемости (`>=85`/`>=70`/`<70`), блок «Последние оценки» +
  шторка «Вся история», подвкладки `Все | Пропуски | Долги`, раскрываемые
  предметы с интерактивным `Календарь предмета` (`DisciplineCalendar.kt`),
  рефакторинг `ProfileScreen.kt` в Hub 1:1 с `ProfileView.svelte` (кнопка
  `Новости` с бейджем, `Уведомления` с живой синхронизацией Telegram-бота и
  `Пн-Сб` + Android, `Новости и обновления` с fallback на GitHub Releases,
  `Учебный календарь` `/api/academic_calendar`, `Оформление и тема`,
  `Приложение и безопасность`).

## Впереди

- [ ] Загрузка файловых вложений в сообщения/ответы (multipart upload).
- [ ] Долговременная проверка `v0.6.0` на физическом устройстве (нагрев,
  батарея, сильная биометрия `AndroidKeyStore`, TalkBack, launcher widget).
