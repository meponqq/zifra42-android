# UI references: что изучено и как применено

Документ фиксирует выборочное чтение открытых исходников для переработки
интерфейса Zifra 42. Код, ресурсы, логотипы и шрифты этих проектов в APK не
копировались. Использованы только инженерные идеи и визуальные принципы;
реализация Zifra написана на Kotlin и Compose самостоятельно.

## Срез репозиториев

Изучение выполнено 23.12.2026 по веткам из GitHub API. Полные репозитории не
скачивались: дерево файлов получено через GitHub Trees API, затем читались
отдельные файлы и диапазоны строк.

| Проект | Ветка и commit | Лицензия по GitHub | Что читалось |
|---|---|---|---|
| [Telegram Android](https://github.com/TelegramMessenger/Telegram-Android) | `master`, `4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7` | GPL-2.0 | `ActionBar/BottomSheet.java`, `ActionBar/Theme.java`, `Cells/ChatMessageCell.java`, `ArticleViewer.java`, `Components/ItemOptions.java`, `PinchToZoomHelper.java` |
| [Signal Android](https://github.com/signalapp/Signal-Android) | `main`, `c05596c69b6af86bd7383ff32c30090f6d80d0d2` | AGPL-3.0 | `ConversationItemThumbnail.kt`, `MessageBubblePreview.kt`, `MediaViewerActivity.kt` |
| [Element X Android](https://github.com/element-hq/element-x-android) | `develop`, `608f229d28723c9d22af28c4be198c80e0c5e534` | AGPL-3.0 | `features/messages/impl/.../MessagesView.kt`, `timeline/components/TimelineItemEventRow.kt` |
| [Now in Android](https://github.com/android/nowinandroid) | `main`, `2982e63cb691ad49cd009aab43dc206fee6699c2` | Apache-2.0 | `core/designsystem/.../Button.kt`, `Navigation.kt`, `icon/NiaIcons.kt` |
| [Android Compose Samples](https://github.com/android/compose-samples) | `main`, `924e1b5587f54f1a8b48c39aee0f30c2f503f97d` | Apache-2.0 | `Jetsnack/.../components/Scaffold.kt`, `components/Button.kt` |
| [Fossify Calendar](https://github.com/FossifyOrg/Calendar) | `main`, `2483f8f6addffc4e609ea6aae69b75677a13f24b` | GPL-3.0 | `adapters/DayEventsAdapter.kt`, `adapters/EventListWidgetAdapter.kt` |
| [Kizitonwose Calendar](https://github.com/kizitonwose/Calendar) | `main`, `c2711b3c7fdf027e9a6bad55be9a7d979a288699` | MIT | `README.md`, `compose/.../weekcalendar/WeekCalendar.kt` |

Дополнительно как инструкция установлен [OpenUI skill](https://github.com/thesysdev/skills/tree/main/skills/openui)
из commit `5e5ff43cb69752fbbd930f81325b678a87f93a63`. В корне этого
репозитория на дату проверки не найден файл лицензии; поэтому skill
используется только как локальная инструкция и не является зависимостью
приложения. Вопрос лицензии на распространяемый набор skill-файлов вынесен в
`KNOWN_ISSUES.md`.

## Telegram Android

**Bottom sheets.** `BottomSheet.java` сам считает нижний inset, высоту
клавиатуры и доступную высоту; на планшете ограничивает ширину (в коде видно
`min(dp(500), ...)`), а не растягивает шторку на весь экран. Фон хранится как
ключ темы (`setBackgroundColorKey`), а не как зашитый цвет. Появление
начинается со сдвига контейнера из-за экрана и занимает заметно больше
одного кадра; после завершения анимации тяжёлый слой выключается
(`setLayerType(LAYER_TYPE_NONE)`).

В Zifra: `ZifraBottomSheet` построен на Compose `ModalBottomSheet`, получает
`imePadding()` и `navigationBarsPadding()`, цвет берёт из `LocalZifraColors`,
а `ZifraTheme` задаёт форму шторки. Долгие декоративные анимации не
добавлялись; системный modal sheet отвечает за drag, затемнение и Back.

**Контекстное меню.** В `ChatMessageCell.onLongPress` сначала проверяются
жесты дочерних элементов: горизонтальный drag rich-layout или hold виджета
отменяют меню сообщения. Это важное правило приоритета: контекстное действие
не должно перехватывать уже начатый жест другого контроля. В `ItemOptions`
меню имеет собственные анимацию масштаба, фон из темы и закрытие после
выбора.

В Zifra: нажатие на карточку пары открывает подробную шторку, а не скрытое
меню; свайп по расписанию меняет день, вертикальный свайп прокручивает
ленту. Долгое нажатие и контекстное меню для пар пока не добавлены, чтобы не
спорить с этими жестами. Это кандидат в ROADMAP, а не выданная функция.

**Анимация нажатия.** В сообщениях есть явная тактильная обратная связь
(`performHapticFeedback`) и отдельные проверки touch-состояний. В Zifra
`ZifraLessonCard` использует `MutableInteractionSource`,
`collectIsPressedAsState()` и `graphicsLayer`-масштаб 0.985 за 100 мс.
Масштабируется только draw-слой, без пересчёта layout. Переключатель
пользовательских анимаций отключает эффект; вкладки дают короткий
`TextHandleMove` haptic, если он включён.

**Темы.** `Theme.java` держит центральную таблицу ключей цветов и
fallback-ключи; один и тот же ключ используется разными экранами, а
`setBackgroundColorKey` позволяет элементу следовать смене темы. Это
подтверждает наш выбор семантических `ZifraColorTokens` и одного
`CompositionLocal`, а не набора hex-констант по экранам.

**Просмотр изображений и zoom.** `ArticleViewer` переадресует касания
`PinchToZoomHelper`, когда открыт overlay-режим масштабирования; для
полноэкранных фотографий используется отдельный `PhotoViewer`. В Zifra
просмотрщик материалов ещё не реализован. Зафиксированы требования для
следующего этапа: один владелец жеста (pinch/double tap/pan), блокировка
родительского скролла в увеличенном состоянии и явный сброс масштаба.

**Типографика и сообщения.** `ChatMessageCell` сам разбирает touch-события
текста и ссылок, предоставляет виртуальные узлы accessibility и не позволяет
выбору текста конфликтовать со свайпом. В Zifra для обычных карточек
используются крупные читаемые заголовки, отдельная колонка времени и
табличные цифры; для чата в будущем нужен отдельный слой ссылок и семантики.

## Signal Android

`ConversationItemThumbnail` разделяет миниатюру сообщения, album, play
overlay, границы и состояние загрузки; в комментариях и API видны отдельные
обработчики нажатия на превью, передачу и отмену. `MediaViewerActivity`
монтирует Compose внутри Activity и использует `MaterialContainerTransform`
для перехода к просмотру, а не открывает новую визуально чужую страницу.

Что применено: в `AttachmentPreview` имя файла и метаданные не зашиты в
изображение-заглушку; у будущего `MaterialViewer` должен быть явный контейнер
со своим loading/error и переходом из строки вложения. Пока реализованы
только компактные превью и каркас будущего экрана, полноценного media viewer
сейчас нет. Копировать Signal-код и ресурсы нельзя (AGPL-3.0).

## Element X Android

`MessagesView` показывает зрелую структуру Compose-экрана: собственный
`Scaffold` и `contentWindowInsets`, затем `consumeWindowInsets(padding)` у
контента; для поля ввода - `imePadding()`, отдельные вычисления
доступной высоты и аккуратная обработка видимости клавиатуры. В файле есть
несколько Preview-вариантов (обычный, selection mode, accessibility).

`TimelineItemEventRow` принимает слот `eventContentView` (а не жёстко
зашивает один тип сообщения), использует `rememberUpdatedState` для свежих
callback-ов в долгоживущих лямбдах, `MutableInteractionSource`, кастомные
accessibility actions и `clearAndSetSemantics` там, где нужен один узел
вместо десятков вложенных.

Что применено: `ZifraScaffold` и однократное применение inset-padding,
`imePadding()` в шторке, Preview-набор для состояний, отдельные обёртки
`CurrentLessonCard`/`NextLessonCard`, контент-слот `trailing` у карточки
занятия. Кастомные accessibility actions и полноценный selection mode пока
не перенесены; это записано в ROADMAP.

## Now in Android

`NiaButton` - тонкая обёртка вокруг Material Button с `RowScope`-слотом
контента, вариантами text/icon и preview-ами. `NiaNavigationSuiteScaffold`
принимает `WindowAdaptiveInfo` и выбирает между нижней навигацией и rail
через `NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo`; цвета
выбранного состояния собраны в одном месте. `NiaIcons` централизует
контракт иконок.

Что применено: `ZifraButton` принимает `leadingIcon`, стиль и loading, а не
дублирует кнопки по экранам; `ZifraIcons` - единый контракт контурных иконок;
`ZifraColors`/`ZifraTypography`/`ZifraShapes`/`ZifraSpacing` - единые
токены. Идея выбора между нижней панелью и вертикальной навигацией по
ширине окна применена в `ZifraAdaptiveScaffold`/`ZifraNavigationRail`
(>= 600dp). Это собственный Compose-rail на наших токенах, а не
копирование `WindowAdaptiveInfo` из Now in Android.

## Android Compose Samples (Jetsnack)

`JetsnackScaffold` - пример тонкой обёртки `Scaffold`, которая централизует
цвета и слоты `topBar/bottomBar/snackbarHost`, не смешивая хром с
содержимым. В Zifra так устроен `ZifraScaffold`: он задаёт фон и системные
insets, принимает `bottomBar` и Snackbar host, а `NavDisplay` получает уже
готовый `PaddingValues`. Это исключает ручное дублирование отступов под
плавающей панелью.

## Fossify Calendar

`DayEventsAdapter` и `EventListWidgetAdapter` - это Views/RecyclerView и
RemoteViews, а не Compose. Полезны продуктовые правила: у события есть
отдельная колонка времени, цветовая полоска, вторичное описание и
зачёркивание/приглушение прошедших и выполненных элементов; в виджете
используются заголовки секций дня и месяца.

Что применено: прошедшие пары приглушаются, отменённая - зачёркивается и
имеет текстовую метку (не только цвет), у карточки есть отдельная колонка
времени. Код Fossify не копировался, его лицензия GPL-3.0 не смешивается с
GPL-3.0-only Android-клиента. Виджеты и синхронизация с календарём остаются
в ROADMAP.

## Kizitonwose Calendar

README библиотеки описывает три режима (week/month/year), выбор одного или
нескольких дней, границы диапазона, кастомные ячейки и `LazyRow`/`LazyColumn`
как основу. `WeekCalendar.kt` показывает ключевой приём: неделя - элемент
`LazyRow` с ключом по первому дню недели, а дни внутри недели имеют
стабильные веса. Это даёт бесплатный свайп между неделями и восстановление
позиции без ручного индекса.

В Zifra не добавлена зависимость библиотеки: текущий `WeekCalendar` -
собственный `LazyRow` по шести учебным дням с ключом
`date.toEpochDay()`, а `ZifraCalendar` - собственная месячная сетка.
Использованы принципы стабильных ключей и отдельных визуальных состояний
`selected`/`today`; полноценный paging месяцев свайпом пока не реализован и
включён в ROADMAP.

## OpenUI

Прочитаны `SKILL.md`, `references/android.md`, `component-library.md`,
`openui-lang.md` и `theming.md`. OpenUI - генеративный UI, где модель
возвращает OpenUI Lang, а приложение рендерит его своей библиотекой.
Полезные для Zifra принципы:

- **Один контракт компонента.** Компонент описывает props, состояния и
  действия один раз, а приложение и документация используют этот контракт.
- **Плоские props и явные варианты.** Вместо булевой мешанины - понятные
  `LessonState`, `DeadlineTone`, `ThemeMode`, `CardDensity`.
- **Слоты вместо жёсткой структуры.** У карточки занятия есть `trailing`;
  `ZifraButton` принимает иконку и loading; `ZifraScaffold` принимает
  `bottomBar`.
- **Preview и независимые состояния.** Для каждого визуального состояния
  должен быть Preview; UI Gallery показывает их вместе.
- **Действия и формы - данные, а не скрытые сайд-эффекты.** В Zifra действия
  передаются callback-ами, а бизнес-операции идут через ViewModel/Repository.
- **Дизайн-токены - единственный источник темы.** `LocalZifraColors`
  позволяет витрине менять тему локально без записи в DataStore.

OpenUI runtime, KSP-плагин и `@OpenUIComponent` в приложение **не
подключались**: для статического клиента Zifra генерация UI моделью во время
работы не нужна и противоречит ограничению задачи. Никакие пользовательские
данные не отправляются внешним моделям. `openui` используется только как
архитектурная и дизайнерская инструкция.

## Оригинальный Mini App Zifra 42

Главный визуальный источник - Svelte-исходники и снимки Mini App:
графитовый тёмный фон, карточки с тонкой границей, колонка времени слева,
компактные заголовки, нижняя панель из трёх разделов, шрифт Onest,
аккуратные состояния «сейчас/далее/замена», спокойные цвета статусов.
Системная шапка Telegram, его логотипы и кнопка закрытия не переносились.

## Итог применения

| Источник | Конкретный результат в коде |
|---|---|
| Telegram | центрированные токены темы, шторка с inset/IME, press-scale 0.985 за 100 мс, haptic навигации, приоритет жестов |
| Signal | структура вложения с метаданными и состояниями, план media viewer |
| Element X | `Scaffold` + `consumeWindowInsets`, слоты, Preview по состояниям |
| Now in Android | `ZifraButton`/`ZifraIcons`, токены, адаптивный rail в ROADMAP |
| Compose Samples | `ZifraScaffold` как тонкая оболочка с цветами и PaddingValues |
| Fossify | отдельная колонка времени, приглушение прошедших пар, зачёркивание отменённых |
| Kizitonwose | стабильные ключи дат, визуальные состояния `selected/today`, LazyRow недель |
| OpenUI | плоские контракты, слоты, состояния-свойства, UI Gallery и Preview как контракт |
| Мини-апп Zifra | исходная визуальная идентичность: Graphite, Onest, композиция и плотность |
