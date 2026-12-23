# Перенос функций Mini App

Статусы: `TODO`, `IN_PROGRESS`, `IMPLEMENTED`, `TESTED`, `BLOCKED`,
`NOT_APPLICABLE`. `IMPLEMENTED` значит, что код есть в дереве; `TESTED` -
что после изменения запускалась проверка. Demo-интерфейс не равен боевой
функции: он отмечен отдельно в колонке проверки.

## Навигация, оформление, настройки

| Функция | Исходный компонент | API | Android-реализация | Статус | Проверка |
|---|---|---|---|---|---|
| Три главных раздела Главная/ЭИОС/Профиль | `BottomDock.svelte`, `App.svelte`, `navigation.ts` | - | `ZifraApp.kt`, `AppDestination.kt`, `ZifraBottomNavigation` | IMPLEMENTED | эмулятор: тапы вкладок, скриншоты; отдельного UI-теста нет |
| Плавающая нижняя панель с индикатором и сохранением вкладок | `BottomDock.svelte` | - | `ZifraBottomNavigation` (spring, Navigation 3, ViewModel на root) | IMPLEMENTED | просмотрен скриншот; сохранение scroll position не проверено |
| Светлая/тёмная/OLED/системная тема | `settings.svelte.ts`, CSS vars | - | `ThemeMode`, `ZifraColors.tokens`, `ZifraTheme` | TESTED | unit-тесты цветов/парсинга; Preview; AVD: реально переключены Light, OLED, обратно Dark |
| Палитры: Обсидиан, Сапфир, Графит, Изумруд, Терракота, Рубин | `settings.svelte.ts` (`THEMES`) | - | `ZifraPalette`, `ZifraColors`, UI в `ProfileScreen` | IMPLEMENTED | contrast unit-test всех 6×3; Preview Sapphire/OLED Ruby; UI-переключения не прокликаны |
| Шрифты Onest/Manrope/Inter/Montserrat | `settings.svelte.ts`, `premium.css` | - | статические TTF 400-700, `ZifraFont`, `ZifraTypography` | IMPLEMENTED | компиляция, Preview; фактическая метрика всех шрифтов на устройстве проверена только для Onest |
| Плотность карточек | `settings.svelte.ts` `cardStyle` | - | `CardDensity`, `ZifraLessonCard` | IMPLEMENTED | код; отдельного скриншота compact нет |
| Размер текста | настройки Mini App | - | `textScale` в DataStore, `LocalDensity` в теме | IMPLEMENTED | Preview fontScale 1.3/2.0; переключение 0.9/1.0/1.15 через UI не прокликано |
| Анимации и haptic | `motionSettings`, `uiMotion`, `hapticEnabled` | - | `LocalZifraAnimationsEnabled`, `ZifraMotion`, haptic на вкладках | IN_PROGRESS | custom-анимации переключаются; системный TalkBack/haptic на устройстве не проверялся |
| Wallpaper, blur, dimmer, custom accent | `settings.svelte.ts`, `wallpaperStorage.ts` | `/api/user/wallpaper*` | нет | TODO | отложено, требует нативного выбора файлов/кеша |
| Telegram theme params | `telegramPaletteFrom` | Telegram bridge | нет, приложение следует своим темам/системе | NOT_APPLICABLE | нативный клиент не получает Telegram WebApp |
| Общий сброс оформления | настройки Mini App | - | `SettingsStore.resetAppearance`, диалог | IMPLEMENTED | код; UI-диалог не прокликан |
| Ссылки GitHub/релизы/issues, версия | `ProfileView.svelte` | - | `ProfileRoute`/`ProfileScreen` | IMPLEMENTED | просмотрен профиль; открытие внешнего браузера не проверено |

## Главная: расписание

