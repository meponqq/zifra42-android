# Визуальный QA Android-клиента

Дата: 23.12.2026. Проверка локальная, на тестовом AVD
`ZifraAndroidQA` (Android 35, Pixel 6 profile, 1080x2400 физических
пикселей, плотность 420 dpi, около 411dp ширины), без физического
устройства и без production-данных.

## Раунд 16: Цельная 3D-шторка, BellsSheet и live стресс-тест, 23.12.2026

**OBSERVED.** На `emulator-5582` (`ZifraAndroidQA`, Android 35, `1080x2400 @420dpi`)
визуально проверены все 5 контрольных скриншотов финальной сборки:

| Экран | Что проверено | Снимок |
|---|---|---|
| Intro (1/4) | Глубокий OLED-контраст Filament (`baseColorFactor(0)`, `emissiveFactor(1.18)`), чёткий текст и логотип `Ц42` | [onboarding-intro.png](screenshots/onboarding-intro.png) |
| Group + Bells (2/4) | Убран плавающий блок 3 пар и зазор с «Каб. 312»; полная 6-дневная лента (`Пн 21`..`Сб 26`) открыта над цельной шторкой звонков (`4 пары 09:55 - 16:25`, `5-я 15:10 - 16:25`, `6-я 16:35 - 17:50`) | [onboarding-group.png](screenshots/onboarding-group.png) |
| EIOS (3/4) | Чёткие векторные иконки вкладок (`Оценки`/`Задания`/`Курсы`/`Чат`), высокий контраст | [onboarding-eios.png](screenshots/onboarding-eios.png) |
| Appearance (4/4) | Все 6 свотчей различимы (выбран `Сапфир`), векторные иконки режимов темы и мини-карточки палитр 1:1 с профилем | [onboarding-appearance.png](screenshots/onboarding-appearance.png) |
| Real `BellsSheet` | Часы `13:23 в колледже`, статус-плашка `Идёт 4-я пара · осталось 1 ч 7 мин`, 40-минутные большие перемены, кнопка «Послушать звонок» | [bells-sheet.png](screenshots/bells-sheet.png) |

**OBSERVED.** Live AVD стресс-тест (`task-955`: 20 переключений вкладок, 10
свайпов дней, 2x открытие/закрытие `BellsSheet`, 5 с в фоне, HOT relaunch,
`am send-trim-memory RUNNING_LOW`):

| Метрика | До стресса | После стресса |
|---|---:|---:|
| `Activities` / `AppContexts` | `1` / `5` | `1` / `5` |
| `Views` / `ViewRootImpl` | `19` / `2` | `26` / `3` |
| `Native Heap` | `17312 KB` | `21148 KB` |
| `Dalvik Heap` | `7888 KB` | `9708 KB` |
| `TOTAL PSS` | `137751 KB` | `152512 KB` |
| `BG_LOG_LINES` (5 с в фоне) | `0` | `0` |
| Hot relaunch | - | `164ms` (`HOT`) |
| `AndroidRuntime:E` / `Filament:E` | `0` | `0` |

`dumpsys gfxinfo ru.zifra42.app` (589 кадров, debug APK + программный
SwiftShader): `Janky frames: 168 (28.52%)` (улучшение с `39.61%`),
`50p 36ms`, `90p 65ms`, `95p 85ms` (было `101ms`), `99p 150ms` (было `300ms`).

## Раунд 15: Story-онбординг и оптимизация анимаций, 23.12.2026

**OBSERVED.** На `emulator-5582` (`ZifraAndroidQA`, Android 35) проверены все
4 переработанных экрана 3D-онбординга на Google Filament `1.82.0` +
`cockpit.glb` + оптимизированном `PhoneScreenCanvas`:

| Экран | Что проверено | Снимок |
|---|---|---|
| Intro (1/4) | Реальный логотип `Ц42`, доминирующий 3D-телефон, живой таймер `Осталось 12:21` синхронно на 3D-экране и в нижней карточке, 4 круглые кнопки пар `2..5` | [onboarding-intro.png](screenshots/onboarding-intro.png) |
| Group + Bells (2/4) | Нажатие `Посмотреть звонки` мгновенно открывает официальную сетку из 6 звонков внутри 3D-экрана | [onboarding-group.png](screenshots/onboarding-group.png) |
| EIOS (3/4) | Чистый отступ `ЭИОС` от скругления экрана, вкладки `Оценки/Задания/Курсы/Чат`, нижний 4-сегментный переключатель 1:1 | [onboarding-eios.png](screenshots/onboarding-eios.png) |
| Appearance (4/4) | Палитра `Сапфир` окрашивает атмосферный фон и ореол; все 6 свотчей различимы после правки `Графит` на `preview.accent` | [onboarding-appearance.png](screenshots/onboarding-appearance.png) |

**OBSERVED.** `logcat -d -s AndroidRuntime:E Filament:E` пустой. В debug APK
на программном AVD `dumpsys gfxinfo ru.zifra42.app` после прохода онбординга и
свайпов в расписании зафиксировал: 356 кадров, 141 janky (39.61%), 50p 34ms,
90p 61ms, 95p 101ms, 99p 300ms (debuggable + SwiftShader; аппаратный GPU и
release R8 не измерялись).

## Graphite UI Refinement, 23.12.2026

