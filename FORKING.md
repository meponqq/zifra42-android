# Forking & Community Builds

Forks, custom themes, feature experiments, and community APK builds are explicitly allowed and welcomed under **GNU GPL-3.0-only** ([`LICENSE`](LICENSE)).

There are **no** hidden checks, fork blocks, forced watermarks, or sabotage mechanisms in this project.

## 1. Your Rights & GPL-3.0 Obligations

When you fork and redistribute modified builds:

- Keep the unmodified GNU GPL-3.0-only text in [`LICENSE`](LICENSE).
- Provide corresponding source code for distributed APKs under GPL-3.0-only.
- Preserve reasonable legal notices and original authorship attribution per [`NOTICE`](NOTICE) (compatible with GPL-3.0 Section 7(b)).
- Do not imply your fork is an official release signed by the original maintainer.

You are free to modify any part of the client UI, including the About screen, themes, navigation, and features.

## 2. Customizing Your Fork

You can customize identity and packaging via environment variables or uncommitted `.env` (no need to touch official defaults):

```dotenv
ZIFRA_APPLICATION_ID=com.example.myzifra
ZIFRA_APP_NAME=My Zifra Fork
ZIFRA_FORK_NAME=My Zifra Fork
ZIFRA_FORK_AUTHOR=Your Name
ZIFRA_FORK_REPOSITORY_URL=https://github.com/your-org/my-zifra
ZIFRA_GITHUB_REPO=your-org/my-zifra
ZIFRA_DEEP_LINK_SCHEME=myzifra
ZIFRA_API_BASE_URL=https://your-backend.example/
```

To customize launcher icons for the `community` flavor without affecting `official`, place your mipmap assets under:

```text
app/src/community/res/mipmap-*/
```

Build commands, custom signing (`ZIFRA_SIGNING_*`), and the full 12-field metadata reference are documented in [`BUILDING.md`](BUILDING.md).

## 3. Fork Attribution & Build Identity

Every build exposes `BuildIdentity` (backed by `BuildConfig` fields generated from Gradle and Git):

- Official builds (`official` flavor with `ru.zifra42.app`) display an official designation in **Профиль -> Приложение и безопасность -> О приложении**.
- Unofficial builds (`community` and `dev`) display the informational notice:
  > Вы используете неофициальную модификацию оригинального приложения Цифра 42, основанную на версии `<UPSTREAM_VERSION>`. Данная сборка поддерживается независимым разработчиком.
- Metadata such as `BUILD_TYPE`, `GIT_COMMIT_HASH`, `ORIGINAL_PROJECT_NAME`, `ORIGINAL_PROJECT_URL`, `ORIGINAL_AUTHOR`, `UPSTREAM_VERSION`, `UPSTREAM_COMMIT`, `FORK_NAME`, `FORK_AUTHOR`, `FORK_REPOSITORY_URL`, `BUILD_VERSION`, and `LICENSE_IDENTIFIER` is informational only and must not be treated as cryptographic proof of authenticity.

## 4. In-App Updater Safety

To avoid signature conflicts between official releases and independently signed forks:

- `AppUpdater` checks `evaluateUpdateEligibility(BuildIdentity.current())`.
- Unofficial builds (`community` / `dev`) will **not** auto-download updates from `meponqq/zifra42-android`.
- Point `ZIFRA_GITHUB_REPO` to your own fork repository (with your own `SHA256SUMS.txt` release asset) to enable in-app updates for your users.

## 5. API Access Rules for Forks & Third-Party Builds

- Rights to the client source code (**GPL-3.0-only**) are strictly separate from access to the hosted production backend.
- See [`API_TERMS_OF_SERVICE.md`](API_TERMS_OF_SERVICE.md) for hosted API terms, rate limits, and permission requests for trusted community clients.
- Production API access relies on server-side authentication, authorization, and rate limiting rather than secret keys embedded in the APK.
- You may always point your fork at your own compatible backend or the local mock setup described in [`docs/DEVELOPMENT_API.md`](docs/DEVELOPMENT_API.md).

## 6. Contributing Improvements Upstream

If you fix a bug or build a generally useful feature in your fork:

1. Read [`CONTRIBUTING.md`](CONTRIBUTING.md).
2. Keep commits focused using Conventional Commits and sign off with DCO 1.1 (`git commit -s`).
3. Open a Pull Request against `main` on `meponqq/zifra42-android`.
