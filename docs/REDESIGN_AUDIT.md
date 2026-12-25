# Zifra 42 v5 to v6 Redesign Audit

Date: 2026-12-25. Observed against the uncommitted v5 working tree over `android_app` `main` (`e830f1f`) and real `emulator-5556` screenshots (`v5_*.png`).

## 1. Screen-by-Screen v5 Defect Audit

| Surface | Observed Defect in v5 | Root Cause | v6 Action |
|---|---|---|---|
| Home (`Главная`) | Triple duplication of current pair: `ScheduleLiveHeroCard` (`Идёт 2 пара · до 11:10 · 55:00`) + `ZifraMergedLessonCard` (`2 пара`, `Сейчас`, `09:55-11:10`, `прошло 20 из 75 мин`, `26%`) + `Сегодня` pill shown even on today | Separate `ScheduleLiveHeroCard` stacked above full `ScheduleTimeline` cards | Remove duplicate `ScheduleLiveHeroCard` stack; render one calm Hero `Now` card (`55 мин`, room, subject, single `3dp` progress bar, no seconds/%/elapsed) + flat hairlined `Next` list + quiet `Past` fold |
| Home Substitutions | Heavy amber-bordered card repeating `Ближайшая`, `Замена`, `Было: ...` inline on Home | `ScheduleChangesBanner` + full inline old-lesson block | Calm inline `Замена` line showing new subject/room right away; move `Было: ...` inside `LessonDetailSheet` on tap |
| Week (`Неделя`) | Each day wrapped in a bordered box card with loose subgroup rows | `ZifraWeekDayCard` wraps every day in `ZifraCard` | Flat borderless editorial day sections with aligned `time | discipline | subgroup · room` rows and subtle hairlines |
| Bells (`Звонки`) | Competing giant clock (`10:15:22`), countdown (`54:38`), slot bar, and full duplicate active card | `BellsOrbitalHero` renders two large clocks above full card list | Single calm status header (`Идёт 2-я пара · 55 мин`, quiet clock + timezone caption), single `3dp` bar, flat 6-slot/personal table |
| Widgets (`4x1`, `4x2`, `4x3`, `2x2`) | Header shows `Кэш dd.MM HH:mm` in normal online mode; hardcoded dark `#111114` background; no theme/opacity config; root ID `widget_root` instead of `@android:id/background` | `ZifraScheduleWidgetProvider.kt` always formats `stamp`; single `widget_bg_graphite.xml` drawable | Strip normal-mode cache stamp (show `Офлайн` only when stale/offline); add `@android:id/background`; support 5 themes (`Система`, `Тёмная`, `Светлая`, `Моно`, `Прозрачная`) + opacity + group toggle via `WidgetConfigActivity` and in-app section |
| Notifications (`Уведомления`) | Huge `Предпросмотр` sits above delivery mode & all toggles | `notif-preview` placed at index 1 of `LazyColumn` | Reorder to `На телефоне` -> `Telegram` -> `Дополнительно`; move `Предпросмотр` into collapsible card at the bottom |
| Appearance & Wallpaper | 6 palettes + `Свой акцент` + `5.7:1 · AA` tech badge + cramped `Студия обоев` all on one long scrolling screen | `CustomBackgroundSection` embedded inline in `APPEARANCE` | Add optional Android 12+ Dynamic Color; hide raw WCAG numbers behind plain contrast hint; move Wallpaper Studio to dedicated full-screen `ProfileSection.WALLPAPER_EDITOR` with `Сохранить`/`Отмена`/`Сбросить` |
| EIOS (`ЭИОС`) | `HorizontalPager` nested inside `LazyColumn.item`; heavy nested green analytics cards competing with grades | Single outer `LazyColumn` wrapping `HorizontalPager` | Move `HorizontalPager` to screen root (`Column` + tabs + pager); each tab owns its own `LazyColumn`; lead with urgent tasks -> recent grades -> calm KPI strip -> collapsible analytics |
| Profile Hub | Minor technical clutter and missing dedicated Widgets settings entry | No in-app widget theme preview/config card | Clean Russian hub (`Аккаунт`, `Группа и подгруппа`, `Уведомления`, `Оформление и тема`, `Виджеты`, `Учебный календарь`, `Новости и обновления`, `Приложение и безопасность`) |

## 2. Three Home Architecture Concepts Compared

1. **Boxed Cards (v5 status quo)**: every lesson and status lives in a distinct rounded rectangle with borders and multiple chips. Fast to build initially, fails the 1-second scan because borders compete with typography. **Rejected.**
2. **Dense Agenda Grid**: ultra-compact spreadsheet rows across the entire viewport with a pinned telemetry bar. Maximum density, poor touch comfort and hierarchy on phones while walking. **Rejected.**
3. **Editorial Timeline (Selected for v6)**:
   - One generous Hero `Now` block for the active or next lesson (subject, room, time range, `N мин осталось`, single `3dp` progress line).
   - Upcoming lessons in one calm hairlined list (`time | discipline + teacher/room`, quiet `Окно` / `Перемена` separators).
   - Completed lessons collapsed into a single quiet `Прошедшие пары` row.
   - Zero duplicate timers, zero decorative seconds on Home, zero card-in-card-in-card nesting.
