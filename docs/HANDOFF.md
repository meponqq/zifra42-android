# HANDOFF: передача Android-проекта

Краткая инструкция новому агенту. Начни с `AGENTS.md`, затем этот файл и
`SESSION_STATE.md`.

**Актуально, 23.12.2026.** Завершён Graphite UI Refinement для шторки
занятия. Приоритет - визуальное качество. [Матрица AVD и аудит](UI_REVIEW.md)
и [контрольная сборка](SESSION_STATE.md) находятся в начале этих документов.
По решению владельца копирование выполняется тапом по строке кабинета.
Отдельной кнопки нет. Служебные подписи вроде «Дистант» без номера или
ссылки отображаются обычным текстом. Остальные замечания аудита не являются
разрешением менять бизнес-логику или добавлять новые функции.

**Дополнение, раунд 4.** После визуального refinement добавлен Room-кэш
расписания и исправлены три пункта аудита: недельный счётчик (уникальные
пары без фильтра по текущим часам для чужих дат), повторный тап выбранной
группы в onboarding (подгруппа не сбрасывается) и иконка Share только для
`dataAvailable`. Владелец сказал «доделывай» и «поубирай лишнее»; изменения
другого агента в `ScheduleSheets.kt`, UI-документации и снимках сохранены.

**Дополнение, раунд 6.** Добавлен полноэкранный `MaterialViewer`: PDF через
системный `PdfRenderer`, локальные изображения через BitmapFactory, pinch
zoom/double tap, перелистывание, download и ShareSheet через FileProvider.
Debug UI Gallery открывает встроенный 2-страничный demo PDF. На AVD проверены
страницы 1/2 -> 2/2 и скачивание в `Downloads/Zifra 42`; zoom, Share и
image-путь не UI-тестированы. Реальные EIOS-вложения и remote URL не подключены.

**Дополнение, раунд 16.** Переработана шторка шага 2 на 3D-экране
(`PhoneScreenCanvas.kt`): убран перекрывающий блок 3 пар, полная 6-дневная
лента открыта над цельной шторкой звонков/деталей (синхронной с `CollegeTime`:
`15:10-16:25`, `16:35-17:50`, `breakAfter=40`, `09:55 - 16:25`), добавлены
векторные иконки, глубокий OLED-контраст Filament (`baseColorFactor(0)`,
`emissiveFactor(1.18)`), async preload `cockpit.glb` на `Dispatchers.IO` и
`pause()`/`resume()`. Выполнена фоновая оптимизация (`repeatOnLifecycle` для
1s-таймера, минутного тикера и прогресс-бара, перечитывание
`ANIMATOR_DURATION_SCALE`/`isPowerSaveMode` на `ON_RESUME`). Добавлены: живой
`BellsSheet` с 4-нотным звонком `AudioTrack`, личные заметки
(`LessonNotesStore`), `HorizontalPager`-календарь, `MaterialViewer` с
`detectTransformGestures` и `ACTION_VIEW`, shimmer на `ZifraSkeleton`, выбор
группы из профиля, сохранение прокрутки вкладок, Home Screen AppWidget
(`ZifraScheduleWidgetProvider`), 4 app shortcuts, `profileinstaller:1.4.1`,
opt-in `-PreleaseAbiSplits=true`, `AppUpdater` (GitHub Releases + потоковая
проверка SHA-256) и `.github/workflows/release.yml`. Итог: **63 JVM-теста**
(15 suites), **12 instrumented-тестов** (прогон до 5-строчной синхронизации
демо-звонков в `PhoneScreenCanvas.kt`), lint `0 errors / 9 warnings / 2 hints`,
APK `51 646 167` байт, SHA-256
`f8ef116cd87fa27e843b868af6ae65db4aeffe1cb51c62b688cd56b828d92bdc`.
Live AVD стресс-тест (`emulator-5582`): `BG_LOG_LINES=0` за 5 с в фоне,
HOT relaunch `164ms`, `Activities: 1 -> 1`, `AppContexts: 5 -> 5`,
`Native Heap 17312 -> 21148 KB`, `TOTAL PSS 137751 -> 152512 KB`,
`gfxinfo` (589 кадров): jank `28.52%`, `50p 36ms`, `90p 65ms`, `95p 85ms`,
`99p 150ms`; `AndroidRuntime:E` и `Filament:E` пустые. Все 3 предыдущих CI
прогона (`51257781905`, `51259336631`, `51262970908`) завершились `success`.

