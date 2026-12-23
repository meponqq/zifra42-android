# AGENTS.md: Android-клиент Zifra 42

Файл читают разработчики, AI-агенты и модели перед изменением проекта. Он
не привязан к конкретному ассистенту. Если локальная привычка противоречит
этому файлу, действует этот файл.

## Начни здесь

1. Прочитай [docs/HANDOFF.md](docs/HANDOFF.md) - краткий вход и приоритеты.
2. [docs/SESSION_STATE.md](docs/SESSION_STATE.md) - последние проверки и что
   сломано/не сделано.
3. [ROADMAP.md](ROADMAP.md) - полный план с чекбоксами.
4. [docs/DESIGN.md](docs/DESIGN.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).
5. [docs/FEATURE_PARITY.md](docs/FEATURE_PARITY.md),
   [docs/API_MAPPING.md](docs/API_MAPPING.md),
   [docs/DECISIONS.md](docs/DECISIONS.md),
   [docs/KNOWN_ISSUES.md](docs/KNOWN_ISSUES.md).
6. [docs/UI_REFERENCES.md](docs/UI_REFERENCES.md) и [docs/SKILLS.md](docs/SKILLS.md).
7. `git status --short` перед правками. Дерево уже содержит незакоммиченную
   переработку; не откатывай чужие/предыдущие изменения.

## Что это за проект

Публичный нативный Android-клиент Zifra 42. Закрытый Rust-бэкенд, бот и
админка остаются в приватном `meponqq/zifra42bot`. Публичный API:
`https://zifra42.dpdns.org/`. `shield` - имя сервера, не адрес.

Текущая версия в Gradle: `0.1.0-alpha.1` (`versionCode 1`). Это рабочий
прототип, не публичный релиз. Владелец 23.12.2026 отклонил мятный каркас с
`ZifraCore` и потребовал переосмыслить Android по старому Mini App и новому
ТЗ: Graphite, расписание сразу на главной, минимум декора, реальные данные.

### Что уже есть

- Graphite-дизайн-система: светлая/тёмная/AMOLED/системная темы, 6 палитр,
  Onest + три альтернативных шрифта, плотность, масштаб текста, анимации,
  haptic.
- Навигация: Главная / ЭИОС / Профиль, на телефоне нижняя панель со
  скользящим индикатором, при ширине >=600dp - `ZifraNavigationRail`.
  Только в `BuildConfig.DEBUG` добавляется «Галерея».
- Главная: расписание (день/неделя, группа/подгруппа, дата, календарь,
  карточки, прогресс, перемена, детали, share, copy). Demo-состояния всех
  основных экранов.
- Debug `UIGalleryScreen`: локально переключает темы/палитры/шрифт/масштаб/
  ширину, показывает компоненты, состояния, шторку.
- Профиль: теме/палитра/шрифт/плотность/размер/анимации/haptic, ссылки,
  сброс, debug demo.
- Onboarding: 4 шага (расписание, demo-группа, обзор ЭИОС/нативных функций,
  палитра), прогресс, «Назад»/«Пропустить»/«Начать», флаг в DataStore,
  повтор из профиля «Знакомство». Проверено на AVD.
- Напоминание о выбранной паре: detail sheet -> WorkManager 2.12.0, канал
  `zifra_lesson_reminders`, `POST_NOTIFICATIONS`, реально доставлено на AVD.
- Room 2.8.5 + KSP: `RoomScheduleCache` хранит день/неделю (TTL 30 дней);
  при сетевой/серверной ошибке показывает кэш с offline-флагом и временем.
- `feature/materials/MaterialViewer.kt`: полноэкранный просмотр PDF
  (`PdfRenderer`) и локальных изображений, pinch zoom/double tap/page nav,
  download в `Downloads/Zifra 42`, ShareSheet через FileProvider. В debug
  Gallery открывается demo-PDF `assets/demo/lecture_04.pdf`; реальные
  EIOS-вложения и remote URL пока не подключены.
