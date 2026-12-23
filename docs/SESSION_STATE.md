# Состояние сессии

## 23.12.2026. Раунд 16: Цельная 3D-шторка, энергоэффективность, виджет, заметки и SHA-256 апдейтер

**OBSERVED.** Выполнены переработка 3D-экрана шага 2, фоновая оптимизация без
утечек, новые нативные функции и контур обновлений через GitHub Releases:

- **3D-онбординг и Filament (`PhoneScreenCanvas.kt`, `InteractivePhoneStage.kt`,
  `PhoneRaycast.kt`, `PhoneRaycastTest.kt`):**
  - На шаге 2 удалён плавающий блок выбора 3 пар (`y=152..338`), перекрывавший
    календарную ленту; возвращена полная 6-дневная лента (`Пн 21`..`Сб 26`) над
    единой шторкой звонков/деталей без зазора с «Каб. 312».
  - В `PhoneScreenCanvas.kt` добавлены векторные иконки (`iconClose`,
    `iconDoor`, `iconLaptop`, `iconSun`, `iconMoon`, `iconBolt`, `iconPencil`,
    `iconCap`, `iconChat`), обновлены 4 вкладки ЭИОС и переключатель режима
    темы; демо-звонки синхронизированы с `CollegeTime` из `Schedule.kt`
    (`15:10-16:25`, `16:35-17:50`, `breakAfter = 40`, диапазон `09:55 - 16:25`).
  - Глубокий OLED-контраст Filament (`baseColorFactor(0f,0f,0f,1f)` +
    `emissiveFactor(1.18f,1.18f,1.18f)`), async preload `cockpit.glb` на
    `Dispatchers.IO` через `produceState`, `pause()`/`resume()` в
    `FilamentCockpitRenderer` по `LocalLifecycleOwner`.
- **Энергоэффективность и нулевые утечки:** `repeatOnLifecycle` для
  1s-таймера в `OnboardingScreen` (`RESUMED`), минутного тикера в
  `ScheduleScreen` и прогресс-бара в `ScheduleCards` (`STARTED`);
  `ZifraMotionPolicy` перечитывает `ANIMATOR_DURATION_SCALE` и
  `isPowerSaveMode` на `ON_RESUME`.
- **Нативные функции и UX:**
  - `ScheduleSheets.kt`: живой статус и часы справа в `BellsSheet`, кнопка
    «Послушать звонок» (4-нотный синтез `AudioTrack` `MODE_STATIC` с
    `stop()`/`release()` в `finally` и `DisposableEffect`), редактор «Личная
    заметка» в `LessonDetailSheet` через `LessonNotesStore.kt` (DataStore
    `"zifra_lesson_notes"`).
  - `ZifraCalendar.kt`: `HorizontalPager` на 240 месяцев с синхронизацией
    стрелок `<`/`>` и haptic.
  - `MaterialViewer.kt`: `detectTransformGestures` + pan clamping +
    double-tap zoom вокруг точки касания + «Открыть в другом приложении»
    (`ACTION_VIEW` через `FileProvider`).
  - `ZifraComponents.kt`: compositor-only shimmer pulse на `ZifraSkeleton`
    (выключен на `LOW_POWER`).
  - `ProfileScreen.kt` + `ZifraApp.kt`: пункт «Группа и подгруппа»,
    сохранение прокрутки/состояния вкладок (`backStack.remove`/`add`), замена
    deprecated `LocalClipboardManager` на системный `ClipboardManager`.
  - Home Screen AppWidget (`ZifraScheduleWidgetProvider.kt`,
    `widget_schedule.xml`, `widget_bg_graphite.xml`, `widget_schedule_info.xml`,
    `updatePeriodMillis=1800000`, `goAsync()`), 4 app shortcuts
    (`res/xml/shortcuts.xml`), `androidx.profileinstaller:1.4.1`, opt-in
    `-PreleaseAbiSplits=true`.
- **Автообновление и релизный workflow (`AppUpdater.kt`, `AppUpdaterTest.kt`,
  `UpdateBottomSheet`, `.github/workflows/release.yml`):** проверка GitHub
  Releases, обязательная потоковая 64 KB проверка SHA-256 с немедленным
  удалением несовпадающих APK, установка через `FileProvider`
  (`REQUEST_INSTALL_PACKAGES`, `cache-path name="updates"`), release notes в
  формате кратких групп коммитов. Теги и релизы на GitHub пока не публиковались.
- **Стресс-тесты:** добавлены `StressAndLeakGuardTest.kt` (JVM) и
  `AppStressInstrumentedTest.kt` (instrumented).

Проверки:
- `task-914` (`assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`
  на `emulator-5582`): `BUILD SUCCESSFUL in 1m 54s`; **63/63 JVM-теста**
  (`15` suites, `0` fail, `0` err); **12/12 instrumented-тестов**
  (2 `AppStressInstrumentedTest`, 2 `RoomScheduleCacheTest`,
  3 `OnboardingScreenUiTest`, 5 `ScheduleScreenUiTest`); lint
  `0 errors, 9 warnings, 2 hints`; APK до синхронизации 5 строк демо-звонков:
  `51 452 251` байт, SHA-256
  `5ccc29c20f81b98d6a50215457914a6cddee1f668c72b38f035a717629aa6eb5`.
- Live AVD стресс-тест (`task-955`, `emulator-5582`): `BG_LOG_LINES=0` за 5 с
  в фоне, HOT relaunch `164ms`, `Activities: 1 -> 1`, `AppContexts: 5 -> 5`,
  `Views: 19 -> 26`, `ViewRootImpl: 2 -> 3`; `Native Heap 17312 -> 21148 KB`,
  `Dalvik Heap 7888 -> 9708 KB`, `TOTAL PSS 137751 -> 152512 KB`;
  `gfxinfo` (589 кадров, debug SwiftShader): jank `28.52%` (`168/589`, было
  `39.61%`), `50p 36ms`, `90p 65ms`, `95p 85ms` (было `101ms`), `99p 150ms`
  (было `300ms`); `logcat AndroidRuntime:E Filament:E`: `ERR_LOG_LINES=0`.
- `task-967` (после 5-строчной синхронизации демо-звонков в
  `PhoneScreenCanvas.kt`): `assembleDebug :app:testDebugUnitTest :app:lintDebug`
  -> `BUILD SUCCESSFUL in 1m 14s`; **63/63 JVM-теста** (`15` suites), lint
  `0 errors, 9 warnings, 2 hints` (новые 4 warning безвредны:
  `targetCellWidth`/`targetCellHeight` API 31+ и 2 `HardcodedText` в
  `widget_schedule.xml`); финальный APK **`51 646 167` байт**, SHA-256
  **`f8ef116cd87fa27e843b868af6ae65db4aeffe1cb51c62b688cd56b828d92bdc`**.
  Скриншот `docs/screenshots/onboarding-group.png` переснят и визуально
  подтверждён (`4 пары 09:55 - 16:25`, `5-я пара 15:10 - 16:25`,
  `6-я пара 16:35 - 17:50`).
