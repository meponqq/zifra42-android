# AGENTS.md: Android-клиент Zifra 42

Файл читают разработчики и AI-агенты перед изменением проекта. Если правило
здесь противоречит привычке из другого проекта, действует это правило.

## Что это за проект

Публичный нативный Android-клиент Zifra 42. Закрытый Rust-бэкенд, бот и
административная консоль остаются в приватном репозитории `meponqq/zifra42bot`.
Публичный API использует тот же домен, что Mini App и сервер `shield`:
`https://zifra42.dpdns.org/`.

`shield` это имя сервера, а не публичный адрес для приложения. В APK не должно
быть IP серверов, SSH-ключей, внутренних адресов и секретов.

## Текущее состояние

Версия `0.1.0-alpha.1`. Это каркас, а не готовое приложение.

Работает:

- Kotlin + Jetpack Compose + Material 3 Expressive;
- темы `SYSTEM`, `LIGHT`, `DARK`, `AMOLED` и сохранение выбора в DataStore;
- Navigation 3 с экранами «Сегодня» и «Настройки»;
- Retrofit/OkHttp + Kotlinx Serialization, публичный `GET /api/health`;
- Hilt не добавлен намеренно, зависимости собирает `AppContainer`.

Ещё не реализовано: Telegram Login, личные токены, расписание, дедлайны,
уведомления, push, виджет, Room-кэш и удаление аккаунта. Не выдавать эти
пункты за готовые.

## Обязательные правила

1. **Секреты не попадают в Git.** Токены бота, EIOS-логины и пароли, cookie,
   `X-Telegram-Init-Data`, access/refresh токены, keystore и `local.properties`
   запрещены в исходниках, логах, тестах и issue.
2. **Два равноправных способа входа.** Официальный
   `Telegram Login for Android` SDK с проверкой ID token на Rust-сервере и
   вход по логину/паролю ЭИОС через серверный EIOS-флоу. Оба способа выдают
   собственные access/refresh токены. APK не доверяет локально
   декодированным данным Telegram token.
3. **Учебный профиль привязан к ЭИОС.** Один нормализованный логин ЭИОС дает
   один учебный профиль. Telegram это связанный способ входа и канал
   уведомлений, а не единственный ключ. Потеря Telegram не должна закрывать
   доступ: есть вход по ЭИОС и другие связанные Telegram.