| Функция | Исходный компонент | API | Android-реализация | Статус | Проверка |
|---|---|---|---|---|---|
| День/неделя | `ScheduleView.svelte`, `WeekView.svelte`, `schedule.svelte.ts` | `/api/schedule`, `/api/week` | `ScheduleUiState.viewMode`, `ScheduleScreenContent`, `ZifraWeekDayCard` | IMPLEMENTED | demo-эмулятор, Preview; реальный API BLOCKED |
| Группа и подгруппа | `GroupPickerControls`, `settings.group/subgroup` | `/api/groups` | `GroupPickerSheet`, DataStore group/subgroup, demo-список | TESTED (demo) | AVD: открыта шторка, ПИ-241 -> ИС-251, данные переключились; реальный API BLOCKED |
| Горизонтальный календарь недели | `DayStrip.svelte` | - | `WeekCalendar` на `LazyRow`, 6 дней, стабильные ключи | IMPLEMENTED | эмулятор + Preview; свайп по неделе не отдельно измерялся |
| Полный выбор даты | `ScheduleView.svelte`, календарь | `/api/academic_calendar` | `ZifraCalendar` в `CalendarSheet` | IMPLEMENTED | Preview и gallery; клик-сценарий не прокликан |
| Переключение стрелками, «Сегодня», свайп дат | `ScheduleView`, `groupSwipe.ts` | - | `SelectDate`, `onPrevious/Next`, horizontal drag | IMPLEMENTED | стрелки/кнопки видны; свайп не инструментально проверен |
| Карточка пары: номер, время, предмет, ФИО, кабинет, подгруппа | `PairCard.svelte` | `/api/schedule` | `ZifraLessonCard`, DTO-маппер | IMPLEMENTED | demo-эмулятор, Preview; реальный API BLOCKED |
| Состояния завершена/сейчас/следующая/будущая | `schedule.svelte.ts`, `PairCard` | - | `LessonState`, `timelineFor`, `ZifraLessonCard` | TESTED | unit-тесты границ времени; визуально Preview/эмулятор |
| Отменённая и заменённая пара | `PairCard.svelte` | поля `is_cancelled`, `is_substitution`, `original_*` | `Lesson.isCancelled/isSubstitution`, badge, detail | IMPLEMENTED | Preview/UI Gallery; серверное поле отмены не подтверждено реальным ответом |
| Прогресс текущей пары, осталось минут | `CircularTimerRing.svelte`, `schedule.svelte.ts` | - | `LessonProgressBar` (leaf ticker), timeline | IMPLEMENTED | UI Gallery показал прогресс после исправления; unit-тест timeline |
| Перемена и обратный отсчёт | `schedule.svelte.ts`, `bells.ts` | `/api/bells` | `ZifraBreakRow`/`BreakIndicator` | IMPLEMENTED | Preview/UI Gallery; реальный `/api/bells` не проверен без сессии |
| Пустой день: «Пар нет - свободный день» | `ScheduleView.svelte` | - | `EmptyDayState` | IMPLEMENTED | Preview и код; отдельный снимок в эмуляторе пока не снят |
| Нужен вход в ЭИОС / pending confirmation | `ScheduleView.svelte` | `/api/schedule` `eios_required`, `pending_confirmation` | `FullLoadFailure`, pending state | IMPLEMENTED | Preview; реальный 401/403 не проверен |
| Ошибка сети/сервера и retry | `schedule.svelte.ts`, `ScheduleView` | - | `LoadFailureKind`, `ZifraErrorState`, `InlineNotice` | IMPLEMENTED | Preview error/offline; RemoteRepository unit-тесты кодов |
| Офлайн-кэш и offline-with-cache | `scheduleStorage.ts`, OPFS/IndexedDB | - | Room 2.8.5 `RoomScheduleCache`: день/неделя, TTL 30 дней, `LoadResult.cached/cachedWeek`, `isOffline`, `cacheTime` | IMPLEMENTED / TESTED (unit+instrumented) | 8 JVM-тестов fallback/codec, 2 instrumented Room DAO test прошли на AVD; реальный серверный offline не проверен (auth BLOCKED) |
| Обновление pull-to-refresh без очистки данных | `schedule.svelte.ts` | `force=1/0` | `PullToRefreshBox`, `refresh` сохраняет `day` | IMPLEMENTED | compile; жест не прокликан на эмуляторе |
| Последняя синхронизация | `schedule.cacheTime` | поле `cache_time` | `dayUpdatedAt/weekUpdatedAt`, строка сводки | IMPLEMENTED | эмулятор показывает «Демо-данные · 08:00» |
| Поделиться расписанием | `shareSchedule.ts`, `/api/share/prepare` | `/api/share/prepare`, `/api/week.ics` | системный Sharesheet для текста; серверные share/ICS не подключены | IN_PROGRESS | код share-намерения; фактический Sharesheet не проверен, серверный шаринг TODO |
| Информация о кабинете/корпусе/выезде | `lessonVenue.ts`, `collegeRoom.ts`, `PairCard` | поля кабинета | room отображается; адрес/корпус/room map не реализованы | IN_PROGRESS | UI Gallery long text; детализация TODO |
| Прокси-ссылка Telegram | `BottomDock`/profile, `telegram-proxy-link.txt` | - | нет | TODO | нативный экран пока не имеет аналога |
| Куратор | `GroupSummary`, API | `/api/eios/curators`, `curator` | нет | TODO | поле в DTO не пробрасывается в UI |
| Ближайшие дедлайны на главной | `ScheduleView` | `/api/eios/deadlines` | нет | TODO | после реального EIOS |
| Предупреждение об изменениях расписания | `ScheduleView`, `isChanged` | `is_changed` | InlineNotice при `isChanged` | IMPLEMENTED | код/Preview недоступный; реальный ответ BLOCKED |

