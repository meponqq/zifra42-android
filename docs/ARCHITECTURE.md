# Архитектура Android-клиента

RoomScheduleCache выбирает день из дневной и недельной записей. AppContainer передаёт изменения в WidgetUpdates и LessonProgress. Экран расписания не управляет временем жизни уведомления. [Виджет и уведомления](WIDGET.md).

## Границы и доверие

Клиент публичный, сервер закрытый. В APK попадают только публичный base URL,
форматы запросов и клиентская логика. Токены, проверка прав, лимиты, EIOS-
сессии и оценивание остаются на Rust-сервере. Клиент считается недоверенной
средой.

Mini App получает Telegram `initData` от WebView. Нативное приложение не
должно подделывать `initData`. Нативный клиент реализует гибридный вход через подтверждение Telegram-ботом и ЭИОС. access token хранится только в памяти, refresh token шифруется Android Keystore. Исторический проект контракта: `api_docs/docs/APP_AUTH_DRAFT.md`. Текущая проверка свежего серверного входа остаётся открытой.

Текущая реализация:

- `core/network/ZifraApi` содержит реальные Retrofit-методы для
  `/api/health`, `/api/groups`, `/api/bells`, `/api/schedule`, `/api/week`;
- `core/data/RemoteScheduleRepository` шлёт `X-Session-Token` из
  `tokenProvider` и различает `401`, `403`/`eios_required`, `429`, `5xx`,
  timeout, сеть и некорректный ответ;
- `AppContainer` связывает `AuthRepository` с `SecureSessionStore`, сетевыми репозиториями и локальным кэшем; без подтверждённой сессии release-клиент показывает состояние входа;
- `DemoScheduleRepository` активен только при `BuildConfig.DEBUG` и
  `UserSettings.demoMode`. В release его нельзя включить из UI.

## Слои

```
MainActivity (edge-to-edge)
  ZifraTheme(settings, palette, font, textScale)
    ZifraScaffold + ZifraBottomNavigation
      NavDisplay (Navigation 3)
        ScheduleRoute -> ScheduleViewModel -> ScheduleRepository
        EiosScreen -> EiosRepository
        ProfileRoute -> SettingsStore
        UIGalleryScreen (только debug)

AppContainer
  SettingsStore (DataStore Preferences)
  Json (ignoreUnknownKeys)
  OkHttp + Retrofit -> ZifraApi
  RemoteScheduleRepository + DemoScheduleRepository
```

Пакеты лежат в одном Gradle-модуле `:app`: для текущего объёма кода это
проще и быстрее, чем создавать пустые `core/*` и `feature/*` модули.
Границы поддерживаются пакетами и направлением зависимостей:
`feature -> core`, `core/designsystem -> model`, UI не знает DTO напрямую.

### `core/model`

- `Schedule.kt`: доменные `Lesson`, `LessonState`, `LessonTimeline`,
  `ScheduleDay`, `ScheduleWeek`, DTO с `@Serializable`, мапперы и
  `CollegeTime` (Asia/Novokuznetsk, UTC+7).
- `UserSettings.kt`: `ThemeMode`, `ZifraPalette`, `ZifraFont`, `CardDensity`.
- `timelineFor` и `nextLessonKey`: чистые функции; текущая/следующая/
  прошедшая пара считаются по минутной шкале, отменённая не становится
  следующей.

### `core/data`

- `ScheduleRepository` - интерфейс с `loadDay`, `loadWeek`,
  `availableGroups`.
- `RemoteScheduleRepository` - сетевой поток, ошибки `LoadFailureKind` и
  защита от превращения ошибки в пустой список.
- `DemoData` / `DemoScheduleRepository` - только синтетика для debug.
  Дисциплины, преподаватели, аудитории и подгруппы не загружаются из
  реального профиля.

### `core/datastore`

`SettingsStore` читает/пишет `zifra_settings_v2` в DataStore Preferences.
Хранятся только настройки: тема, палитра, шрифт, плотность, масштаб текста,
анимации, haptic, группа/подгруппа, demo mode. Токенов и паролей здесь нет.
Неизвестные строки enum безопасно откатываются к значению по умолчанию.

### `core/designsystem`

- `ZifraColors`, `ZifraTheme`: `ZifraColorTokens` для 6 палитр × 3 режимов;
  `MaterialExpressiveTheme`, `LocalZifraColors`, `LocalZifraAnimationsEnabled`,
  масштаб шрифта.
