# Zifra 42 Redesign QA Report (v11)

Date: 2026-12-25. Honest status distinguishing every verification layer.

## 1. Automated Build, Unit, Lint

- Command (`task-8500`): `.\gradlew.bat --no-daemon --max-workers=2 :app:assembleOfficialDebug :app:assembleDevDebug :app:assembleOfficialDebugAndroidTest :app:testOfficialDebugUnitTest :app:lintOfficialDebug --console=plain` -> `BUILD SUCCESSFUL in 2m 32s`.
- Final verification (`task-8863`, after BOM + `resolvePostAuthSync` + `DeviceTunnelService.kt` Turnstile/backpressure/IPv4-first fixes): `:app:assembleDevDebug :app:assembleOfficialDebug :app:assembleOfficialDebugAndroidTest :app:testOfficialDebugUnitTest :app:lintOfficialDebug --console=plain` -> `BUILD SUCCESSFUL in 1m 54s`, **`UNIT_TESTS=176 FAIL=0 ERR=0 SKIP=0 SUITES=34`**, **`LINT_ERR=0 LINT_WARN=2`** (only upstream `NewerVersionAvailable`).
- Final emulator run (`task-8868`, `emulator-5556` / `ZifraLiveQA361`): all 5 instrumented suites -> **`OK (14 tests)` in `36.828s`**.
- Includes `PostAuthSyncTest` (5 tests), `DeviceTunnelSecurityTest` (3 tests covering port 443, college/API/`cloudflare.com` allowlist & spoofs, IPv4/IPv6 routing guards), WCAG contrast tests for all 6 palettes across `DARK`, `LIGHT`, `AMOLED`, `SettingsParsingTest`, `PhoneRaycastTest`, updated `ScheduleCardLogicTest` (`BellPairSubjectHint`), and `ScheduleChronographTest`.

## 2. Emulator Instrumentation (`emulator-5556`, Android 16 SDK 36)

- Pass 1 (`task-8506`): all 5 instrumented suites (`ShowcaseCaptureTest`, `WidgetRenderTest`, `WidgetHostTest`, `ScheduleScreenUiTest`, `OnboardingScreenUiTest`) -> **`OK (14 tests)` in `36.55s`**.
- Pass 2 (`task-8534`): re-ran `ShowcaseCaptureTest`, `WidgetRenderTest`, `WidgetHostTest` after fixing `2x2` widget truncation and removing silent `try/catch` / adding explicit scroll helpers in `ShowcaseCaptureTest` -> **`OK (5 tests)` in `30.474s`**.
- Extracted 34 PNGs into `docs/screenshots/` and visually inspected all contact sheets:
  - Wallpaper Home screen approved by operator; pure Graphite `#09090B` / `#131317` / `#F4F4F5`, zero blue glow, zero `"Демо"` labels.
  - `BellsSheet`: room `1412` never truncates; free slots (3, 5, 6) muted; zero duplicate break countdown; optical close button alignment.
  - `Widgets Studio`: `4x1 | 2x2 | 4x2 | 4x3` switcher, live preview, 6 centered `48dp` tiles.
  - `2x2` widget: `ещё 47м` + `1312` top, `Математический анализ` centered, `08:30-09:45 · ИС-251` bottom, zero clipping.
  - `WidgetTheme.SYSTEM` uses Android 16 Material You dynamic colors; `TRANSPARENT` (`#AD0B0D12` + `1dp #2EFFFFFF`) legible over light gradient.
  - `MaterialViewer` renders `Лекция 04` page 1 immediately (`PDF · 2 стр.`, `1 / 2` tabular, `0.5dp` border, zero double spinner).
  - Known minor capture quirk: in `eios-analytics-dark.png`, the bottom of the sparkline sits partly behind the floating dock because scrolling stopped before clearing the dock inset (card itself is unified and expandable).

## 3. Remotion Graphite Promo Media (`task-8562`)

- `npm run check` (`tsc --noEmit`, 0 errors; non-fatal Zod 3.25.76 vs 4.6.7 notice) and full render completed (`ALL_REMOTION_MEDIA_DONE`, exit 0).
- Visually inspected `hero-banner.png`, `social-preview.png`, `v11_promo_16x9_sheet.png`, and `v11_promo_9x16_sheet.png`: pure Graphite palette, real v11 screenshots, crisp Cyrillic `Onest`, zero blue Obsidian remnants, zero `"Демо"` labels.

## 4. Physical Device (`Nothing Phone A001`)