## ЭИОС

| Функция | Исходный компонент | API | Android-реализация | Статус | Проверка |
|---|---|---|---|---|---|
| Вход по логину/паролю ЭИОС | `EiosLoginForm.svelte`, `eios.svelte.ts` | `POST /api/eios/auth` (нужен Telegram identity) | нет | BLOCKED | нативный app-auth отсутствует |
| Оценки, средний балл, история | `JournalView`, `EiosGradeHistory`, `StudyPlan` | `/api/eios/marks`, `/api/eios/data` | только demo `GradeCard`/`EiosScreen` | IN_PROGRESS | demo-эмулятор; реальные данные не подключены |
| Задания, активные/выполненные/просроченные, фильтры | `JournalView`, `StudyPlan` | `/api/eios/deadlines` | demo-фильтр «Все/Активные/Скоро/Просрочены» и `AssignmentCard` | IN_PROGRESS | demo-код; реальное отправление/статусы не подключены |
| Курсы, разделы, материалы, прогресс | `CoursesView.svelte` | `/api/eios/courses`, `/course_details` | demo-список и `CourseCard` | IN_PROGRESS | demo-эмулятор; реальные данные нет |
| Чат: список/групповые/история/вложения | `ChatView.svelte`, `chat.svelte.ts` | `/api/eios/chat/*` | только demo-карточки чатов и `ChatBubble`; без отправки | IN_PROGRESS | demo-эмулятор; реальный чат TODO |
| Отправка/ответы/реакции/редактирование | `ChatView` | `/api/eios/chat/send`, ... | нет | TODO | без реального API |
| Удалённые/отредактированные сообщения | `ChatView` | SSE/сообщения | нет | TODO | - |
| Избранное/поиск | `CoursesView` | локальные stores | нет | TODO | - |
| Logout/очистка личных кешей | `EiosLogoutPopover`, eios store | `/api/eios/logout` | нет | TODO | auth отсутствует |

## Материалы, онбординг, нативные функции