- `ZifraTypography`: Onest/Source семейства, четыре статических начертания
  на семейство; `tabular()` включает `tnum`.
- `ZifraTokens`: `ZifraSpacing` (сетка 4dp, поля 16dp),
  `ZifraShapes`, `ZifraElevation`, `ZifraMotion`.
- `ZifraComponents`: `ZifraScaffold`, `ZifraBottomNavigation`,
  `ZifraButton`, `ZifraIconButton`, `ZifraSegmentedControl`, `ZifraTextField`,
  `ZifraSwitch`, `ZifraCard`, `ZifraListItem`, `ZifraEmptyState`,
  `ZifraErrorState`, `ZifraLoadingState`, `ZifraSkeleton`, `ZifraDialog`,
  `ThemeSelector`, `ZifraSectionTitle`.
- `ZifraSheets`: `ModalBottomSheet` обёртка с едиными цветами/insets.
- `ZifraCalendar`: собственная месячная сетка без сторонней библиотеки.

### `feature/schedule`

`ScheduleViewModel` владеет `selectedDate`, `viewMode DAY/WEEK`, выбранной
группой/подгруппой, `day`/`week`, loading/refresh/error и временем
последнего успеха. Он подписан на DataStore Flow, но перезагружает данные
только при изменении demo/group/subgroup. После смены темы или палитры
сетевой запрос не повторяется.

`ScheduleScreenContent` - pure UI с `ScheduleUiState` и `ScheduleCallbacks`,
удобный для Preview. Он поддерживает:

- `DAY`: `ScheduleDay` с состояниями карточек и `LazyColumn` с ключами;
- `WEEK`: `ScheduleWeek` с карточками по датам;
- `Loading`, `Empty`, `Pending`, `Unauthorized`, `Error`, `OfflineWithCache`,
  `PartialData` в неделе;
- горизонтальный календарь недели, полный календарь в шторке, выбор
  группы/подгруппы, подробности пары, share и copy room.

Время:

- `rememberCollegeMinute` обновляет минуту только на границе минуты, а не
  каждый кадр.
- `LessonProgressBar` обновляет leaf-прогресс текущей пары раз в секунду,
  не поднимая рекомпозицию всего экрана.
- `LocalInspectionMode` отключает бесконечные таймеры в Preview.

### `feature/profile`, `feature/eios`, `feature/gallery`

- `ProfileRoute` пишет изменения в `SettingsStore`, UI получает их обратно
  через Flow и сразу меняет `ZifraTheme`.
- `EiosScreen` показывает четыре вкладки из EiosRepository при авторизованной сессии; demo использует синтетические данные только в debug. Кэш оценок, заданий, собеседников и комнат привязан к активному токену/поколению; при logout очищается. История чата загружается порциями по before-cursor.
- `UIGalleryScreen` находится в main-коде, но маршрут и вкладка добавляются
  только при `BuildConfig.DEBUG`; в release недоступна. Внутри локальный
  `ZifraTheme`, поэтому переключение палитр не меняет DataStore.

### `ui`

`ZifraApp` создаёт один `ScheduleViewModel` и `NavDisplay` с тремя корневыми
маршрутами. Нижняя панель - часть `ZifraScaffold.bottomBar`, поэтому
`PaddingValues` уже исключают перекрытие контента. `NavDisplay` использует
SaveableStateHolder и ViewModelStore декораторы Navigation 3.

## Поток загрузки расписания

1. DataStore выдаёт `UserSettings`.
2. ViewModel проецирует Flow в `Selection(demo, group, subgroup)` и
   `distinctUntilChanged`.
3. Для selection выбирается `DemoScheduleRepository` или
   `RemoteScheduleRepository`; `dayRequest`/`weekRequest` защищают от гонок
   устаревших ответов.
4. `RemoteScheduleRepository.loadDay` отправляет:

   ```
   GET /api/schedule?group=...&date=YYYY-MM-DD&subgroup=0..2&force=0|1
   Header: X-Session-Token: <token>
   ```

5. `ScheduleDayDto` маппится в `ScheduleDay`: `pair`/`num`, `resolved_teacher`,
   `classroom`/`room`, `data_available`, `eios_required`,
   `pending_confirmation`, `academic_status`, `is_substitution`.