**OBSERVED.** В `LessonDetailSheet` дисциплина стала заголовком. Номер пары и дата
помещены под ним. Время и подгруппа читаются в одной строке при достаточной
ширине. Сведения о преподавателе и месте больше не требуют отдельных заголовков.
Нет вложенных панелей, обводок статусов и второго нижнего отступа.

| До | После |
|---|---|
| ![Телефон до](screenshots/graphite-refinement/before/phone-dark-1.0.png) | ![Телефон после](screenshots/graphite-refinement/after/phone-dark-1.0.png) |

**OBSERVED.** Одна строка с номером кабинета и значком копирования вызывает
существующий `onCopyRoom`. Отдельной кнопки нет. При тапе на текст «каб. 312»
Android показал [предпросмотр буфера](screenshots/graphite-refinement/copy-tap.png).
После Back видно и [подтверждение приложения](screenshots/graphite-refinement/copy-dismiss.png).
Когда доступно напоминание, оно занимает основную кнопку. Для отправки рядом
есть иконка с описанием «Поделиться занятием». Если напоминание недоступно,
отправка получает текстовую кнопку. Условия напоминания и обработчики сохранены.

### Размеры и контрольные снимки

**OBSERVED.** Одна и та же демо-пара «Линейная алгебра», ПИ-241, 23 декабря,
09:55, кабинет 312. На AVD `ZifraAndroidQA` (API 35) использованы телефон
1080x2400 @420 dpi и окно планшета 1800x1200 @240 dpi. Для каждой комбинации
в профиле выбрана палитра «Графит». Высота в dp рассчитана как разность
координат нижнего и верхнего краёв поверхности шторки в UI Automator,
умноженная на 160 / dpi. Включена область системной навигации. Числа
округлены, процент рассчитан до округления. Границы совпали в обеих темах.

| Окно и fontScale | До, dp | После, dp | Снижение | Тёмная | Светлая |
|---|---:|---:|---:|---|---|
| Телефон 1.0 | 601 | 354 | 41% | [до](screenshots/graphite-refinement/before/phone-dark-1.0.png) / [после](screenshots/graphite-refinement/after/phone-dark-1.0.png) | [до](screenshots/graphite-refinement/before/phone-light-1.0.png) / [после](screenshots/graphite-refinement/after/phone-light-1.0.png) |
| Телефон 2.0 | 798 | 476 | 40% | [до](screenshots/graphite-refinement/before/phone-dark-2.0.png) / [после](screenshots/graphite-refinement/after/phone-dark-2.0.png) | [до](screenshots/graphite-refinement/before/phone-light-2.0.png) / [после](screenshots/graphite-refinement/after/phone-light-2.0.png) |
| Планшет 1.0 | 609 | 362 | 41% | [до](screenshots/graphite-refinement/before/tablet-dark-1.0.png) / [после](screenshots/graphite-refinement/after/tablet-dark-1.0.png) | [до](screenshots/graphite-refinement/before/tablet-light-1.0.png) / [после](screenshots/graphite-refinement/after/tablet-light-1.0.png) |
| Планшет 2.0 | 800 | 449 | 44% | [до](screenshots/graphite-refinement/before/tablet-dark-2.0.png) / [после](screenshots/graphite-refinement/after/tablet-dark-2.0.png) | [до](screenshots/graphite-refinement/before/tablet-light-2.0.png) / [после](screenshots/graphite-refinement/after/tablet-light-2.0.png) |

**OBSERVED.** На планшете при 2.0 до правки поверхность занимала все 800 dp,
часть кнопки копирования была за краем видимой области. После правки на этой
паре всё помещается без прокрутки. Минимальный размер интерактивных областей
в восьми деревьях после правки составил 126x126 px на телефоне и 72x72 px на
планшете (48x48 dp). Проверены ручка, закрытие, строка кабинета, напоминание
и отправка. Визуальный размер иконки и размер зоны касания различаются.

**OBSERVED.** На итоговом APK `e1643a21…` повторены все восемь проверок с
будущей парой «Линейная алгебра» 25 декабря в 08:30. Высота шторки
совпала с замерами после правки во всех конфигурациях. Сохранены
[замеры UI Automator](screenshots/graphite-refinement/measurements.csv),
[телефон при 100%](screenshots/graphite-refinement/states/final-phone.png),
[планшет при 200%](screenshots/graphite-refinement/states/final-tablet.png)
и [копирование из строки кабинета](screenshots/graphite-refinement/states/room-copy.png).

### Самопроверка композиции

- **OBSERVED.** На первом варианте в 200% «минут» оставалось на отдельной
  строке. Теперь число и единица связаны неразрывным пробелом. На планшете
  значок копирования у правого края был слишком далеко от номера. Теперь
  значок сразу за номером, нажимается вся строка. Длинное название переносится.
- **OBSERVED.** Проверены [идущая пара](screenshots/graphite-refinement/states/ongoing.png),
  [замена с исходными данными](screenshots/graphite-refinement/states/substitution.png),
  [отмена и длинное название](screenshots/graphite-refinement/states/cancelled.png)
  и [дистант](screenshots/graphite-refinement/states/no-address.png).
  Дублирование формата «Самостоятельная работа» под одноимённым заголовком устранено.
- **OBSERVED.** В [промежуточной версии](screenshots/graphite-refinement/states/online-final.png)
  у слова «Дистант» появилась иконка копирования. В итоговой шторке это
  обычная строка. UI Automator подтвердил отсутствие действия на её высоте.
  По коду `LessonLocation` также выводит «Онлайн» и «Кабинет уточняется»
  как текст. На AVD эти две подписи не встречались.
