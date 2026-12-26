<div align="center">

<img src="docs/media/hero-banner.png" width="100%" alt="Цифра 42 (Zifra 42 Android) - Graphite, 3D, Adaptive Widgets, Android 16 Live Updates" />

<br />

<p>
  <a href="https://github.com/meponqq/zifra42-android/releases">
    <img src="https://img.shields.io/badge/Скачать_APK-Последний_релиз-F4F4F5?style=for-the-badge&logo=android&logoColor=09090B" alt="Скачать APK" />
  </a>
  <a href="https://github.com/meponqq/zifra42-android/releases">
    <img src="https://img.shields.io/github/downloads/meponqq/zifra42-android/total?style=for-the-badge&color=18181B&label=СКАЧАНО&logo=download" alt="Количество скачиваний" />
  </a>
  <a href="https://github.com/meponqq/zifra42-android/releases">
    <img src="https://img.shields.io/github/v/release/meponqq/zifra42-android?include_prereleases&style=for-the-badge&color=18181B&label=ВЕРСИЯ" alt="Последняя версия" />
  </a>
  <a href="https://github.com/meponqq/zifra42-android/stargazers">
    <img src="https://img.shields.io/github/stars/meponqq/zifra42-android?style=for-the-badge&color=18181B&label=STARS" alt="Звёзды на GitHub" />
  </a>
</p>

<p>
  <a href="https://github.com/meponqq/zifra42-android/actions/workflows/android-ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/meponqq/zifra42-android/android-ci.yml?branch=main&label=CI&style=flat-square" alt="Android CI" /></a>
  <a href="https://github.com/meponqq/zifra42-android/actions/workflows/codeql.yml"><img src="https://img.shields.io/github/actions/workflow/status/meponqq/zifra42-android/codeql.yml?branch=main&label=CodeQL&style=flat-square" alt="CodeQL" /></a>
  <a href="gradle/libs.versions.toml"><img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.4.21" /></a>
  <a href="app/build.gradle.kts"><img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0--only-18181B?style=flat-square" alt="GPL-3.0-only" /></a>
</p>

</div>

---

## В действии

<p align="center">
  <a href="docs/presentation/index.html">
    <img src="docs/media/zifra42-showcase.gif" width="860" alt="Цифра 42 - 3D-онбординг, расписание Graphite, адаптивные виджеты, Android 16 Live Updates и ЭИОС" />
  </a>
</p>

## Скачать

<div align="center">

