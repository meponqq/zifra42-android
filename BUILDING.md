# Building Zifra 42 Android

This guide explains how to build **Цифра 42 (Zifra 42 Android)** from source on your own machine without access to the proprietary backend or the official upload signing key.

## Prerequisites

- **JDK 21** (for example, Eclipse Temurin 21)
- **Android SDK** (`compileSdk = 37`, `compileSdkMinor = 2`, `minSdk = 26`)
- **Git** (optional, used to populate real commit hash and remote metadata automatically)

## Build Variants (Side-by-Side Installable)

The project uses one flavor dimension (`distribution`) with three flavors:

| Flavor | Default `applicationId` | App name | Signing | Purpose |
|---|---|---|---|---|
| `official` | `ru.zifra42.app` | `Цифра 42` | Official upload key (CI injected) | Official releases only |
| `community` | `ru.zifra42.app.community` (override via `ZIFRA_APPLICATION_ID`) | `Цифра 42 Community` (override via `ZIFRA_APP_NAME`) | Your own key or debug key | Independent forks and custom APKs |
| `dev` | `ru.zifra42.app.dev` | `Цифра 42 Dev` | Debug key | Local development and testing |

Because each flavor has its own `applicationId` and scoped widget refresh action (`${applicationId}.WIDGET_REFRESH`), you can install `official`, `community`, and `dev` side by side on the same device.

## Quick Build (No Private Keys Required)

Copy `.env.example` to `.env` (gitignored) if you want custom values, then run:

### Windows (PowerShell)

```powershell
Copy-Item .env.example .env
.\gradlew.bat --no-daemon :app:assembleCommunityDebug :app:testOfficialDebugUnitTest :app:lintOfficialDebug
```

### Linux / macOS

```bash
cp .env.example .env
chmod +x ./gradlew
./gradlew --no-daemon :app:assembleCommunityDebug :app:testOfficialDebugUnitTest :app:lintOfficialDebug
```

APK output paths:

- `app/build/outputs/apk/official/debug/app-official-debug.apk`
- `app/build/outputs/apk/community/debug/app-community-debug.apk`
- `app/build/outputs/apk/dev/debug/app-dev-debug.apk`

## Custom Signing for `communityRelease`

Community and fork builds do **not** require the official release keystore. To sign your own `communityRelease` APK:

1. Generate your own keystore:
   ```bash
   keytool -genkeypair -v -keystore community.jks -keyalg RSA -keysize 4096 -validity 10000 -alias community
   ```
2. Configure environment variables or uncommitted `.env` (never commit `.jks` or passwords):
   ```dotenv
   ZIFRA_SIGNING_STORE_FILE=path/to/community.jks
   ZIFRA_SIGNING_STORE_PASSWORD=your_store_password
   ZIFRA_SIGNING_KEY_ALIAS=community
   ZIFRA_SIGNING_KEY_PASSWORD=your_key_password
   ```
3. Build:
   ```bash
   ./gradlew --no-daemon :app:assembleCommunityRelease
   ```

Official CI releases always pass `-Pandroid.injected.signing.*` and remain completely isolated from `community` signing.

## Connecting an API or Mock Backend

Configure the backend endpoint via environment variable, uncommitted `.env`, `local.properties`, or Gradle property:

| Env var | Gradle property | Description |
|---|---|---|
| `ZIFRA_API_BASE_URL` | `zifra.apiBaseUrl` | HTTPS base URL of an allowed API, your own server, or a local mock server |
| `ZIFRA_TELEGRAM_BOT_USERNAME` | `zifra.telegramBotUsername` | Telegram bot handle used for app-auth deep links |
| `ZIFRA_GITHUB_REPO` | `zifra.githubRepo` | `owner/repo` checked by the in-app updater |
| `ZIFRA_DEEP_LINK_SCHEME` | `zifra.deepLinkScheme` | Lowercase RFC 3986 callback scheme (default `zifra42`) |

For local development without production access, see [`docs/DEVELOPMENT_API.md`](docs/DEVELOPMENT_API.md). Access to the hosted production backend is regulated separately by [`API_TERMS_OF_SERVICE.md`](API_TERMS_OF_SERVICE.md).

## Build & Fork Attribution Metadata (12 Fields)

At build time, Gradle populates `BuildConfig` from real Git state and optional overrides (no fabricated provenance):

| Metadata field | `BuildConfig` field | Source / override |
|---|---|---|
| `ORIGINAL_PROJECT_NAME` | `BuildConfig.ORIGINAL_PROJECT_NAME` | `"Цифра 42"` |
| `ORIGINAL_PROJECT_URL` | `BuildConfig.ORIGINAL_PROJECT_URL` | `"https://github.com/meponqq/zifra42-android"` |
| `ORIGINAL_AUTHOR` | `BuildConfig.ORIGINAL_AUTHOR` | `"meponqq & Zifra 42 Contributors"` |
| `UPSTREAM_VERSION` | `BuildConfig.UPSTREAM_VERSION` | `ZIFRA_UPSTREAM_VERSION` / `zifra.upstreamVersion` |
| `UPSTREAM_COMMIT` | `BuildConfig.UPSTREAM_COMMIT` | `ZIFRA_UPSTREAM_COMMIT` or `git merge-base HEAD upstream/main` |
| `FORK_NAME` | `BuildConfig.FORK_NAME` | `ZIFRA_FORK_NAME` / `zifra.forkName` (empty on `official`) |
| `FORK_AUTHOR` | `BuildConfig.FORK_AUTHOR` | `ZIFRA_FORK_AUTHOR` / `zifra.forkAuthor` (empty on `official`) |
| `FORK_REPOSITORY_URL` | `BuildConfig.FORK_REPOSITORY_URL` | `ZIFRA_FORK_REPOSITORY_URL` or sanitized `remote.origin.url` |
| `BUILD_TYPE` | `BuildIdentity.buildType` (`BUILD_DISTRIBUTION/BUILD_TYPE`) | Gradle flavor + build type (for example `community/debug`) |
| `BUILD_VERSION` | `BuildConfig.BUILD_VERSION` | `-PoverrideVersionName` or default version |
| `GIT_COMMIT_HASH` | `BuildConfig.GIT_COMMIT_HASH` | `git rev-parse --short=12 HEAD` (fallback `unknown`) |
| `LICENSE_IDENTIFIER` | `BuildConfig.LICENSE_IDENTIFIER` | `"GPL-3.0-only"` |

Note: Client-side metadata is purely informational and never proves cryptographic authenticity of an APK.
