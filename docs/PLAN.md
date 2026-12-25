# PLAN - 25.12.2026

- [x] Read current project instructions and handoff, check working tree before edits.
- [x] Establish ownership of independent UI, network/error-handling and QA tracks.
- [x] Implement native schedule and profile improvements.
- [x] Distinguish API auth, Cloudflare challenge, HTTP denial, rate limiting, and retryable transport errors; preserve cache and credentials on transient failure.
- [x] Run local dev build, JVM tests and lint; run offline targeted UI checks if an authorized AVD is available.
- [x] Record findings and exact unverified limitations in the handoff.

## Expanded owner request (25.12.2026 07:33 MSK)
- [x] Compare actual Android and Mini App implementations (schedule, EIOS, profile/onboarding, design, accessibility, performance).
- [x] Implement the highest-impact feasible local improvements; preserve current behavior and changes, no backend publication or production access.
- [x] Audit test coverage, run offline JVM/lint and targeted AVD UI checks. Verify the physical phone if connected and safe without erasing data or changing its settings without consent.
- [x] Document remaining unverified behavior and concrete official integration requirements; no unsupported claim of 100% exhaustive testing.
- [x] Notify the owner only at the consolidated verified outcome or if their action is necessary to proceed.

## Final audit sequence
- [x] Dev baseline build (185/185 unit tests) and offline AVD initial smoke (5/5).
- [x] Broader AVD baseline (24/25; legacy Sapphire selector corrected).
- [x] Comparative implementation tracks: schedule/calendar, profile/onboarding, study plan and data states, accessibility and widgets; added tests.
- [x] Verify EIOS cache account isolation, and safe read-only chat history using existing route (if local contract/test proves it).
- [x] Final Dev + Official debug compile/test/lint; full AVD instrumentation after final source changes.
- [x] Separate Community debug QA package on physical Android, loopback-only API and no reused account; uninstall only newly created QA packages after checks. Existing dev app untouched until explicit verified installation.

## Additional final security/consistency audit
- [x] Auth/session-generation, late login and refresh, atomic persistence/cancellation regression tests.
- [x] Separate auth refresh dispatcher and synthetic saturation test.
- [x] Schedule date/mode/group stale response and protected cache generation / explicit access-denial clearing.
- [x] Repeat Dev, Official and (if available) Community local builds and tests; AVD full offline suite, restore network afterwards.
- [x] Update final reports and checksums; fresh EIOS/live-WAF scenario remains pending supported integration/owner authorization.

- [x] Final three debug flavors: 229/229 each, lint 0 errors; AVD 34/34.
- [x] Physical Android 16 isolated QA on previous UI checkpoint: 29/30 then 3/3 isolated reruns; cleanup done. Final install/real session not attempted while phone in use.
- [x] Local Official R8 packaging/lint passed (unsigned).
- [ ] Genuine fresh EIOS access after supported login on real device; requires user-controlled authorized session and API availability, no security bypass.
- [ ] Signed release verification and publishing only after separate permission.