**Дополнение, раунд 15.** Завершены story-онбординг, нативная физика касаний
(`ZifraHaptics`, `PhoneRaycast`, `DeviceTiltSensor` с `ON_PAUSE`/`ON_RESUME`)
и оптимизация анимаций под все классы Android-устройств по `docs/UI_REFERENCES.md`
и скиллам `jetpack-compose-performance`, `compose-animations`,
`compose-performance`: `ZifraMotionPolicy` (`HIGH`/`BALANCED`/`LOW_POWER`,
`ANIMATOR_DURATION_SCALE`, `isPowerSaveMode`, `isLowRamDevice`), 3-slot direct
`ByteBuffer` ring и on-demand `Choreographer` в Filament, переиспользование
`Path`/`Paint`/`LinearGradient` в `PhoneScreenCanvas`, `snapshotFlow` и
`rememberUpdatedState`, `drawWithCache`/`graphicsLayer` в расписании,
карточках, доке, ЭИОС и `MaterialViewer`. Исправлен цвет свотча `Графит`
(`preview.accent`). Итог: 54 JVM-теста (13 suites), 10 instrumented-тестов
(2 Room + 5 Schedule UI + 3 Onboarding UI), lint 0 errors / 5 warnings /
2 hints, APK 51 723 115 байт, SHA-256
`4c4c3890aa6519943ceddef87caf30d7a564eb4ee35331e5c597daa0ac6d74c6`.
В debug на программном AVD `dumpsys gfxinfo` (356 кадров) показал 50p 34ms /
90p 61ms / 95p 101ms / 99p 300ms (141 janky); аппаратный GPU и release R8
требуют проверки на физическом устройстве.

**Дополнение, раунд 12-14.** Для уведомлений (`drawable-mdpi..xxxhdpi/ic_stat_zifra.png`)
и адаптивной иконки (`ic_launcher_foreground.png`, `ic_launcher_monochrome.png`)
используется настоящий изометрический логотип `Ц42`, вырезанный из
`zifra_logo.png` (Graphite `#18181B`, без `largeIcon` справа, заголовок
`2-я пара через 10 мин · 09:55`). Все 4 файла `res/font/onest_*.ttf`
сконвертированы из WOFF2 в настоящий TrueType TTF (`00 01 00 00`, 658 глифов).
Онбординг работает на реальной PBR-модели `assets/intro/cockpit.glb` через
**Google Filament 1.82.0** (Apache-2.0) и `PhoneScreenCanvas.kt` (`786x1572`).
Добавлены нативные свайпы (`HorizontalPager` в onboarding/ЭИОС, direction-locked
свайп с живым откликом и направленным `AnimatedContent` в расписании).
Проверено на `emulator-5582`: 44 JVM-теста (11 suites), 9 instrumented-тестов
(2 Room + 5 Schedule UI + 2 Onboarding UI), lint 0 errors / 7 warnings / 1 hint,
APK 51 723 115 байт, SHA-256
`6da0d26d2666d440c7b35f71ba39d57584b71d299ba085f265f5ae8339a5c4d1`.
CI run `51257781905` (коммит `1fc0ccf`) завершился `success`. Серверные
`/api/app-auth/*` ожидают активации на бэкенде.

## Где мы

23.12.2026 сделана первая крупная переработка публичного Android-клиента
Zifra 42 в `D:\zifra42bot\android_app`. Всё локально, не закоммичено и не
опубликовано. Владелец потребовал:

- выбросить мятный шаблон и Canvas-сцену `ZifraCore`;
- вернуть визуальную идентичность старого Graphite Mini App;
- сделать главный экран расписанием и реально работающим интерфейсом;
- установить Android CLI и 27 Agent Skills, использовать их;
- изучить открытые UI-референсы и OpenUI, задокументировать;
- сделать постоянную память проекта, UI Gallery и честные отчёты.

## Что уже работает

- Graphite-тема и палитры, Onest/Manrope/Inter/Montserrat, сохранение
  настроек DataStore, темы Light/Dark/OLED/System.
- Навигация: Главная / ЭИОС / Профиль; debug-вкладка Галерея.
- Расписание: выбор группы/подгруппы, день/неделя, 7-дневная лента,
  календарь, карточки всех состояний, прогресс, перемена, detail sheet,
  share, копирование кабинета, pull-to-refresh/свайпы. В detail sheet
  работает «Напомнить за 10 минут» через WorkManager и системный канал.
- Onboarding из 4 шагов с прогрессом, выбором demo-группы и палитры;
  «Пропустить»/«Начать» сохраняют флаг в DataStore, в профиле есть повтор
  «Знакомство». Launcher icon и splash теперь Graphite, без старого мятного Z.
- Room 2.8.5 + KSP: `RoomScheduleCache` хранит день/неделю (TTL 30 дней);
  при сетевой/серверной ошибке показывает кэш с offline-флагом и временем.
  `LoadResult.Failure.cached/cachedWeek`, ViewModel восстанавливает данные.
