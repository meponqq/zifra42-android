# PROJECT_STATE - 25.12.2026

- Android repository: D:\zifra42bot\android_app, base HEAD e830f1f, existing dirty working tree preserved.
- Current request: improve native UI and diagnose direct Android connection / Cloudflare failure.
- Scope: local client-side code and offline tests; no production, server deployment, live third-party requests, credentials or WAF changes.
- Existing history: [HANDOFF](HANDOFF.md), [SESSION_STATE](SESSION_STATE.md), [ROADMAP](../ROADMAP.md).
- Current phase: Android schedule and profile UI polish, independently audited API failure handling.

## Verification checkpoint
- Dev baseline fixed build: 185/185 JVM tests, build and lint successful (0 errors, 2 Kotlin version notices, 1 float state hint).
- AVD (offline) full instrumentation: 24/25; legacy Sapphire palette test is being updated to current real palettes with unchanged stress criteria.
- Physical Android 16 reported via wireless ADB; ordinary installed dev app and its data are untouched. For physical UI verification, build a separate local-only QA package with an unreachable loopback endpoint and no reused account data; no live EIOS or WAF tests.
- Expanded request at 07:33 MSK: compare Mini App and Android, audit, implement best local improvements, test thoroughly and only report consolidated result.
- Implemented atomic EIOS session cache fixes for grade snapshots, tasks, peers and room posts (lock + generation); late replies cannot cross account changes. Added mock race tests and wired eager purge in AppContainer. Read-only chat pagination uses existing local backend contract, still being integrated.
- Accessibility changes: RTL segmented indicator, slider final-value, widget refresh target/contrast; native AVD tests added. Profile/onboarding and timetable/lesson bells improvements completed in source. Final test matrix pending all source edits.
- Integrated read-only chat history from existing route, 7 tests. Dev and Official built with 208/208 JVM tests each. Round 3 full AVD had 32/33 passes; new test exposed compact widget clipping at fontScale=1.3, not a pre-existing test failure. Corrected vertical layout and responsive omissions; final Dev/Official build and full AVD round 4 in progress. Graph updated after correction (3519 nodes, 10440 edges, 203 communities).

- Physical Community QA: 29/30 full pass, failed onboarding test 3/3 isolated reruns; cause of lost Compose roots unconfirmed. Separate QA package cleaned up. Existing Dev data not touched. Independent final auth/session isolation audit in progress; previous debug APK hashes are a checkpoint, not a final release.

- Final AVD setup: emulator-5556 temporarily airplane=1, wifi=0, mobile_data=0 for offline QA. Restore initial airplane=0, wifi=1, mobile_data=1 after final instrumentation, before ending. Physical device settings unchanged.

- Final read-only audit found more high-priority concurrency issues: AuthRepository old 401 refresh could replay across accounts; late refresh could restore cleared session; shared async dispatcher deadlocks when full of 401 waits; ScheduleViewModel stale inactive-mode results / groups and protected schedule cache late-write after purge. Three Astra agents implementing focused fixes with mocked regressions. Current APK artifacts are previous checkpoint; do not install as final until new Gradle/AVD passes. No physical tests in progress (phone in active use).

- Final concurrency scope expanded only to protected background schedule/notification reads and local fingerprint state; auth session guard helpers and scoped schedule cache are being integrated. No further unrelated feature expansion before final build. Physical first-pass onboarding flake not reproduced in 3 isolated retests; no test weakened.

- Final debug integrated build has compiled all three variants and completed **229/229 JVM tests each** (zero failures/errors/skips), with all debug APKs assembled. Lint finalizing. Dev offline AVD full 34-test instrumentation running, restores Wi-Fi/data/airplane in finally. Log: D:\zifra42bot\artifacts\android-2026-12-25-final-debug-gradle.log and final-instrumented.log.

- Final integrated DEBUG gate PASSED at 07:59 MSK: Dev/Official/Community 229 tests each, 0 failures/errors/skips; all three APKs assembled; lint 0 errors, 2 informational Kotlin dependency warnings each. Dev AVD offline instrumentation 34/34 (100.583 s); emulator network restored 0/1/1. Physical phone currently in another app; no interruptions, final build not installed there. Earlier physical QA 29/30, failing test 3/3 isolated. Local unsigned Official release build/lint started as optional packaging gate; release unit-test task absent in project. No production operation.

- Final unsigned Official release R8 packaging + lint successful, 30,826,537 bytes. All feasible local gates complete. Final report/HANDOFF updated; next owner-controlled step fresh service verification and signed release QA. Current auth/cache/notification fixes have mock/JVM and offline AVD evidence, not live upstream evidence.