- **OBSERVED.** После увеличения области ручки общей шторки до 48 dp при
  fontScale 2.0 на планшете нижняя подпись [календаря](screenshots/graphite-refinement/audit/tablet-dark-2.0-calendar.png)
  оказалась вне видимой области. Содержимое календаря получило вертикальную
  прокрутку. На финальной проверке календаря в светлой теме видны
  [начало месяца](screenshots/graphite-refinement/audit/calendar-large.png)
  и [подпись после прокрутки](screenshots/graphite-refinement/audit/calendar-scrolled.png).
  Заголовок с закрытием остаётся на месте.
- **UNKNOWN.** Проверка дерева не заменяет TalkBack и физический телефон.
  Отправка наружу и постановка новых напоминаний в этом раунде не выполнялись.

### Аудит остальных экранов

Замечания ниже относятся к существующим экранам. Изменения логики расписания,
DataStore и ЭИОС в этот раунд не входят.

**OBSERVED.** На телефоне и широком окне пройдены день, неделя, календарь,
выбор группы, оценки, галерея и профиль в обеих темах при 100% и 200%.
У debug-галереи своя тёмная тема. Задания, курсы и чат просмотрены при
100% в обеих темах. Все четыре шага знакомства проверены на телефоне
при 100% в тёмной теме. На светлом фоне при 200% также видны обрезанные
[подгруппы](screenshots/graphite-refinement/audit/phone-light-2.0-group.png),
[названия вкладок ЭИОС](screenshots/graphite-refinement/audit/phone-light-2.0-grades.png)
и [темы профиля](screenshots/graphite-refinement/audit/phone-light-2.0-profile.png).

| Приоритет и экран | Что видно | Рекомендация |
|---|---|---|
| P1. [Неделя](screenshots/graphite-refinement/audit/phone-dark-1.0-week.png) | **OBSERVED.** За 21 декабря показано «3 пары» при четырёх разных интервалах. `ZifraWeekDayCard` исключает занятия через `isPastAt()`, который смотрит только на часы, в том числе для других дат. | Согласовать смысл счётчика и проверять его по всей дате. Не считать две подгруппы двумя разными парами. |
| P1. [Группа](screenshots/graphite-refinement/audit/phone-dark-2.0-group.png), [профиль](screenshots/graphite-refinement/audit/phone-dark-2.0-profile.png), [галерея](screenshots/graphite-refinement/audit/phone-dark-2.0-gallery.png) | **OBSERVED.** При 200% обрезаны подписи подгрупп, длинных палитр, тем и шрифтов. В `ProfileScreen` текст настроек и переключатель раздельны. | Переносить варианты, когда они не умещаются. Проверить объединение подписи и переключателя в одну доступную строку. |
| P1. [Оценки](screenshots/graphite-refinement/audit/phone-dark-2.0-grades.png) и [задания](screenshots/graphite-refinement/audit/phone-dark-1.0-tasks.png) | **OBSERVED.** На телефоне при 200% «Оценки» и «Задания» сокращены до нескольких букв. Фильтр просроченных заданий обрезан уже при 100%. | Проверить перенос фильтров и тексты при 320/360/411 dp. |
| P1. Знакомство | **OBSERVED, код.** В `OnboardingGroupStep` у уже выбранной группы доступен `onGroupSelected`. `SettingsStore.selectGroup` обнуляет подгруппу. **INFERRED.** При повторном знакомстве повторный тап может сбросить выбор. | Отдельный тест с сохранённой подгруппой. В этом раунде данные для воспроизведения не менялись. |
| P2. [Главная](screenshots/graphite-refinement/audit/phone-dark-2.0-home.png) | **OBSERVED.** Сводка и таймер при 200% оставляют разделитель и единицу измерения на краях строк. **OBSERVED, код.** `ScheduleSummaryRow` показывает Share даже при пустом `currentDay`, когда обработчик ничего не отправляет. `WeekCalendar` всегда использует `animateScrollTo`. | Дать диапазону отдельную строку, учесть доступность данных и настройку анимаций. |
| P2. [Календарь](screenshots/graphite-refinement/audit/phone-dark-1.0-calendar.png) | **OBSERVED.** Заголовок «Декабря 2026» использует падеж из полной даты. В `CalendarCell` день продублирован в `contentDescription`. | Для заголовка использовать именительный падеж, для ячейки однократное название даты и признак выбора. |
| P2. [Курсы](screenshots/graphite-refinement/audit/phone-dark-1.0-courses.png), [чат](screenshots/graphite-refinement/audit/phone-dark-1.0-chat.png), закрытый ЭИОС | **OBSERVED.** В демо видны прогресс и счётчики. **OBSERVED, код.** При `!isDemo` вкладки не меняют содержимое блокировки, текст упоминает `app-auth` и недоступное демо. | Оставить понятное состояние недоступности без технических подробностей. |
| P2. [Планшет](screenshots/graphite-refinement/audit/tablet-dark-1.0-home.png) | **OBSERVED.** Боковая панель работает, но время, процент и остаток пары разнесены почти на всю ширину. | Ограничить ширину читаемой области. |
| P2. [Знакомство, шаг 3](screenshots/graphite-refinement/audit/onboarding-3.png) | **OBSERVED.** Индикатор шагов, номер и надзаголовок дублируют этап. Текст говорит об архитектуре и debug. **INFERRED.** Общий `rememberScrollState` может сохранять смещение между шагами. | Проверить длинный шаг при 200% и убрать технический текст. |
| P2. Пустой список групп | **OBSERVED, код.** В `GroupPickerSheet` при пустом списке остаётся активным выбор подгруппы. Поиск уже скрыт и показано сообщение о входе. | Проверить пустое состояние со связанной группой и без неё. |
| P2. [Светлый профиль](screenshots/graphite-refinement/audit/before-gallery.png), [галерея](screenshots/graphite-refinement/audit/inside-gallery.png), [возврат](screenshots/graphite-refinement/audit/after-gallery.png) | **OBSERVED.** В debug после возврата на светлый фон часы и системные значки остаются белыми. Вложенная `ZifraTheme` галереи устанавливает цвет системных значков для всего окна. | Управлять системными панелями только из темы окна и повторить маршрут. |