- `MaterialViewer`: полноэкранный локальный PDF/изображение, zoom, страницы,
  download, ShareSheet через FileProvider; debug-демо в UI Gallery.
- Адаптивная навигация: <600dp нижняя панель, >=600dp `ZifraNavigationRail`;
  Preview 900x720 и AVD 1200dp проверены; контент пока одноколонный.
- 25 Preview, debug UI Gallery, 44 unit-теста + 9 instrumented-тестов
  (2 Room + 5 Compose UI расписания + 2 Compose UI onboarding),
  зелёный build и lint 0 errors / 7 warnings / 1 hint.
- ЭИОС в demo: 4 вкладки и синтетические примеры; не реальный сервер.
- Документы памяти и `docs/UI_REFERENCES.md`.

## Что нельзя ломать

1. Визуальную идентичность: Graphite, Onest, спокойная плотность, без hero,
   без неона, без Canvas-сферы.
2. `BuildConfig.DEBUG`-ограничение demo и явную метку «демо». Не
   показывать фиктивные данные в release.
3. Разделение состояний `empty` / `error` / `pending` / `eios_required` /
   `unauthorized`. Не сваливать их в пустой список.
4. `ScheduleViewModel` + `StateFlow`, DataStore как единственный источник
   темы/настроек. Не дублировать тему локальным состоянием в production.
5. Безопасность: не логировать токены/initData, не подделывать Telegram
   initData, не добавлять выдуманные endpoints.
6. GPL-3.0-only и OFL-шрифты. Не копировать чужой код/бренды.
7. Коммит/пуш/деплой только с отдельного явного разрешения.

## Что нужно сделать дальше (по приоритету)

1. **Корневая память уже синхронизирована 23.12.2026** (см.
   `D:\zifra42bot\docs\SESSION_HANDOFF.md`). Если правишь её снова - не
   откатывай архив.
2. **Приоритет UI.** Аудит выявил обрезанные подписи при 200% (профиль,
   подгруппы, ЭИОС), ширину планшетной ленты и системные значки после
   галереи. Room-кэш уже подключён. Следующие независимые задачи:
   уведомления об изменениях, повторяющиеся/настраиваемые напоминания,
   MaterialViewer,
   календарная сетка с paging, тесты scroll/talkback, скриншот-тесты.
3. **Реальный app-auth: BLOCKED.** Нужны серверные `/api/app-auth/*`,
   BotFather package `ru.zifra42.app`/SHA-256/redirect, `read:packages` для
   Telegram SDK, серверное хранилище refresh. Без этого не выдавать
   `sessionToken=null` за готовность. EIOS write-действия не включать без
   реального API и явного UX.

## Проверенные команды

См. `AGENTS.md`. Коротко:

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
cd D:\zifra42bot\android_app
.\gradlew.bat --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Эмулятор: AVD `ZifraAndroidQA`, `emulator.exe -avd ZifraAndroidQA -no-window
-no-audio -no-boot-anim -gpu swiftshader_indirect`; serial брать из
`adb devices` (на машине могут быть и другие AVD). Не убивать чужой эмулятор.
PNG снимать в `/sdcard` и `adb pull`, не через PowerShell `>`.

Preview CLI: `...\cmdline-tools\latest\bin\android.exe preview list :app
--build-working-dir D:\zifra42bot\android_app`. Прямой PowerShell-пайп может
зависнуть; использовать `Start-Process` с файловыми stdout/stderr. 25
Preview: 24 в `build/ui-review/iterations/preview-final3/`, планшетный в
`preview-tablet/`.

## Документы, которые надо прочитать

- `AGENTS.md` - правила.
- `docs/SESSION_STATE.md` - свежие результаты и долг.
- `ROADMAP.md` - план с чекбоксами.
- `docs/DESIGN.md` - визуальная система, запреты.
- `docs/ARCHITECTURE.md` - слои и потоки.
- `docs/FEATURE_PARITY.md`, `docs/API_MAPPING.md`, `docs/KNOWN_ISSUES.md`,
  `docs/DECISIONS.md`.
- `docs/UI_REFERENCES.md` - что и откуда взято, лицензии.
- `docs/SKILLS.md` - 27 навыков и как ими пользоваться.
- `docs/UI_REVIEW.md` - что уже проверено и где снимки.

## Известный риск

Рабочее дерево `android_app` грязное после переработки (много новых файлов
и удалений старых). Не запускать `git reset`, `git clean`, `git checkout .`
или `git stash` без разбора: это уничтожит текущую работу. Не пушить
`.agents/skills/openui` без решения вопроса лицензии upstream.
