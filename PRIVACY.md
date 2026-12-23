# Privacy Policy (Zifra 42)

Last updated: 2026-12-23

This notice describes how the **Zifra 42** Android client and the developer's hosted backend API (`https://zifra42.dpdns.org`) handle personal data.

## 1. Status

Zifra 42 is an independent, unofficial student application created to make viewing schedules, grades, assignments, and notifications more convenient. It is not affiliated with any college administration.

## 2. Data Processed

Only the minimum data required to provide the requested features is processed:

- **Account identifiers:** Telegram user ID / username (when signing in via Telegram) and academic group / subgroup.
- **Educational portal session:** when a user explicitly links an EIOS account, credentials are sent strictly over HTTPS, encrypted at rest on the server, never returned to the client, and never logged.
- **Study data:** timetable entries, grades, attendance summary, deadlines, and notifications displayed exclusively to the authenticated owner.
- **Mobile sessions:** device label, app version, and rotated refresh-token hashes stored server-side. On Android, refresh tokens are protected with Android Keystore (AES-256-GCM) and short-lived access tokens stay in memory only.
- **Optional diagnostics (opt-in):** anonymous technical telemetry (app version, theme, palette, performance tier, screen views) that can be inspected, copied, cleared, or disabled at any time in Profile settings. No credentials, tokens, or message bodies are included.

## 3. Purpose and Restrictions

Student data is processed solely to deliver the service to the authenticated student. Data is **never** sold, rented, used for advertising, or shared with unrelated third parties.

## 4. Retention and Deletion

- **Push delivery queue:** automatically pruned after 14 days.
- **Mobile device session:** revoked immediately on sign-out (`POST /api/app-auth/revoke`) or on refresh-token replay detection.
- **EIOS link and cached data:** deleted when the user unlinks their EIOS account or resets their profile.
- **On-device cache:** cleared from Profile settings ("Очистить кэш расписания") or by uninstalling the app.

## 5. Security

- HTTPS/TLS only (`ConnectionSpec.MODERN_TLS`).
- Short-lived access tokens (2 hours for native mobile clients) with single-use refresh token rotation.
- Server-side authorization and group scoping on every protected endpoint.
- No static API keys or server secrets embedded in the open-source mobile APK.

## 6. Contact and Data Requests

To report a security issue, use GitHub Private Vulnerability Reporting in `meponqq/zifra42-android`. For privacy or data-deletion requests, contact the repository owner (`@meponqq`) on GitHub.
