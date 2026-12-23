# Contributing to Zifra 42 Android

Спасибо за интерес к **Zifra 42 Android**! Сообщество может свободно помогать с исправлением ошибок, новыми функциями, UI/UX, доступностью, производительностью, переводами, тестами и документацией.

Для обычной разработки мобильного клиента **доступ к закрытому backend и реальным данным студентов не требуется**.

## 1. Быстрый старт (Fork -> Local Demo)

1. Сделайте **fork** репозитория [`meponqq/zifra42-android`](https://github.com/meponqq/zifra42-android) на GitHub.
2. Клонируйте свой форк и добавьте `upstream`:
   ```powershell
   git clone https://github.com/<your-username>/zifra42-android.git
   cd zifra42-android
   git remote add upstream https://github.com/meponqq/zifra42-android.git
   ```
3. Установите зависимости:
   - **JDK 21** (например, Eclipse Temurin 21)
   - **Android Studio** (актуальный стабильный релиз) и **Android SDK** (`compileSdk = 37`, `minSdk = 26`)
4. Настройте локальное окружение:
   - Скопируйте `.env.example` в `.env` (файл `.env` игнорируется git и никогда не коммитится).
   - Подробное описание локального demo-режима, mock-фикстур и публичного контракта API: [`docs/DEVELOPMENT_API.md`](docs/DEVELOPMENT_API.md).
5. Запустите debug-сборку (`community` или `dev`) в **Demo Mode** (синтетические данные `ИС-251`, реальный backend не нужен) из Android Studio или CLI. Подробнее о вариантах сборки и форках: [`BUILDING.md`](BUILDING.md), [`FORKING.md`](FORKING.md).
   ```powershell
   .\gradlew.bat --no-daemon :app:assembleCommunityDebug
   ```

## 2. Ветка, код и тесты

1. Создайте отдельную ветку от актуального `main`:
   ```powershell
   git checkout -b fix/schedule-card-spacing
   ```
2. Пишите код в существующем стеке:
   - Kotlin `2.4.21`, Jetpack Compose, Material 3 Expressive, Navigation 3
   - Coroutines + `StateFlow`, Retrofit 3 + OkHttp 5 + `kotlinx.serialization`, Room `2.8.5`, DataStore
   - Google Filament `1.82.0` (`cockpit.glb`)
   - Дизайн-система: чистый Graphite (`#F2F2F5` / `#18181B`), уважение к `LocalZifraAnimationsEnabled` и `ZifraMotionPolicy`.
   - Запрещены жестко вшитые production URL, токены, ключи и длинные тире (`U+2013` / `U+2014`) в коде/строках.
3. Добавьте или обновите JVM-тесты (`app/src/test/`) и при изменении UI по возможности Compose UI-тесты (`app/src/androidTest/`).
4. Проверьте сборку, тесты и lint:
   ```powershell
   .\gradlew.bat --no-daemon :app:assembleOfficialDebug :app:assembleCommunityDebug :app:testOfficialDebugUnitTest :app:lintOfficialDebug
   ```

## 3. Conventional Commits и DCO 1.1

Используйте формат **Conventional Commits**:

- `feat:` новая функциональность
- `fix:` исправление ошибки
- `docs:` документация
- `refactor:` рефакторинг без изменения поведения
- `perf:` улучшение производительности
- `test:` добавление или обновление тестов
- `chore:` технические задачи и зависимости
- `security:` исправления и усиления безопасности

### Авторские права контрибьюторов (inbound = outbound + DCO 1.1)

- Вклад принимается по модели **inbound = outbound** на условиях лицензии репозитория (**GNU GPL-3.0-only**).
- Авторство каждого коммита сохраняется за автором. Передача исключительных прав (copyright assignment) **не** требуется.
- Проект использует **Developer Certificate of Origin 1.1 (DCO)**: подписывайте коммиты флагом `-s`:
  ```powershell
  git commit -s -m "fix(schedule): prevent double divider on parallel lessons"
  ```
  Строка `Signed-off-by: Name <email>` подтверждает, что у вас есть права на отправку этого кода под GPL-3.0-only.
- **Примечание о CLA:** Contributor License Agreement (CLA) сейчас **не** применяется. Если владелец проекта когда-либо захочет рассмотреть двойное лицензирование или закрытую версию клиента, CLA потребует отдельного решения владельца и явного согласия контрибьюторов.

## 4. Правила использования AI при разработке

Использование AI-инструментов (Copilot, Codex, Claude, Gemini и др.) **разрешено** для исправления ошибок, рефакторинга и новых функций при соблюдении правил:

1. Контрибьютор несет полную ответственность за отправленный код.
2. Весь код должен быть проверен человеком и соответствовать архитектуре проекта.
3. Код должен быть совместим с **GPL-3.0-only**; запрещено добавлять код без необходимых прав.
4. Запрещено передавать AI-сервисам секреты, токены, персональные данные студентов и закрытый серверный код.
5. Изменения должны проходить сборку, тесты и lint.
6. Не принимаются бессмысленные массовые AI-рефакторинги, скрытые бэкдоры, нежелательная телеметрия и подозрительные зависимости.

Качественные Pull Requests **не** отклоняются только из-за факта использования AI.

## 5. Отправка Pull Request и Code Review

1. Отправьте ветку в свой форк и откройте Pull Request в `main`.
2. Полностью заполните чек-лист шаблона PR (скриншоты для UI, тесты, влияние на безопасность/приватность, лицензии новых зависимостей, DCO).
3. Убедитесь, что все проверки CI (`Build`, `dependency-review`, `CodeQL`) прошли успешно.
4. После ревью maintainer/code owner и закрытия всех замечаний изменения объединяются в `main` (linear history).

## Безопасность

Об уязвимостях **не** пишите в публичные Issues. Используйте приватный канал согласно [`SECURITY.md`](SECURITY.md).
