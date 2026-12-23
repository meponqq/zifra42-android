# Zifra 42 Android: ROADMAP

Состояние на 23.12.2026. Отметка `[x]` означает, что результат есть в рабочем
дереве и проверен хотя бы сборкой/тестом; для визуальных вещей - ещё
скриншотом или Preview. Реальное подключение к серверу не считается
выполненным, пока для него нет auth и подтверждённого ответа API.

- [x] Раунд 16: цельная шторка звонков/деталей в 3D-телефоне (без перекрытия
  ленты из 6 дней, OLED-контраст Filament, синхронные с `CollegeTime` звонки
  `15:10-16:25` / `16:35-17:50`, async `cockpit.glb` и `pause()`/`resume()`),
  `repeatOnLifecycle` для фоновой тишины, живой `BellsSheet` с 4-нотным
  звонком `AudioTrack`, заметки `LessonNotesStore`, `HorizontalPager`-календарь,
  `MaterialViewer` (`detectTransformGestures` + `ACTION_VIEW`), shimmer на
  `ZifraSkeleton`, выбор группы из профиля, сохранение прокрутки вкладок,
  Home Screen AppWidget, 4 app shortcuts, `profileinstaller:1.4.1`,
  `-PreleaseAbiSplits=true`, `AppUpdater` (GitHub Releases + SHA-256) и
  `.github/workflows/release.yml`. 63 JVM-теста (15 suites), 12 instrumented-
  тестов, live AVD стресс-тест (`BG_LOG_LINES=0`, `Activities: 1 -> 1`,
  `99p 150ms`), lint 0 errors / 9 warnings / 2 hints.
- [x] Раунд 15: Story-онбординг с синхронным 1:1 Filament 3D-экраном,
  `ZifraHaptics`, `PhoneRaycast` (прямые тапы по 3D-экрану + glass ripple +
  360° обзор двойным тапом), `DeviceTiltSensor` с `ON_PAUSE`/`ON_RESUME`,
  адаптивная политика анимаций `ZifraMotionPolicy` (`HIGH`/`BALANCED`/
  `LOW_POWER`, `ANIMATOR_DURATION_SCALE`, `isPowerSaveMode`, `isLowRamDevice`),
  3-slot direct `ByteBuffer` ring и on-demand `Choreographer` в Filament,
  `Path`/`Paint`/`LinearGradient` кэш в `PhoneScreenCanvas`, `snapshotFlow`,
  `rememberUpdatedState`, `VelocityTracker` flick + peeking chevron в
  расписании, `drawWithCache`/`graphicsLayer` в `ScheduleCards`/
  `ZifraComponents`/`EiosScreen`/`MaterialViewer`, исправлен цвет свотча
  `Графит`. 54 JVM-теста (13 suites), 10 instrumented-тестов, lint 0 errors /
  5 warnings / 2 hints.
- [x] Раунд 12-14: реальный изометрический логотип `Ц42` из `zifra_logo.png`
  для уведомлений (`ic_stat_zifra.png` mdpi..xxxhdpi, `#18181B`, без `largeIcon`
  справа, заголовок `2-я пара через 10 мин · 09:55`) и адаптивной иконки
  (`ic_launcher_foreground.png`, `ic_launcher_monochrome.png`), конвертация
  `res/font/onest_*.ttf` из WOFF2 в настоящий TTF (`00 01 00 00`, 658 глифов),
  реальная 3D-модель `assets/intro/cockpit.glb` на **Google Filament 1.82.0**
  (Apache-2.0) с `PhoneScreenCanvas` (`786x1572`), нативные свайпы
  (`HorizontalPager` в onboarding/ЭИОС, direction-locked свайп + живое
  смещение в расписании), `BellsSheet`, гибридный экран входа
  (`AuthScreen` + `AuthRepository` + `SecureSessionStore` AES-GCM), 4 канала
  уведомлений с кнопкой «Отложить на 5 мин», `ScheduleChangeDetector`,
  `OngoingLessonNotifier`, живой предпросмотр и мини-карточки палитр в профиле,
  44 JVM-теста + 9 instrumented-тестов, lint 0 errors / 7 warnings / 1 hint,
  CI run `51257781905` `success`.
- [ ] Серверные `/api/app-auth/*` и реальная выдача токенов (ожидает бэкенд).

## 01. Окружение