- Все 3 предыдущих GitHub Actions run (`51257781905` / `1fc0ccf`,
  `51259336631` / `1d26cb3`, `51262970908` / `3173429`) завершились `success`.

**UNKNOWN.** `connectedDebugAndroidTest` (12/12) запускался непосредственно до
5-строчной правки демо-строк в `PhoneScreenCanvas.kt`. Реальная работа
аппаратного GPU/батареи/R8 на физическом устройстве, публикация первого
подписанного GitHub Release и серверные `/api/app-auth/*` остаются не
проверенными.

## 23.12.2026. Раунд 15: Story-онбординг, raycast/haptics и оптимизация анимаций

**OBSERVED.** Выполнена оптимизация анимаций и 3D-пайплайна для любых
Android-устройств (60/90/120 Гц, бюджетные/low-RAM/power-saver/флагманы) с
опорой на `docs/UI_REFERENCES.md` (Telegram, Element X, Now in Android,
Compose Samples, Fossify, Kizitonwose, OpenUI, Svelte Mini App) и скиллы
`jetpack-compose-performance`, `compose-animations`, `compose-performance`:

- `core/designsystem/ZifraMotionPolicy.kt`: чистая политика
  `resolvePerformanceProfile(...)` (`HIGH` / `BALANCED` / `LOW_POWER`),
  автоматически учитывающая `userAnimationsEnabled`, системный
  `ANIMATOR_DURATION_SCALE`, `PowerManager.isPowerSaveMode` (с подпиской на
  `ACTION_POWER_SAVE_MODE_CHANGED`), `ActivityManager.isLowRamDevice` и число
  ядер CPU. Подключена в `ZifraTheme.kt`.
- `core/designsystem/ZifraHaptics.kt`: единый контракт тактильной отдачи на
  нативных `HapticFeedbackConstants` (`CLOCK_TICK`, `CONTEXT_CLICK`, API 30+
  `CONFIRM` и `GESTURE_START`), подключён в `ZifraApp`, онбординге,
  расписании и ЭИОС.
- `feature/onboarding/DeviceTiltSensor.kt`: привязка к `LocalLifecycleOwner`
  (`ON_RESUME`/`ON_PAUSE`), нулевое фоновое потребление датчика.
- `feature/onboarding/PhoneScreenCanvas.kt`: `bitmapDimensions(scale)` (2.0x ->
  `786x1572`, 1.5x -> `590x1180`, 1.25x -> `492x982`), переиспользование
  `Canvas`/`Path`/`Paint`/`RectF` и кэш `LinearGradient`.
- `feature/onboarding/InteractivePhoneStage.kt`: 3-slot pre-allocated direct
  `ByteBuffer` ring (убрана аллокация ~4.9 МБ/кадр), on-demand `Choreographer`
  (0 idle-тиков), `levels(3)`, троттлинг загрузки текстур по
  `targetScreenFps`, `snapshotFlow` для позы (0 рекомпозиций),
  `rememberUpdatedState` в `pointerInput(Unit)`, отмена `settleJob` при новом
  перетаскивании.
- `feature/onboarding/OnboardingScreen.kt`: `pagerOffsetProvider` и
  `graphicsLayer { scaleX = ...; transformOrigin = (0, 0.5) }` для верхнего
  прогресс-бара, `drawBehind` для фонового свечения; исправлен цвет свотча
  `Графит` (`preview.accent` вместо синего `accentForPalette`).
- `feature/schedule/ScheduleScreen.kt`: удалён дубль блока peeking pill в
  `WeekSkeleton()`, `SwipeDayPeekIndicator` вынесен с `derivedStateOf` и
  `graphicsLayer`, добавлен `VelocityTracker` quick-flick (`>650 px/s`),
  `drawWithCache` для верхнего градиента, `graphicsLayer { rotationZ = ... }`
  для шеврона, учёт `animationsEnabled` в `AnimatedVisibility`.
- `feature/schedule/ScheduleCards.kt`: `LessonProgressBar` переведён на
  `drawWithCache` + Draw-only обновление (2000ms на `LOW_POWER`, 1000ms иначе),
  отключён pulsing dot на `LOW_POWER`, мемоизирован `borderBrush`.
- `core/designsystem/ZifraComponents.kt`, `feature/eios/EiosScreen.kt`,
  `feature/materials/MaterialViewer.kt`: мемоизация кистей, `drawBehind` в
  `ZifraSegmentedControl`, `drawWithCache` и `contentType` в `EiosScreen`,
  пружинный double-tap zoom на `Animatable` в `MaterialViewer`.

Проверки:
- До финальной 1-строчной правки свотча `Графит` (`OnboardingScreen.kt:791`):
  `assembleDebug`, `testDebugUnitTest`, `lintDebug`, `connectedDebugAndroidTest`
  на `emulator-5582` -> `BUILD SUCCESSFUL`; **54/54 JVM-теста** (13 suites,
  включая `PhoneRaycastTest` и `ZifraMotionPolicyTest`), **10/10
  instrumented-тестов** (2 Room + 3 Onboarding + 5 Schedule), lint
  `0 errors, 5 warnings, 2 hints`; `logcat AndroidRuntime:E Filament:E` пустой;
  `dumpsys gfxinfo ru.zifra42.app` (debug APK на программном AVD, 356 кадров):
  `Janky frames: 141 (39.61%)`, `50th: 34ms`, `90th: 61ms`, `95th: 101ms`,
  `99th: 300ms`.
- После правки свотча `Графит`: `assembleDebug`, `testDebugUnitTest`,
  `lintDebug` -> `BUILD SUCCESSFUL`, lint `0 errors, 5 warnings, 2 hints`,
  APK `51 723 115` байт, SHA-256
  `4c4c3890aa6519943ceddef87caf30d7a564eb4ee35331e5c597daa0ac6d74c6`.
  Визуально перепроверены все 4 скриншота в `docs/screenshots/onboarding-*.png`
  (на `onboarding-appearance.png` все 6 свотчей различимы).

**UNKNOWN.** Производительность release-сборки с R8 на физическом устройстве
(60/90/120 Гц GPU), а также серверные `/api/app-auth/*` остаются непроверенными.

## 23.12.2026. Graphite UI Refinement

**OBSERVED.** Приоритет владельца в этом раунде - качество интерфейса.
Сначала переработаны детали занятия, затем проверены другие экраны.
Команда на отдельный аудит Astra medium относилась к этому раунду.
Публикации, коммита, новых функций и изменений backend не было.

- `feature/schedule/ScheduleSheets.kt` сохраняет `LessonDetailSheet` и его
  callbacks. Название дисциплины стало главным заголовком. Дата и номер
  собраны в подпись, отмена и замена обозначены текстом. Формат не
  дублирует одноимённый заголовок. Вся строка кабинета копирует его
  значение через прежний `onCopyRoom`. Отдельной кнопки нет. `LessonLocation`
  показывает «Дистант», «Онлайн» и «Кабинет уточняется» как обычный текст.
  Нажатие на «каб. 312» и отсутствие действия у «Дистант» проверены на AVD.