- Online via Wi-Fi ADB (`adb-00201353Y005691-429M0a._adb-tls-connect._tcp`, `192.168.1.115:45129`).
- Installed fresh `app/build/outputs/apk/dev/debug/app-dev-debug.apk` (`ru.zifra42.app.dev`) via `install -r` (`Success`, data preserved; `ru.zifra42.app` not installed on device).
- Launched cleanly (`MainActivity` focused, `0` errors for `ru.zifra42`/`AndroidRuntime`/`FATAL` in `logcat -d -t 100 *:E`).
- `dumpsys appwidget` confirmed a bound `ZifraScheduleWidgetProvider` widget for `ru.zifra42.app.dev` on the launcher.
- Visually inspected `Home` (`25 декабря Пт`, `1-я пара · 08:30-09:45`, `Через 42 мин`, `Спортзал`, `Окно · 2 ч 5 мин`, `Catppuccin · Onest`), `Week` (`21-26 декабря`, aligned tabular rooms), `BellsSheet` (`07:48 · UTC+7`, all 6 pairs + 5 breaks on one screen, room `2228` preserved on truncated title, free slots muted), and `Profile`.
- **Post-auth fix verified live (`task-8751` + `task-8768`):** fixed UTF-8 BOM parsing in `app/build.gradle.kts` and stuck `demoMode = true` / group sync skip in `ZifraApp.kt` (`resolvePostAuthSync` + `PostAuthSyncTest`, `UNIT_TESTS=176 FAIL=0 ERR=0 SKIP=0 SUITES=34`). After `install -r` on Nothing Phone A001 (`PID=7651`):
  - DataStore confirmed `demo_mode=False`, `group=ИИ-251`, `subgroup=0`.
  - `GET /api/app-push/stream?after=0`, `/api/bells`, `/api/groups`, `/api/schedule?group=ИИ-251&date=2026-12-25`, `/api/eios/data?force=0` all returned `200 OK`.
  - Both foreground services running: `DeviceTunnelService` (`0x40000000`) and `InstantPushService` (`0x00000001`).
  - Real `Home` renders `ИИ-251 · Вся группа` (session day, no lessons scheduled); real `EIOS` `Оценки` tab renders live grades (`4,27 из 5,0`, `55%` attendance, `13 предм.`, `Долги · 2`).
- **Known live blockers (`OBSERVED`):**
  - Secondary EIOS endpoints failed over `device-tunnel` during the earlier phone run because `DeviceTunnelGuard.isAllowedHost` blocked `challenges.cloudflare.com` (needed by `eios_browser.rs` Turnstile), triggering 60s auth backoff (`/api/eios/rooms` `502`, `/api/eios/deadlines` `503`, `/api/eios/courses` `502`, `/api/eios/chat/threads` `502`). Fixed in `DeviceTunnelService.kt` (allowlist `challenges.cloudflare.com`/`*.cloudflare.com`, `MAX_STREAMS = 48`, 10s `replyQueue` backpressure, `closeStream` on write failure, IPv4-first connect across up to 3 validated public IPs) and covered in `DeviceTunnelSecurityTest.kt`. Live phone re-verification of secondary EIOS endpoints remains **`UNKNOWN`** until Nothing Phone A001 is back (`app-dev-debug.apk` ready).
  - `POST_NOTIFICATIONS` is `granted=false` on the phone (`POST_PROMOTED_NOTIFICATIONS=granted`), so OS-level notifications require granting permission in `Профиль -> Уведомления`. FCM is `official`-only (`dev` uses SSE + WorkManager + AlarmManager).

## 5. Hygiene & Security Notes

- `LICENSE` untouched (`git diff LICENSE` empty).
- `DeviceTunnelService.kt` hardened with `DeviceTunnelGuard` and bounded `replyQueue` (unit-tested).
- No commits, pushes, tags, releases, deploys, or backend edits performed.
- **Security reminder**: revoke/rotate the API key pasted earlier in chat if still active.

## 6. Round 2-4 Autonomous QA (25.12.2026)

- All-variant Gradle gate (`task-9124`): `BUILD SUCCESSFUL in 4m 34s` across `devDebug`, `officialDebug`, `communityDebug`, `officialRelease` (R8/minify unsigned).
- JUnit: `239/239` tests passed in each debug flavor (43 suites, `0` failed/errors/skipped).
- Lint: `ERR=0 WARN=2 INFO=0` across all 4 variants (only `NewerVersionAvailable` at `gradle/libs.versions.toml:3`).
- Emulator (`emulator-5556`, `task-9134`): `OK (37 tests)` in `59.93s`, including `ProfileHubActionsTest.linkedEiosSnapshotShowsAcademicCardAtCompactLargeFont`, `ScheduleSheetsParityTest` (4/4), and `LessonNotificationTest` (`promoted=true`, `promotionAllowed=true`).
- Refreshed 16 synthetic demo screenshots in `docs/screenshots/` and visually verified `bells-sheet.png` (grouped subgroup header with both rooms `1204`/`1206`), `home-dark.png`, `eios-dark.png`, `profile-dark.png`, and `widget-states.png`.
- Dash hygiene: `CODE_DASH_HITS=0`, `TS_DASH_HITS=0`. `FINDINGS.md` has 2 legacy non-ASCII dashes (left untouched).
- `00201353Y005691` is locked; `adb install -r` hung >120s and was canceled cleanly without waking or clearing data. Install the verified `app-dev-debug.apk` (SHA-256 `39bbc7db666cda826d4cfe9901872131bd965e078923dd252a0c341dbf761b1a`) after unlock.