- [x] Определён проект `D:\zifra42bot`, Android-репозиторий `android_app`.
- [x] Git, PowerShell, winget, JDK 21, Android SDK API 37.2, build-tools
  36.0.0, ADB, emulator AVD `ZifraAndroidQA`, Gradle Wrapper 9.6.0.
- [x] Android Studio не установлена; сборка и Preview CLI работают без неё.
- [x] `android --version` = 1.1.17205650 (cmdline-tools latest); выполнен
  `android init`; PATH не меняли глобально, PATH задаётся в командах.
- [x] Эмулятор Android 35 (API 35) 1080x2400 @420dpi; физический телефон не
  использовался.
- [x] Vision-просмотр PNG доступен (`read_image`), изображения реально
  просмотрены.

## 02. Android CLI и инструменты

- [x] `android init`, `android skills list`, `android preview list :app`,
  `android preview render :app --fqn=... -o ...`.
- [x] `preview list :app` нашёл 24 Compose Preview; `PreviewHomeDark393`
  отрендерен в PNG Android CLI.
- [x] Установлен официальный skill `android-cli`.
- [x] Зафиксирован обход зависания PowerShell-пайпа: stdout/err CLI
  перенаправлять в файл через `Start-Process`, читать файл после выхода.
- [ ] Полный прогон рендера всех Preview и скрипт автоматизации - следующий
  шаг QA.

## 03. Agent Skills

- [x] `.agents/skills/`: официальные Google `android-cli`, `edge-to-edge`,
  `navigation-3`, `jetpack-compose-performance`, `testing-setup`.
- [x] `mobile-android-design` (wshobson/agents).
- [x] Десять layout-скиллов tawhidmonowar/android-design-skills.
- [x] Девять Compose/Kotlin-скиллов Chris Banes.
- [x] `android-accessibility` (GuillemRoca).
- [x] `openui` установлен вручную из thesysdev/skills, frontmatter проверен.
- [x] Нет дубликатов имён; 27 каталогов. Метаданные проверены скриптом.
- [x] `docs/SKILLS.md` создан.
- [ ] Уточнить лицензию thesysdev/skills перед публичным распространением
  каталога skill-файлов (в upstream нет LICENSE); runtime OpenUI не нужен.

## 04. Аудит старого Mini App

- [x] Прочитаны маршруты/навигация Svelte (`navigation.ts`, `App.svelte`),
  `BottomDock.svelte`, stores расписания/настроек/ЭИОС, `twa.ts`,
  `bells.ts`, `time.ts`, `premium.css`, `settings.svelte.ts`.
- [x] Просмотрены сохранённые скриншоты Mini App: welcome, intro, group
  schedule, формы входа, курсы, календарь.
- [x] Составлена матрица `docs/FEATURE_PARITY.md` по крупным функциям.
- [ ] Дочитать оставшиеся крупные компоненты (`JournalView`, `ChatView`,
  `CoursesView`, `ProfileView`, `OnboardingWizard`) построчно и дополнить
  детальные строки матрицы.

## 05. API и документация

- [x] Сверены реальные маршруты `server_rs/src/main.rs`.
- [x] `docs/API_MAPPING.md`: методы, параметры, статус Android-интеграции.
- [x] Публичный OpenAPI в `api_docs` по-прежнему содержит только реально
  доступный `/api/health`; app-auth остаётся черновиком.
- [ ] Серверные `/api/app-auth/*` и Keystore-поток - BLOCKED до решения
  владельца и доступов BotFather/GitHub Packages.

## 06. Визуальная идентичность и дизайн-система

- [x] Отказались от мятной альфы и Canvas-ядра `ZifraCore`; файл удалён.
- [x] `ZifraTheme`, `ZifraColors`, `ZifraTypography`, `ZifraShapes`,
  `ZifraSpacing`, `ZifraMotion`, `ZifraElevation`, `ZifraIcons`.
- [x] 6 палитр × LIGHT/DARK/AMOLED/SYSTEM; default DARK Graphite.
- [x] Onest + Manrope/Inter/Montserrat, статические 400/500/600/700;
  лицензии OFL в `third_party/fonts`.
- [x] Контрастные проверки `ZifraColorsTest` для всех палитр/режимов.
- [x] `docs/DESIGN.md`; `DESIGN.md` и `docs/DESIGN_SYSTEM.md` - указатели.
- [x] `docs/UI_REFERENCES.md` по 7 open-source репозиториям и OpenUI.

