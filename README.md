# Zifra 42 — Android

Нативный Android-клиент Zifra 42. Публичный репозиторий содержит только клиент;
серверная часть и инфраструктура остаются закрытыми в `meponqq/zifra42bot`.

Статус: **каркас `0.1.0-alpha.1`**, не публичный релиз. В приложении пока есть
только рабочий каркас: темы, навигация, сохранение выбранной темы и проверка
`GET /api/health`. Экраны расписания, дедлайнов и авторизация будут отдельными
итерациями.

## Стек

| Слой | Технология |
|---|---|
| Язык | Kotlin, JDK 17+ для сборки |
| UI | Jetpack Compose + Material 3 Expressive |
| Анимации | Compose Animation, `MotionScheme.expressive()` |
| Архитектура | MVVM + Repository, ручной DI через `AppContainer` |
| Навигация | Navigation 3 |
| HTTP | Retrofit + OkHttp |
| JSON | Kotlinx Serialization |
| Асинхронность | Coroutines + StateFlow |
| Настройки | DataStore Preferences |
| Загрузка изображений | Coil 3 (подключён в каталоге зависимостей) |
| Сборка | Gradle Kotlin DSL, version catalog |
| CI | GitHub Actions |
| Backend | Закрытый Rust-сервис Zifra 42; Node.js не требуется |

Room и KSP зарезервированы в version catalog, но пока не подключены к модулю:
локальный кэш появится только вместе с реальным сценарием офлайна.

## Быстрый старт

Требования: JDK 17+ (CI использует 21), Android SDK с API 37.2 и build-tools
36.0.0. Android Studio можно не устанавливать.

```powershell
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

APK после debug-сборки: `app/build/outputs/apk/debug/app-debug.apk`.

Локальный `local.properties` и любые ключи подписи в Git не добавляются.

## Документация

- [Архитектура](docs/ARCHITECTURE.md)
- [Дизайн-система](docs/DESIGN_SYSTEM.md)
- [Карта репозиториев](docs/REPOSITORIES.md)
- [План разработки](docs/ROADMAP.md)
- [Релиз и подпись](docs/RELEASE.md)
- [Участие в разработке](CONTRIBUTING.md)
- [Безопасность](SECURITY.md)

## Лицензия

Лицензия ещё не выбрана владельцем. До отдельного решения исходники открыты
для просмотра, но это не даёт права на переиспользование. Варианты для
решения: GPL-3.0 или MIT. Шрифт Manrope распространяется по OFL-1.1 —
см. `third_party/manrope/OFL.txt`.