- JVM unit-тесты: 63 в 15 suites (включая `PhoneRaycastTest`,
  `ZifraMotionPolicyTest`, `AppUpdaterTest` и `StressAndLeakGuardTest`);
  плюс 12 instrumented-тестов (2 Room DAO + 5 Compose UI расписания +
  3 Compose UI onboarding + 2 `AppStressInstrumentedTest`).
- Раунд 16 (цельная шторка 3D-экрана, виджет, shortcuts, заметки, автообновление
  SHA-256 и фоновая оптимизация):
  - `PhoneScreenCanvas.kt` + `InteractivePhoneStage.kt`: на шаге 2 убран
    перекрывающий плавающий блок выбора 3 пар, возвращена полная 6-дневная
    лента над цельной шторкой звонков/деталей (включая синхронные с
    `CollegeTime` интервалы `15:10-16:25` и `16:35-17:50`), добавлены
    векторные иконки вместо заглушек, глубокий OLED-контраст
    (`baseColorFactor(0)`, `emissiveFactor(1.18)`), async preload
    `cockpit.glb` на `Dispatchers.IO` и `pause()`/`resume()` в
    `FilamentCockpitRenderer`.
  - Энергоэффективность и нулевые утечки: `repeatOnLifecycle` для
    1s-таймера в `OnboardingScreen` (`RESUMED`), минутного тикера в
    `ScheduleScreen` и прогресс-бара в `ScheduleCards` (`STARTED`),
    перечитывание `ANIMATOR_DURATION_SCALE`/`isPowerSaveMode` на `ON_RESUME`.
  - Функции: реальный `BellsSheet` с живым статусом и 4-нотным звонком
    `AudioTrack`, личные заметки к парам (`LessonNotesStore`), свайпаемый
    `HorizontalPager`-календарь, `MaterialViewer` с `detectTransformGestures`
    и `ACTION_VIEW`, shimmer на `ZifraSkeleton`, выбор группы из профиля,
    сохранение прокрутки вкладок Navigation 3, Home Screen AppWidget
    (`ZifraScheduleWidgetProvider`, `updatePeriodMillis=1800000`),
    4 app shortcuts, `androidx.profileinstaller:1.4.1`, opt-in
    `-PreleaseAbiSplits=true`.
  - Автообновление (`core/update/AppUpdater.kt` + `UpdateBottomSheet` +
    `.github/workflows/release.yml`): проверка GitHub Releases, обязательная
    верификация SHA-256 (потоковый 64 KB хеш, немедленное удаление
    повреждённого файла), установка через `FileProvider` и release notes в
    формате кратких групп коммитов.
- Раунд 15 (Story-онбординг, нативные касания и адаптивная оптимизация
  анимаций): `ZifraMotionPolicy.kt` (`HIGH`/`BALANCED`/`LOW_POWER`,
  `ANIMATOR_DURATION_SCALE`, `PowerManager.isPowerSaveMode`, `isLowRamDevice`),
  `ZifraHaptics.kt` (`HapticFeedbackConstants`), lifecycle-safe
  `DeviceTiltSensor.kt` (`ON_PAUSE`/`ON_RESUME`), аналитический 3D-raycast
  `PhoneRaycast.kt`, пул из 3 прямых `ByteBuffer` и on-demand `Choreographer`
  в Filament, `rememberUpdatedState` + `snapshotFlow` + `drawWithCache` +
  `graphicsLayer` в `InteractivePhoneStage`/`OnboardingScreen`/`ScheduleScreen`/
  `ScheduleCards`/`ZifraComponents`/`EiosScreen`/`MaterialViewer`.
  Визуально проверены все 4 экрана онбординга; исправлен цвет свотча `Графит`
  (`preview.accent`).
