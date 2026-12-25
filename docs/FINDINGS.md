# FINDINGS - 25.12.2026

## Initial audit (code inspection, not a live network test)

- AuthRepository mapped all 403 responses to failed authentication; a refresh/startup 403 could clear stored session and cached data.
- EiosRepository and ScheduleRepository treated generic 403 as missing authorization or required EIOS linkage.
- Weekly ScheduleRepository rate limiting did not preserve Retry-After consistently with daily loading.
- Server contract distinguishes CAPTCHA (403/eios_captcha_required), bad credentials (401/eios_credentials), and banned (403/banned); ordinary client errors did not preserve those distinctions.
- Cloudflare documents `cf-mitigated: challenge` as the explicit challenge response signal: https://developers.cloudflare.com/cloudflare-challenges/challenge-types/challenge-pages/detect-response/ . A generic 403 alone is not proof of Cloudflare.
- Actual live incident on the owner's physical device remains unverified. No network restrictions or external protections changed.

## First verification and comparative audit
- Round 1 UI (offline Android 16 AVD): 5/5, including narrow calendar, larger font, profile actions and synthetic home screenshot. Artifact: D:\zifra42bot\artifacts\android-2026-12-25-home-ui.png.
- Round 2 Gradle offline dev: 185 JVM tests, 35 suites, zero failures/errors/skips; dev APK and AndroidTest APK built; lint 0 errors, 2 dependency-update warnings and 1 primitive-state hint.
- Round 2 full instrumented AVD: 24/25 passed; only legacy stress test selected removed Sapphire palette. Emulator Wi-Fi/mobile/airplane settings restored. No physical-device data modified.
- Comparative audit found differences in personalized bell timeline, onboarding group search, profile affiliation and notifications, EIOS study task organization, chat/pagination/attachments, and accessibility controls. Prioritize safely implementable native features from existing data models.
- P0: EIOS room-post cache keyed by room ID only, and cache read before authentication. Implement identity-bound cache with stale-response guard and eager cache clear on logout/session invalidation.
- Existing local backend read-only chat history route `GET /api/eios/chat/messages?threadId=…&before=…` accepts before/after and validates authentication/binding (`server_rs/src/models.rs:295–304`, `eios.rs:2006–2038`). Mini App uses `data.messages`, `data.hasMore`, `data.pinned` and preserves previously loaded pages. Android initially only exposed after and replaced the displayed list on poll. Implementing read-only paging against this existing local contract, with synthetic fixtures only. Production rollout remains unverified.
- Accessibility audit: slider drag final-value closure, direction of segmented-control indicator in RTL, refresh target clipped by widget header, small-label contrast. Implemented fixes with targeted tests. Monthly calendar target sizing and physical TalkBack are still open.

## Integrated third round
- Dev JVM: 208/208, zero failures/errors/skips; Dev APK and instrumentation APK built, lint 0 errors and 2 informational dependency-version warnings, no autoboxing hint.
- Official debug JVM: 208/208, APK built, lint finalizing.
- Offline AVD comprehensive 32/33: all new navigation, onboarding, profile, schedule, RTL and stress checks passed. New widget accessibility test revealed an actual title clip at 344×72 dp with font scale 1.3. Fixing vertical layout instead of weakening the test.
- Android chat uses the already-supported read-only history page route with before cursor, pin metadata, dedup and scroll preservation; no new write routes. Seven local tests cover the contract and history state.
- Graphify refreshed after integrated source changes (3515 nodes, 10435 edges, 205 communities); refresh again after final correction.

## Fourth round: successful full AVD and both debug variants
- Dev and Official final sources: 208/208 JVM tests each, builds successful, lint 0 errors (only Kotlin-plugin update notices), no primitive-state hint.
- Full offline Android 16 AVD: **34/34 instrumented tests passed**, 69.28 s. Includes stress, Compose 320dp / 1.5x and calendar narrow window, bells, profile, onboarding search, Room, RTL and sliders, notification, widget hit boxes, 1.3x and 2x compact font, showcase captures. AVD connectivity restored (airplane=0, wifi=1, mobile_data=1).
- Normal debug artifacts SHA-256 Dev: 6228CC5B2D9F25A9BAE118E11F9DB7B600F9E48E7F32E5B0CC9D93B28890CD64; Official: 95C400B4B88C94456B460F8676655F0D64F651C892C9EBB14CB42E92AEC479B6.
- Visual evidence: D:\zifra42bot\artifacts\android-2026-12-25-visual (9 synthetic screenshots); no personal account data. AVD test log D:\zifra42bot\artifacts\android-2026-12-25-instrumented-round4.log.
- Physical-device local-only Community QA build in progress; existing dev app's data unchanged.

## Physical device Community QA
- Android 16 A001, isolated Community QA install: 29/30 in the first physical suite, one onboarding search test lost all Compose roots after text input (cause unconfirmed). Identical test passed 3/3 in individual reruns. This is not a clean 30/30 suite and no assertion was weakened. QA packages removed; existing Dev package remains. No genuine fresh EIOS requests performed.
- Logs: D:\zifra42bot\artifacts\android-2026-12-25-physical-qa.log and physical-qa-retest-{1,2,3}.log.
- Independent review found an additional potential cross-account refresh race; correcting and verifying before declaring local readiness.

## Additional final audit (source-only until integrated build finishes)
- Auth generation/atomic persistence, independent refresh dispatcher, protected schedule scope and local notification consumers patched. New unit tests in SessionRefreshTest, AuthDispatcherTest, RemoteScheduleRepositoryTest, ScheduleViewModelTest and BackgroundSessionPolicyTest. Final Gradle command covers all three debug flavors, lint and Dev instrumentation APK.

## Final debug integrated verification
- 229/229 JVM tests each in Dev, Official and Community (687 test executions, same suites; 0 failures/errors/skips). Three debug APKs assembled. All three lints: 0 errors, 2 Kotlin-version notices each.
- Final AVD Android 16 offline: 34/34, 100.583 s, airplane/WiFi/mobile data restored to 0/1/1. This includes the previously flaky physical onboarding scenario. Physical Android 16 A001 was available but actively used outside Zifra, so no additional intrusive run and old Dev unchanged.
- Final debug hashes: Dev E40FD677434DC8C1B86614845FAC391B3ECDCA977CB04FBC48FC771A50F9EFD9; Official 90A686D09FF558E22E3F6F12F1E3E1158FFC7FAAFBE14B73912D261A645779B8; Community E71825CC83CEB9A14BC7991FD94C3EB04518D96B8E715E3240D519406DDB6DF7.
- Logs: D:\zifra42bot\artifacts\android-2026-12-25-final-debug-gradle.log and android-2026-12-25-final-instrumented.log. Official Release local packaging/lint in progress; no dedicated release JVM test task in this project.

- Official Release R8/resource-shrink and lint PASSED (2m59s): unsigned 30,826,537-byte APK, SHA-256 F4922F6E8CE442999B6478848672441E051626F2D9D385DC06EC026F86CFBBD8; 0 errors, 2 Kotlin version notices. No signed release or real-runtime test claimed. No dedicated release JVM test task.

- Final code graph rebuilt: 3619 nodes, 10799 edges, 205 communities.