## 07. Компоненты и UI Gallery

- [x] `ZifraScaffold`, `ZifraBottomNavigation`, `ZifraButton`,
  `ZifraIconButton`, `ZifraSegmentedControl`, `ZifraTextField`, `ZifraSwitch`,
  `ZifraCard`, `ZifraListItem`, `ZifraDialog`, `ZifraBottomSheet`,
  `ZifraEmptyState`, `ZifraErrorState`, `ZifraLoadingState`, `ZifraSkeleton`.
- [x] `ZifraLessonCard`, `CurrentLessonCard`, `NextLessonCard`,
  `BreakIndicator`, `ScheduleTimeline`, `WeekCalendar`, `DateSelector`,
  `ZifraCalendar`.
- [x] `GradeCard`, `AssignmentCard`, `DeadlineIndicator`, `CourseCard`,
  `ChatBubble`, `AttachmentPreview`, `NotificationCard`, `SettingsItem`,
  `ThemeSelector`, `InteractiveBottomSheet`.
- [x] Press-scale 0.985/100ms, disabled-state токены, tabular digits.
- [x] Debug-only `UIGalleryScreen`: темы, палитры, шрифт, масштаб, ширина
  320/360/393/412dp, типографика, карточки, календарь, ЭИОС-компоненты,
  состояния, контролы, интерактивная шторка.
- [ ] `MaterialViewer` как полноценный компонент - после реализации viewer.
- [ ] Автотесты скриншотов/инструментальные Compose UI-тесты.

## 08. Главная навигация

- [x] Три раздела: Главная, ЭИОС, Профиль; debug добавляет Галерею.
- [x] Кастомная плавающая панель со скользящим пружинным индикатором,
  подписями, мягкой подсветкой, 48dp+ тапами, system navigation inset.
- [x] `ZifraScaffold` отдаёт PaddingValues, контент не перекрыт панелью.
- [x] Вкладки в Navigation 3, общий ScheduleViewModel, SaveableStateHolder.
- [x] Predictive Back настроен через `enableOnBackInvokedCallback`/NavDisplay;
  на корне передаётся системе.
- [ ] Проверить сохранение позиции прокрутки и процесса смерти.
- [x] Адаптивный `ZifraNavigationRail` при ширине >= 600dp: те же вкладки
  вертикально, скрытая нижняя панель, выбранный пункт и large-text
  icon-only. Preview 900dp и AVD 1800x1200 @240dpi (1200dp), навигация
  Профиль/Главная проверена; телефон 411dp не изменился.

## 09. Главная: расписание

- [x] Заголовок: знак 42, группа/подгруппа, выбор, дата, Сегодня, День/Неделя,
  горизонтальная неделя, полный календарь, сводка, стрелки, share.
- [x] Карточка: номер пары, время начала/конца, дисциплина, преподаватель,
  кабинет, подгруппа, онлайн/самостоятельная, замены, отмены.
- [x] Состояния PAST/CURRENT/NEXT/UPCOMING/CANCELLED; подсветка текущей,
  прогресс leaf-эффектом, осталось минут; следующая - «Далее» и время до
  начала; разделители перемены с отсчётом.
- [x] Graphite UI Refinement для подробностей занятия. Заголовок с
  дисциплиной, время, преподаватель, кабинет, подгруппа, замена, отмена.
  Копирование по строке кабинета, отправка и напоминание. Сравнение на
  AVD в двух темах, размерах и масштабах в [UI_REVIEW.md](docs/UI_REVIEW.md).
- [x] Pull-to-refresh, свайп влево/вправо меняет дату, skeleton, empty,
  error, pending, unauthorized, offline-cached UI.
- [x] Empty: «Пар нет - свободный день»; pending: «Уточняем расписание»;
  ошибки с кнопкой «Повторить»; при обновлении старые данные не стираются.
- [x] `DemoData` синтетическое расписание 3 групп, будни/суббота/пустое
  воскресенье, подгруппы, замена, отмена.
- [x] Unit-тесты моделей, времени, timeline, DTO, ошибок RemoteRepository.
- [ ] Реальные данные: BLOCKED отсутствием нативной сессии/app-auth.
- [x] Room 2.8.5 + KSP: дневной/недельный кэш в `zifra_schedule_cache.db`,
  TTL 30 дней, fallback только для сетевых/серверных ошибок; JVM 8 тестов и
  instrumented Room-тест (2) прошли. Реальный источник с токеном не проверен.