- Напоминание занимает основную кнопку, если оно доступно. Поделиться
  можно по значку справа, а без напоминания - по текстовой кнопке.
  В `ZifraIcons.kt` добавлены контурные часы. В `ZifraSheets.kt` ручка
  получила зону 48 dp. Календарь учитывает уменьшение доступной высоты.
- Изменения главной и навигации до этого раунда входят в исходную
  сборку для сравнения. В ней уже было 23 теста, компактный заголовок,
  общая лента пар и прокручиваемая панель на низких широких окнах.
  Эксперимент с объединением параллельных занятий не вошёл в раунд.
- [Снимки до и после, размеры и визуальный аудит](UI_REVIEW.md).
  На `ZifraAndroidQA` (API 35) проверены Graphite Dark/Light, fontScale
  1.0/2.0, 1080x2400 @420 dpi и 1800x1200 @240 dpi. На телефоне высота
  601 -> 354 dp и 798 -> 476 dp, на широком окне 609 -> 362 dp и
  800 -> 449 dp. Копирование «каб. 312» подтверждено системной панелью.
- Сравнение на одной паре снято с APK `191e0d7e…` и `36c5f425…`.
  После устранения повтора формата и правки прокрутки проверена будущая
  пара 25 декабря. Во всех восьми конфигурациях размеры совпали с первым
  прогоном после правки. Снимки и деревья UI Automator до очистки Gradle
  доступны в `build/ui-review/graphite-sheet/`. В `room-check/` лежит прогон
  с исправленной строкой места занятия. Основные доказательства сохранены
  в `docs/screenshots/graphite-refinement/`.
- Хеш установленного APK совпал с локальной сборкой. После повторной проверки
  восстановлены тёмная тема, «Сапфир», 1080x2400 @420 dpi и fontScale 1.0.
  Тестовый AVD `ZifraAndroidQA` на порту 5582 остановлен. Отключение
  подтверждено через `adb devices`.
- Из `.agents/skills` применены `layout-foundations`, `spacing-and-rhythm`,
  `alignment-and-hierarchy`, `list-and-grid-layouts`, `stateful-screen-layouts`
  для компоновки и состояний. `compose-component-design` и
  `mobile-android-design` использованы для строки сведений и Material 3,
  `adaptive-layouts`, `scaffold-and-navigation-chrome`, `edge-to-edge`,
  `edge-to-edge-layout`, `android-accessibility` для размеров, отступов и
  семантики. `form-layouts` и `list-detail-layouts` использованы при аудите,
  `android-cli`, `testing-setup` и `compose-ui-testing-patterns` при выборе
  проверок. Использовались снимки AVD, UI Automator и JVM-тесты.
