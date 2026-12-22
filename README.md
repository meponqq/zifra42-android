# Zifra 42 - Android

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

## Как выглядит сейчас

Снимки сделаны с debug APK на эмуляторе Android 35 (1080x2400):

| Светлая тема | AMOLED |
|---|---|
| ![Главный экран, светлая тема](docs/screenshots/home-light.png) | ![Главный экран, AMOLED](docs/screenshots/home-amoled.png) |

Экран настроек: [settings-light.png](docs/screenshots/settings-light.png).
Это состояние каркаса `0.1.0-alpha.1`, а не финальный дизайн расписания.

## Документация

- [Архитектура](docs/ARCHITECTURE.md)
- [Дизайн-система](docs/DESIGN_SYSTEM.md)
- [Карта репозиториев](docs/REPOSITORIES.md)
- [План разработки](docs/ROADMAP.md)
- [Релиз и подпись](docs/RELEASE.md)
- [Участие в разработке](CONTRIBUTING.md)
- [Безопасность](SECURITY.md)

## Лицензия

Код клиента распространяется под **GNU General Public License v3.0 only**
(`GPL-3.0-only`). Полный текст: [LICENSE](LICENSE).

Это copyleft: можно использовать, изучать, менять и распространять код, но
любая распространяемая производная должна оставаться под GPL-3.0-only и
сопровождаться исходниками. Закрытые производные без разрешения правообладателя
не допускаются. Это не техническая защита от копирования, а юридическая.

Шрифт Manrope распространяется по SIL OFL 1.1, см.
`third_party/manrope/OFL.txt`.
