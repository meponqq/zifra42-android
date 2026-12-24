# Матрица переноса функций Mini App

Адаптивные RemoteViews, системный ProgressStyle и настройка хода пары проверяются на локальных AVD. [Виджет и уведомления](WIDGET.md).

Статусы: `TESTED` (проверено тестами/AVD), `IMPLEMENTED` (готово в коде),
`DEMO` (только синтетические данные в debug), `BLOCKED` (ждёт бэкенд), `TODO`.

| Функция | Mini App | Android | Статус |
|---|---|---|---|
| Навигация Главная / ЭИОС / Профиль | `BottomDock.svelte` | `ZifraApp` + `ZifraBottomNavigation` / `ZifraNavigationRail` (>=600dp) | TESTED |
| Чистый монохромный Graphite + 6 палитр + 4 темы | `settings.svelte.ts` | `ZifraColors` (`scheduleAccent = accent`), `SettingsStore` | TESTED |
| Шрифты Onest/Manrope/Inter/Montserrat | `premium.css` | Статические TTF 400-700, `ZifraTypography` | TESTED |
| Адаптивные анимации и haptic | `uiMotion.ts` | `ZifraMotionPolicy`, `ZifraHaptics` | TESTED |
| 3D-онбординг (4 шага, raycast, поворот) | `IntroModal`, `Intro3D` | Filament `1.82.0` (`cockpit.glb`), `PhoneScreenCanvas`, `OnboardingScreen` | TESTED |
| Расписание день/неделя, свайпы, группа/подгруппа | `ScheduleView.svelte` | `ScheduleScreen`, `ScheduleCards`, `GroupPickerSheet` | TESTED |
| Календарь со свайпом месяцев и `Сегодня`/`Завтра` | `ZifraCalendar` | `HorizontalPager` на 240 месяцев + быстрые кнопки `Сегодня`/`Завтра` | TESTED |
| Шторка звонков (мои пары/все 6, без звука) | `BellsModal.svelte` | `BellsSheet` (borderless `bell-now`, `Coffee`, 6 звонков) | TESTED |
| Детали пары, копирование кабинета, заметки | `PairDetailModal.svelte` | `LessonDetailSheet` + `LessonNotesStore` | TESTED |
| Офлайн-кэш расписания | `scheduleStorage.ts` | Room 2.8.5 `RoomScheduleCache` (TTL 30 дней) | TESTED |
| Экспорт `.ics` и прямой импорт пары | `scheduleIcs.ts` | `ScheduleIcs` + `FileProvider` + `CalendarContract` | TESTED (unit) |
| Поиск по расписанию и избранные группы | - | `ScheduleSearch.kt`, `ScheduleSearchSheet`, `favoriteGroups` + звезда | TESTED (unit) |
| Биометрическая блокировка (`BiometricPrompt`) | - | `BiometricGate.kt` (`AndroidKeyStore` `CryptoObject`), `BiometricLockOverlay` | IMPLEMENTED |
| Защита экрана (`FLAG_SECURE`) и TLS/cleartext | - | `WindowSecurity.kt`, `network_security_config.xml`, `ConnectionSpec.MODERN_TLS` | IMPLEMENTED |
| Двухпанельный планшетный режим (`>= 840dp`) | - | `LessonDetailContent` + master-detail `ScheduleScreenContent` | IMPLEMENTED |
| Уведомления (напоминания 5/10/15/30 мин, каналы) | `notificationPreferences` | WorkManager, 4 канала, «Отложить на 5 мин», `OngoingLessonNotifier` | TESTED |
| Просмотр PDF/изображений, download, Share, `ACTION_VIEW` | `documentViewer.svelte.ts` | `MaterialViewer` (`Asset` / `LocalUri` / `Remote` HTTPS + 25 МБ + `LruCache(5)`) | TESTED (unit) |
| Виджет главного экрана и app shortcuts | нет прямого аналога | `ZifraScheduleWidgetProvider`, `shortcuts.xml` | IMPLEMENTED |
| Подписанные R8 ABI-split + SLSA + SHA-256 | нет прямого аналога | `release.yml` (Node 24, `attest-build-provenance@v4`), `AppUpdater` | TESTED |
| Приватная телеметрия и диагностика | нет прямого аналога | `core/telemetry/AppTelemetry.kt`, `TelemetryDiagnosticsSheet` | TESTED (unit + AVD) |
| Вход Telegram-бот / ЭИОС | `initData`, `EiosLoginForm` | `AuthScreen`, `AuthRepository` (+ `401` single-flight refresh, `autoVerify` App Links, env config, автоочистка сообщения в боте) | TESTED (live + unit) |
| ЭИОС: оценки, календарь предмета, история, долги | `JournalView`, `DisciplineCalendar`, `EiosGradeHistory` | `EiosRepository` + `RealGradesSection` + `DisciplineCalendarSection` + `AllGradesHistorySheet` | TESTED (unit + AVD) |
| Профиль Hub, уведомления бота, новости, учебный календарь | `ProfileView`, `NewsView`, `profileCalendar.ts` | `ProfileScreen` Hub + `ProfileSubScreens` + `ProfileBackendRepository` (GitHub Releases fallback для `updates`) | TESTED (unit) |
| Фоновые уведомления ЭИОС | бот-уведомления | `EiosUpdateWorker` + `EiosUpdateDetector` (оценки, дедлайны, unread delta) | TESTED (unit) |
