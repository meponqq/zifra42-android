# Релиз и подпись

## Что уже автоматизировано

`.github/workflows/android-ci.yml` на каждый push/PR запускает
`:app:assembleDebug`, `:app:testDebugUnitTest` и `:app:lintDebug`, затем
прикладывает debug APK как артефакт. Это проверка сборки, а не публикация
в сторе.

## Подпись

1. Создать upload-ключ `keystore.jks` и хранить его вне репозитория.
2. Добавить в GitHub Secrets: `ANDROID_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`,
   `KEY_ALIAS`, `KEY_PASSWORD`.
3. Один ключ и один `applicationId` (`ru.zifra42.app`) для GitHub Releases
   и RuStore. `versionCode` увеличивать перед каждым обновлением.
4. Workflow подписи и публикации добавить только после появления секретов:
   до этого релизная сборка не должна маскироваться под готовую к загрузке.
5. Ключ, пароли и `google-services.json` не коммитить и не печатать.

## GitHub Releases

В релиз входят: APK/AAB, `SHA256SUMS.txt`, changelog, исходный код тега.
Ветка `main` защищена, изменения идут через PR и обязательный CI.