### Исправления после аудита (раунд 4)

- **Неделя:** `ZifraWeekDayCard` для другого дня больше не фильтрует пары по
  текущему времени. Счётчик считает уникальные номера среди неотменённых
  пар через `activePairCount`; подгруппы не удваивают число. Добавлен
  `ScheduleCardLogicTest`. Это закрывает P1-строку таблицы.
- **Onboarding, повторный тап группы:** уже выбранная группа теперь не
  вызывает `selectGroup`, поэтому сохранённая подгруппа не сбрасывается.
  Закрывает P1 по коду; отдельного UI-теста нет.
- **Главная:** иконка «Поделиться расписанием» показывается только когда у
  выбранного дня есть `dataAvailable`; у пустого/недоступного состояния
  действия нет. Закрывает часть P2 по коду.
- **Кэш:** Room-кэш проверен JVM-тестами и instrumented Room-тестом (2 tests
  на временном AVD 5622). Реальный offline-сценарий с серверным токеном не
  проверялся. Детали - в `SESSION_STATE.md`, раздел раунда 4.
- **Onboarding:** убраны дублирующие «Шаг X из 4» и числовые надзаголовки;
  полоса прогресса получила `contentDescription`. Шаг 3 больше не говорит
  об архитектуре/debug, текст про ЭИОС стал короче. Сетка палитр теперь
  `ZifraChoiceGrid` (адаптивные колонки, перенос подписи), повторный тап
  выбранной палитры ничего не делает. Покрывает часть P1/P2 по крупному
  шрифту и лишним подписям; AVD-скриншот после этой правки не снимался.
- Остальные замечания таблицы (200% подписи профиля/ЭИОС, ширина планшета,
  системные значки после галереи, текст онбординга и т.д.) остаются
  открытыми. Скриншоты-до и после от Graphite refinement сохранены без
  изменений, это исторические доказательства.

### MaterialViewer (раунд 6)

- Новый полноэкранный просмотрщик открывается в debug UI Gallery нажатием на
  «Лекция_04.pdf». Он использует `Dialog` с `usePlatformDefaultWidth=false` и
  `decorFitsSystemWindows=false`, поэтому перекрывает нижнюю навигацию.
- На временном AVD 5622 проверены оба состояния: [страница 1](screenshots/material-viewer-page1.png)
  и [страница 2](screenshots/material-viewer-page2.png). Переход
  «Следующая страница» меняет индикатор на `2 / 2`, кнопка назад доступна.
- Нажатие «Скачать» создало файл
  `/sdcard/Download/Zifra 42/Лекция_04.pdf` (проверено `adb shell find`).
  Кнопка Share есть, но chooser не проверялся вручную.
- Первый снимок показал просвечивающий фон dialog и обрезанную строку в demo
  PDF; исправлено: добавлен `colors.background`, уменьшены/сокращены строки
  PDF, cache обновляется при каждом открытии asset. Новый снимок просмотрен.
- Ограничения: PINCH/ZOOM, double tap и ShareSheet проверены только
  компиляцией/кодом, не UI-тестом. Изображения (BitmapFactory path) на AVD не
  проверялись. Внешнее приложение и реальные EIOS-вложения не подключены;
  поддержан только Asset/LocalUri, не remote URL.

### Напоминания в профиле (раунды 7-8)

- На временном AVD `ZifraAndroidQA_SettingsTest` (5622) открыт профиль:
  [блок «Напоминания о парах» и выбор интервала](screenshots/profile-reminder-settings.png).
  Включены 15 минут вместо 10; подпись переключателя и кнопка detail sheet
  показывают «Напомнить за 15 минут» (UI Automator: с NBSP между числом и
  словом). Выключение переключателя скрывает блок выбора интервала и кнопку
  напоминания в detail sheet будущей пары; после включения и перезапуска с
  новым APK кнопка снова показывает 15 минут и напоминание доступно.
- «Системные уведомления» и «Сохранённый кэш расписания» видны в дереве
  профиля, но переход в системные настройки и подтверждение очистки кэша
  вручную на AVD не проверялись. Временный AVD удалён.

### Compose UI-инструментальные тесты (раунд 9)

- `app/src/androidTest/java/ru/zifra42/app/feature/schedule/ScheduleScreenUiTest.kt`:
  5 тестов на Compose UI Test: видимость карточки и `onLessonClick` с датой,
  стрелка следующего дня, empty state, недельная сводка/заголовок/счётчик
  «4 пары», вызов `onModeChange(WEEK)` сегментом «Неделя».