- Проверка из корня Android под JDK 21:
  `.\gradlew.bat --offline :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.
  BUILD SUCCESSFUL, 23 теста, 0 failures, 0 errors, 0 skipped.
  Lint 0 errors / 4 warnings (Gradle, два плагина Kotlin, ObsoleteSdkInt).
  `app/build/outputs/apk/debug/app-debug.apk` весит 24 227 946 байт.
  SHA-256 `e1643a2111bd83d02c4bc908adac428153766f65e6320922e05d4c66d6ae6c2a`.

**INFERRED.** Следующий приоритет для UI - обрезанные подписи при 200%
в профиле, выборе подгруппы и ЭИОС. Расчёт недельного количества пар и
сброс подгруппы при повторном выборе группы вынесены в аудит. Не менять
бизнес-логику в рамках визуальной правки.

**UNKNOWN.** TalkBack, физическое устройство и реальная авторизованная
сессия в этом раунде не проверялись. Серверный вход остаётся заблокирован.

## 23.12.2026. Раунд 4: Room-кэш и добор аудита

- Подключены Room 2.8.5 и KSP 2.3.16. `RoomScheduleCache` хранит последнее
  успешное дневное и недельное расписание в БД `zifra_schedule_cache.db`
  (таблицы `schedule_day_cache`, `schedule_week_cache`). JSON payload
  использует `@Serializable Lesson` и строковые даты, без миграции DTO.
- `RemoteScheduleRepository`: успешный ответ сохраняет день/неделю; при
  NETWORK/TIMEOUT/RATE_LIMITED/SERVER и свежей (<= 30 дней) записи возвращает
  `Failure` с `cached` / `cachedWeek`, помечает дни `isOffline=true` и
  `cacheTime=HH:mm`. Для NOT_AUTHENTICATED, EIOS_REQUIRED и INVALID_RESPONSE
  кэш не подставляется. `ScheduleViewModel` восстанавливает из кэша день,
  неделю и время обновления, сохраняя существующие offline-баннеры и
  «Повторить». Это локальный fallback; сетевой запрос по-прежнему первый.
- Тесты: **32 JVM-теста в 7 suites**, 0 failures/errors. Добавлены 4 теста
  `RemoteScheduleRepository` (сохранение, fallback дня, протухание, неделя),
  3 теста `ScheduleCacheCodecTest` (roundtrip дня/недели/битый JSON) и
  `ScheduleCardLogicTest` (различные пары, подгруппы, отмена).
  Instrumented `RoomScheduleCacheTest` (2 теста) прошёл в
  `:app:connectedDebugAndroidTest` на временном AVD `ZifraAndroidQA_RoomTest`
  (serial 5622), 2 tests, 0 failures/errors; AVD удалён после прогона.
- Реальный удалённый запрос с токеном и падение сети на сервере не проверены
  (auth BLOCKED): кэш проверен JVM-фейком и реальной Room in-memory БД.
- Закрыты пункты аудита: недельная карточка другого дня больше не исключает
  утренние пары по текущим часам и считает уникальные `pairNumber`
  (`activePairCount`); повторное нажатие на уже выбранную группу в
  onboarding не вызывает `selectGroup` и не сбрасывает подгруппу;
  «Поделиться расписанием» показывается только при `dataAvailable`.
  `WeekCalendar` уже учитывает настройку анимаций (проверено по коду).
- Дополнительно в onboarding убраны дубли «Шаг X из 4» и числовых надзаголовков
  (остались полоса прогресса с accessibility-описанием и короткие подписи),
  из шага 3 убран технический текст про архитектуру/debug. Сетка палитр
  переведена на `ZifraChoiceGrid`, повторный тап выбранной палитры - no-op.
  Это закрывает часть P1/P2 по крупному шрифту и лишним подписям.
- Финальный прогон после этих правок: `assembleDebug :app:testDebugUnitTest
  :app:lintDebug` - BUILD SUCCESSFUL; 32 теста, 0 failures/errors;
  lint 0 errors / 4 warnings. APK: 23 945 526 байт, SHA-256
  `03c1ec0b42a49dc98571430df850e41f674b3988c415d8a23221b17f53abd167`.
  Предыдущий раунд другого агента и его визуальный аудит сохранены в начале
  `UI_REVIEW.md` / `SESSION_STATE.md`; мы не откатывали его шторку.
- Ограничения: остальные P1/P2 из таблицы аудита не закрыты (крупный шрифт в
  профиле/ЭИОС, ширина планшетной ленты, светлые системные значки после
  галереи, тур-подсказки, двухпанельный контент). Room-кэш не показывает
  ручное управление/очистку, TTL фиксированный; background offline не
  проверялся на реальном источнике.

## 23.12.2026. Раунд 5-6: MaterialViewer и чистка onboarding

- `feature/materials/MaterialViewer.kt`: полноэкранный `Dialog` без ограничения
  ширины (`usePlatformDefaultWidth=false`, edge-to-edge + safeDrawing).
  Поддерживает PDF через системный `PdfRenderer` (до 60 страниц, 1400px на
  страницу) и локальные изображения через `BitmapFactory`. Источники:
  `MaterialSource.Asset` (встроенный demo) и `MaterialSource.LocalUri`.
- Просмотр: pinch zoom 1..5x, pan при увеличении, double tap 1x/2.5x, reset,
  переключатель страниц с индикатором «1 / 2», загрузка/ошибка, закрытие.
  Верхняя панель: «Скачать» и «Поделиться»; download пишет в
  `Downloads/Zifra 42` через MediaStore (API 29+) или app external files,
  ShareSheet отдаёт URI через `FileProvider` с правом чтения. Манифест получил
  provider `${applicationId}.fileprovider` и `res/xml/file_paths.xml`.
- В debug UI Gallery у `AttachmentPreview("Лекция_04.pdf")` появился
  `onClick`; он открывает встроенный `assets/demo/lecture_04.pdf` (2 страницы,
  207 872 байта, сгенерирован для QA). Реальные EIOS-вложения/сетевой endpoint
  пока не подключены; remote URL не поддерживается.
- QA на временном AVD `ZifraAndroidQA_ViewerTest` (5622): открыт из Gallery,
  просмотрены страницы 1/2 и 2/2; кнопка «Следующая страница» сработала
  (индикатор стал `2 / 2`), обратную кнопку не нажимал. «Скачать» создал
  `/sdcard/Download/Zifra 42/Лекция_04.pdf` (подтверждено `adb shell find`).
  Первый вариант имел прозрачный фон dialog; исправлено на токен background.
  Старый demo-файл в cacheDir перезаписывается при обновлении asset.
  Pinch-zoom/double tap/ShareSheet не автоматизированы; проверены компиляция
  и код. Временный AVD и созданный файл в Downloads не входят в проект.
- `OnboardingScreen`: убраны дублирующие «Шаг X из 4» и числа в надзаголовках,
  технический текст архитектуры/debug; полоса прогресса получила
  accessibility-описание; палитра использует `ZifraChoiceGrid`, повторный тап
  выбранной палитры no-op. Это дополняет чистку UI после Graphite refinement.
- Финальная сборка: `assembleDebug :app:testDebugUnitTest :app:lintDebug` -
  BUILD SUCCESSFUL, **32 теста в 7 suites**, 0 failures/errors, lint 0 errors /
  4 warnings. APK: 24 449 538 байт, SHA-256
  `8f95d1a78da31049a92713d6d2677f2ff6faca8753303459e25bc427a18d5b41`.
  Ранее пройденные 2 instrumented Room-теста относятся к предыдущему билду;
  Room-код в этом раунде не менялся.
- Скриншоты: `docs/screenshots/material-viewer-page1.png`,
  `material-viewer-page2.png`. Источник-демо лежит в
  `app/src/main/assets/demo/lecture_04.pdf`.

## 23.12.2026. Раунд 7: управление уведомлениями и кэшем

- В профиле появился раздел «Данные и уведомления»:
  «Системные уведомления» открывает `Settings.ACTION_APP_NOTIFICATION_SETTINGS`
  для пакета; «Сохранённый кэш расписания» открывает `ZifraDialog` и после
  подтверждения вызывает `RoomScheduleCache.clear()` с Toast-результатом.
- Переключатель «Напоминания о парах» в разделе «Поведение» теперь связан с
  `UserSettings.notifyClasses` (в DataStore). При выключении
  `LessonReminderScheduler.cancelAll()` отменяет все ожидающие WorkManager-
  задания по тегу `lesson_reminder`; `ScheduleRoute` получает
  `notificationsEnabled` и не показывает кнопку напоминания, если настройка
  выключена. При включении напоминание снова доступно через detail sheet.
- Поля `notifyChanges` и `notifyDeadlines` по-прежнему только хранятся в
  настройках: серверных уведомлений и UI для них нет.
- UI-проверка на AVD после этой правки не проводилась (шаг ограничен
  компиляцией/тестами; предыдущий MaterialViewer QA сохраняется). Кнопки
  системных настроек и очистки кэша не прокликаны на устройстве.
- Финальный прогон: `assembleDebug :app:testDebugUnitTest :app:lintDebug` -
  BUILD SUCCESSFUL; **32 теста**, 0 failures/errors; lint 0 errors / 4 warnings.
  APK: 24 449 538 байт, SHA-256
  `d0e16a43cf6b39cbdbb65c5456f40e025081692c5586b3e32dec8429b52adfb9`.
- Следующее: AVD-проверка новых настроек профиля, остальные P1/P2 аудита,
  уведомления об изменениях/дедлайнах, настройка времени напоминаний,
  внешний просмотрщик вложений и UI-тесты. Auth остаётся BLOCKED.

## 23.12.2026. Раунд 8: время напоминания и AVD-проверка профиля

- Добавлена настройка `reminderLeadMinutes` (DataStore, по умолчанию 10,
  допустимо 5/10/15/30). В профиле под включённым переключателем
  «Напоминания о парах» появился `ZifraSegmentedControl` «За сколько
  напоминать»; подпись переключателя и кнопка в detail sheet показывают
  выбранное значение.
- `ScheduleRoute` получил `reminderLeadMinutes`; `LessonReminderScheduler`
  получает его в `schedule()`, `LessonDetailSheet`/`LessonActions` показывают
  «Напомнить за N минут». Невалидные сохранённые значения откатываются к 10.
  Добавлен тест `LessonRemindersTest` на 15-минутный интервал и проверка
  `reminderLeadFromStored`.
- На временном AVD `ZifraAndroidQA_SettingsTest` (5622) вживую проверено:
  профиль показывает новый блок; выбор «15 мин» делает подпись «Напомнить за
  15 минут»; выключение «Напоминания о парах» скрывает блок выбора и скрывает
  кнопку напоминания в detail sheet будущей пары; после повторного включения
  и перезапуска с новым APK кнопка в detail sheet показывает
  «Напомнить за 15 минут» (UI Automator: `Напомнить за 15 минут` с NBSP).
  Временный AVD остановлен и удалён. Скриншот профиля:
  `docs/screenshots/profile-reminder-settings.png`.
- Финальная сборка: `assembleDebug :app:testDebugUnitTest :app:lintDebug` -
  BUILD SUCCESSFUL; **33 теста в 7 suites**, 0 failures/errors, lint 0 errors /
  4 warnings. APK: 24 635 991 байт, SHA-256
  `8393f68e5a3cb5c5eb04fbe4c4ce2e39483dd095ea3f191119c6c31aab9bcf44`.
- Осталось: уведомления об изменениях/дедлайнах и повторяющиеся расписания,
  внешнее открытие вложений, остальные P1/P2 аудита, Compose UI-тесты и
  реальный auth (BLOCKED).

## 23.12.2026. Раунд 9: Compose UI-инструментальные тесты

- Добавлены `androidTest`-зависимости Compose UI Test (`ui-test-junit4`,
  `ui-test-manifest`, версии из Compose BOM). `ui-test-manifest` подключён как
  `debugImplementation`; тесты лежат в
  `app/src/androidTest/java/ru/zifra42/app/feature/schedule/ScheduleScreenUiTest.kt`.
- 5 новых UI-тестов на реальной Compose-разметке: карточка дня видима и
  `onLessonClick` получает дисциплину/дату; стрелка «Следующий день» зовёт
  `onNextDay`; пустой день показывает «Пар нет - свободный день»; неделя
  показывает «Неделя · 21-26 декабря», «21 декабря, пн» и «4 пары»;
  сегмент «Неделя» вызывает `onModeChange(WEEK)`.
- На временном AVD `ZifraAndroidQA_UiTest` (5622) выполнен
  `:app:connectedDebugAndroidTest`: **7 instrumented-тестов** (2 Room DAO +
  5 Compose UI), 0 failures, 0 errors, 0 skipped. AVD остановлен и удалён.
- Финальный прогон: `assembleDebug :app:testDebugUnitTest :app:lintDebug` -
  BUILD SUCCESSFUL; **33 JVM-теста** (7 suites), lint 0 errors / 4 warnings.
  APK: 23 937 059 байт, SHA-256
  `1c924f0563a977375295a7836f65c27bec557b2cba6e06565ae5d85006efb991`.
- Осталось: screenshot-тесты, UI-тесты для профиля/onboarding/просмотрщика,
  TalkBack, уведомления об изменениях/дедлайнах, внешний просмотрщик.
  Реальный app-auth и серверные EIOS данные всё ещё BLOCKED.

## 23.12.2026. Раунд 10: экспорт расписания в .ics

- `core/calendar/ScheduleIcs.kt`: строит `VCALENDAR`/`VEVENT` из уже
  загруженных `ScheduleDay`; время пар переводится из `Asia/Novokuznetsk` в
  UTC, отменённые/недоступные дни пропускаются, текст экранируется, длинные
  строки складываются по RFC-подобному правилу. Параметры: UID, DTSTAMP,
  DTSTART/DTEND, SUMMARY, LOCATION, DESCRIPTION, STATUS, TRANSP.
- `CalendarSheet` получил кнопку «Экспортировать в календарь (.ics)», если в
  текущем дне/неделе есть экспортируемые пары. `shareScheduleIcs` пишет
  `cacheDir/exports/zifra-<first>-<last>.ics`, отдаёт FileProvider URI,
  `ACTION_SEND` `text/calendar` и открывает системный chooser. В
  `file_paths.xml` добавлен `exports`; UI-обработчик возвращает snackbar при
  ошибке. Серверный `/api/week.ics` не используется.
- Добавлены 3 unit-теста `ScheduleIcsTest`: UTC-время/место, пропуск
  отменённых и недоступных дней, экранирование `, ; \`. Итого **36 тестов** в
  8 suites, 0 failures/errors.
- UI-проверка кнопки и ICS-chooser на AVD после этой правки не выполнялась.
  Импорт в системный календарь, таймзоны разных календарных приложений,
  повторяющиеся события и серверный ICS пока не проверены.
- Финальная сборка: `assembleDebug :app:testDebugUnitTest :app:lintDebug` -
  BUILD SUCCESSFUL; lint 0 errors / 4 warnings. APK: 24 126 993 байт, SHA-256
  `237356dcc14606fe02557300679f6f41422bd4b899bcd017e2aef72c713e7427`.

## 23.12.2026. Раунд 11: UI-тесты onboarding

- Добавлен `OnboardingScreenUiTest` (2 Compose UI-теста): прохождение всех
  4 шагов с выбором группы ПИ-241 и вызовом `onFinish`, а также «Пропустить»,
  который завершает знакомство без перехода по шагам. В тестовом harness
  `onSkip` проброшен в тот же `onFinish`; первая попытка поймала ошибку именно
  harness (skip callback был пуст), после исправления тесты прошли.
- На временном AVD `ZifraAndroidQA_OnboardingTest` (5622) выполнен
  `connectedDebugAndroidTest`: **9 instrumented-тестов** (2 Room DAO +
  5 Compose UI расписания + 2 Compose UI onboarding), 0 failures/errors/skipped.
  AVD остановлен и удалён.
- JVM-прогон без изменений: 36 тестов в 8 suites, 0 failures/errors; lint
  0 errors / 4 warnings; `assembleDebug` BUILD SUCCESSFUL. APK не изменился:
  24 126 993 байт, SHA-256
  `237356dcc14606fe02557300679f6f41422bd4b899bcd017e2aef72c713e7427`.
- Следующие шаги: screenshot-тесты, UI-тест MaterialViewer/настроек профиля,
  AVD-проверка кнопки ICS и очистки кэша, остальные P1/P2 аудита, внешние
  EIOS-вложения. Реальный app-auth остаётся BLOCKED.

## 23.12.2026. Раунд 12: 3D-онбординг, двойной вход, богатые уведомления и чистая история

- **Брендинг и визуал:** реальный логотип `Ц42` (`res/drawable-nodpi/zifra_logo.png`)
  в шапке, боковом рельсе, онбординге, профиле, экране входа и уведомлениях.
  Обновлён `ZifraBottomNavigation` (fade-градиент, specular-граница, пружинный
  индикатор, подъём иконки, press-scale), добавлены `specular`-границы карточек.
  Исправлены именительный падеж месяца и дубль `contentDescription` в `ZifraCalendar`.
- **3D-онбординг (`InteractivePhoneStage.kt`):** нативная 3D-модель смартфона
  в Compose с drag-to-rotate и пружинным возвратом, динамическим бликом,
  подсветкой и виртуальным холстом `280x580dp`, масштабируемым через `graphicsLayer`.
  Живые мини-экраны для расписания, группы/подгруппы, ЭИОС и палитры.
- **Гибридная авторизация:** `SecureSessionStore` (Android Keystore AES-GCM,
  access-токен только в памяти), `AuthRepository` (Telegram-бот deep-link
  `zifra42://auth/callback` + прямой вход ЭИОС по HTTPS + исправление русской
  раскладки + debug demo login), `AuthScreen`, `MainActivity` (`singleTask` +
  `onNewIntent`), `AndroidManifest.xml` intent-filter. Серверные `/api/app-auth/*`
  пока не активированы.
