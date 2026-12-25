# Цифра 42 Android: аудит и паритет Mini App, 25.12.2026

Статус: локальная итерация в существующем рабочем дереве. Ничего не публиковалось, приватный Rust-бэкенд, WAF и внешние сервисы не изменены. Различаем наблюдаемое в коде, реально проверенное на тестах и не проверенное на физическом устройстве.

## Сетевое соединение

Раньше Android ошибочно считал любой HTTP 403 неверным паролем, отсутствующей привязкой или завершением сессии, в том числе при ответе Cloudflare. В некоторых ветках это стирало токен и кэш. В серверном контракте есть разные машинные коды: `eios_captcha_required`, `eios_credentials`, `banned`. Исправление отличает явный заголовок `cf-mitigated: challenge`, машинный код проверки ЭИОС, обычный отказ и подтверждённую невалидность авторизации. Реальная неверная сессия по 401 и явный ban сохраняют предусмотренную контрактом обработку. При проверке безопасности не повторяем защищённый запрос и не запускаем цепочку вторичных загрузок. Недельный 429 сохраняет сведения о Retry-After. Кэшируемый журнал при ошибке остаётся доступен с предупреждением об устаревших данных.

Источник: [официальное определение ответа Challenge Page](https://developers.cloudflare.com/cloudflare-challenges/challenge-types/challenge-pages/detect-response/). Обычный 403 не является доказательством Cloudflare. Внешняя ЭИОС может потребовать официальную проверку в браузере или согласованный интерфейс интеграции; клиентское исправление обработчика не отменяет это ограничение. Не тестировали обход, не меняли WAF или туннель, не выполняли реальные входы во внешнюю систему.

## Сравнение Android и Mini App

| Направление | Mini App | Android: результат итерации / остаток |
|---|---|---|
| Расписание и дни | Свайп, переключение день/неделя, календарная навигация | Сохранены, усилена контрастная выбранная дата и независимая метка сегодня, при большом шрифте доступная сетка 2 ряда. Кнопка открытия выбранной недели. |
| Звонки | Личный режим и справочник всех звонков | Личные пары и общая сетка теперь разделены. Статусы из реального доменного расписания, окно между занятиями не объявляется текущей парой. Кабинеты, подгруппы и параллельные пары отображаются отдельно. |
| Профиль | Состояние ЭИОС, новости, помощники | Постоянная секция учётной записи, компактный выход с подтверждением, статус привязки и новости с unread-бейджем. Академические сведения и куратор пока не протянуты в профиль; без дополнительных запросов. |
| Онбординг | Поиск группы и осознанная настройка | Поиск большого каталога, 12 вариантов на порцию, понятное пустое состояние, выбранная группа остаётся заметной. Шаги имеют понятные названия, выбранное состояние и 48dp touch targets. При вводе и низком окне освобождается место. |
| Учебный план ЭИОС | Сводный план с today/week/overdue/open/resolved и объединением постов/курсов | Локальный учебный план из уже доступных EiosTask: три приоритетных задания, полный список, дедуп по валидным room+post, конфликт отмечается явно, знания о дате не домысливаются. Полный union курсов/комнат и точные календарные периоды требуют дополнительной модели и контрактов. |
| Загрузка, пустые состояния, ошибки | Отдельные состояния загрузки данных | Независимые состояния комнат/заданий/курсов, поиск чатов с empty-state и сбросом, каталог собеседников не грузится автоматически на пустом списке. Предупреждение о старом кэше. |
| Кэш личных данных | Привязка к владельцу и поколению данных | Найдены риски несовпадения текущего аккаунта и запоздалого ответа. Комната и связанный кэш защищаются идентификатором сессии и поколением, явно очищаются при invalidation/logout. Проверки синтетическими аккаунтами. |
| Чаты | История до текущей страницы, закрепления, разрешённые редактирование/удаление, реакции, файлы | Текстовый чат, вложения ответов на задания и теперь read-only пагинация старых сообщений: before, hasMore, закрепление, дедуп, сохранение истории и позиции прокрутки при poll. Отдельный upload в чат, редактирование, удаление и реакции не реализованы в этой итерации. |
| Доступность и дизайн | Web reduced motion, мобильная адаптация | Graphite сохранён. Ползунок fixed final value/cancel, RTL сегментированный контрол, крупные зоны нажатия; улучшены контраст мелких подписей и 48dp кнопка обновления в подходящих виджетах. Месячная сетка на 320dp, TalkBack и системный масштаб требуют дополнительной отдельной проверки. |
| Нативные преимущества | Внутри Telegram | У Android есть нативные виджеты, локальный Room, Live Notifications, biometrics, native PDF/изображения, установка и обновления. Их сохраняем, не превращаем приложение в WebView. |

## Проверки

- Первый локальный UI-smoke на Android 16 AVD: 5/5, синтетические данные; скриншот `D:\zifra42bot\artifacts\android-2026-12-25-home-ui.png`.
- Вторая сборка Dev: JVM 185/185, debug APK собран, lint 0 ошибок, 2 предупреждения о свежей версии Kotlin и 1 hint (primitive float state).
- Полная ранняя instrumented-серия AVD: 24/25. Единственный отказ - удалённая из старого интерфейса палитра Сапфир в стресс-тесте. Тест обновляется для текущих реальных палитр без ослабления повторов и assertions.
- Итоговый проход Dev и Official: 208/208 JVM каждый, два debug APK собраны, lint 0 ошибок и 2 уведомления о версиях Kotlin. Полная offline AVD-серия: 34/34, 69.28 сек. В промежуточном проходе пойман и исправлен реальный дефект компактного виджета при масштабе шрифта 1,3x; добавлены проверки 2x. Физический телефон Android 16 доступен через беспроводную ADB; отдельная Community QA-сборка для безопасного теста готовится.

## Основные файлы

- `app/src/main/java/ru/zifra42/app/core/network/ApiProblem.kt`, `SessionRefreshInterceptor.kt`, `core/auth/AuthRepository.kt`, `core/data/EiosRepository.kt`, `core/data/ScheduleRepository.kt`, `AppContainer.kt`.
- `feature/schedule/ScheduleScreen.kt`, `ScheduleSheets.kt`, `BellsAgenda.kt`, `feature/profile/ProfileScreen.kt`, `CustomBackgroundSection.kt`, `feature/onboarding/OnboardingScreen.kt`, `feature/eios/EiosScreen.kt`, `EiosStudyPlan.kt`.
- `core/designsystem/ZifraComponents.kt`, `feature/widget/WidgetRenderer.kt`, `res/layout/widget_live.xml`, `res/layout/widget_day.xml`.
- Тесты: JVM `ApiProblemTest`, `SessionRefreshTest`, `RemoteScheduleRepositoryTest`, `EiosRepositoryTest`, `EiosStudyPlanTest`, `BellsAgendaTest`; instrumentation `WeekCalendarNavigationTest`, `ScheduleSheetsParityTest`, `ProfileHubActionsTest`, `OnboardingScreenUiTest`, `DesignSystemInteractionTest`, `WidgetAccessibilityTest`, `AppStressInstrumentedTest`.

Сопутствующие документы: [PLAN](PLAN.md), [FINDINGS](FINDINGS.md), [PROJECT_STATE](PROJECT_STATE.md), [HANDOFF](HANDOFF.md).

## Что требуется для реальной проверки подключения

- Зафиксировать точный статус и безопасный машинный код ответа на обычный запрос, без тела HTML, cookie, токенов, логинов и паролей. Различать WAF собственной зоны Цифры 42 и внешнюю ЭИОС.
- Если блокируется собственный API, администратор проверяет соответствующее событие в Cloudflare и проектирует поддерживаемую аутентификацию для машинного клиента с ограничением запросов. Не отключать защиту для всей зоны.
- Если проверку требует сторонняя ЭИОС, применять её официальный браузерный сценарий или согласованный интерфейс. Не выдавать сохранённые данные за свежие и не пытаться преодолевать отказ автоматическими повторами.
- Реальные тесты входа и доступа к учебным данным требуют явного разрешённого сценария и поддерживаемой интеграции; локальные HTTP fixtures проверяют предсказуемую реакцию клиента, но не гарантируют доступность вышестоящего сервиса.

## Итоговые артефакты Dev / Official

- Dev: `D:\zifra42bot\android_app\app\build\outputs\apk\dev\debug\app-dev-debug.apk`, SHA-256 `6228CC5B2D9F25A9BAE118E11F9DB7B600F9E48E7F32E5B0CC9D93B28890CD64`.
- Official debug: `D:\zifra42bot\android_app\app\build\outputs\apk\official\debug\app-official-debug.apk`, SHA-256 `95C400B4B88C94456B460F8676655F0D64F651C892C9EBB14CB42E92AEC479B6`.
- Инструментальные проверки AVD: `D:\zifra42bot\artifacts\android-2026-12-25-instrumented-round4.log`.
- Скриншоты синтетического теста (Graphite, светлая тема, неделя, звонки, ЭИОС, профиль и оформление): `D:\zifra42bot\artifacts\android-2026-12-25-visual`.
- `app/build/reports/tests/testDevDebugUnitTest/index.html`, `app/build/reports/tests/testOfficialDebugUnitTest/index.html`, `app/build/reports/lint-results-devDebug.html`, `app/build/reports/lint-results-officialDebug.html`.
- Граф Android пересобран: 3519 узлов, 10440 рёбер, 203 сообщества.

## Дополнительный аудит согласованности и конфиденциальности

Три независимых агента проверили авторизацию, расписание и фоновые потребители после основных UI-правок. Найдены и исправлены в локальном коде:

- **P0 AuthRepository / SecureSessionStore:** 401 старого запроса мог повториться с токеном нового аккаунта; поздний refresh мог восстановить сессию после выхода. Добавлены поколение сессии, lineage предыдущего токена, атомарный переход учётной записи, отказ от публикации токена при ошибке persistence, проверки отменённых/запоздалых логинов. Никаких запросов к внешнему сервису не требуется для регрессий.
- **P1 AppContainer:** все слоты одной очереди OkHttp могли ожидать refresh, который сам стоял в этой очереди. Отдельная очередь auth, общий TLS/пул соединений, синтетическая проверка насыщенной очереди.
- **P1 ScheduleViewModel / RemoteScheduleRepository:** при смене даты мог прийти неактуальный ответ другого режима, при смене аккаунта сохранялись старые группы или поздняя запись в защищённый Room-кэш. Оба режима инвалидации, блокировка группы по данным сессии, генерация кэша, очистка при явном отказе в доступе. При временной проверке или сетевом сбое кэш сохранён.
- **P1 Widget / LessonProgress / EiosUpdateWorker / InstantPushService:** чтение и публикация защищённого расписания не должны переживать замену сессии; отпечаток уведомлений ЭИОС должен начинаться с текущего аккаунта. Добавлены guarded локальные действия, фильтр старого токена, раздельный ID уведомлений 4291/4290. Общий watermark пока не перепроектирован в отдельные постоянные значения для каждой учётной записи; это остаточный пункт аудита.

Контрольный этап на физическом Android 16 A001: Community QA 29/30, один onboarding-test потерял все Compose roots после ввода. Тот же тест прошёл 3/3 в изолированных повторах. Причину единичного сбоя не установили, тест не ослабляли. Временный QA-пакет удалён, прежний Dev не изменён. Эта проверка предшествует дополнительным concurrency-правкам. Новый полный локальный прогон запущен отдельно.
## Итоговая проверка 25.12.2026 (08:03 МСК, заменяет ранние контрольные сборки)

| Проверка | Результат |
|---|---|
| Dev Debug: JVM, assemble, lint | 229/229, APK собран, 0 ошибок lint |
| Official Debug: JVM, assemble, lint | 229/229, APK собран, 0 ошибок lint |
| Community Debug: JVM, assemble, lint | 229/229, APK собран, 0 ошибок lint |
| Dev Debug: offline Android 16 AVD | 34/34, 100.583 с; сеть восстановлена 0/1/1 |
| Official Release: R8/resource shrink + lint | BUILD SUCCESSFUL, 0 ошибок lint; APK без подписи |
| Реальный A001, предшествующий UI checkpoint | 29/30, единственный отказ теста онбординга, затем 3/3 этого теста; не полный чистый прогон; final build на телефон не ставился |

Во всех четырёх lint-отчётах 2 предупреждения о доступной версии Kotlin 2.5.0 (закреплена 2.4.21), ошибок нет. При компиляции есть отдельные предупреждения о deprecated API и константных выражениях. 229 уникальных JVM-тестов прошли на трёх debug-вариантах (687 выполнений), плюс 34 инструментальных теста AVD. Release JVM task в проекте отсутствует. Это локальная верификация; подписанный release и реальный свежий ЭИОС не проверены.

### Финальные файлы и SHA-256

| APK (путь относительно android_app) | SHA-256 |
|---|---|
| `app/build/outputs/apk/dev/debug/app-dev-debug.apk` | `E40FD677434DC8C1B86614845FAC391B3ECDCA977CB04FBC48FC771A50F9EFD9` |
| `app/build/outputs/apk/official/debug/app-official-debug.apk` | `90A686D09FF558E22E3F6F12F1E3E1158FFC7FAAFBE14B73912D261A645779B8` |
| `app/build/outputs/apk/community/debug/app-community-debug.apk` | `E71825CC83CEB9A14BC7991FD94C3EB04518D96B8E715E3240D519406DDB6DF7` |
| `app/build/outputs/apk/official/release/app-official-release-unsigned.apk` (30 826 537 байт, четыре ABI, minSdk 26) | `F4922F6E8CE442999B6478848672441E051626F2D9D385DC06EC026F86CFBBD8` |

Последняя release-сборка не предназначена для установки без подписи. Без публикации, коммита, изменения серверной части/WAF или DNS. Физический телефон остался в прежнем состоянии, отдельные тестовые пакеты удалены. Новые логи: `D:\zifra42bot\artifacts\android-2026-12-25-final-debug-gradle.log`, `android-2026-12-25-final-instrumented.log`, `android-2026-12-25-final-release-gradle.log`. Скриншоты предыдущего UI checkpoint: `D:\zifra42bot\artifacts\android-2026-12-25-visual`.

### Остаток перед выпуском

1. Отдельный пользовательский прогон реального разрешённого входа с новой сборкой на физическом телефоне, с проверкой свежего ответа расписания, комнат, дедлайнов, курсов и чатов, а не только тёплого кэша. Если сторонняя ЭИОС требует подтверждение, использовать предусмотренный ею способ входа/поддерживаемую интеграцию.
2. Подписанный release APK, проверка обновления на физическом Android без стирания данных, FCM/reboot/Doze и TalkBack/батарея. Команда публикации в scope не входит.
3. Остальной паритет: расширенный учебный план, редактура/реакции/загрузка вложений чата, академические поля профиля и отдельная миграция watermark по аккаунтам. Это список улучшений, не обещание, что текущий клиент реализует все функции Mini App.
Граф Android пересобран после финальных правок: 3619 узлов, 10799 рёбер, 205 сообществ.

## Дополнение Round 2-4 (25.12.2026, локально, без коммита и пуша)

После контрольного аудита выполнены Round 2 (независимые стадии ЭИОС, per-account push watermark, карточка академических полей в Профиле, группировка подгрупп в `BellAgendaRow`, доступность `ZifraCalendar`) и Round 3-4:

- `EiosUpdateWorker.kt` (`account_key_v2` + `EiosUpdateDetector.resolvePreviousFingerprint`): отпечаток уведомлений ЭИОС теперь привязан к хэшированному `accountKey`; при смене аккаунта без вызова `clearBaseline()` baseline сбрасывается безопасно, без ложных уведомлений. Добавлены 3 unit-теста в `EiosUpdateDetectorTest.kt`.
- `EiosViewModel.kt` + `ZifraApp.kt` + `EiosScreen.kt`: загрузка ЭИОС вынесена в `viewModelScope`, поэтому переключение вкладок `Главная` / `ЭИОС` / `Профиль` больше не отменяет запросы `deadlines`/`rooms`/`courses`/`chat`. Повторы `retryDeadlines`, `retryRooms`, `retryCourses`, `refreshChat` полностью независимы и не блокируются соседними стадиями. Добавлены 4 unit-теста в `EiosViewModelTest.kt`.
- `ProfileScreen.kt`: prefetch новостей, уведомлений и учебного календаря переведён на параллельный `coroutineScope`.
- `ProfileSubScreens.kt`: устранены 2 предупреждения компилятора (`Condition is always 'false'`).
- `ProfileHubActionsTest.kt`: добавлен инструментальный тест `linkedEiosSnapshotShowsAcademicCardAtCompactLargeFont` (`320.dp`, шрифт `1.5x`).
- Скриншоты `docs/screenshots/` обновлены из `ShowcaseCaptureTest` (только синтетические demo-данные); визуально проверены [bells-sheet.png](screenshots/bells-sheet.png), `home-dark.png`, `eios-dark.png`, `profile-dark.png`, [widget-states.png](screenshots/widget-states.png).
- Граф `graphify update .` обновлён: `3688 nodes, 10983 edges, 236 communities`.

### Итоги проверки Round 4

| Проверка | Результат |
|---|---|
| `devDebug` / `officialDebug` / `communityDebug` JVM | `239/239` на каждом flavor (43 suites, 0 failed/errors/skipped) |
| `devDebug` / `officialDebug` / `communityDebug` / `officialRelease` lint | `ERR=0 WARN=2 INFO=0` во всех 4 (только `NewerVersionAvailable` в `libs.versions.toml:3`) |
| `officialRelease` R8/minify + shrinkResources | `BUILD SUCCESSFUL` (APK без подписи) |
| `emulator-5556` (`ZifraLiveQA361`, `devDebug`) | `OK (37 tests)` в `59.93s` (`LessonNotificationTest`: `promoted=true`, `promotionAllowed=true`) |
| Гигиена тире | `CODE_DASH_HITS=0`, `TS_DASH_HITS=0`; в `docs/` 2 старых хита только в `FINDINGS.md` (не тронут) |
| `git diff LICENSE` | `0` байт |
| Физический `00201353Y005691` (заблокирован) | `adb install -r` завис в фоне >120s (вероятно, блокировка экрана / confirm-prompt), задача отменена; телефон не будили и не чистили. Установка на телефон остаётся `UNKNOWN` до разблокировки. |

### Финальные APK Round 4 и SHA-256

| APK (относительно `android_app`) | Размер | SHA-256 |
|---|---|---|
| `app/build/outputs/apk/dev/debug/app-dev-debug.apk` | `54395148` B | `39bbc7db666cda826d4cfe9901872131bd965e078923dd252a0c341dbf761b1a` |
| `app/build/outputs/apk/official/debug/app-official-debug.apk` | `55457382` B | `2c13b6088f0bfc0299576ff61bf3e3455b5e9dd63d1cc8a7adb3f7e90432ec00` |
| `app/build/outputs/apk/community/debug/app-community-debug.apk` | `54095655` B | `6a58deee260fbe5215630ca52a9eb25e159ba81addc285794d02d6199ffb8a73` |
| `app/build/outputs/apk/official/release/app-official-release-unsigned.apk` | `30826537` B | `8c816136e6d458e6020f6c70708c20cc0c10010863a3decde507e9fd728a7308` |