- [x] Напоминание о выбранной будущей паре за 10 минут: WorkManager 2.12.0,
  `POST_NOTIFICATIONS`, уникальное задание, реальная доставка на AVD.
- [ ] Уведомления об изменениях и дедлайнах, повторяющиеся напоминания,
  настройка времени/тумблеры, датацентричный заголовок уведомлений,
  следующий учебный день в empty-state.
- [ ] Выбор группы из серверного `/api/groups` в demo/real, проверка
  подгрупп по метаданным; сейчас список demo и подгруппа 0/1/2.
- [ ] Реальный API-тест на staging/эмуляторе с токеном (когда появится).

## 10. ЭИОС

- [x] Внутренние вкладки Оценки/Задания/Курсы/Чат и demo-примеры всех
  четырёх; явная метка «демо».
- [x] В release/demo-off показывается состояние «ЭИОС пока не подключён».
- [x] Переиспользуемые `GradeCard`, `AssignmentCard`, `CourseCard`,
  `ChatBubble`, `AttachmentPreview`.
- [ ] Реальные ViewModel/Repository для `/api/eios/data`, `/marks`,
  `/deadlines`, `/courses`, `/course_details`, `/chat/*`, вложений.
- [ ] Фильтры, поиск, детали, история, вложения, чат-потоки и SSE.
- [ ] Любые операции отправки только при наличии реального API; не выдумывать.
- [ ] Автопрохождение и решение оцениваемых тестов запрещены политикой.

## 11. Просмотр материалов

- [x] Полноэкранный `MaterialViewer`: PDF (системный `PdfRenderer`) и локальные
  изображения, pinch zoom, double tap, pan/reset, download, ShareSheet;
  `Dialog` перекрывает нижнюю навигацию. QA: AVD страница 1/2 -> 2/2,
  download `Download/Zifra 42/Лекция_04.pdf`. Zoom/Share не автоматизированы.
- [x] Индикатор загрузки, ошибки, безопасные `content://`/FileProvider
  (`cache-path materials`). Внешнее приложение не сделано.
- [x] Новая PDF-библиотека не добавлялась: используется штатный
  `android.graphics.pdf.PdfRenderer`; Coil уже был в проекте.
- [ ] Реальное EIOS-вложение/remote URL, полный набор состояний документа,
  внешнее приложение, тесты image-пути.

## 12. Профиль и персонализация

- [x] Тема SYSTEM/LIGHT/DARK/AMOLED, 6 палитр, 4 шрифта, плотность карточек,
  масштаб текста 0.9/1.0/1.15, анимации, haptic.
- [x] Сброс оформления с подтверждением; сохранение в DataStore; изменения
  применяются сразу без перезапуска.
- [x] Версия, ссылки GitHub/релизы/issues; debug-переключатель demo.
- [ ] Смена группы/подгруппы в профиле (пока в расписании).
- [ ] Управление аккаунтом ЭИОС и устройствами (BLOCKED).
- [x] Профиль: переключатель «Напоминания о парах» (отменяет WorkManager-тег
  при выключении), переход в системные настройки уведомлений, подтверждаемая
  очистка Room-кэша. UI на AVD после правки не проверялся.
- [x] Выбор времени напоминания (5/10/15/30 минут) в профиле; detail sheet
  показывает выбранное значение; проверено на AVD.
- [ ] Уведомления об изменениях/дедлайнах и повторяющиеся напоминания.
- [ ] Changelog в приложении, обратная связь внутри приложения, политика ПД.

## 13. Onboarding

- [x] 4 интерактивных шага: расписание, выбор группы (demo), ЭИОС/нативные
  возможности, палитра. Есть прогресс, «Назад», «Пропустить», «Начать»,
  палитра применяется сразу; на AVD пройдены все шаги и «Пропустить».
- [x] Флаг `onboarding_completed` в DataStore; первый запуск показывает
  знакомство, повторный - нет. В профиле «Знакомство» сбрасывает его.
- [ ] Выбор учебного дня и подгруппы прямо в онбординге (сейчас выбирается
  только группа; подгруппа - в шторке группы на главной).
- [ ] Тур-подсказки поверх реального экрана (`TourOverlay`) и Telegram-тур.
- [ ] Адаптация Telegram-действий под Android.