6. UI никогда не смешивает `data_available=false` с пустым днём. Отдельные
   состояния: ожидание подтверждения, ошибка сети, нет сессии, требуется
   вход ЭИОС, офлайн-кэш (UI-состояние уже есть, реальный кэш пока TODO).

## Навигация и состояние вкладок

Ключи: `HomeRoute`, `EiosRoute`, `ProfileRoute` и только debug
`GalleryRoute`. Переключение вкладки очищает back stack до корневого key;
`rememberSaveableStateHolderNavEntryDecorator` сохраняет состояние
сохранённых через rememberSaveable значений, а `ScheduleViewModel` живёт на
уровне `ZifraApp`. На системном Back на корне приложение закрывается
штатно; вложенных экранов пока нет.

## Тёмная тема, системные бары, доступность

`MainActivity.enableEdgeToEdge()` выполняется до `setContent`.
`ZifraScaffold` задаёт `contentWindowInsets = WindowInsets.safeDrawing`;
`ScheduleScreenContent` получает уже применённый padding. В шторках
дополнительно `imePadding()` и `navigationBarsPadding()`.
`ZifraTheme` выставляет светлые/тёмные иконки системных баров по токенам.

Интерактивные цели 48dp у основных controls; у карточек занятий semantics
содержит дисциплину и время; состояния дополнены текстом, а не только
цветом. Проверка TalkBack и Accessibility Scanner ещё не выполнялась.

## Безопасность

- В коде нет паролей, ключей и реальных персональных данных.
- `RemoteScheduleRepository` не логирует токен; `HttpLoggingInterceptor`
  включён только в debug и только `BASIC`.
- `allowBackup=false`, data extraction rules отключены.
- `minSdk 26`, cleartext HTTP запрещён.
- Release-минификация R8 включена; правила подписи и релиз не настраивались.

## Напоминания о парах

- `core/notifications/LessonReminders.kt`: чистая функция `reminderDelayMillis`
  считает задержку в часовом поясе колледжа, `LessonReminderScheduler`
  ставит одно уникальное задание WorkManager 2.12.0, а
  `LessonReminderWorker` показывает high-priority уведомление в канале
  `zifra_lesson_reminders`.
- Detail sheet предлагает «Напомнить за 10 минут» только для неотменённой
  будущей пары. На Android 13+ запрашивается `POST_NOTIFICATIONS`; при отказе
  показывается объяснение в snackbar. Повторное нажатие заменяет задание
  этой же пары на эту дату.
- Это локальное напоминание, а не серверные push-уведомления. Уведомлений
  об изменениях/дедлайнах, пользовательских тумблеров, истории и Glance пока
  нет.

## Знакомство

- `feature/onboarding/OnboardingScreen.kt`: четыре шага без отдельного
  навигационного стека. Прогресс, «Назад», «Пропустить» и «Начать»;
  состояние шага сохраняется через `rememberSaveable`.
- `onboarding_completed` хранится в DataStore. Если ключа нет, alpha-клиент
  один раз показывает знакомство; после завершения или пропуска флаг
  записывается. Профиль -> «Знакомство» сбрасывает его и снова открывает
  экран. Выбор группы и палитры пишется в те же настройки, что и профиль.
- Реальные EIOS-данные в онбординге не запрашиваются. В debug-шаге группы
  используется синтетический список, в release список пуст до входа.

## Открытые архитектурные границы

- Room 2.8.5 + KSP: `RoomScheduleCache` хранит последнее успешное дневное и
  недельное расписание (JSON-поля, TTL 30 дней). `RemoteScheduleRepository`
  использует его только при NETWORK/TIMEOUT/RATE_LIMITED/SERVER и только
  для свежей записи; при 401/403/EIOS/невалидном ответе кэш не подменяет
  ошибку. `ScheduleViewModel` выставляет offline-флаг, cacheTime и прежние
  баннеры. Ручного управления кэшем пока нет. Реальный endpoint с токеном
  недоступен из-за отсутствующего auth.
- Реальный app-auth, Keystore, refresh-ротация и удаление аккаунта не
  реализованы.
- EIOS-разделы не имеют ViewModel/Repository для реальных ответов.
- Серверные уведомления об изменениях, Glance-виджеты и просмотрщик
  материалов отсутствуют. Выбор учебного дня и тур-подсказок в онбординге
  пока нет.