- Раунд 12-14: реальный изометрический логотип `Ц42` в уведомлениях
  (`res/drawable-mdpi..xxxhdpi/ic_stat_zifra.png`) и адаптивной иконке
  (`ic_launcher_foreground.png`, `ic_launcher_monochrome.png`),
  Graphite-цвет `#18181B`, настоящие TrueType-шрифты `onest_*.ttf`
  (сконвертированы из WOFF2, `00 01 00 00`, 658 глифов), 3D-модель
  `assets/intro/cockpit.glb` на **Google Filament 1.82.0** (Apache-2.0)
  с живым `786x1572` Canvas-экраном (`PhoneScreenCanvas.kt`), нативные свайпы
  (`HorizontalPager` в onboarding/ЭИОС, direction-locked свайп с живым откликом
  и направленным `AnimatedContent` в расписании), `AuthScreen`/`AuthRepository`/
  `SecureSessionStore` (Telegram-бот deep-link + ЭИОС + AES-GCM Keystore),
  `BellsSheet`, 4 канала уведомлений с действием «Отложить на 5 мин»,
  `ScheduleChangeDetector`, `OngoingLessonNotifier`, live preview и
  мини-карточки палитр в профиле.

### Чего ещё НЕТ

Не считать готовым и не писать в UI как факт:

- серверный `app-auth`, Telegram Login SDK, вход ЭИОС, access/refresh,
  Keystore, устройства, logout/удаление аккаунта;
- реальные данные ЭИОС: оценки/задания/курсы/чат сейчас только DEMO-каркас;
- реальные сетевые ответы с сессией (Room-кэш уже подключён, но реальный
  офлайн-сценарий с токеном не проверен);
- серверные уведомления об изменениях/дедлайнах, повторяющиеся напоминания
  (сейчас есть одно напоминание на пару с интервалом 5/10/15/30 минут),
  Glance-виджеты;
- реальные EIOS-вложения и remote URL (локальный PDF просмотр, download,
  Share и «Открыть в другом приложении» уже есть);
- двухпанельный планшетный контент, импорт ICS в системный календарь (экспорт
  .ics уже есть), поиск, избранное, биометрия.

`AppContainer.sessionToken` пока `null`; release показывает состояние входа.
Это честный BLOCKED, а не забытая кнопка. Demo-данные доступны только в
debug и явно подписаны «демо».

## Обязательные правила

1. **Секреты не попадают в Git.** Токены бота/приложения, EIOS-логины и
   пароли, cookie, `X-Telegram-Init-Data`, refresh/access, keystore и
   `local.properties` запрещены в исходниках, логах, тестах и issue.
2. **Не подделывать Telegram initData.** Нативная авторизация - только
   официальный Telegram Login SDK + серверная проверка ID token, либо вход
   ЭИОС через серверный EIOS-флоу. APK не доверяет локально декодированному
   токену.
3. **Гибридная модель входа.** Учебный профиль привязан к нормализованному
   логину ЭИОС; Telegram - связанный способ входа/уведомлений. Несколько
   Telegram на один ЭИОС разрешены через `telegram_links`; один Telegram -
   один профиль. Детали: `api_docs/docs/APP_AUTH_DRAFT.md` (черновик).
4. **Никакого обхода оценивания.** Не добавлять автопрохождение тестов,
   автоотправку и кнопки «решить за другого». Сервер отключил autopass.
5. **Прод не трогать без отдельного разрешения.** Никаких коммитов/пушей/
   релизов/деплоя/DNS/изменений сервера без нового явного разрешения. В
   текущей сессии всё локально и не опубликовано.
6. **Лицензия клиента GPL-3.0-only.** Шрифты под OFL-1.1. Код и ассеты
   открытых референсов не копировать: Telegram GPL-2.0, Signal/Element
   AGPL-3.0, Fossify GPL-3.0, NIA/Compose Samples Apache-2.0, Kizitоnwose
   MIT. Используем только идеи; см. `docs/UI_REFERENCES.md`.
7. **Без длинных тире U+2014/U+2013** в текстах, UI-строках, KDoc и
   документации (кроме неизменённых LICENSE/OFL). Обычный дефис, двоеточие,
   скобки. После массовых вставок проверять.
8. **Не оставлять мёртвые кнопки/заглушки в production-интерфейсе.** Если
   функции нет, её нет в UI либо честно показано состояние. Demo только
   debug и помечен.
9. **Не заявлять непроверенное.** «Код есть» != «протестировано на
   устройстве». Фиксировать: build/test counts, эмулятор/Preview, demo/real,
   дату. Реальные персональные данные не использовать в QA.
