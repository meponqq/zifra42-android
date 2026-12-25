# Zifra 42 Graphite Product Showcase

Воспроизводимая инструкция для съёмки реальных экранов в Demo Mode и сборки
визуальных материалов (баннеры, постеры, контакт-листы, трейлеры 16:9 и 9:16).

## 1. Сборка и проверки Android

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat --no-daemon --max-workers=2 :app:assembleOfficialDebug :app:assembleOfficialDebugAndroidTest :app:assembleCommunityDebug :app:testOfficialDebugUnitTest :app:lintOfficialDebug
```

## 2. Съёмка реальных экранов и виджетов (Demo Mode)

Все снимки используют исключительно синтетические данные `DemoData` под
`BuildConfig.DEBUG` без реальных аккаунтов, токенов и данных студентов.

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$runner = "ru.zifra42.app.test/androidx.test.runner.AndroidJUnitRunner"
& $adb -s emulator-5556 shell cmd uimode night yes
& $adb -s emulator-5556 install -r -t app\build\outputs\apk\official\debug\app-official-debug.apk
& $adb -s emulator-5556 install -r -t app\build\outputs\apk\androidTest\official\debug\app-official-debug-androidTest.apk

# Виджеты (4 размера + 7 состояний + fontScale 1.3f)
& $adb -s emulator-5556 shell am instrument -w -e class ru.zifra42.app.feature.widget.WidgetRenderTest $runner
& $adb -s emulator-5556 shell am instrument -w -e class ru.zifra42.app.feature.widget.WidgetHostTest $runner

# Android 16 ProgressStyle Live Update
& $adb -s emulator-5556 shell am instrument -w -e class ru.zifra42.app.feature.widget.LessonNotificationTest $runner

# Реальные экраны (Главная, Неделя, Звонки, ЭИОС, Аналитика, PDF, Темы, Профиль)
& $adb -s emulator-5556 shell am instrument -w -e class ru.zifra42.app.ShowcaseCaptureTest $runner
```

Бинарная выгрузка PNG из `files/` выполняется через `adb exec-out run-as ru.zifra42.app cat files/<name>.png`.

## 3. Рендер трейлеров, постеров и превью

Рабочий каталог: `%LOCALAPPDATA%\Temp\opencode\zifra42-promo` (TypeScript, Remotion `4.0.549`,
Three.js `0.187.0`, `@remotion/three`, `@react-three/fiber`, FFmpeg).

```powershell
Set-Location "$env:LOCALAPPDATA\Temp\opencode\zifra42-promo"
npx tsc --noEmit
python make_audio.py

# Постеры и баннеры
npx remotion still src/index.tsx HeroBanner "d:\zifra42bot\android_app\docs\media\hero-banner.png" --gl=swiftshader
npx remotion still src/index.tsx SocialPreview "d:\zifra42bot\android_app\docs\media\social-preview.png" --gl=swiftshader
npx remotion still src/index.tsx WidgetPoster "d:\zifra42bot\android_app\docs\media\posters\poster-widgets.png" --gl=swiftshader
npx remotion still src/index.tsx PosterOnboarding "d:\zifra42bot\android_app\docs\media\posters\poster-onboarding.png" --gl=swiftshader
npx remotion still src/index.tsx PosterSchedule "d:\zifra42bot\android_app\docs\media\posters\poster-schedule.png" --gl=swiftshader
npx remotion still src/index.tsx PosterLiveUpdates "d:\zifra42bot\android_app\docs\media\posters\poster-live-updates.png" --gl=swiftshader
npx remotion still src/index.tsx PosterEios "d:\zifra42bot\android_app\docs\media\posters\poster-eios.png" --gl=swiftshader

# Трейлеры 42s @ 60 fps (RU по умолчанию; субтитры EN включаются через --props='{"subtitles":true}')
npx remotion render src/index.tsx Trailer42 out\zifra42-trailer-1080p60.mp4 --gl=swiftshader --concurrency=4
npx remotion render src/index.tsx TrailerVertical out\zifra42-trailer-vertical-1080x1920.mp4 --gl=swiftshader --concurrency=4
```

## 4. Каталог артефактов

| Файл | Формат | Назначение |
|---|---|---|
| `out/zifra42-trailer-1080p60.mp4` | `1920x1080`, `60 fps`, `42s`, H.264/AAC | Полный горизонтальный трейлер |
| `out/zifra42-trailer-vertical-1080x1920.mp4` | `1080x1920`, `60 fps`, `42s`, H.264/AAC | Вертикальный трейлер |
| `docs/media/zifra42-showcase.gif` | `720px`, `10 fps`, `< 5 MB` | Лёгкое превью для README |
| `docs/media/hero-banner.png` | `1600x540` | Hero-баннер README |
| `docs/media/social-preview.png` | `1280x640` | GitHub Social Preview |
| `docs/media/posters/poster-widgets.png` | `1600x900` | Постер сравнения 4 виджетов и 7 состояний |
| `docs/media/posters/poster-*.png` | `1600x900` | Постеры экранов (`onboarding`, `schedule`, `live-updates`, `eios`) |
| `docs/screenshots/*.png` | Native PNG | Исходные снимки Demo Mode |
| `docs/presentation/index.html` | Static HTML | Интерактивная презентация |

## 5. Лицензии ассетов

| Ассет | Лицензия | Источник |
|---|---|---|
| Исходный код Android-клиента | `GPL-3.0-only` | `LICENSE` |
| `app/src/main/assets/intro/cockpit.glb` и Google Filament `1.82.0` | `Apache-2.0` | Проект / Filament |
| Шрифты `Onest`, `Inter`, `Manrope`, `Montserrat` | `OFL-1.1` | `third_party/fonts/` |
| Демо-расписание и PDF (`demo/lecture_04.pdf`) | `GPL-3.0-only` | Синтетические данные проекта |
| Звуковая дорожка `soundtrack42.wav` | Собственная процедурная генерация | Локальный скрипт `make_audio.py` |
