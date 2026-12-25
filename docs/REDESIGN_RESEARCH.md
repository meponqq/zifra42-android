# Zifra 42 Redesign Research (2026)

Date: 2026-12-25. Research grounded in live documentation, Android 16 platform guidance, and utility-first mobile product patterns.

## 1. Android 16 Live Updates & Notifications

Source patterns verified against Android Developers documentation for API 36 (`POST_PROMOTED_NOTIFICATIONS`, `NotificationCompat.ProgressStyle`):

- Promoted ongoing progress notifications require `setOngoing(true)`, `setRequestPromotedOngoing(true)`, `hasPromotableCharacteristics()`, and `NotificationManager.canPostPromotedNotifications()`.
- Android 16 rejects custom `RemoteViews`, `setGroupSummary(true)`, `IMPORTANCE_MIN` channels, and `setColorized(true)` on rich promoted ongoing notifications on newer API 36 builds. Zifra 42 keeps `OngoingLessonNotifier` using native `NotificationCompat.ProgressStyle`, `VISIBILITY_PRIVATE`, and monochrome-harmonized segments.
- Short critical text stays concise (`55 мин` or `11:10`) so status bar chips never truncate.
- `LiveLessonCard` inspects both channel enablement and `canPostPromotedNotifications()` on resume, exposing direct system settings intents only when needed.

## 2. Home-Screen Widget Craft (Nothing OS, Pixel, Google Calendar)

- **At-a-glance discipline**: show the single next/current answer (`subject`, `room`, `time/remaining`) without circular clocks, giant decorative timers, or background diagnostics (`Кэш dd.MM HH:mm`) in normal online operation.
- **Independent layouts per size**:
  - `4x1`: horizontal single-row glance (subject, short time/remaining, bold tabular room, hairline progress).
  - `2x2`: compact square tile with quiet header/room top row, centered subject, thin progress bar, and concise pair/group footer.
  - `4x2`: live/upcoming hero + hairline divider + 1 crisp next row (or tomorrow's first pair after classes end).
  - `4x3`: live/upcoming hero + up to 5 aligned timetable rows (`time | subject | room`).
- **Android 12+ morph launch**: use `@android:id/background` on the root container so launchers smoothly animate opening Zifra 42 directly from the widget surface.
- **Safe refresh & caching**: keep `AlarmManager.RTC` non-wakeup updates at 5-minute intervals during active lessons and bell boundaries; keep `WorkManager` refresh throttling intact; show `Офлайн` only when data is actually stale/offline or a fetch failed.
- **Theme flexibility**: offer `Система`, `Тёмная`, `Светлая`, `Моно`, and `Прозрачная` backgrounds with optional opacity so widgets harmonize with light/dark/custom launcher wallpapers.

## 3. Calm Utility UX (Linear, Flighty, Notion Calendar, M3 Expressive)

- **One-second hierarchy on Home**: students opening the app between classes need five answers immediately: (1) current pair, (2) room, (3) time remaining, (4) next event, (5) any changes. Duplicating pair number, time, countdown, elapsed minutes, percentage, and two progress bars across stacked cards slows recognition.
- **Editorial Timeline over Box Soup**: use typography, spacing, and subtle hairlines inside calm grouped containers instead of wrapping every single row in a heavy bordered box.
- **M3 Expressive restraint**: use `MotionScheme.expressive()` for focused tactile transitions, `rememberSliderState`-style clean drag feedback with deferred persistence, and soft-blended switches so settings never glare in dark mode.
- **Dynamic Color opt-in**: offer system Material You Dynamic Color on Android 12+ alongside Zifra 42 curated palettes (`Tokyo Night`, `Linear Noir`, `Catppuccin`, `Nord`, `Ember`, `Rosé Pine`) without exposing raw WCAG math badges (`5.7:1 · AA`) in primary user-facing controls.
- **Settings information architecture**: order notification settings by user priority (`На телефоне` -> `Telegram` -> `Дополнительно`), tucking the live preview into a collapsible/lower area so core toggles fit above the fold. Separate the Wallpaper Editor into a dedicated full-screen flow with `Сохранить` / `Отмена` / `Сбросить`.

## 4. EIOS Study Workflow

- Students open EIOS asking "What do I need to do today?", not "Show me a wall of analytics boxes."
- Surface urgent/overdue tasks first, then compact recent grades, a restrained GPA + attendance strip, and collapsible/separate analytics below.
- Give each EIOS tab (`Оценки`, `Задания`, `Курсы`, `Чат`) its own `LazyColumn` inside a top-level `HorizontalPager` (never nest `HorizontalPager` inside `LazyColumn.item`).
