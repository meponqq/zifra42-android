# API Terms of Service (Zifra 42 Hosted API)

Last updated: 2026-12-23

These Terms of Service govern access to the **hosted Zifra 42 backend API** operated by the developer (`https://zifra42.dpdns.org`).

## 1. Separation from Client Source Code License

- The source code of the official **Zifra 42 Android** client and public API specification is licensed separately under **GNU GPL-3.0-only**.
- These Terms **do not** modify, restrict, or add conditions to your rights under GPL-3.0-only to study, modify, build, or redistribute the open-source mobile client source code.
- Holding a copy of the GPL-3.0-only client source code **does not automatically grant a right to access the developer's hosted server infrastructure**, compute resources, or upstream integrations. Access to the hosted API is a separate service governed by these Terms.

## 2. Independent and Unofficial Status

Zifra 42 is an independent, unofficial student utility. It is **not** affiliated with, endorsed by, or operated by any college administration or official EIOS operator.

## 3. Authorized Access

You may access the hosted API only:

- using your own valid account credentials or authenticated Telegram session;
- for personal educational use (viewing your own schedule, grades, assignments, courses, chats, and notifications);
- through the official client or an explicitly approved integration.

You are responsible for safeguarding your device session and revoking access if a device is lost or compromised.

## 4. Rate Limits and Anti-Abuse Rules

To keep the service fast and reliable for all students, the server enforces automated sliding-window and per-action rate limits, short-lived access tokens, refresh token rotation, and account-level group scoping. You must **not**:

- perform bulk scraping, crawling, automated polling floods, or denial-of-service requests;
- attempt to bypass rate limits, authentication, authorization, or group-access restrictions;
- probe, enumerate, or access another student's schedule, profile, grades, messages, or tokens (IDOR/BOLA);
- redistribute, proxy, or resell access to the hosted API as a backend for third-party clones without written approval;
- automate graded assessments, tests, or any actions that violate academic integrity rules.

## 5. Third-Party Clients and Integrations

You are free to fork and modify the open-source client under GPL-3.0-only and point it at your own backend.

If you want a third-party client or research integration to connect to the **developer's hosted API**, request written permission first:

1. Open an issue or discussion in [`meponqq/zifra42-api-docs`](https://github.com/meponqq/zifra42-api-docs) describing the client name, purpose, expected request volume, and data accessed.
2. Follow the client rules in `meponqq/zifra42-api-docs/docs/CLIENT_RULES.md` (HTTPS only, no embedded static secrets, honest error handling, no private logging).
3. Wait for explicit approval before directing production traffic to `https://zifra42.dpdns.org`.

## 6. Suspension and Termination

The developer reserves the right to rate-limit, revoke sessions, or permanently block accounts, devices, or IP addresses that violate these Terms, degrade service stability, or endanger user data.

## 7. Personal Data

Data processing practices are described in [`PRIVACY.md`](PRIVACY.md). The hosted service processes only the minimum data needed to deliver schedules, journal summaries, chats, and notifications to the authenticated student. Personal student data is never sold or used for advertising.

## 8. Availability and Warranty Disclaimer

The hosted API is provided "as is" and "as available" without uptime guarantees or warranties of accuracy. Upstream schedule or journal changes may temporarily interrupt access.

## 9. Contacts

- Security vulnerabilities: GitHub Private Vulnerability Reporting on `meponqq/zifra42-android` (see [`SECURITY.md`](SECURITY.md)).
- API integration requests and cooperation: GitHub Issues / Discussions in `meponqq/zifra42-api-docs`.