- **Уведомления:** `ZifraNotificationChannels` (группа + 4 канала),
  `NotificationActionReceiver` (отложить на 5 мин / скрыть живую пару),
  `ScheduleChangeDetector` (pure diff + InboxStyle), `OngoingLessonNotifier`,
  богатый `LessonReminderWorker` с логотипом, `BigTextStyle` и действиями
  «Отложить на 5 мин» / «Открыть», `scheduleDay` и тестовое уведомление в профиле.
- **Экраны:** `BellsSheet`, живая точка «Сейчас» и 6dp градиентный прогресс-бар
  в `ScheduleCards`, `AnimatedContent` смены дней и сворачивание прошедших пар,
  `widthIn(max = 840.dp)` на планшетах; двухколоночная сводка GPA/посещаемости и
  интерактивные курсы/чаты с `MaterialViewerDialog` в `EiosScreen`; карточка
  аккаунта, `LiveAppearancePreview`, миниатюрные карточки палитр и все настройки
  уведомлений в `ProfileScreen`.
- **Проверки:** `assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`
  - `BUILD SUCCESSFUL`; **44 JVM-теста** (11 suites, 0 failures/errors);
  **9 instrumented-тестов** (2 Room DAO + 5 Schedule UI + 2 Onboarding UI,
  0 failures/errors/skipped); lint **0 errors / 4 warnings**.
  APK: **24 582 119 байт**, SHA-256
  `59f039149b4f83155ef7e50272548961d7dac60c093c907e56b2ce52a496e945`.
