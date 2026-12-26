# Zifra 42 Graphite Product Showcase

Инструкция по локальной сборке, съёмке экранов Demo Mode и каталог готовых
визуальных материалов (баннеры, постеры, превью).

## 1. Сборка и проверки Android

```powershell
.\gradlew.bat --no-daemon --max-workers=2 :app:assembleOfficialDebug :app:assembleOfficialDebugAndroidTest :app:assembleCommunityDebug :app:testOfficialDebugUnitTest :app:lintOfficialDebug
```

## 2. Съёмка реальных экранов и виджетов (Demo Mode)

Все снимки используют исключительно синтетические данные `DemoData` под
`BuildConfig.DEBUG` без реальных аккаунтов, токенов и данных студентов.

```powershell
adb -s <serial> shell cmd uimode night yes
adb -s <serial> install -r -t app\build\outputs\apk\official\debug\app-official-debug.apk
adb -s <serial> install -r -t app\build\outputs\apk\androidTest\official\debug\app-official-debug-androidTest.apk

# Виджеты (4 размера + 7 состояний + fontScale 1.3f)
adb -s <serial> shell am instrument -w -e class ru.zifra42.app.feature.widget.WidgetRenderTest ru.zifra42.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s <serial> shell am instrument -w -e class ru.zifra42.app.feature.widget.WidgetHostTest ru.zifra42.app.test/androidx.test.runner.AndroidJUnitRunner

# Android 16 ProgressStyle Live Update
adb -s <serial> shell am instrument -w -e class ru.zifra42.app.feature.widget.LessonNotificationTest ru.zifra42.app.test/androidx.test.runner.AndroidJUnitRunner

# Реальные экраны (Главная, Неделя, Звонки, ЭИОС, Аналитика, PDF, Темы, Профиль)
adb -s <serial> shell am instrument -w -e class ru.zifra42.app.ShowcaseCaptureTest ru.zifra42.app.test/androidx.test.runner.AndroidJUnitRunner
```

Бинарная выгрузка PNG из `files/` выполняется через `adb exec-out run-as ru.zifra42.app cat files/<name>.png`.

## 3. Каталог артефактов

| Файл | Формат | Назначение |
|---|---|---|
| `docs/media/zifra42-showcase.gif` | `860px`, `10 fps`, `< 5 MB` | Превью-демо для README |
| `docs/media/hero-banner.png` | `1600x540` | Hero-баннер README |
| `docs/media/social-preview.png` | `1280x640` | GitHub Social Preview |
| `docs/media/posters/poster-widgets.png` | `1600x900` | Постер сравнения 4 виджетов и 7 состояний |
| `docs/media/posters/poster-*.png` | `1600x900` | Постеры экранов (`onboarding`, `schedule`, `live-updates`, `eios`) |
| `docs/screenshots/*.png` | Native PNG | Исходные снимки Demo Mode |
| `docs/presentation/index.html` | Static HTML | Интерактивная веб-презентация |

## 4. Лицензии ассетов

| Ассет | Лицензия | Источник |
|---|---|---|
| Исходный код Android-клиента | `GPL-3.0-only` | `LICENSE` |
| `app/src/main/assets/intro/cockpit.glb` и Google Filament `1.82.0` | `Apache-2.0` | Проект / Filament |
| Шрифты `Onest`, `Inter`, `Manrope`, `Montserrat` | `OFL-1.1` | `third_party/fonts/` |
| Демо-расписание и PDF (`demo/lecture_04.pdf`) | `GPL-3.0-only` | Синтетические данные проекта |
| Аудиодорожка промо-роликов | Оригинальная композиция проекта | `docs/media/` |
