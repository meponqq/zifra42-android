# Архитектура Android-клиента

## Границы

Клиент публичный, сервер закрытый. В APK попадают только публичный base URL,
форматы запросов и клиентская логика. Токены, проверка прав, лимиты и
критическая бизнес-логика остаются на Rust-сервере.

Текущая авторизация Mini App завязана на Telegram `initData`. Отдельное
Android-приложение его не получает. Выбранный дизайн: официальный
`Telegram Login for Android` SDK → backend проверяет Telegram ID token по
JWKS/claims → выдаёт собственные короткоживущий access и ротируемый refresh.
ЭИОС не является способом входа: после Telegram-аутентификации сервер находит
профиль по Telegram user id и уже существующую привязку ЭИОС. Детали и
контракт: [APP_AUTH_DRAFT](https://github.com/meponqq/zifra42-api-docs/blob/main/docs/APP_AUTH_DRAFT.md).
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

- `AppContainer` — единственная точка сборки зависимостей. Hilt в стартовый
  каркас не добавлялся осознанно: для двух зависимостей он лишний.
- `data/backend` — Retrofit-интерфейс, DTO и репозиторий. DTO не отдаются
  в UI: ViewModel получает доменные модели.
- `data/settings` — `SettingsStore` на DataStore Preferences.
- `ui/theme` — светлая, тёмная и AMOLED-палитры, Manrope, формы и motion.
- `ui/home`, `ui/settings` — экраны и их ViewModel.
- `ui/navigation` — маршруты Navigation 3. Компоненты навигации создаются в
  `ZifraApp`, чтобы не протекать в feature-пакеты.

## Правила для следующих итераций

1. Один экран = один ViewModel, один Repository для источника данных.
2. Сетевые ошибки не превращаются в пустые данные: «нет сети» и «пусто» —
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

Согласовать регистрацию Android-приложения в BotFather и серверные OIDC-пути
`/api/app-auth/*` (проверка ID token, устройство, ротируемый access/refresh,
revoke, журнал устройств, rate limit, удаление аккаунта). До этого реальные
пользовательские данные из ЭИОС в нативный клиент не подключаются.