- **Скриншоты проверены на `emulator-5582`:** `onboarding-intro.png`,
  `onboarding-group.png`, `onboarding-eios.png`, `onboarding-appearance.png`,
  `home-dark.png`, `bells-sheet.png`, `eios-dark.png`, `profile-dark.png`,
  `auth-screen.png`, `reminder-notification.png`. Logcat без `FATAL EXCEPTION`.
- **Git:** `.agents/` добавлена в `.gitignore` (смешанные лицензии upstream).
  Готово к чистой публикации в `meponqq/zifra42-android`.

## 23.12.2026. Раунд 13: Filament `cockpit.glb`, монограмма `Ц42` и нативные свайпы

- **Уведомления (`Ц42`):** в `ic_stat_zifra.xml` и `ic_launcher_monochrome.xml`
  добавлена монохромная белая геометрическая монограмма `Ц42` (для адаптивной
  иконки масштабирована 0.75 внутри safe zone). `BRAND_ACCENT_COLOR` переведён
  на Graphite `#18181B`. В `LessonReminders.kt` и `ScheduleChangeDetector.kt`
  удалён `largeIcon`, заголовок напоминания изменён на
  `"$pairNumber-я пара через $leadMinutes мин"`, `subText` на короткое время
  начала (`09:55`), `compactText` на `"$title · $room"`.
- **Реальная 3D-модель (`cockpit.glb`):** скопирован
  `webapp_svelte5/public/intro/cockpit.glb` (225 420 байт, SHA-256
  `333A9556095FB6FA2DCC1A967D3224D179CFAB550B5D66564D7FB0487D5AA9B9`) в
  `app/src/main/assets/intro/cockpit.glb`. Подключён **Google Filament 1.82.0**
  (Apache-2.0): `filament-android`, `gltfio-android`, `filament-utils-android`.
  `PhoneScreenCanvas.kt` рисует `786x1572` Canvas-текстуру (2x координат
  Mini App `screenKit`/`display`/`appScreens`) с логотипом `Ц42`.
  `InteractivePhoneStage.kt` рендерит PBR-модель на прозрачном `TextureView`
  с трёхточечным студийным светом, SH `IndirectLight`, удалением плавающих
  нод `Day`/`Schedule`/`Journal`/`Style`, on-demand рендером и безопасным
  2D-fallback для Preview/сбоя GL.
- **Нативные свайпы:** `OnboardingScreen.kt` переведён на `HorizontalPager`
  (непрерывный `pagerOffset` вращает 3D-телефон); `ScheduleScreen.kt` получил
  direction-locked `awaitEachGesture` свайп с демпфированным `translationX`,
  haptic и направленным `AnimatedContent`; `EiosScreen.kt` переведён на
  `HorizontalPager` с двусторонней синхронизацией вкладок и haptic.
- **Найденный дефект шрифтов:** `app/src/main/res/font/onest_*.ttf` имеют
  магические байты WOFF2 (`77 4F 46 32`), из-за чего `ResourcesCompat.getFont`
  бросал `NotFoundException` в `OnboardingScreenUiTest`. В
  `PhoneScreenCanvas.kt` добавлен `safeFont` fallback на настоящие TTF
  `manrope_*` (`00 01 00 00`). Исходные `onest_*.ttf` не менялись.
- **Проверки:** `.\gradlew.bat --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`
  - `BUILD SUCCESSFUL in 1m 16s`, exit code `0`.
  - Unit: **44 tests, 11 suites, 0 failures, 0 errors**.
  - Instrumented (`emulator-5582`): **9/9** (`RoomScheduleCacheTest` 2/2,
    `OnboardingScreenUiTest` 2/2, `ScheduleScreenUiTest` 5/5).
  - Lint: **0 errors, 7 warnings, 1 hint**.
  - APK: **51 217 619 байт**, SHA-256
    `35ac66e39f5eb5936741ba4846d2266dbb606554fb4cbba361de3fb1a8e5d78b`.
- **Скриншоты проверены на `emulator-5582`:** `onboarding-intro.png`,
  `onboarding-group.png`, `onboarding-eios.png`, `onboarding-appearance.png`
  (чистый Filament 3D-рендер `cockpit.glb` на всех 4 шагах) и
  `reminder-notification.png` (монограмма `Ц42` слева в круге `#18181B`, нет
  квадрата справа, `2-я пара через 10 мин · 09:55 · now`,
  `Математический анализ · каб. 312`, кнопки `Отложить на 5 мин` и `Открыть`).
  `logcat AndroidRuntime:E`: пуст.

## 23.12.2026. Раунд 14: настоящий изометрический логотип `Ц42` и TTF `Onest`

- **Иконки из реального `zifra_logo.png`:** удалены упрощённые векторы
  `ic_stat_zifra.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`.
  Из `res/drawable-nodpi/zifra_logo.png` (с отсечением внешней рамки и
  изолированных артефактов, bbox `(34, 26, 126, 134)`) сгенерированы:
  `drawable-mdpi..xxxhdpi/ic_stat_zifra.png` (24..96 px, чистый белый
  силуэт с сохранением граней), `drawable-nodpi/ic_launcher_foreground.png`
  (432x432, металлический 3D-логотип) и `drawable-nodpi/ic_launcher_monochrome.png`
  (432x432, белый силуэт).