10. **Документацию обновлять после каждого этапа**, а `HANDOFF.md` и
    `SESSION_STATE.md` - перед завершением сессии/паузой.

## Стек и версии

Версии только в `gradle/libs.versions.toml`.

| Компонент | Версия |
|---|---|
| AGP / Gradle / Kotlin | 9.5.3 / 9.6.0 / 2.4.21 |
| Compose BOM / Material3 | 2026.12.00 / 1.5.0, `MaterialExpressiveTheme` |
| Navigation 3 | 1.2.2 |
| Retrofit / OkHttp | 3.0.0 / 5.5.1 |
| kotlinx.serialization / Coroutines | 1.13.0 / 1.11.0 |
| DataStore / Coil / Filament | 1.3.0 / 3.7.0 / 1.82.0 (Apache-2.0) |
| compileSdk / target / min | 37.2 / 37 / 26 |
| JDK для сборки | 21 (Temurin 21.0.13) |

Room 2.8.5 и KSP 2.3.16 подключены (`RoomScheduleCache`); Hilt нет
намеренно (ручной `AppContainer`). Node.js для сборки APK не нужен.
Иконки: `material-icons-extended` через BOM, только контурные, через
`ZifraIcons`.

## Карта кода

- `app/src/main/java/ru/zifra42/app/AppContainer.kt` - ручной DI. Base URL
  только `BuildConfig.API_BASE_URL`; `sessionToken=null` пока auth нет.
- `core/model/Schedule.kt` - DTO/домен/мапперы/CollegeTime/timeline;
  `UserSettings.kt` - enum-настройки.
- `core/network/ZifraApi.kt` - Retrofit-контракт реальных endpoint-ов.
- `core/data/ScheduleRepository.kt` - `LoadResult`, `RemoteScheduleRepository`,
  `DemoScheduleRepository`; `DemoData.kt` - только синтетика.
- `core/data/ScheduleCache.kt` - Room `RoomScheduleCache`, JSON-codec и
  интерфейс `ScheduleCache`; `core/notifications/LessonReminders.kt` -
  WorkManager-напоминания.
- `core/datastore/SettingsStore.kt` - DataStore `zifra_settings_v2`.
- `core/designsystem/` - `ZifraColors`, `ZifraTheme`, `ZifraTypography`,
  `ZifraTokens`, `ZifraComponents`, `ZifraSheets`, `ZifraCalendar`,
  `ZifraIcons`.
- `feature/schedule/` - ViewModel, экран, карточки, шторки, timeline.
- `feature/profile/ProfileScreen.kt` - персонализация.
- `feature/eios/` - demo-экран и переиспользуемые EIOS-карточки.
- `feature/gallery/UIGalleryScreen.kt` - debug-only витрина.
- `ui/ZifraApp.kt` - Scaffold + NavDisplay; `ui/navigation/`.
- `app/src/debug/java/ru/zifra42/app/previews/ZifraPreviews.kt` - Preview.
- `app/src/test/java/...` - JVM-тесты.
- `.agents/skills/` - 27 установленных скиллов; список в `docs/SKILLS.md`.

## Команды (PowerShell, из `android_app`)

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