- На временном AVD `ZifraAndroidQA_UiTest` (5622) `connectedDebugAndroidTest`
  прошёл: 7 instrumented-тестов (5 UI + 2 Room), 0 failures/errors/skipped.
  AVD удалён. Зависимости Compose UI Test берут версию из BOM;
  `ui-test-manifest` подключён только в debug.
- Screenshot-тесты, UI-тесты профиля/онбординга/просмотрщика и TalkBack не
  добавлены; они остаются следующими задачами.

### Onboarding Compose UI-тесты (раунд 11)

- `OnboardingScreenUiTest`: 2 теста на Compose UI Test - прохождение всех
  4 шагов с выбором группы и финальным `onFinish`, а также «Пропустить».
- На временном AVD (5622) `connectedDebugAndroidTest`: 9 instrumented-тестов
  (2 Room DAO + 5 расписание + 2 onboarding), 0 failures/errors/skipped.
  AVD удалён. Первый прогон onboarding-теста упал из-за тестового harness:
  `onSkip` не был проброшен в `onFinish`; исправлено в тесте, production-код
  не менялся.

## Раунд 12: 3D-онбординг, двойной вход, звонки, уведомления и визуальный полиш (23.12.2026)

- Перенесён реальный логотип `Ц42` (`res/drawable-nodpi/zifra_logo.png`) в шапку
  расписания, боковой рельс, онбординг, профиль, экран входа и крупную иконку
  уведомлений.
- `InteractivePhoneStage.kt`: нативная 3D-модель смартфона (повороты по осям,
  перетаскивание с пружинным возвратом, динамический блик, цветная подсветка).
  После первого скриншота обнаружен перенос цифр и бейджа внутри узкого
  мини-экрана; исправлено виртуальным холстом `280x580dp` с равномерным
  `graphicsLayer` масштабированием. Повторные снимки всех 4 шагов проверены.
- Обновлённая нижняя панель с мягким fade-градиентом, specular-границей,
  пружинным индикатором и press-scale. В карточках пар: пульсирующая точка
  «Сейчас», 6dp градиентный прогресс-бар, ожидание следующей пары.
- Добавлены `BellsSheet`, экран двойного входа (`AuthScreen`: Telegram-бот
  deep-link + объединённая форма ЭИОС с исправлением русской раскладки),
  живой предпросмотр темы и миниатюрные карточки палитр в профиле,
  двухколоночная сводка GPA/посещаемости и интерактивные курсы/чат в ЭИОС.
- Свежие AVD-скриншоты (Android 35, 1080x2400 @420dpi, `emulator-5582`):
  - `docs/screenshots/onboarding-intro.png` (3D-телефон, шаг 1)
  - `docs/screenshots/onboarding-group.png` (шаг 2, живая смена группы и подгруппы)
  - `docs/screenshots/onboarding-eios.png` (шаг 3, ЭИОС)
  - `docs/screenshots/onboarding-appearance.png` (шаг 4, Сапфир)
  - `docs/screenshots/home-dark.png` (живая пара, логотип, новая панель)
  - `docs/screenshots/bells-sheet.png` (шторка звонков с подсветкой 3-й пары)
  - `docs/screenshots/eios-dark.png` (сводка 4,47 / 92%)
  - `docs/screenshots/profile-dark.png` (аккаунт, live preview, карточки палитр)
  - `docs/screenshots/auth-screen.png` (Telegram-бот + форма ЭИОС)
  - `docs/screenshots/reminder-notification.png` (реальная шторка с логотипом и
    кнопками «Отложить на 5 мин» и «Открыть»).
- Logcat (`AndroidRuntime:E`) пуст. Ограничение: нативный серверный
  `/api/app-auth/*` ещё не активирован, поэтому вход проверен на уровне UI,
  Keystore-абстракции и JVM unit-тестов.

## Раунд 13: Filament `cockpit.glb`, монограмма `Ц42` и нативные свайпы (23.12.2026)

- **OBSERVED.** Все 4 шага онбординга (`onboarding-intro.png`,
  `onboarding-group.png`, `onboarding-eios.png`, `onboarding-appearance.png`)
  на `emulator-5582` рендерят реальную 3D-модель `assets/intro/cockpit.glb`
  через Google Filament 1.82.0 на прозрачном фоне без чёрного прямоугольника и
  без боковых бейджей. Металлические грани и блики совпадают со студийным
  освещением; экраны `786x1572` читаемы, включая вкладки ЭИОС и 6 палитр.
- **OBSERVED.** `reminder-notification.png`: слева тёмный Graphite-круг
  (`#18181B`) с чёткой белой монограммой `Ц42`, правый чёрный квадрат убран,
  текст `2-я пара через 10 мин · 09:55 · now` и `Математический анализ · каб. 312`
  не обрезан, кнопки `Отложить на 5 мин` и `Открыть` на месте.
- **OBSERVED.** В `res/font/onest_*.ttf` обнаружена сигнатура WOFF2
  (`77 4F 46 32`); в `PhoneScreenCanvas.kt` используется безопасный fallback
  на настоящие TTF `manrope_*`.
- **OBSERVED.** `AndroidRuntime:E` в logcat пуст; 44/44 unit-теста, 9/9
  instrumented-тестов и lint `0 errors, 7 warnings, 1 hint` пройдены.