[![Скачать APK](https://img.shields.io/badge/Скачать_APK-GitHub_Releases-F4F4F5?style=for-the-badge&logo=android&logoColor=09090B)](https://github.com/meponqq/zifra42-android/releases)
[![Downloads Total](https://img.shields.io/github/downloads/meponqq/zifra42-android/total?style=for-the-badge&color=27272A&label=%D0%92%D0%A1%D0%95%D0%93%D0%9E%20%D0%A1%D0%9A%D0%90%D0%A7%D0%98%D0%92%D0%90%D0%9D%D0%98%D0%99)](https://github.com/meponqq/zifra42-android/releases)
[![Latest Release](https://img.shields.io/github/v/release/meponqq/zifra42-android?include_prereleases&style=for-the-badge&color=27272A&label=%D0%90%D0%9A%D0%A2%D0%A3%D0%90%D0%9B%D0%AC%D0%9D%D0%AB%D0%99%20%D0%A0%D0%95%D0%9B%D0%98%D0%97)](https://github.com/meponqq/zifra42-android/releases)

</div>

| Сборка | Архитектура | Назначение |
|---|---|---|
| `zifra42-v*-arm64-v8a.apk` | `ARM64` | Рекомендуется для большинства современных Android-смартфонов (`Android 8.0+`) |
| `zifra42-v*-universal.apk` | `arm64 / armeabi-v7a / x86_64` | Универсальный APK для любых устройств и эмуляторов |

> Все официальные релизы подписаны релизным ключом репозитория (`apksigner`) и сопровождаются `SLSA Build Provenance` + таблицей SHA-256 контрольных сумм. Для iPhone и Telegram-бота работает облегчённый веб-режим расписания в Mini App.

---

## Как выглядит

<table align="center">
  <tr>
    <th align="center">3D-онбординг</th>
    <th align="center">Главная (День)</th>
    <th align="center">Неделя</th>
    <th align="center">Расписание звонков</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/onboarding-intro.png" width="210" alt="3D-онбординг Цифра 42" /></td>
    <td align="center"><img src="docs/screenshots/home-dark.png" width="210" alt="Главная Graphite" /></td>
    <td align="center"><img src="docs/screenshots/schedule-week-dark.png" width="210" alt="Недельное расписание" /></td>
    <td align="center"><img src="docs/screenshots/bells-sheet.png" width="210" alt="Расписание звонков" /></td>
  </tr>
  <tr>
    <th align="center">ЭИОС и оценки</th>
    <th align="center">Аналитика и динамика</th>
    <th align="center">Оформление</th>
    <th align="center">Уведомления</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/eios-dark.png" width="210" alt="ЭИОС оценки и посещаемость" /></td>
    <td align="center"><img src="docs/screenshots/eios-analytics-dark.png" width="210" alt="Аналитика и динамика оценок" /></td>
    <td align="center"><img src="docs/screenshots/profile-appearance.png" width="210" alt="Оформление и предпросмотр тем" /></td>
    <td align="center"><img src="docs/screenshots/settings-notifications.png" width="210" alt="Настройки уведомлений и предпросмотр" /></td>
  </tr>
</table>

<h3 align="center">Адаптивные виджеты Graphite и Android 16 Live Updates</h3>

<p align="center">
  <img src="docs/media/posters/poster-widgets.png" width="100%" alt="Четыре нативных виджета Graphite (4x1, 4x2, 4x3, 2x2)" />
</p>

<table align="center">
  <tr>
    <th align="center">Сводка виджетов (4x1 · 4x2 · 4x3 · 2x2)</th>
    <th align="center">Android 16 ProgressStyle Live Update</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/widgets-graphite.png" width="360" alt="Адаптивные виджеты Graphite 4 размеров" /></td>
    <td align="center"><img src="docs/screenshots/live-update.png" width="380" alt="Android 16 ProgressStyle Live Update уведомление" /></td>
  </tr>
</table>

<h3 align="center">Темы, палитры и обои</h3>

<table align="center">
  <tr>
    <th align="center">Graphite Dark</th>
    <th align="center">Graphite Light</th>
    <th align="center">AMOLED</th>
    <th align="center">Sage</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/home-dark.png" width="200" alt="Тема Graphite Dark" /></td>
    <td align="center"><img src="docs/screenshots/home-light.png" width="200" alt="Тема Graphite Light" /></td>
    <td align="center"><img src="docs/screenshots/home-amoled.png" width="200" alt="Тема AMOLED" /></td>
    <td align="center"><img src="docs/screenshots/home-sage.png" width="200" alt="Палитра Sage" /></td>
  </tr>
  <tr>
    <th align="center">Stone</th>
    <th align="center">Catppuccin</th>
    <th align="center">Rose Pine</th>
    <th align="center">Свои обои</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/home-stone.png" width="200" alt="Палитра Stone" /></td>
    <td align="center"><img src="docs/screenshots/home-catppuccin.png" width="200" alt="Палитра Catppuccin" /></td>
    <td align="center"><img src="docs/screenshots/home-rosepine.png" width="200" alt="Палитра Rose Pine" /></td>
    <td align="center"><img src="docs/screenshots/custom-bg-home.png" width="200" alt="Пользовательские обои на Главной" /></td>
  </tr>
</table>

<p align="center">
  Постеры разделов:
  <a href="docs/media/posters/poster-schedule.png">Расписание</a> ·
  <a href="docs/media/posters/poster-live-updates.png">Live Updates</a> ·
  <a href="docs/media/posters/poster-widgets.png">Виджеты</a> ·
  <a href="docs/media/posters/poster-themes.png">Темы и 3D</a> ·
  <a href="docs/media/posters/poster-eios.png">ЭИОС</a>
</p>

## Основные возможности

- **Дизайн-система Graphite:** строгий монохром (`#F2F2F5` / `#18181B`), 6 палитр (`Graphite`, `Stone`, `Sage`, `Терракота`, `Rose Pine`, `Catppuccin`) + Material You, 4 темы (`DARK`, `LIGHT`, `AMOLED`, `SYSTEM`), живые пользовательские фото/GIF-обои с извлечением акцента, статические TTF `Onest` / `Manrope` / `Inter` / `Montserrat`, переключатели `44x26 dp`, адаптивные экраны (телефон и планшет `>= 840dp`).
- **3D-онбординг на Filament:** 4 интерактивных шага (`cockpit.glb`, Apache-2.0), поворот корпуса, обзор 360°, синхронные звонки и энергосберегающий режим (`ZifraMotionPolicy`).
- **Расписание и единый кэш Room:** обновлённая «Главная» с GPU sliding-капсулой дня, статус-пилюлями, свайпами, объединённой карточкой подгрупп с общим прогресс-баром, правыми табличными бейджами кабинетов и компактной недельной матрицей без разрывов, выровненной сеткой в `BellsSheet`, расшифровкой корпусов/кабинетов (`1418` -> 1 корпус, 4 этаж, 18 каб.), общим `ScheduleCache.freshestDay()` для приложения и виджета, поиском, заметками и экспортом `.ics`.
- **Четыре нативных виджета Graphite (`widget_compact`, `widget_live`, `widget_day`, `widget_square`):** независимые макеты `4x1`, `4x2`, `4x3` и `2x2` на матовой поверхности `#111114` без вложенных карточек, рамок и декоративных бейджей. Приоритет: предмет, аудитория (`tnum`), точное время пары и полоса прогресса `3dp`. Покрыты 9 фаз (`WidgetPhase`), 5-минутное обновление прогресса активной пары без статичных отсчётов, приватный режим и `WidgetRefreshWorker` с учётом `Retry-After`.
- **Android 16 Live Updates & App-First доставка:** promoted ongoing уведомление с адаптивной монохромной шкалой Graphite `ProgressStyle`, живым хронометром и быстрым скрытием, data-only FCM строго в `official` flavor (`community`/`dev` без Google-зависимостей), прямой SSE-канал как FOSS-fallback, утренние (`07:40`) и воскресные (`18:00`) дайджесты.
- **ЭИОС, медиа-чаты, плеер и LRU-кэш:** мгновенное открытие из кэша, графики на Jetpack Compose `Canvas` (средний балл по предметам, динамика оценок, распределение `5/4/3/2`), поиск/сортировка, калькулятор «до 4,50», каталог преподавателей и студентов с инлайн-превью фото/GIF и видео в диалогах, встроенный `VideoView`-плеер с перемоткой/громкостью, bounded LRU-кэш медиа (Coil 28 МБ RAM / 64 МБ disk + 120 МБ файловый кэш, до 50 МБ на файл), отправка до 5 вложений (`<= 25 МБ`), задания с загрузкой файлов, онлайн-курсы и встроенный просмотрщик PDF.
- **P2P Device Tunnel и скрытый Turnstile:** фоновый foreground-туннель `DeviceTunnelService` + невидимый WebView-бридж Turnstile: личные запросы в ЭИОС и обновление расписания группы уходят через IP устройства пользователя, а Telegram-бот и Mini App (iOS/Web) работают в быстром schedule-only режиме без лишней нагрузки на сервер.
- **Безопасность и релизы:** ленивый `AppContainer`, ART `baseline-prof.txt` + `R8 Full Mode`, Android Keystore AES-256-GCM для refresh-токена, короткоживущий access JWT только в памяти, `BiometricGate` (`CryptoObject`), `FLAG_SECURE`, `ConnectionSpec.MODERN_TLS`, строгий `release.yml` с `apksigner` и SLSA Build Provenance.

## Стек

| Слой | Технология |
|---|---|
| Язык и UI | Kotlin `2.4.21`, Jetpack Compose, Material 3 Expressive |
| Навигация | Navigation 3 (`ZifraBottomNavigation` / `ZifraNavigationRail`) |
| Архитектура | MVVM + Repository + UDF, `StateFlow`, Coroutines, ручной `AppContainer` |
| Сеть и кэш | Retrofit 3, OkHttp 5, `kotlinx.serialization`, Room `2.8.5` (TTL 30 дней) |
| Виджеты и пуши | RemoteViews (`4x1/4x2/4x3/2x2`), WorkManager, Android 16 `ProgressStyle`, FCM / SSE |
| Хранилища и защита | DataStore Preferences, Android Keystore AES-256-GCM, BiometricPrompt |
| 3D и медиа | Google Filament `1.82.0` (`cockpit.glb`), `PdfRenderer` + `LruCache(5)` |
| Релизы и CI | GitHub Actions (`Android CI`, `Dependency Review`, `CodeQL`, `Release` + `apksigner` + SLSA) |

## Licensing & Architecture

Проект использует гибридную модель: **Open Source Client + Proprietary Backend + Community Contributions**.

1. **Открытый клиент (`GPL-3.0-only`):** исходный код этого Android-приложения (и публичный OpenAPI-контракт [`meponqq/zifra42-api-docs`](https://github.com/meponqq/zifra42-api-docs)) распространяется под лицензией **GNU General Public License v3.0 only** ([`LICENSE`](LICENSE)).
2. **Закрытый backend (Proprietary):** серверная часть, Telegram-бот, серверная интеграция и инфраструктура остаются отдельными независимыми закрытыми компонентами. Лицензия **GPL-3.0-only** на клиент **не** распространяется на backend.
3. **Разделение прав на код и доступ к серверу:** лицензия мобильного приложения **не** предоставляет автоматически доступ к размещённой серверной инфраструктуре (`https://zifra42.dpdns.org`).
4. **Условия использования API:** доступ к hosted API и порядок сторонних интеграций регулируются отдельным документом [`API_TERMS_OF_SERVICE.md`](API_TERMS_OF_SERVICE.md). Конфиденциальность: [`PRIVACY.md`](PRIVACY.md).
5. **Неофициальный статус:** Zifra 42 является независимым неофициальным клиентом и не аффилирован с администрацией колледжа или оператором ЭИОС.

### Совместимость сторонних лицензий

AndroidX, Jetpack Compose, Kotlin/Coroutines/Serialization, Retrofit, OkHttp, Coil и Google Filament `1.82.0` (`cockpit.glb`) распространяются под **Apache-2.0**, шрифты (`third_party/`) под **OFL-1.1**, JUnit под **EPL-1.0**.

## Локальная сборка и тесты (без закрытого backend)

Поддерживаются flavor-варианты `official`, `community` и `dev` с раздельной установкой рядом друг с другом. Подробнее: [`BUILDING.md`](BUILDING.md), [`FORKING.md`](FORKING.md), [`docs/DEVELOPMENT_API.md`](docs/DEVELOPMENT_API.md).

```powershell
Copy-Item .env.example .env
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat --no-daemon --max-workers=2 :app:assembleCommunityDebug :app:testOfficialDebugUnitTest :app:lintOfficialDebug
```

## Документация, сообщество и ссылки

- [**История изменений (CHANGELOG)**](CHANGELOG.md) - сводный список изменений релиза `v0.12.0` и прошлых сборок.
- [**Интерактивная презентация**](docs/presentation/index.html) - 9 слайдов Graphite, клавиатурная навигация и свайпы.
- [**Виджеты**](docs/WIDGET.md) - четыре нативных макета (`4x1`, `4x2`, `4x3`, `2x2`), фазы состояний и проверка.
- [**Обзор экранов и сборка Demo Mode**](docs/SHOWCASE.md) - воспроизводимая съёмка экранов на эмуляторе.
- [**API Docs**](https://github.com/meponqq/zifra42-api-docs) · [**Условия API**](API_TERMS_OF_SERVICE.md) · [**Конфиденциальность**](PRIVACY.md)
- [`BUILDING.md`](BUILDING.md) - самостоятельная сборка, flavor-варианты и кастомная подпись.
- [`FORKING.md`](FORKING.md) - создание форков, смена `applicationId` / имени / иконки и атрибуция.
- [`NOTICE`](NOTICE) - уведомление об авторстве (GPL-3.0 Section 7(b)).
- [`CONTRIBUTING.md`](CONTRIBUTING.md), [`GOVERNANCE.md`](GOVERNANCE.md), [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md), [`SECURITY.md`](SECURITY.md).
- [`ROADMAP.md`](ROADMAP.md), [`docs/DEVELOPMENT_API.md`](docs/DEVELOPMENT_API.md), [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md), [`docs/DESIGN.md`](docs/DESIGN.md), [`docs/DECISIONS.md`](docs/DECISIONS.md), [`docs/RELEASE.md`](docs/RELEASE.md).

## Лицензия

Клиент распространяется под **GPL-3.0-only** ([`LICENSE`](LICENSE)). Google Filament `1.82.0` (`cockpit.glb`) - Apache-2.0. Шрифты - OFL-1.1 (`third_party/fonts/`, `third_party/manrope/`).
