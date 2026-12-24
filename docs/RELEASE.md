# Релизы и автообновление

## Автоматические каналы

Workflow `.github/workflows/release.yml` обслуживает два канала:

- **Beta (`prerelease: true`, `make_latest: false`):** автоматически
  собирается и публикуется на каждый `push` в `main`, затрагивающий код
  (`docs/**`, `**.md` и `.gitignore` игнорируются). Версия:
  `v<major>.<next-minor>.0-beta.<run_number>`.
- **Stable (`prerelease: false`, `make_latest: true`):** публикуется при
  `push` тега без суффикса (например `v0.2.0`), либо вручную через
  `workflow_dispatch` (`channel=stable`, `version=0.2.0`).
- **Ручной Beta-релиз:** тег с суффиксом (`v0.2.0-beta.1`) или
  `workflow_dispatch` (`channel=beta`).

В Gradle передаются `-PoverrideVersionName` и `-PoverrideVersionCode`
(`github.run_number`), поэтому `BuildConfig.VERSION_NAME` и `versionCode`
внутри APK совпадают с тегом релиза.

## Подпись APK

1. Создайте upload-ключ `keystore.jks` вне репозитория.
2. Добавьте в GitHub Secrets: `ANDROID_KEYSTORE_BASE64`,
   `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `KEY_PASSWORD`
   (`ANDROID_KEY_PASSWORD`).
3. Для обоих каналов обязательна подпись `assembleOfficialRelease -PreleaseAbiSplits=true`.
   Workflow проверяет три APK через `apksigner` и сравнивает сертификат с выбранным alias.
   При отсутствии ключа, подписи или ABI публикация прерывается.
4. Ключи, пароли и `local.properties` никогда не попадают в Git.

## Контрольные суммы и встроенное обновление

Каждый релиз прикладывает `SHA256SUMS.txt` и таблицу SHA-256 с краткими
заметками по группам коммитов. В профиле приложения есть переключатель
канала обновлений (`Релиз` / `Бета`) и проверка SHA-256 перед запуском
установщика через `FileProvider`.