## Раунд 14: настоящий изометрический логотип `Ц42` и TTF `Onest` (23.12.2026)

- **OBSERVED.** В `reminder-notification.png` отображается настоящий
  изометрический логотип `Ц42` из `zifra_logo.png` (`ic_stat_zifra.png`
  mdpi..xxxhdpi) внутри круга `#18181B` слева; правого квадрата нет, текст
  `2-я пара через 10 мин · 09:55 · now` и `Математический анализ · каб. 312`
  не обрезан, кнопки `Отложить на 5 мин` и `Открыть` на месте.
- **OBSERVED.** `ic_launcher_foreground.png` (432x432) содержит чистый
  металлический 3D-логотип `Ц42` без верхнего артефакта (bbox `(34, 26, 126, 134)`).
- **OBSERVED.** В `onboarding-intro.png` текст на экране и внутри 3D-телефона
  `cockpit.glb` рендерится настоящим TrueType-шрифтом `Onest` (`00 01 00 00`).
- **OBSERVED.** `logcat AndroidRuntime:E` пуст; CI run `51257781905` завершился
  `success`.

## Архив проверок предыдущих раундов

## Артефакты

Постоянные снимки для документации лежат в `docs/screenshots/`:

| Файл | Что видно |
|---|---|
| `home-dark.png` | Главная, Graphite Dark, demo-расписание, 3 пары |
| `home-light.png` | Та же главная после реального переключения темы в профиле |
| `home-amoled.png` | Та же главная после переключения на OLED |
| `profile-dark.png` | Профиль: тема, палитры, шрифты, плотность |
| `eios-dark.png` | Demo-ЭИОС: вкладки, средний балл, дисциплины |
| `gallery-dark.png` | Debug UI Gallery: переключатели темы/палитры/шрифта/ширины |
| `reminder-notification.png` | Реальная системная шторка Android с напоминанием о паре |
| `onboarding-intro.png` | Onboarding, шаг 1: расписание и пример карточки |
| `onboarding-appearance.png` | Onboarding, шаг 4: выбор палитры, выбран Сапфир |
| `splash-graphite.png` | Новый Graphite splash вместо старого мятного Z |
| `tablet-home.png` | AVD 1200dp: боковой NavigationRail, Главная без нижней панели |

Рабочие артефакты в `build/ui-review/` (ignored, не коммитятся):

- `before/home-old-amoled.png` - снимок старого мятного `ZifraCore` из
  `HEAD` до переработки;
- `after/home-dark-v1.png` - первый снимок нового дизайна до исправлений;
- `after/home-dark-final2.png`, `home-light-final.png`,
  `home-amoled-final.png`, `profile-dark-final2.png`,
  `eios-dark-final.png`, `gallery-dark-final.png`;
- `after/week-dark-final.png`, `group-sheet-final.png`,
  `calendar-sheet-final.png`, `lesson-sheet-final.png`,
  `home-font130-emulator.png`, `home-font200-emulator-final.png`;
- `after/reminder-sheet.png`, `reminder-aftertap.png`,
  `reminder-notification.png` - проверка WorkManager-напоминания;
- `iterations/preview-final3/` - первые 24 PNG, отрендеренные официальным
  Android CLI 1.1.17205650; `iterations/preview-tablet/` - новый
  `PreviewHomeTabletRail900` (25-й Preview).

## Как проверялось

1. `android preview list :app` нашёл 25 Preview (24 прежних + Tablet Rail 900).
2. `android preview render :app --fqn=... -o ...` отрендерил сначала один
   Preview, затем все 24 прежних и отдельно новый Tablet Rail 900. Первый
   запуск скачал preview pack ~278 MB.
3. На AVD установлен `app-debug.apk`, выполнено `pm clear`, запуск
   `ru.zifra42.app/.MainActivity`.
4. Скриншоты снимались `adb shell screencap` в `/sdcard` и забирались
   `adb pull`; PNG открывались инструментом vision и просматривались.
5. Нажимались реальные элементы: вкладки, тема `Светлая`, тема `OLED`,
   палитра `Графит`, `Неделя`, группа `ПИ-241` -> `ИС-251`, `День`,
   `Открыть календарь`, карточка `Математический анализ`, системный Back.
6. Менялся `settings put system font_scale 1.3`, затем `2.0`, затем
   возвращён `1.0`. Проверялся Logcat на `FATAL EXCEPTION` (не найден).
7. `assembleDebug`, `testDebugUnitTest`, `lintDebug` запускались после
   последних правок.

## Найденные и исправленные проблемы

1. **`Сегодня` была disabled на сегодняшней дате** и почти сливалась с
   фоном. Кнопка стала обычной Secondary, нажатие на текущую дату безопасно
   является no-op.
2. **Сводка считала 4 пары вместо 3**, потому что в «всей группе» на одной
   паре есть две подгруппы. Теперь считается число уникальных номеров пар;
   в недельных карточках аналогично.
3. **Дубль «Далее»** в карточке следующей пары. Верхний badge оставлен,
   нижний повтор удалён; осталась строка «До начала ...».
4. **Крупный шрифт 2.0 ломал колонку времени и футер текущей пары.**
   Для `fontScale >= 1.6` карточка переходит в вертикальную компоновку:
   «2 пара 09:55 - 11:10» сверху, затем дисциплина на всю ширину. Кнопка
   `Сегодня` и `День/Неделя` на таком шрифте занимают две строки; футер
   делит ширину между статусом и остатком. Проверено Preview и реальным AVD.