## 14. Нативные функции

- [ ] P0: офлайн-кэш/комнаты, напоминания WorkManager, уведомления,
  быстрый доступ к материалам, Glance-виджет следующей пары/дня.
- [ ] P1: календарь, заметки, избранное, глобальный поиск, shortcuts, deep links,
  биометрия, история изменений, настройка времени напоминаний.
- [ ] P2: статистика, график среднего, календарь дедлайнов, ICS, экспорт/импорт
  настроек, планшеты/landscape.
- [x] Локальный экспорт `.ics` из листа календаря (FileProvider + системный
  chooser); покрыто unit-тестами. Серверный `/api/week.ics`, импорт в
  системный календарь и AVD-проверка chooser остаются TODO.

## 15. Авторизация и безопасность

- [x] Решение о гибриде Telegram Login + ЭИОС зафиксировано.
- [x] Политика: не подделывать initData, не хранить пароли, токены не в логах,
  allowBackup=false, cleartext запрещён.
- [x] Retrofit-клиент готов принять `X-Session-Token` от будущего auth.
- [ ] BLOCKED: серверные endpoints, Telegram SDK/package/SHA, read:packages,
  Keystore refresh, ротация, отзыв, 401-refresh, удаление аккаунта.

## 16. Визуальный QA и тестирование

- [x] `assembleDebug`, `testDebugUnitTest` проходили после редизайна
  (18 тестов); Preview/эмулятор использованы для визуальной оценки.
- [x] Сняты: dark Home, EIOS demo, Profile, UI Gallery (3 экрана) на
  эмуляторе 1080x2400.
- [x] Сделаны Preview: Dark/Light/OLED, Sapphire, 320/360/393/412/432,
  fontScale 1.3/2.0, long text, empty/loading/error/offline/pending/
  unauthorized, week, Calendar, Profile Dark/Light/OLED Ruby, EIOS.
- [x] Просмотрены PNG: первый Preview и emulator screenshots; найдены и
  исправлены дубль «Далее», disabled «Сегодня», счёт пар по слотам.
- [ ] Финальный повторный lint и полный build после последних правок.
- [ ] Матрица тем light/dark/OLED на эмуляторе, fontScale 1.3/2.0,
  TalkBack/Accessibility Scanner, landscape/tablet.
- [x] 5 Compose UI instrumented-тестов для расписания (карточка, день,
  неделя, empty, callback) прошли на временном AVD (вместе с 2 Room).
- [x] 2 Compose UI-теста onboarding (все 4 шага, «Пропустить») прошли;
  всего 9 instrumented-тестов.
- [ ] Screenshot-тесты и UI-тесты профиля/просмотрщика.
- [ ] Реальные сетевые сценарии с сессией.

## 17. Оптимизация

- [x] Минутный тикер отдельно от секундного leaf-прогресса; Preview не
  запускает бесконечные циклы.
- [x] LazyColumn с ключами и contentType для дней/уроков; `remember` для
  тяжёлых путей.
- [ ] Baseline Profile/R8-релизная сборка, замер холодного старта, FPS,
  батареи, размера APK, утечек корутин.

## 18. Open Source и выпуск

- [x] GPL-3.0-only, README, CONTRIBUTING, SECURITY, version catalog,
  GitHub Actions уже есть в репозитории.
- [x] Шрифты OFL и уведомления об авторстве.
- [ ] CHANGELOG, единый versionCode/подпись для GitHub/RuStore, release
  workflow, APK/AAB, закрытый тест и публикация - только с отдельного
  разрешения владельца.
- [ ] Публично ничего не коммитить и не пушить из этой сессии без разрешения.

## 19. Постоянная память

- [x] `AGENTS.md`, `docs/PROJECT_CONTEXT.md`, `ARCHITECTURE.md`,
  `DESIGN.md`, `FEATURE_PARITY.md`, `API_MAPPING.md`, `DECISIONS.md`,
  `KNOWN_ISSUES.md`, `SESSION_STATE.md`, `HANDOFF.md`, `UI_REFERENCES.md`,
  `UI_REVIEW.md`, `SKILLS.md`, этот `ROADMAP.md`.
- [ ] Синхронизировать корневые `docs/SESSION_HANDOFF.md` и `PLAN.md` после
  завершения текущего этапа, архивировать старую историю handoff.