ADB/эмулятор (только тестовый AVD, не личный телефон):

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd ZifraAndroidQA -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect
& $adb install -r app\build\outputs\apk\debug\app-debug.apk
& $adb shell am start -n ru.zifra42.app/.MainActivity
& $adb shell screencap -p /sdcard/shot.png
& $adb pull /sdcard/shot.png build\ui-review\shot.png
```

Не используйте PowerShell `>` для PNG из `adb exec-out` (в Windows PowerShell
5 портит бинарник); снимайте в `/sdcard` и делайте `adb pull`.

Android CLI Preview:

```powershell
$android = "$env:ANDROID_HOME\cmdline-tools\latest\bin\android.exe"
& $android preview list :app --build-working-dir D:\zifra42bot\android_app
& $android preview render :app --fqn=ru.zifra42.app.previews.ZifraPreviewsKt.PreviewHomeDark393 --output build\ui-review\previews --build-working-dir D:\zifra42bot\android_app
```

В этой среде прямой пайп `android preview list | Select-Object -Last` может
зависнуть после завершения Gradle. Рабочий способ: `Start-Process` с
`-RedirectStandardOutput`/`-RedirectStandardError` в файлы, ждать выхода,
читать файлы. Не путать зависание пайпа с ошибкой сборки: смотреть Gradle
manifest `~/.android/cache/preview/.../_app@debug.json` и daemon log.
`preview render` скачивает preview pack ~278 MB в первый раз. Не запускайте
несколько тяжёлых Gradle одновременно.

`android --version` = 1.1.17205650; он уже установлен в SDK. `android init`
уже выполнен, PATH глобально не менялся. `android-cli` появился в каталоге
текущей DSH-сессии через `~/.dsh/skills`; остальные скиллы лежат во вложенном
проекте, при необходимости читайте `SKILL.md` напрямую.

## Правила кода и дизайна

- Только Kotlin + Compose + Material 3 Expressive; JS/WebView/React/Three.js
  в клиент не добавлять. OpenUI runtime/LLM-генерация не нужны.
- UDF: Composable -> callback -> ViewModel -> Repository/DataStore -> StateFlow
  -> UI. Бизнес-логика не в Composable; `LaunchedEffect` только для
  подписки/таймера UI, не для запуска бизнес-действий.
- Состояния `StateFlow` собирать через `collectAsStateWithLifecycle`.
- Не смешивать пустой результат, сетевую ошибку, offline-cache, истёкшую
  сессию, `eios_required` и `pending_confirmation`.
- Сетевые ошибки не проглатывать; `CancellationException` пробрасывать.
- Не логировать приватные тела/заголовки. В debug разрешён только
  `HttpLoggingInterceptor.Level.BASIC`.
- Все токены/цвета/типографику брать из `core/designsystem`, не hex по месту.
- Тяжёлые/быстрые анимации обновлять в `draw`/`graphicsLayer` или отдельном
  leaf-композитиве; не рекомпонировать весь экран каждую секунду. Минутный
  тикер и секундный прогресс уже разделены.
- Уважать `LocalInspectionMode` в Preview (бесконечные эффекты не должны
  крутиться в рендере).
- Слоты и `Modifier` на root reusable-компонентов; состояния задавать
  enum/data class, а не набором противоречивых boolean.
- Никаких `.unwrap()`, `.expect()`, пустых `catch` без причины.
- Публичные классы/функции/неочевидные решения - с KDoc.
- Строки пока лежат в Kotlin (alpha); при локализации переносить в
  `strings.xml`. Русская типографика, без U+2014/U+2013.
- Тема по умолчанию: DARK Graphite. ЗАПРЕЩЁН мятный шаблон, hero-блоки,
  неон, glassmorphism, орбиты/Canvas-сфера, стена рекламных текстов и
  бесполезные кнопки.

## Дизайн-система (кратко)

- Палитра Graphite dark: bg `#0A0A0D`, surface `#141418`, elevated
  `#1C1C21`, selected `#29292F`, border `#2B2B32`, text `#F5F5F7`, secondary
  `#A1A1AA`, accent `#F2F2F5`, success `#34D399`, warning `#F5B942`, error
  `#FF788A`. Полные 6 палитр и light/OLED - в `ZifraColors.kt`.
- Поля 16dp, база 4dp, card radius 20dp, touch target min 48dp.
- Onest веса 400/500/600/700; табулярные цифры через
  `ZifraTypography.tabular`.
- Полный канон: `docs/DESIGN.md`. Референсы и лицензии:
  `docs/UI_REFERENCES.md`.
- Главный экран: день/неделя, группа/подгруппа, дата, календарь, сводка,
  карточки время-слева/инфо-справа, без декоративных hero-блоков.

## Проверено на 23.12.2026