5. **Нижняя панель на 2.0 превращалась в кашу из подписей.** При
   `fontScale >= 1.6` подписи скрываются, иконки увеличиваются до 24dp и
   получают `contentDescription`; активный индикатор остаётся. На обычном
   масштабе подписи на месте. Проверено на AVD.
6. **Знак `42` вылезал из квадрата при 2.0.** Размер текста логотипа
   компенсируется на `fontScale`, поскольку знак декоративный и имеет
   отдельный `contentDescription = "Zifra 42"`.
7. **Воскресенье не отображалось в недельной ленте**, при выборе 27 декабря
   ни один день не был выбран. Лента стала 7-дневной; на 393dp семь ячеек
   помещаются, на 320/360dp минимум 48dp и горизонтальный скролл к
   выбранному дню. Preview Empty подтверждает выбранное 27.
8. **Заголовок месяца в изолированном Preview календаря был чёрным на
   чёрном.** `Text` теперь явно использует `colors.textPrimary`, не только
   LocalContentColor. Preview Calendar и шторка на AVD показывают «Декабря
   2026».
9. **В недельном режиме сводка показывала данные выбранного дня, а не
   недели.** Теперь «Неделя · 21-26 декабря»; подпись «Демо-данные · время»
   обновляется, если данных ещё нет, больше не показывает старое время.
10. **Gallery игнорировала переданный прогресс** и рисовала 0% по реальным
    часам. `ZifraLessonCard(liveProgress=false)` используется обёртками и
    `ScheduleTimeline`; текущая пара показывает заданный прогресс.
11. **Lint: 6 warnings и 2 hint** (offset, autoboxing, Uri.parse) сокращены
    до 4 warnings: обновления Gradle/Kotlin и старый `mipmap-anydpi-v26`
    (последний существует из-за minSdk 26). Ошибок lint нет.

## Матрица

Обозначения: `PASS` - просмотрен результат после исправлений; `RENDER` -
Preview успешно отрендерен, отдельно не разбирался; `TODO` - не проверено.

| Условие | Где | Результат | Примечание |
|---|---|---|---|
| 393dp Dark | Preview HomeDark393, AVD (411dp) | PASS | стартовый экран чистый, без hero |
| 393dp Light | Preview HomeLight393, AVD после смены темы | PASS | контраст сохранён, реальная смена применяется сразу |
| 393dp OLED | Preview HomeOled393, AVD после смены | PASS | фон #000000, поверхности отличимы |
| 320dp | Preview Home320 | PASS | без обрезки времени; неделя скроллится, выбранная среда видна |
| 360dp | Preview Home360 / HomeFont200 | PASS | 2.0 проверен, время и заголовок читаемы |
| 390dp | - | RENDER | отдельного 390 Preview нет; 393 ближайший |
| 412dp | Preview Home412 | RENDER | не разбирался вручную |
| 432dp | Preview Home432 | RENDER | не разбирался вручную |
| Планшет | Preview `Home Tablet Rail 900`, AVD `wm size 1800x1200`, density 240 (1200dp) | PASS | боковой rail, нижней панели нет, клик Профиль/Главная работает; контент остаётся одноколоночным |
| fontScale 1.0 | AVD, Preview | PASS | основной UI |
| fontScale 1.3 | Preview HomeFont130 | PASS | текст не обрезан; колонка времени остаётся |
| fontScale 2.0 | Preview HomeFont200, AVD | PASS | вертикальная карточка, icon-only нижняя панель, логотип исправлен |
| Длинные названия | Preview HomeLongText | PASS | до 4 строк с ellipsis, полное имя в detail sheet |
| Пустой день | Preview HomeEmpty | PASS | «Пар нет - свободный день», выбранное воскресенье видно |
| Loading | Preview HomeLoading | RENDER | skeleton |
| Network error | Preview HomeError | PASS | отдельное состояние и «Повторить» |
| Offline cached | Preview HomeOfflineCached | RENDER | баннер + данные, не пустой экран |
| Pending | Preview HomePending | RENDER | «Уточняем расписание» |
| Unauthorized | Preview HomeUnauthorized | RENDER | «Нужен вход», не выдуманные данные |
| Week | Preview HomeWeek, AVD | PASS | 7-дневная лента, «Неделя · 21-26 декабря», счёт по слотам |
| Calendar | Preview CalendarDark, AVD sheet | PASS | заголовок месяца виден, выбранная дата читаема |
| Group sheet | AVD | PASS | реальное переключение ПИ-241 -> ИС-251 работает |
| Lesson sheet | AVD | PASS | «Поделиться занятием», «Скопировать кабинет» видны и активны |
| Профиль | AVD/PREVIEW | PASS | 6 палитр, 4 шрифта, плотность; смена темы реально работает |
| UI Gallery | AVD | PASS | debug-вкладка, локальные контролы; 4 вкладки только в debug |
| Gallery broad/темный | Preview/АРТЕФАКТ | PASS | верхний экран, 3 снимка AVD |
| TalkBack, Accessibility Scanner | - | TODO | не запускались |
| Landscape | - | TODO | не проверялось |
| Физический телефон | - | TODO | не использовался |

## Честные ограничения

- Проверка vision субъективна; это не сертификация WCAG. Контраст
  автоматически проверен только для цветовых пар в unit-тесте.
