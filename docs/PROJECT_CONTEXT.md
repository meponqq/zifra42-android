# Контекст проекта Zifra 42 Android

## Назначение

Публичный нативный Android-клиент учебного сервиса Zifra 42. Главный экран
сразу открывает расписание колледжа в строгой монохромной эстетике
Graphite из Mini App, без рекламных hero-блоков. Закрытый Rust-бэкенд,
Telegram-бот и секреты находятся в приватном `meponqq/zifra42bot`.

Публичный API: `https://zifra42.dpdns.org/`.

## Текущая архитектура

- **UI и дизайн:** Kotlin 2.4.21, Jetpack Compose, Material 3 Expressive,
  Navigation 3, 6 палитр (по умолчанию чистый монохромный Graphite
  `#F2F2F5` / `#18181B`), 4 режима темы (`DARK`, `LIGHT`, `AMOLED`, `SYSTEM`),
  статические TrueType-шрифты `Onest`/`Manrope`/`Inter`/`Montserrat`,
  реальный изометрический логотип `Ц42`.
- **3D-онбординг:** Google Filament 1.82.0 (`assets/intro/cockpit.glb`) с
  живым Canvas-экраном (`PhoneScreenCanvas`), аналитическим raycast
  (`PhoneRaycast`), `DeviceTiltSensor` (`ON_RESUME`/`ON_PAUSE`), `pause()`/
  `resume()` и 2D-fallback для Preview.
- **Данные и кэш:** Retrofit 3 + OkHttp 5 + `kotlinx.serialization`, Room
  2.8.5 + KSP (`RoomScheduleCache`, TTL 30 дней), DataStore Preferences
  (`SettingsStore`, `LessonNotesStore`), Android Keystore AES-GCM
  (`SecureSessionStore`).
- **Нативные функции:** WorkManager-напоминания с 4 каналами и действием
  «Отложить на 5 мин», `BellsSheet` 1:1 с Mini App (borderless, мои пары /
  все 6 звонков), экспорт `.ics`, `MaterialViewer` (ленивый `PdfRenderer` +
  `LruCache(5)`, `detectTransformGestures`, `ACTION_VIEW`), Home Screen
  AppWidget в чистом Graphite, 4 app shortcuts, `profileinstaller:1.4.1`.
- **Обновления:** `AppUpdater` с каналами `Бета` и `Релиз`, обязательной
  потоковой проверкой SHA-256 и автоматической публикацией через
  `.github/workflows/release.yml`.

## Карта пакетов

```
android_app/app/src/main/java/ru/zifra42/app/
  AppContainer.kt       ручной DI
  MainActivity.kt       edge-to-edge, deep links, shortcuts
  core/
    calendar/           экспорт .ics
    data/               ScheduleRepository, RoomScheduleCache, DemoData
    datastore/          SettingsStore, LessonNotesStore
    designsystem/       ZifraColors, ZifraTheme, ZifraMotionPolicy, ZifraHaptics, ...
    model/              Schedule, UserSettings, UpdateChannel
    network/            ZifraApi (Retrofit)
    notifications/      каналы, WorkManager, OngoingLessonNotifier, ScheduleChangeDetector
    security/           AuthRepository, SecureSessionStore (Keystore AES-GCM)
    telemetry/          AppTelemetry (UUID installId, ring-buffer 50, PII filter)
    update/             AppUpdater (GitHub Releases + SHA-256 + host allowlist)
  feature/
    auth/               экран входа Telegram / ЭИОС
    eios/               demo-журнал (Оценки / Задания / Курсы / Чат)
    gallery/            debug UI Gallery
    materials/          MaterialViewer (PDF и изображения)
    onboarding/         4-шаговый 3D-онбординг на Filament
    profile/            аккаунт, темы, уведомления, канал обновлений
    schedule/           расписание, карточки, BellsSheet, детали, заметки
    widget/             ZifraScheduleWidgetProvider
  ui/                   ZifraApp, Navigation 3 маршруты
```