- `:app:assembleDebug` BUILD SUCCESSFUL; APK 51 646 167 байт (debug, с
  нативными библиотеками Google Filament для всех ABI),
  SHA-256 `f8ef116cd87fa27e843b868af6ae65db4aeffe1cb51c62b688cd56b828d92bdc`.
- GitHub Actions `Android CI`: прогоны `51257781905` (`1fc0ccf`), `51259336631`
  (`1d26cb3`) и `51262970908` (`3173429`) завершились `success`.
- `:app:testDebugUnitTest`: 63 tests, 0 failures, 0 errors (15 suites).
- `:app:connectedDebugAndroidTest`: 12 instrumented-тестов (2 Room DAO +
  5 Compose UI расписания + 3 Compose UI onboarding + 2
  `AppStressInstrumentedTest`), 0 failures/errors на `emulator-5582`
  (`ZifraAndroidQA`, до правки 5 строк демо-звонков в `PhoneScreenCanvas.kt`).
- Live AVD стресс-тест (`emulator-5582`): `BG_LOG_LINES=0` за 5 с в фоне,
  HOT relaunch `164ms`, `Activities: 1 -> 1`, `AppContexts: 5 -> 5`,
  `Native Heap 17312 -> 21148 KB`, `TOTAL PSS 137751 -> 152512 KB`,
  `gfxinfo` (589 кадров): jank `28.52%`, `50p 36ms`, `90p 65ms`, `95p 85ms`,
  `99p 150ms`; `logcat AndroidRuntime:E Filament:E` пустой.
- lint: 0 errors, 9 warnings, 2 hints.
- Preview: 25 объявленных preview (добавлен `PreviewHomeTabletRail900`);
  24 первых лежат в `preview-final3/`, планшетный - в `preview-tablet/`.
- Эмулятор: AVD `ZifraAndroidQA`, Android 35, 1080x2400 @420dpi; установлен
  debug APK, открыты Главная/ЭИОС/Профиль/Gallery; PNG просмотрены.
- Напоминание: AVD-время 09:50 колледжа, пара 09:55, WorkManager доставил
  уведомление «Скоро 2-я пара» (screenshot
  `docs/screenshots/reminder-notification.png`).
- Onboarding пройден на AVD: все 4 шага, выбор ПИ-241 и Сапфира, «Начать»,
  повтор из профиля, «Пропустить», сохранение после рестарта. Launcher
  icon/splash переведены на Graphite (снят новый splash).
- Планшет: AVD 1800x1200 @240dpi (1200dp) показал боковой rail вместо
  нижней панели, переключение Профиль/Главная работает; Preview 900x720
  отрендерен. Двухпанельного контента пока нет.
- lint: 0 errors, 7 warnings, 1 hint (обновления Gradle/Kotlin, `ObsoleteSdkInt`
  и устаревший конструктор `Texture.PixelBufferDescriptor` в Filament).
- Шрифты `res/font/onest_*.ttf` сконвертированы из WOFF2 (`77 4F 46 32`) в
  настоящие TrueType TTF (`00 01 00 00`, 658 глифов каждый).

## Ветка, коммиты, публикация

`main` защищена, required check `Build`, PR/linear history. Работать в
`feat/...`/`fix/...`. **В этой сессии коммиты/пуши/релизы не делались.**
Нужно отдельное явное разрешение владельца. Не ослаблять тесты/не удалять
проверки, чтобы получить зелёный CI. CI-артефакт - debug, не подписанный
релиз. Release-ключи и `local.properties` не коммитить.

## Auth, когда будет разблокирован

Потоки: Telegram Login for Android -> сервер проверяет ID token (JWKS,
iss/aud/exp/iat, одноразовый хэш, без nonce); EIOS login/password -> серверный
EIOS-флоу/Turnstile/vault; сервер выдаёт device_id + access(15 мин) +
rotating refresh(30 дней). Refresh только Keystore (AES-GCM), access только
в памяти. При 401 один refresh, потом экран входа. Logout/revoke
инвалидирует, кеш чистится. Ждут владельца: серверная реализация,
BotFather package `ru.zifra42.app`/SHA/redirect, read:packages для Telegram
SDK. Не добавлять SDK/endpoints вслепую.