- 320dp и несколько состояний проверены только в Preview, не на реальном
  AVD 320dp.
- `HomeFont200` на AVD снят во время загрузки после рестарта; для оценки
  компоновки это подходит, но финальный кадр после загрузки отдельно не
  пересматривался. Preview HomeFont200 показывает контент.
- Серверные ошибки/успех проверены unit-тестами RemoteRepository и Preview,
  но не реальной сессией, которой пока нет.
- Скорость/частоту кадров, холодный старт, TalkBack и физический ввод не
  измеряли; не заявлять о них как о пройденных.

## Дополнение: напоминания WorkManager (раунд 1)

- Установлен debug APK с WorkManager 2.12.0 и разрешением
  `POST_NOTIFICATIONS`. Эмулятор через root переведён на 02:50 UTC
  23.12.2026 (09:50 Asia/Novokuznetsk), разрешение уведомлений выдано
  `pm grant`.
- В 09:50 открыта карточка пары 09:55-11:10, нажата «Напомнить за 10 минут».
  Так как триггер 09:45 уже прошёл, но пара не закончилась, задержка стала
  нулевой; WorkManager выполнил worker почти сразу.
- `adb shell dumpsys notification --noredact` подтвердил пакет
  `ru.zifra42.app`, канал `zifra_lesson_reminders`, заголовок
  «Скоро 2-я пара» и текст «Математический анализ · Волкова М.С. · каб. 312 ·
  в 09:55». Скриншот реальной шторки: `docs/screenshots/reminder-notification.png`.
- Проверка 10-минутного расчёта в обычном времени покрыта JVM-тестом
  `LessonRemindersTest` (колледж-таймзона, окно/0, прошедшая пара, неверные
  входные данные). Реальная доставка проверена с нулевой задержкой, а не
  ожиданием 10 минут. Диалог выдачи разрешения вручную не проликан: для
  теста permission выдан через adb; ветка запроса разрешения компилируется.

## Дополнение: onboarding и иконка (раунд 2)

- На AVD после `pm clear` открылся шаг 1/4. Пройдены шаги: 1 «Расписание» ->
  2 «Группа» (выбрана ПИ-241) -> 3 «Больше чем расписание» -> 4 «Стиль»
  (выбран Сапфир) -> «Начать». Главная показала ПИ-241 и сапфировую палитру.
  «Назад», прогресс-полоска, «Пропустить» и повтор из профиля
  «Знакомство» проверены; после завершения и рестарта приложение не просит
  пройти знакомство снова.
- Во время QA найден и исправлен баг: если менять группу/палитру в середине
  onboarding, неявный fallback ошибочно завершал его. Теперь флаг
  `onboarding_completed` читается только из DataStore, а отсутствие ключа
  означает первый показ. Старые alpha-установки после обновления также один
  раз увидят знакомство (это задокументировано).
- Открытие приложения показало старый мятный launcher icon и splash
  `#0B1412`. Он заменён: adaptive icon на `#0A0A0D`, Graphite-плитка
  `#141418`, знак Z цвета `#F5F5F7`, тот же monochrome path. После сборки
  снят и просмотрен новый splash `splash-graphite.png`; мятных пикселей нет.
- В тексте onboarding убраны длинные тире U+2014, лимит по всему Android-
  проекту проверен.
- Ограничения: выбор учебного дня/подгруппы в онбординге и tour-подсказки
  не сделаны; шаг групп в release пуст до реального входа (честный текст).
- Скриншоты шагов 2 и 3 лежат в ignored `build/ui-review/after/onboarding-*.png`.
  Постоянные снимки для документации - `onboarding-intro.png`,
  `onboarding-appearance.png`, `splash-graphite.png`.

## Дополнение: адаптивный rail (раунд 3)

- `ZifraAdaptiveScaffold` при ширине < 600dp оставляет прежнюю плавающую
  нижнюю панель. При >= 600dp нижняя панель не создаётся, слева появляется
  `ZifraNavigationRail` шириной 92dp (76dp при fontScale >= 1.6 с
  icon-only и contentDescription). Выбранный раздел получает
  `surfaceSelected`, а верхний бренд-знак остаётся только в рельсе.
- Preview `PreviewHomeTabletRail900` (900x720dp) добавлен и отрендерен
  Android CLI: 25 Preview в `preview list`. Первый рендер показал дубль
  «42» (в рельсе и шапке) и lint-предупреждение о `Configuration.screenWidthDp`;
  дубль убран через `LocalWindowInfo.current.containerSize`, а lint снова
  даёт 0 errors / 4 warnings.
- На AVD проверено вживую: `wm size 1800x1200`, `wm density 240` (1200dp),
  приложение получило конфигурацию, показало рельс (Главная / ЭИОС /
  Профиль / Галерея), сапфировую палитру и группу ПИ-241 из предыдущего
  входа. Нажатие рельса «Профиль» открыло экран профиля, затем «Главная»
  вернула дату/расписание. Верхний дубль «42» на скриншоте отсутствует.
- PNG: `docs/screenshots/tablet-home.png`. После проверки `wm size reset` и
  `wm density reset` возвращены 1080x2400 @420dpi; AVD остановлен.
- Ограничения: на планшете контент пока одноколоночный, растягивается на
  всю ширину; двухпанельного list-detail, rail для 600-720dp large text на
  реальном AVD и landscape-телефона нет. Навигация проверена в одном
  размере; сохранение состояния процесса не проверялось.
