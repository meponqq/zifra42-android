# Архитектура Android-клиента

## Границы

Клиент публичный, сервер закрытый. В APK попадают только публичный base URL,
форматы запросов и клиентская логика. Токены, проверка прав, лимиты и
критическая бизнес-логика остаются на Rust-сервере.

Текущая авторизация Mini App завязана на Telegram `initData`. Отдельное
Android-приложение его не получает. Выбран гибридный вход:

- официальный `Telegram Login for Android` SDK, затем сервер проверяет
  Telegram ID token по JWKS и claims;
- логин/пароль ЭИОС через серверный EIOS-флоу, если Telegram потерян или
  не используется.

Учебный профиль Zifra привязан к логину ЭИОС. Telegram-аккаунты связаны с
профилем через `telegram_links`, поэтому несколько Telegram могут вести в
один профиль. Оба способа выдают собственный access и ротируемый refresh.
Детали: [APP_AUTH_DRAFT](https://github.com/meponqq/zifra42-api-docs/blob/main/docs/APP_AUTH_DRAFT.md).
Токены нельзя класть в исходники или хранить в обычных `SharedPreferences`;
refresh хранится зашифрованным через Android Keystore.

## Слои

```
MainActivity
  └─ ZifraApp (Compose, Navigation 3, темы)
       └─ ViewModel (StateFlow)
            └─ Repository
                 └─ ZifraApi (Retrofit) / SettingsStore (DataStore)
                      └─ HTTPS API / локальные настройки
```

- `AppContainer` - единственная точка сборки зависимостей. Hilt в стартовый
  каркас не добавлялся осознанно: для двух зависимостей он лишний.
- `data/backend` - Retrofit-интерфейс, DTO и репозиторий. DTO не отдаются
  в UI: ViewModel получает доменные модели.
- `data/settings` - `SettingsStore` на DataStore Preferences.
- `ui/theme` - светлая, тёмная и AMOLED-палитры, Manrope, формы и motion.
- `ui/home`, `ui/settings` - экраны и их ViewModel.
- `ui/navigation` - маршруты Navigation 3. Компоненты навигации создаются в
  `ZifraApp`, чтобы не протекать в feature-пакеты.

## Правила для следующих итераций

1. Один экран = один ViewModel, один Repository для источника данных.
2. Сетевые ошибки не превращаются в пустые данные: «нет сети» и «пусто» -
   разные состояния.
3. Не логировать `X-Telegram-Init-Data`, токены, cookie, пароли, номера
   зачёток и тела приватных ответов.
4. Room подключать только когда появится офлайн-кэш с понятным контрактом
   миграций. Не тащить его «на всякий случай».
5. Дизайн-токены менять в `ui/theme`, а не локальными цветами по экранам.
6. Каждая новая функция закрывается unit-тестом логики и сборочным CI.

## Текущий поток данных

`HomeScreen` вызывает `HomeViewModel.checkHealth()`. ViewModel просит
`HomeRepository` выполнить `GET https://zifra42.dpdns.org/api/health`.
Ответ `{"status":"ok","engine":"rust_axum_v1","time":"..."}` превращается в
`HealthUiState.Online`. При ошибке показывается отдельное состояние с
повтором, а не выдуманные данные.

## Следующий технический шаг

Согласовать регистрацию Android-приложения в BotFather и серверные пути
`/api/app-auth/*`: Telegram verify, EIOS login, привязка Telegram, устройство,
ротируемый access/refresh, revoke, журнал устройств, rate limit и удаление
аккаунта. До этого реальные пользовательские данные из ЭИОС в нативный клиент
не подключаются.