- **Шрифты `onest_*.ttf`:** все 4 файла сконвертированы `fontTools.ttLib.TTFont`
  из WOFF2 в настоящий TrueType TTF (`magic=00010000`, 658 глифов, ~66 КБ).
- **GitHub Actions:** run `51257781905` (коммит `1fc0ccf`) завершился `success`.
- **Проверки:** `.\gradlew.bat --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:connectedDebugAndroidTest`
  - `BUILD SUCCESSFUL in 1m 1s`, exit code `0`.
  - Unit: **44 tests, 11 suites, 0 failures, 0 errors**.
  - Instrumented (`emulator-5582`): **9/9** (`RoomScheduleCacheTest` 2/2,
    `OnboardingScreenUiTest` 2/2, `ScheduleScreenUiTest` 5/5).
  - Lint: **0 errors, 7 warnings, 1 hint**.
  - APK: **51 723 115 байт**, SHA-256
    `6da0d26d2666d440c7b35f71ba39d57584b71d299ba085f265f5ae8339a5c4d1`.
- **Скриншоты проверены на `emulator-5582`:** `reminder-notification.png`
  (настоящий изометрический `Ц42` в тёмном круге `#18181B` слева, текст и
  кнопки без обрезания) и `onboarding-intro.png` (реальный `cockpit.glb` +
  настоящий TrueType `Onest`). `logcat AndroidRuntime:E`: пуст.

## История первой переработки

Дата: 23.12.2026, около 04:20 МСК. Этап: завершение первой крупной
переработки Android-клиента и документации. Работа локальная, без коммитов,
пушей, релизов и изменений production.

## Сделано в этой сессии

- Полностью заменён визуал: удалён мятный `ZifraCore` и hero-каркас,
  добавлена Graphite-дизайн-система.
- Создано 6 палитр, 4 режима темы, Onest + 3 альтернативных шрифта с
  лицензиями; 24 Compose Preview; новая навигация и экраны Главная/ЭИОС/
  Профиль; debug UI Gallery.
- Реализован функциональный UI расписания: день/неделя, выбор группы и
  подгруппы, 7-дневная лента, месячный календарь, карточки всех состояний,
  прогресс, перемена с обратным отсчётом, detail sheet, share и копирование
  кабинета. Реальные данные заблокированы отсутствием auth, demo включён
  только в debug.
- Переиспользуемые компоненты: `ZifraScaffold`, `ZifraBottomNavigation`,
  `ZifraButton`, `ZifraIconButton`, `ZifraSegmentedControl`, `ZifraTextField`,
  `ZifraSwitch`, `ZifraCard`, `ZifraListItem`, `ZifraDialog`,
  `ZifraBottomSheet`, `ZifraEmptyState`, `ZifraErrorState`,
  `ZifraLoadingState`, `ZifraSkeleton`, `ZifraCalendar`, `ZifraLessonCard`,
  `CurrentLessonCard`, `NextLessonCard`, `BreakIndicator`, `ScheduleTimeline`,
  `WeekCalendar`, `DateSelector`, `GradeCard`, `AssignmentCard`,
  `DeadlineIndicator`, `CourseCard`, `ChatBubble`, `AttachmentPreview`,
  `NotificationCard`, `SettingsItem`, `ThemeSelector`,
  `InteractiveBottomSheet`.
- Установлены 27 Agent Skills в `.agents/skills/` и Android CLI уже
  существовавший в SDK. Выполнен `android init`.
- Изучены 7 open-source проектов и OpenUI; создан `docs/UI_REFERENCES.md`.
- Создана/обновлена постоянная память: `AGENTS.md`, `ROADMAP.md`,
  `docs/PROJECT_CONTEXT.md`, `ARCHITECTURE.md`, `DESIGN.md`,
  `DESIGN_SYSTEM.md`, `FEATURE_PARITY.md`, `API_MAPPING.md`, `DECISIONS.md`,
  `KNOWN_ISSUES.md`, `SKILLS.md`, `UI_REVIEW.md`, `SESSION_STATE.md`,
  `HANDOFF.md`, README.
- Удалены устаревшие исходники старого каркаса (home/settings/theme/backend,
  старые тесты), старые скриншоты заменены.

## Последние проверки

Последний полный прогон после финальных правок:

- `.\gradlew.bat --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`
  - `BUILD SUCCESSFUL`.
- JVM-тесты: **18 tests, 0 failures, 0 errors, 4 suites**.
- lint: **0 errors, 4 warnings** (`AndroidGradlePluginVersion`,
  `NewerVersionAvailable` ×2, `ObsoleteSdkInt` для `mipmap-anydpi-v26`).
- debug APK: `app/build/outputs/apk/debug/app-debug.apk` (23 352 207 байт,
  SHA-256 `0256e3533b5ee832ae1d8a8f471fa915a5b0f1aea15c67d52fc10a15a774eaa9`;
  не считать это релизом).
- Preview: `preview list :app` - 24; все 24 отрендерены в
  `build/ui-review/iterations/preview-final3/` через Android CLI
  1.1.17205650.
- AVD `ZifraAndroidQA` (Android 35, 1080x2400 @420dpi): установлен debug APK;
  просмотрены dark Home, Light/OLED после реальной смены в профиле,
  Profile, EIOS demo, Gallery, неделя, шторка групп, шторка календаря,
  detail sheet, fontScale 2.0. Logcat без `FATAL EXCEPTION`.
- Проверка на физическом телефоне, TalkBack, Accessibility Scanner,
  landscape/планшет, 90/120Гц, батарея и cold start не проводились.

## Что изменено

Новый код: `core/{model,data,datastore,designsystem,network}`,
`feature/{schedule,eios,profile,gallery}`, обновлённые `ui/ZifraApp.kt`,
`ui/navigation/AppDestination.kt`, `AppContainer.kt`, debug previews и тесты.
Удалены `ui/home`, `ui/settings`, `ui/theme`, `ui/components/ZifraVisuals.kt`,
`data/backend`, `data/settings` и старые тесты.

Документы: см. список выше. `.agents/skills` - 27 каталогов.
`third_party/fonts` - 4 OFL-файла; `third_party/manrope/OFL.txt` сохранён.
Шрифты `res/font` - 16 статических TTF (4 семейства × 4 веса).

## Блокеры и долг

- Серверный `app-auth` отсутствует; `AppContainer.sessionToken=null`.
  Release-клиент показывает состояния входа, реальные данные не загружаются.
- EIOS, offline-кэш, уведомления/WorkManager, Glance, viewer, onboarding,
  linked account, ICS и адаптивный rail не реализованы.
- `docs/FEATURE_PARITY.md` и `ROADMAP.md` отражают это явно.
- Upstream OpenUI skill без явной лицензии; не публиковать каталог skills без
  решения этого вопроса.
- `KNOWN_ISSUES.md` перечисляет технические долги и ранее отклонённые
  подходы (мятный `ZifraCore`, React/WebView, OpenUI runtime, выдуманный auth).

## Следующая конкретная задача