| Функция | Исходный компонент | API | Android-реализация | Статус | Проверка |
|---|---|---|---|---|---|
| Полноэкранный просмотр PDF/изображений, zoom/pan/reset | viewer в Mini App, `documentViewer.svelte.ts` | `/api/eios/download` | `MaterialViewerDialog`: PdfRenderer/ BitmapFactory, pinch 1-5x, double tap, pan, page navigation, loading/error | IMPLEMENTED / PARTIAL QA | AVD: 2-страничный demo PDF из UI Gallery, страницы 1/2 -> 2/2; zoom не UI-тестирован; image path не проверен |
| Скачивание/ShareSheet/внешнее приложение | `fileActions.ts`, viewer | `/api/eios/download`, `/course_file` | download MediaStore `Downloads/Zifra 42`, ShareSheet через FileProvider | PARTIAL | AVD: файл создан и найден; Share chooser не проверен; в external app не открывает; remote EIOS не подключён |
| Onboarding 4 шага, прогресс, «Назад»/«Пропустить», выбор группы (demo), обзор, палитра | `OnboardingWizard`, `TourOverlay` | `/api/user/onboarding` | `OnboardingScreen` + DataStore `onboarding_completed`; повтор из профиля «Знакомство» | IMPLEMENTED / TESTED (demo) | AVD: шаги 1-4, выбор ПИ-241 и Сапфира, «Начать», «Пропустить», рестарт не показывает снова, повтор из профиля; тур-подсказок и выбора учебного дня нет |
| Напоминание о выбранной паре за 5/10/15/30 минут | - | локально, WorkManager | `LessonReminderScheduler`, `LessonReminderWorker`, кнопка в detail sheet, запрос `POST_NOTIFICATIONS`, настройка в профиле `reminderLeadMinutes` | TESTED (demo) | AVD: в 09:50 поставлено на пару 09:55, notification shade показал «Скоро 2-я пара…»; AVD: выбор 15 минут меняет подпись и кнопку detail sheet, выключение скрывает напоминание; unit-тесты задержки |
| Уведомления о выбранной паре: тумблер и системные настройки | `notificationPreferences` | локально | `notifyClasses` управляет напоминанием и отменяет WorkManager-тег; кнопка открывает системные настройки уведомлений | IMPLEMENTED | код/компиляция; UI-проверка на AVD после правки не выполнялась |
| Уведомления об изменениях/дедлайнах | `notificationPreferences`, бот | серверные уведомления | только поля `notifyChanges`/`notifyDeadlines` в `UserSettings`; UI и доставки нет | TODO | - |
| Повторяющиеся напоминания | - | локально | интервал настройки 5/10/15/30 работает, но напоминание ставится на одну пару | TODO | - |
| Виджеты Glance | нет прямого переноса | - | нет | TODO | - |
| Экспорт `.ics` из листа календаря | `scheduleIcs.ts` | `/api/week.ics` (не используется) | `ScheduleIcs` + `shareScheduleIcs`, FileProvider `exports`, `ACTION_SEND text/calendar` | IMPLEMENTED / UNIT-TESTED | 3 unit-теста (UTC, skip cancelled, escaping); AVD-chooser и импорт в системный календарь не проверены; серверный `/api/week.ics` TODO |
| Заметки к парам, избранное, глобальный поиск | `StudyPlan`, stores | - | нет | TODO | - |
| Биометрия, deep links, shortcuts | нет прямого переноса | - | нет | TODO | - |
| Экспорт/импорт настроек | нет | - | нет | TODO | - |
| Планшетный/адаптивный интерфейс | `DesktopSidebar.svelte` | - | `ZifraAdaptiveScaffold`: <600dp нижняя панель, >=600dp `ZifraNavigationRail`; brand в рельсе не дублируется в шапке | TESTED (layout) | Preview 900x720; AVD 1800x1200 @240dpi (1200dp): рельс, клик Профиль/Главная; двухпанельного контента и landscape-телефона нет |

## Telegram-специфичные функции

| Mini App / Telegram | Нативный Android-эквивалент | Статус |
|---|---|---|
| `Telegram.WebApp.initData` | официальный Telegram Login for Android -> серверный обмен на access/refresh; никакой подделки initData | BLOCKED (SDK/endpoints) |
| `BackButton` | Predictive Back, `NavDisplay.onBack`, системный Back | IN_PROGRESS |
| `HapticFeedback` | `LocalHapticFeedback` на вкладках/действиях | IN_PROGRESS |
| `MainButton`/`SecondaryButton` | собственные Compose-кнопки внизу листа/экрана | NOT_APPLICABLE как отдельный объект |
| `openLink`/`openTelegramLink` | Android Custom Tabs/Intent VIEW, `tg://` при необходимости | TODO |
| `addToHomeScreen`/home status | установка Android-приложения из релиза, отдельного аналога проверки нет | NOT_APPLICABLE |
| `downloadFile` | DownloadManager/Storage Access Framework + FileProvider | TODO |
| Telegram CloudStorage | DataStore локально + серверная синхронизация настроек при наличии API | TODO |
| Telegram theme params | собственные theme/palette режимы + системная тема | NOT_APPLICABLE |
| Telegram-safe area / viewport | WindowInsets/edge-to-edge, IME insets | IMPLEMENTED |
| Telegram proxy link | telegram proxy intent/ссылка из публичного ресурса | TODO |

## Доказательства

- JVM unit-тестов: 18, failures 0 (4 test suite).
- Реальный emulator smoke: debug APK установлен, три вкладки открываются,
  сняты снимки dark Home, EIOS demo, Profile, debug Gallery.
- Preview Android CLI: список 24 функций, один фактический PNG-рендер.
- Реальные приватные данные и production не использовались. Физическое
  устройство и TalkBack не проверялись.
