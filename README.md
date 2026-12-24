<div align="center">

<img src="docs/media/hero-banner.png" width="100%" alt="Цифра 42 (Zifra 42 Android) — Graphite, 3D, Adaptive Widgets, Android 16 Live Updates" />

<br />

[![Release](https://img.shields.io/github/v/release/meponqq/zifra42-android?style=for-the-badge&color=18181B)](https://github.com/meponqq/zifra42-android/releases)
[![Android CI](https://img.shields.io/github/actions/workflow/status/meponqq/zifra42-android/android-ci.yml?branch=main&label=CI&style=for-the-badge)](https://github.com/meponqq/zifra42-android/actions/workflows/android-ci.yml)
[![CodeQL](https://img.shields.io/github/actions/workflow/status/meponqq/zifra42-android/codeql.yml?branch=main&label=CodeQL&style=for-the-badge)](https://github.com/meponqq/zifra42-android/actions/workflows/codeql.yml)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](gradle/libs.versions.toml)
[![Min SDK](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](app/build.gradle.kts)
[![License](https://img.shields.io/badge/Client-GPL--3.0--only-blue?style=for-the-badge)](LICENSE)

[**Скачать v0.11.0**](https://github.com/meponqq/zifra42-android/releases/latest) · [**Видео 1080p60 MP4**](https://github.com/meponqq/zifra42-android/releases/download/v0.11.0/zifra42-promo-1080p60.mp4) · [**Презентация**](docs/presentation/index.html) · [Условия API](API_TERMS_OF_SERVICE.md) · [Конфиденциальность](PRIVACY.md) · [Как помочь](CONTRIBUTING.md) · [API Docs](https://github.com/meponqq/zifra42-api-docs)

</div>

---

## В действии

<p align="center">
  <a href="https://github.com/meponqq/zifra42-android/releases/download/v0.11.0/zifra42-promo-1080p60.mp4">
    <img src="docs/media/zifra42-showcase.gif" width="860" alt="Цифра 42 v0.11.0 — 3D-онбординг, Graphite UI, адаптивные виджеты и Android 16 Live Updates" />
  </a>
</p>

<p align="center">
  <sub><a href="https://github.com/meponqq/zifra42-android/releases/download/v0.11.0/zifra42-promo-1080p60.mp4">Смотреть полную версию со звуком (1080p60 MP4)</a> · <a href="docs/presentation/index.html">Интерактивная презентация</a></sub>
</p>

---

## Как выглядит

<table align="center">
  <tr>
    <th align="center">3D-онбординг</th>
    <th align="center">Главная (Graphite)</th>
    <th align="center">Расписание звонков</th>
    <th align="center">ЭИОС и аналитика</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/onboarding-intro.png" width="210" alt="3D-онбординг Цифра 42" /></td>
    <td align="center"><img src="docs/screenshots/home-dark.png" width="210" alt="Главная Graphite без стрелок дней" /></td>
    <td align="center"><img src="docs/screenshots/bells-sheet.png" width="210" alt="Расписание звонков" /></td>
    <td align="center"><img src="docs/screenshots/eios-dark.png" width="210" alt="ЭИОС оценки и посещаемость" /></td>
  </tr>
  <tr>
    <th align="center">Уведомления и Graphite UI</th>
    <th align="center">Профиль</th>
    <th align="center">О приложении (BuildIdentity)</th>
    <th align="center">Просмотрщик PDF</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/settings-notifications.png" width="210" alt="Настройки уведомлений и переключатели 44x26" /></td>
    <td align="center"><img src="docs/screenshots/profile-dark.png" width="210" alt="Профиль и настройки" /></td>
    <td align="center"><img src="docs/screenshots/profile-about.png" width="210" alt="О приложении и метаданные сборки" /></td>
    <td align="center"><img src="docs/screenshots/material-viewer-page1.png" width="210" alt="Просмотрщик PDF" /></td>
  </tr>
</table>

<h3 align="center">Новое в v0.11.0: Обновлённые виджеты Graphite и чистая главная</h3>

<table align="center">
  <tr>
    <th align="center">4 адаптивных виджета Graphite (4×1 · 4×2 · 4×3 · 2×2)</th>
    <th align="center">Android 16 ProgressStyle Live Update (API 36)</th>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/widgets-graphite.png" width="380" alt="Адаптивные виджеты Graphite 4 размеров" /></td>
    <td align="center"><img src="docs/screenshots/live-update.png" width="380" alt="Android 16 ProgressStyle Live Update уведомление" /></td>
  </tr>
</table>

<p align="center">
  Другие снимки:
  <a href="docs/screenshots/onboarding-group.png">Звонки в 3D</a> ·
  <a href="docs/screenshots/onboarding-eios.png">ЭИОС в 3D</a> ·
  <a href="docs/screenshots/onboarding-appearance.png">Палитры в 3D</a> ·
  <a href="docs/screenshots/auth-screen.png">Экран входа</a> ·
  <a href="docs/screenshots/reminder-notification.png">Напоминание</a> ·
  <a href="docs/screenshots/tour-spotlight.png">Экскурсия</a>
</p>

## Основные возможности

- **Дизайн-система Graphite:** строгий монохром (`#F2F2F5` / `#18181B`), 6 палитр, 4 темы (`DARK`, `LIGHT`, `AMOLED`, `SYSTEM`), статические TTF `Onest` / `Manrope` / `Inter` / `Montserrat`, переработанные переключатели `44×26 dp` с плавным перетаскиванием, адаптивные экраны (телефон и планшет `>= 840dp`).
- **3D-онбординг на Filament:** 4 интерактивных шага (`cockpit.glb`, Apache-2.0), поворот корпуса, обзор 360°, синхронные звонки и энергосберегающий режим (`ZifraMotionPolicy`).
- **Расписание и единый кэш Room (`v0.11.0`):** день и неделя, свайпы без лишних стрелок, лаконичный `ScheduleLiveHeroCard` и однострочный индикатор замен без дублирования названий и времени, выровненная 6-парная матрица в `BellsSheet`, расшифровка корпусов/кабинетов (`1418` -> 1 корпус, 4 этаж, 18 каб.), общий `ScheduleCache.freshestDay()` для приложения и виджета, поиск, заметки, экспорт `.ics` и импорт в календарь Android.
- **Адаптивные виджеты Graphite (`v0.11.0`):** 4 многослойных макета (`4×1`, `4×2`, `4×3`, `2×2`) с акцентной полосой, живым индикатором прогресса текущей пары, статус-бейджем, круглой кнопкой обновления, отдельной поверхностью для списка пар и контрастными пилюлями аудиторий, `WidgetRefreshWorker` с соблюдением `retry_after`.
- **Android 16 Live Updates & App-First доставка (`v0.10.0`):** promoted ongoing уведомление с чистой адаптивной шкалой Graphite `ProgressStyle` (подстраивается под светлую и тёмную тему Android 16, живой хронометр и компактный статус-чип), data-only FCM строго в `official` flavor (`community`/`dev` полностью без Google-зависимостей), прямой SSE-канал (`<1 сек`) как FOSS-fallback, скрываемые чипы дней сводок, утренние (`07:40`) и воскресные (`18:00`) дайджесты.
- **ЭИОС и аналитика:** мгновенное открытие из кэша и поэтапная дозагрузка вкладок, графики на Jetpack Compose `Canvas` (средний балл по предметам, динамика оценок, распределение `5/4/3/2`), поиск/сортировка, калькулятор «до 4,50», каталог преподавателей и студентов с запуском диалога прямо из карточки предмета, задания с multipart-загрузкой файлов (до 5 файлов / 20 МБ), онлайн-курсы и встроенный просмотрщик PDF.
- **Безопасность и релизы (`v0.10.0`):** ленивый `AppContainer` + `prewarmAsync()`, ART `baseline-prof.txt` + `R8 Full Mode`, Android Keystore AES-256-GCM для refresh-токена, короткоживущий access JWT (2ч) только в памяти, `BiometricGate` (`CryptoObject`), `FLAG_SECURE`, `ConnectionSpec.MODERN_TLS`, строгий `release.yml` без fallback на debug APK, обязательная проверка `apksigner` и SLSA Build Provenance.

## Стек

| Слой | Технология |
|---|---|
| Язык и UI | Kotlin `2.4.21`, Jetpack Compose, Material 3 Expressive |
| Навигация | Navigation 3 (`ZifraBottomNavigation` / `ZifraNavigationRail`) |
| Архитектура | MVVM + Repository + UDF, `StateFlow`, Coroutines, ручной `AppContainer` |
| Сеть и кэш | Retrofit 3, OkHttp 5, `kotlinx.serialization`, Room `2.8.5` (TTL 30 дней) |
| Виджеты и пуши | RemoteViews (`4×1/4×2/4×3/2×2`), WorkManager, Android 16 `ProgressStyle`, FCM / SSE |
| Хранилища и защита | DataStore Preferences, Android Keystore AES-256-GCM, BiometricPrompt |
| 3D и медиа | Google Filament `1.82.0` (`cockpit.glb`), `PdfRenderer` + `LruCache(5)` |
| Релизы и CI | GitHub Actions (`Android CI`, `Dependency Review`, `CodeQL`, `Release` + `apksigner` + SLSA) |

## Licensing & Architecture

Проект использует гибридную модель: **Open Source Client + Proprietary Backend + Community Contributions**.

1. **Открытый клиент (`GPL-3.0-only`):** исходный код этого Android-приложения (и публичный OpenAPI-контракт [`meponqq/zifra42-api-docs`](https://github.com/meponqq/zifra42-api-docs)) распространяется под чистой лицензией **GNU General Public License v3.0 only** ([`LICENSE`](LICENSE)). Права на изучение, модификацию, сборку и законные форки клиента не ограничиваются.
2. **Закрытый backend (Proprietary):** серверная часть, Telegram-бот, серверная интеграция и инфраструктура являются отдельными независимыми закрытыми компонентами. Лицензия **GPL-3.0-only** на мобильный клиент **не** распространяется на backend.
3. **Разделение прав на код и доступ к серверу:** лицензия мобильного приложения **не** предоставляет автоматически доступ к размещенной серверной инфраструктуре разработчика (`https://zifra42.dpdns.org`).
4. **Условия использования API:** доступ к размещенному API, лимиты частоты и порядок согласования сторонних интеграций регулируются отдельным документом [`API_TERMS_OF_SERVICE.md`](API_TERMS_OF_SERVICE.md). Правила обработки данных описаны в [`PRIVACY.md`](PRIVACY.md).
5. **Неофициальный статус:** Zifra 42 является независимым неофициальным клиентом и не аффилирован с администрацией колледжа или оператором ЭИОС.

### Совместимость сторонних лицензий

Все основные библиотеки клиента (AndroidX, Jetpack Compose, Kotlin/Coroutines/Serialization, Retrofit, OkHttp, Coil, Google Filament `1.82.0`) распространяются под **Apache-2.0**, шрифты (`third_party/`) под **OFL-1.1**, JUnit под **EPL-1.0** - совместимо с распространением клиента под **GPL-3.0-only**.

## Локальная сборка и тесты (без закрытого backend)

Для обычной разработки доступ к production backend и реальным данным студентов **не нужен**. Поддерживаются flavor-варианты `official`, `community` и `dev` с раздельной установкой рядом друг с другом. Подробнее: [`BUILDING.md`](BUILDING.md), [`FORKING.md`](FORKING.md) и [`docs/DEVELOPMENT_API.md`](docs/DEVELOPMENT_API.md).

```powershell
Copy-Item .env.example .env
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat --no-daemon --max-workers=2 :app:assembleCommunityDebug :app:testOfficialDebugUnitTest :app:lintOfficialDebug
```

Локально проверено для `v0.11.0`: **146/146 JVM-тестов** (`29` suites), `lintOfficialDebug`: **`0 errors`**, **`0 code warnings`**, `FIREBASE_LEAK_COMMUNITY=0`, гигиена `DASH_HITS=0`, `HARDCODED_HITS=0`.

### Проверка подписанного APK

```powershell
Get-FileHash .\zifra42-v0.11.0-arm64-v8a.apk -Algorithm SHA256
```

Сравните значение с файлом `SHA256SUMS.txt` из соответствующего [GitHub Release](https://github.com/meponqq/zifra42-android/releases).

## Сообщество и документация

- [`docs/presentation/index.html`](docs/presentation/index.html) - интерактивная веб-презентация (9 слайдов в стиле Graphite, клавиатурная навигация и свайпы).
- [`docs/WIDGET.md`](docs/WIDGET.md) - архитектура адаптивных виджетов и правила кэширования.
- [`BUILDING.md`](BUILDING.md) - самостоятельная сборка, flavor-варианты (`official` / `community` / `dev`), кастомная подпись и 12 полей метаданных сборки.
- [`FORKING.md`](FORKING.md) - создание форков, смена `applicationId` / имени / иконки, атрибуция и правила API.
- [`NOTICE`](NOTICE) - уведомление об авторстве (GPL-3.0 Section 7(b)).
- [`CONTRIBUTING.md`](CONTRIBUTING.md) - как сделать fork, запускать Demo Mode, DCO 1.1 (`git commit -s`), Conventional Commits и правила использования AI.
- [`GOVERNANCE.md`](GOVERNANCE.md) - роли, принятие изменений, контроль релизов и бренда.
- [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md) - нормы общения (Contributor Covenant 2.1).
- [`SECURITY.md`](SECURITY.md) - приватный канал для сообщений об уязвимостях.
- [`API_TERMS_OF_SERVICE.md`](API_TERMS_OF_SERVICE.md) и [`PRIVACY.md`](PRIVACY.md) - условия hosted API и конфиденциальность.
- [`ROADMAP.md`](ROADMAP.md) - выполненные этапы и направления развития.
- [`docs/DEVELOPMENT_API.md`](docs/DEVELOPMENT_API.md), [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md), [`docs/DESIGN.md`](docs/DESIGN.md), [`docs/DECISIONS.md`](docs/DECISIONS.md), [`docs/RELEASE.md`](docs/RELEASE.md).

## Лицензия

Клиент распространяется под **GPL-3.0-only** ([`LICENSE`](LICENSE)). Google Filament `1.82.0` - Apache-2.0. Шрифты - OFL-1.1 (`third_party/fonts/`, `third_party/manrope/`).