1. Синхронизировать корневые `docs/SESSION_HANDOFF.md`, `PLAN.md` и
   `AGENTS.md` приватного репозитория с этой новой памятью (если сессия
   продолжится в корне), сохранив старую историю в архиве, а не удаляя её.
2. Продолжить по `ROADMAP.md`: реальный app-auth (требует доступов
   владельца) или независимые UI-задачи - адаптивный rail, onboarding,
   WorkingManager-напоминания, Room-кэш, MaterialViewer, затем новые
   скриншот-тесты и TalkBack.
3. Не коммитить/не пушить/не деплоить без отдельного разрешения.

## Обновление, раунд 1 (23.12.2026, ~04:45 МСК)

- Добавлены локальные напоминания о выбранной паре: WorkManager 2.12.0,
  `LessonReminderScheduler`, `LessonReminderWorker`, канал
  `zifra_lesson_reminders`, permission `POST_NOTIFICATIONS`, кнопка в detail
  sheet. Кнопка только для будущей неотменённой пары; повторное нажатие
  заменяет уникальное задание пары.
- На AVD проверено реально: время переведено root-командой на 02:50 UTC
  (09:50 Asia/Novokuznetsk), в карточке пары 09:55 нажата кнопка; так как
  триггер 09:45 уже прошёл, задержка стала нулевой; WorkManager показал
  системное уведомление «Скоро 2-я пара» с дисциплиной, преподавателем,
  кабинетом и временем. `dumpsys notification` подтвердил пакет и канал.
  PNG: `docs/screenshots/reminder-notification.png`.
- JVM-тестов теперь **21** в 5 suites (новый `LessonRemindersTest`). После
  добавления WorkManager: `assembleDebug :app:testDebugUnitTest :app:lintDebug`
  - BUILD SUCCESSFUL, 21/21, lint 0 errors / 4 warnings.
- APK: 23 645 332 байт, SHA-256
  `6066b4cf89aa4f7d9cd036c72eff9e44565551556378124c814719a43ba0c1f1`.
- Проверены только доставка с нулевой задержкой и unit-расчёт; ожидание
  ровно 10 минут на AVD не проверялось. Диалог разрешения POST_NOTIFICATIONS
  выдан через adb; ветка запроса разрешения не прокликнута вручную.
- После проверки эмулятор нужно вернуть на auto_time=1/настоящее время
  (в тестовом AVD часы были переведены на 09:50 колледжа), удалить тестовое
  уведомление и остановить AVD.
- Следующее: адаптивный rail/планшет, onboarding, Room-кэш, MaterialViewer,
  настройки уведомлений, затем UI/screenshot-тесты. Реальный auth остается
  BLOCKED доступов.

## Обновление, раунд 2 (23.12.2026, ~04:50 МСК)

- Добавлен `feature/onboarding/OnboardingScreen.kt`: 4 шага (расписание ->
  группа -> ЭИОС/нативные функции -> палитра), прогресс, «Назад»,
  «Пропустить», «Начать»; палитра применяется сразу. Флаг
  `onboarding_completed` хранится в DataStore; при отсутствии ключа alpha
  показывает знакомство один раз. В профиле «Знакомство» сбрасывает флаг.
- На AVD после `pm clear` пройдены все шаги: выбраны ПИ-241 и Сапфир,
  «Начать» открыл главную с выбранной группой и палитрой; затем «Знакомство»
  из профиля снова открыло шаг 1, «Пропустить» вернул приложение; после
  `am force-stop`/повторного запуска знакомство не показывается.
- Исправлен баг состояния: раньше неявный fallback `hasExistingSettings`
  мог завершить onboarding после записи группы/палитры. Теперь отсутствие
  ключа однозначно означает показ знакомства. Модель и SettingsStore
  обновлены; тестов теперь 21 (удалён временный тест fallback).
- Заменён старый мятный launcher icon и splash: `zifra_icon_background`
  `#0A0A0D`, adaptive foreground - плитка `#141418` со знаком Z `#F5F5F7`
  и monochrome path. После пересборки снят `splash-new.png` (новый Graphite)
  без мятных пикселей.
- Финальная проверка после этих изменений: `assembleDebug`,
  `testDebugUnitTest`, `lintDebug` - BUILD SUCCESSFUL, 21 тест, 0 failures,
  lint 0 errors / 4 warnings. APK: 24 227 946 байт, SHA-256
  `30a69e0b367d2b62ff89206e5d5a0e48d646b22e0a3ed83673c67a0e36486415`.
- Новые постоянные скриншоты: `docs/screenshots/onboarding-intro.png`,
  `onboarding-appearance.png`, `splash-graphite.png`.
- Ограничения: выбор учебного дня/подгруппы и tour-подсказки в onboarding
  не сделаны; в release список групп пуст до реального входа. Выбор группы
  в onboarding работает только на DEMO_DATA в debug.
- Следующее: адаптивный NavigationRail/планшет, Room-кэш, MaterialViewer,
  настройки уведомлений/следующий учебный день, затем UI-тесты/TalkBack.

## Обновление, раунд 3 (23.12.2026, ~04:55 МСК)

- Добавлен адаптивный каркас `ZifraAdaptiveScaffold`: <600dp остаётся
  `ZifraBottomNavigation`, >=600dp создаётся `ZifraNavigationRail` (92dp,
  при fontScale >=1.6 - 76dp icon-only), нижняя панель не создаётся.
  Вкладки, выбранное состояние, Role.Tab, haptic и семантика сохранены.
- На широком экране убран дублирующий бренд «42» из шапки расписания; ширина
  определяется через `LocalWindowInfo.current.containerSize` (lint без
  `ConfigurationScreenWidthHeight`).
- Новый Preview `PreviewHomeTabletRail900` (900x720dp) добавлен и отрендерен
  в `build/ui-review/iterations/preview-tablet/`. `preview list :app` теперь
  находит **25** Preview. Первый рендер нашёл дубль бренда; после фикса
  проверен новый Preview и AVD.
- AVD: `wm size 1800x1200`, `wm density 240` (1200dp), приложение показало
  рельс; нажаты «Профиль» и «Главная», заголовки сменились. Снят
  `docs/screenshots/tablet-home.png`; телефонный вид 411dp не регрессировал
  в этой проверке (Preview). После теста `wm size/density reset`, AVD
  остановлен.
- Финальный прогон: `assembleDebug :app:testDebugUnitTest :app:lintDebug`
  - BUILD SUCCESSFUL, **21 тест**, 0 failures, 5 suites, lint 0 errors /
  4 warnings. APK: 24 227 946 байт, SHA-256
  `c6a428ac82937d7cebff3a0420268b6427cd918c6497dc659a63b0c195cce679`.
- Ограничения: планшетный контент одноколоночный (нет list-detail), landscape
  телефона, large text на планшетном AVD, сохранение позиции при process
  death не проверялись.
- Следующее: Room-кэш, MaterialViewer, настройки уведомлений/следующий
  учебный день, затем Compose UI-тесты/TalkBack. Реальный auth - BLOCKED
  до серверных endpoints и доступов.