4. **Несколько Telegram на один ЭИОС разрешены.** Они привязываются к одному
   учебному профилю через `telegram_links`. Один Telegram ведет только в один
   профиль. Не создавать копии данных ЭИОС на каждый Telegram и не выбирать
   владельца по совпадению ФИО. Legacy-дубли разбираются по плану в
   [APP_AUTH_DRAFT](https://github.com/meponqq/zifra42-api-docs/blob/main/docs/APP_AUTH_DRAFT.md).
5. **Никакого обхода оценивания.** Не добавлять автопрохождение тестов,
   автоматическую отправку ответов и админские кнопки «решить за другого».
   Сервер намеренно возвращает `graded_automation_retired`.
6. **Прод не трогать без отдельного разрешения владельца.** Коммит в публичный
   репозиторий не является разрешением на выкладку APK, смену DNS, выпуск
   в RuStore/Google Play или изменение сервера.
7. **Лицензия.** Код под `GPL-3.0-only`. Новые исходники и производные
   распространяются на тех же условиях. Шрифт Manrope только под OFL-1.1.
8. **Текст без длинных тире.** В README, AGENTS, UI-текстах и комментариях
   используем обычный дефис, двоеточие или скобки. Символы U+2014 и U+2013
   не добавляем.

## Стек и версии

Версии заданы в [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

| Компонент | Версия/решение |
|---|---|
| AGP | 9.5.3, встроенный Kotlin |
| Gradle wrapper | 9.6.0 |
| Kotlin и Compose compiler | 2.4.21 |
| Compose BOM | 2026.12.00 |
| Material 3 | 1.5.0, `MaterialExpressiveTheme`, `MotionScheme.expressive()` |
| Navigation 3 | 1.2.2 |
| Retrofit / OkHttp | 3.0.0 / 5.5.1 |
| Kotlinx Serialization | 1.13.0 |
| Coroutines | 1.11.0 |
| DataStore | 1.3.0 |
| Coil 3 | 3.7.0 |
| Компиляция | JDK 21, compileSdk 37, compileSdkMinor 2, targetSdk 37 |
| Минимум | minSdk 26, Android 8.0 |

Room и KSP лежат в каталоге как зарезервированные зависимости, но не подключены
к модулю. Подключать только вместе с реальным офлайн-кэшем, миграциями и
тестами. Не тащить Room «на будущее».

Node.js для Android-сборки не нужен.

## Карта файлов

### Точка входа и сборка

- `app/src/main/java/ru/zifra42/app/MainActivity.kt`: единственный Activity,
  edge-to-edge, запуск Compose через `setContent`.
- `ZifraApplication.kt`: живёт весь процесс, создаёт `AppContainer`.
- `AppContainer.kt`: ручная сборка зависимостей, OkHttp, Retrofit, JSON и
  SettingsStore. Здесь меняют base URL только в `BuildConfig`.
- `app/build.gradle.kts`: namespace, applicationId, SDK, подпись, зависимости.
- `gradle/libs.versions.toml`: единственный список версий, не дублировать их
  по модулям.
- `.github/workflows/android-ci.yml`: сборка debug APK, unit-тесты, lint,
  загрузка артефакта.

### Сеть

- `data/backend/ZifraApi.kt`: Retrofit-интерфейс, DTO `HealthResponse` и
  доменная модель `BackendHealth`.
- `data/backend/HomeRepository.kt`: единственное место, где сетевой ответ
  превращается в успех или `Result.failure`. `CancellationException` всегда
  пробрасывается, его нельзя превращать в ошибку UI.
- Будущие личные запросы получают access token из памяти и заголовок
  `Authorization: Bearer ...`. Не писать токен в логи и URL.

### Настройки

- `data/settings/SettingsStore.kt`: enum `ThemeMode`, DataStore Preferences,
  ключ `theme_mode`. Добавление новой настройки начинать с ключа и Flow.
- `SettingsScreen.kt`: переключатель темы и карточка «О приложении».

### UI

- `ui/ZifraApp.kt`: `Scaffold`, `NavigationBar`, `NavDisplay`, back stack и
  фабрики ViewModel. Навигационные ключи не должны содержать секреты.
- `ui/navigation/AppDestination.kt`: `@Serializable` объекты `HomeRoute` и
  `SettingsRoute`, реализуют `NavKey`.
- `ui/home/HomeViewModel.kt`: состояния `Idle/Loading/Online/Error` и вызов
  `checkHealth()`.
- `ui/home/HomeScreen.kt`: компоновка экрана «Сегодня», hero-блок, карточка
  связи и список возможностей. Не добавлять кнопки без обработчика.
- `ui/theme/Color.kt`: светлая, темная и AMOLED палитры.
- `ui/theme/Type.kt`: Manrope и типографика. Четыре статических файла
  `manrope_regular/medium/semibold/bold.ttf` лежат в `app/src/main/res/font`,
  лицензия в `third_party/manrope/OFL.txt`.
- `ui/theme/Theme.kt`: выбор палитры, `MaterialExpressiveTheme`, shapes и
  motion, настройка цвета системных баров.

## Правила кода

- Только Kotlin, Compose, Material 3 Expressive. JS-фреймворки и WebView в
  клиент не добавлять без отдельного решения.
- Архитектура: экран -> ViewModel -> Repository -> API/локальное хранилище.
  Бизнес-логику не писать в Composable.
- Состояние через `StateFlow` и `collectAsStateWithLifecycle`.
- Не смешивать ошибку сети и пустой результат: для них разные состояния UI.
- События запускать из `viewModelScope`, не из `LaunchedEffect` для бизнес-
  логики. `LaunchedEffect` нужен только для начальной загрузки/подписки.
- Новые строки интерфейса держать в `strings.xml`, если начинается локализация.
  Текущие строки альфы пока лежат в Kotlin и помечены комментариями.
- Не добавлять `.unwrap()`, `.expect()` и пустые `catch` в Android-коде.
- Публичные классы, функции и неочевидные решения сопровождать KDoc: что
  делает, какие ограничения, что нельзя менять без миграции.
- Не ослаблять тесты и не удалять проверки, чтобы получить зеленый CI.

## Сборка и проверки

Нужны JDK 17+ (CI и локально используется 21) и Android SDK с platform
`android-37.2`, build-tools 36.0.0. SDK можно установить без Android Studio.

PowerShell:

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
./gradlew.bat --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Перед PR нужны все три задачи. CI также запускает их. APK: 
`app/build/outputs/apk/debug/app-debug.apk`. Не коммитить `build/`, `.gradle/`
и `local.properties`.

Текущие проверки: 5 unit-тестов, lint без ошибок. Артефакт CI является
debug-сборкой, а не подписанным релизом.

## Ветка и коммиты

- Основная ветка `main`, она защищена. Нужны PR и успешный check `Build`.
- Работать в отдельной ветке `feat/...`, `fix/...`, `docs/...`. Не пушить
  секреты и не силой обновлять `main`.
- Коммиты небольшие: одна причина изменения. Примеры: `feat: add schedule
  repository`, `fix: preserve cancellation in health check`, `docs: explain
  auth ownership`.
- Dependabot создаёт PR автоматически. Обновления версий проверять CI и
  вручную: не сливать пачкой.

## Авторизация Android: что уже решено и что делать дальше

Решение и ограничения: [APP_AUTH_DRAFT](https://github.com/meponqq/zifra42-api-docs/blob/main/docs/APP_AUTH_DRAFT.md).

Планируемые потоки:

1. **Telegram Login.** `TelegramLogin.startLogin(context)` официального SDK.
   Приложение получает `idToken` и отправляет его на Rust-сервер по HTTPS.
   Сервер проверяет подпись, `iss`, `aud`, `exp`, `iat` и Telegram user id.
   У SDK нет `nonce`, поэтому используются одноразовость хэша токена и
   короткое окно выпуска.
2. **Вход по ЭИОС.** Логин и пароль уходят по HTTPS на
   `POST /api/app-auth/eios/login`. Rust проверяет их существующим EIOS-флоу
   с Turnstile и лимитами, находит учебный профиль и выдает токены. Пароль не
   сохраняется в Android и не пишется в логи.
3. Сервер выдает `device_id`, access token на 15 минут и refresh token на
   30 дней. Refresh ротируется, при повторном использовании отзывается все
   устройство.
4. Android хранит refresh в Keystore-шифровании. Access держим только в памяти.
   `allowBackup=false` и data extraction rules уже настроены.
5. Access передается как `Authorization: Bearer ...`. При 401 один refresh,
   затем экран входа.

Что мешает интеграции:

- SDK доступен через GitHub Packages и требует `read:packages`. Нужен токен
  как секрет CI, в код его не записывать.
- Нужна регистрация package `ru.zifra42.app`, SHA-256 upload-подписи и
  redirect URI в BotFather. Без этого `client_id` не будет.
- Нельзя скачивать APK из случайных источников как "готовый Telegram Login".

Когда доступы появятся:

- добавить зависимость SDK и `androidx.browser` при необходимости;
- добавить `singleTask` Activity для callback и проверять host перед
  `handleLoginResponse`;
- не логировать `idToken`, токены и Keystore-потоки;
- реализовать `AppAuthRepository`, интерсептор access и refresh;
- закрыть тестами: ошибка сети, 401, успешный вход, ротация, отзыв устройства.

Если один человек потерял Telegram, он входит по ЭИОС и при необходимости
привязывает новый Telegram из уже открытого профиля. Если Telegram связан с
другим логином ЭИОС, сервер возвращает нейтральный `telegram_already_linked`.
Отвязать Telegram можно только из владельца профиля или после входа по ЭИОС.
Если потеряны и Telegram, и пароль ЭИОС, пользователь сначала
восстанавливает ЭИОС у колледжа.

## Дизайн и доступность

Ориентир описан в [docs/DESIGN_SYSTEM.md](docs/DESIGN_SYSTEM.md). Основные
правила: 4 dp сетка, 20 dp поля, радиусы Material shapes, Manrope, темы
light/dark/AMOLED, tap target минимум 48 dp, контраст AA. Уважать
reduced motion и системный масштаб шрифта.

## Ближайшие задачи

1. Завершить и проверить серверные `/api/app-auth/*` и выдать владельцу
   конкретный список доступов BotFather и GitHub Packages.
2. Подключить SDK, Keystore, `AppAuthRepository`, экран входа.
3. Добавить расписание и дедлайны через существующие API без обхода EIOS-гейта.
4. Настроить подпись upload-ключом, затем CI release workflow и закрытый тест
   Play/RuStore только после разрешения владельца.

Если сомневаешься, сначала прочитай [README](README.md), этот файл и
[ROADMAP](docs/ROADMAP.md). В публичный репозиторий не попадает ничего из
приватного `meponqq/zifra42bot`, кроме разрешённого контракта.
