# Agent Skills проекта

Дата установки и проверки: 23.12.2026. Проект: `android_app`.
Все 27 каталогов лежат в `android_app/.agents/skills/<name>/SKILL.md`.
Проверено скриптом: 27 SKILL.md, у каждого корректный YAML frontmatter,
`name` совпадает с именем каталога, `description` не пустой; связанные
`references/` скопированы. Дубликатов имён нет.

## Как устанавливалось

- Android CLI `1.1.17205650` из SDK `cmdline-tools/latest/bin/android.exe`;
  `android init` добавил глобальный `android-cli` в каталоги агентов
  (включая `~/.dsh/skills/android-cli`, поэтому он появился в каталоге
  текущей сессии). Проектные официальные скиллы ставились так:
  `android skills add <name> --project android_app --agent=opencode`.
- `wshobson/agents`, `tawhidmonowar/android-design-skills`,
  `chrisbanes/skills`, `GuillemRoca/agent-skills-android` скачаны
  `git clone --depth 1` в `%LOCALAPPDATA%/Temp/opencode/zifra-android-skills-src`,
  затем скопированы только выбранные подкаталоги с SKILL.md и references.
- `openui` установлен вручную из `thesysdev/skills/skills/openui` (commit
  `5e5ff43...`), так как npx-скрипты не требовались. Скопированы SKILL.md
  и references; тело проверено до копирования. Runtime OpenUI в Gradle не
  добавлялся.
- В данной среде DSH после `android init` в каталоге сессии показался
  только глобальный `android-cli`. Остальные лежат во вложенном
  `android_app/.agents/skills`; при необходимости их читают напрямую по
  пути `android_app/.agents/skills/<name>/SKILL.md`.

## Список

| Название | Источник | Расположение | Назначение | Статус |
|---|---|---|---|---|
| android-cli | [android/skills](https://github.com/android/skills) | `.agents/skills/android-cli` | Команды `android`, preview/device/skills | установлен, frontmatter OK |
| edge-to-edge | android/skills | `.agents/skills/edge-to-edge` | WindowInsets, системные бары, IME | установлен |
| navigation-3 | android/skills | `.agents/skills/navigation-3` | NavDisplay, back stack, scenes | установлен |
| jetpack-compose-performance | android/skills | `.agents/skills/jetpack-compose-performance` | рекомпозиция, стабильность, профиль | установлен |
| testing-setup | android/skills | `.agents/skills/testing-setup` | unit/UI/screenshot/E2E стратегия | установлен |
| mobile-android-design | [wshobson/agents](https://github.com/wshobson/agents), `plugins/ui-design/skills/mobile-android-design` | `.agents/skills/mobile-android-design` | Material 3/Compose базовые паттерны | установлен, 4 references |
| layout-foundations | [tawhidmonowar/android-design-skills](https://github.com/tawhidmonowar/android-design-skills) | `.agents/skills/layout-foundations` | выбор Column/Row/Box/веса | установлен |
| spacing-and-rhythm | тот же | `.agents/skills/spacing-and-rhythm` | 4dp шкала и группировка | установлен |
| alignment-and-hierarchy | тот же | `.agents/skills/alignment-and-hierarchy` | иерархия и выравнивание | установлен |
| adaptive-layouts | тот же | `.agents/skills/adaptive-layouts` | window size classes, rail/pane | установлен |
| edge-to-edge-layout | тот же | `.agents/skills/edge-to-edge-layout` | edge-to-edge верстка | установлен |
| form-layouts | тот же | `.agents/skills/form-layouts` | формы, подписи, ошибки | установлен |
| list-and-grid-layouts | тот же | `.agents/skills/list-and-grid-layouts` | списки и сетки | установлен |
| list-detail-layouts | тот же | `.agents/skills/list-detail-layouts` | list-detail адаптивность | установлен |
| scaffold-and-navigation-chrome | тот же | `.agents/skills/scaffold-and-navigation-chrome` | chrome и Scaffold | установлен |
| stateful-screen-layouts | тот же | `.agents/skills/stateful-screen-layouts` | loading/empty/error/offline | установлен |
| compose-component-design | [chrisbanes/skills](https://github.com/chrisbanes/skills) | `.agents/skills/compose-component-design` | API компонентов, слоты, modifier | установлен, 2 references |
| compose-animations | chrisbanes/skills | `.agents/skills/compose-animations` | выбор animation API | установлен |
| compose-performance | chrisbanes/skills | `.agents/skills/compose-performance` | фазы чтения, skip, эффекты | установлен, 4 references |
| compose-state-and-effects | chrisbanes/skills | `.agents/skills/compose-state-and-effects` | состояние/эффекты | установлен, 3 references |
| compose-ui-testing-patterns | chrisbanes/skills | `.agents/skills/compose-ui-testing-patterns` | Compose UI tests | установлен |
| compose-focus-navigation | chrisbanes/skills | `.agents/skills/compose-focus-navigation` | focus/TV/keyboard | установлен |
| kotlin-concurrency-and-flow | chrisbanes/skills | `.agents/skills/kotlin-concurrency-and-flow` | Flow/корутины | установлен, 2 references |
| kotlin-api-design | chrisbanes/skills | `.agents/skills/kotlin-api-design` | понятные Kotlin API | установлен, 3 references |
| kotlin-control-flow | chrisbanes/skills | `.agents/skills/kotlin-control-flow` | читаемый control flow | установлен |
| android-accessibility | [GuillemRoca/agent-skills-android](https://github.com/GuillemRoca/agent-skills-android) | `.agents/skills/android-accessibility` | contrast, TalkBack, semantics, targets | установлен |
| openui | [thesysdev/skills](https://github.com/thesysdev/skills), `skills/openui` | `.agents/skills/openui` | OpenUI Lang, component library, Compose renderer | установлен вручную; 24 references; лицензия upstream не указана, runtime не подключён |

## Куда и когда: маршрутизация по задачам

Этот список - карта входа для нового агента. Сначала открыть SKILL.md по
указанному пути (в DSH часть навыков может быть не видна в каталоге, поэтому
читать файл напрямую), затем relevant references. После работы записать, какой
навык реально применён, в отчёт/`SESSION_STATE.md`. Не заявлять о применении
навыка, если его не читали.

| Задача | Что открыть первым | Когда читать дополнительно |
|---|---|---|
| Запустить сборку/Preview/ADB/устройство | `android-cli` | `edge-to-edge` при изменении системных баров/insets |
| Новый экран, карточка или список | `layout-foundations` | `spacing-and-rhythm` → `alignment-and-hierarchy` → `list-and-grid-layouts` → `stateful-screen-layouts` |
| Новый shared-компонент, слоты, API | `compose-component-design` | `kotlin-api-design`, `kotlin-control-flow`, `mobile-android-design` |
| Широкий экран, rail, две панели | `adaptive-layouts` | `list-detail-layouts`, `scaffold-and-navigation-chrome` |
| Margin/edge-to-edge верстка | `edge-to-edge` | `edge-to-edge-layout`, `spacing-and-rhythm` |
| Ввод, ошибки поля, форма | `form-layouts` | `stateful-screen-layouts`, `android-accessibility` |
| Состояние, Flow, корутины, эффекты | `compose-state-and-effects` | `kotlin-concurrency-and-flow`, `jetpack-compose-performance` |
| Тормозит или лишняя рекомпозиция | `jetpack-compose-performance` | `compose-performance`, `compose-state-and-effects` |
| Анимация перехода/индикатора | `compose-animations` | `jetpack-compose-performance` |
| Доступность, TalkBack, contrast | `android-accessibility` | `compose-ui-testing-patterns` для проверки semantics |
| Тесты | `testing-setup` | `compose-ui-testing-patterns` |
| Навигация, back stack, сцены | `navigation-3` | `scaffold-and-navigation-chrome` |
| Фокус, клавиатура, TV | `compose-focus-navigation` | `kotlin-control-flow` |
| Контракт библиотеки компонентов и витрина | `openui` | `compose-component-design`; runtime OpenUI не подключать |
| Material-паттерны и визуальная система | `mobile-android-design` | его `references/` (4 файла) |

Статус: `android-cli`, layout-навыки, `compose-component-design`,
`compose-animations`, `compose-state-and-effects`,
`jetpack-compose-performance`, `edge-to-edge`, `navigation-3`,
`android-accessibility`, `compose-ui-testing-patterns`, `testing-setup`,
`openui`, `mobile-android-design` использовались в работе над первым
редизайном. `adaptive-layouts`, `list-detail-layouts`,
`scaffold-and-navigation-chrome`, `form-layouts`, `edge-to-edge-layout`,
`compose-performance`, `compose-focus-navigation`, `kotlin-api-design`,
`kotlin-control-flow`, `kotlin-concurrency-and-flow` установлены для
следующих задач; текущий rail и onboarding реализованы без нового чтения
этих навыков. Перед следующим изменением в их области - открыть сначала.

## Что реально использовано

- `android-cli`: `init`, `skills`, `preview list/render`; версия и ограничения
  пайпа Windows описаны в `UI_REVIEW.md`/`KNOWN_ISSUES.md`.
- `layout-foundations`, `spacing-and-rhythm`, `alignment-and-hierarchy`,
  `stateful-screen-layouts`: компоновка расписания, 4dp шкала, состояния.
- `edge-to-edge`, `navigation-3`: Scaffold/insets/NavDisplay.
- `compose-component-design`, `compose-animations`,
  `compose-state-and-effects`, `jetpack-compose-performance`: слоты,
  `animate*AsState`, `LocalInspectionMode`, leaf-тикеры.
- `android-accessibility`: 48dp, контент-описания, текст вместо цвета,
  семантика карточек и календаря.
- `compose-ui-testing-patterns`, `testing-setup`: JVM тесты и план UI-тестов.
- `openui`: контракт компонентов и UI Gallery; runtime не нужен.
- Раунд 15 (оптимизация анимаций): применены `jetpack-compose-performance`,
  `compose-animations`, `compose-performance` и их `references/animation.md`,
  `references/graphics-performance.md` (`drawWithCache`, `graphicsLayer`,
  `Path.rewind()`, `rememberUpdatedState`, `derivedStateOf`, `snapshotFlow`,
  `Animatable` для жестов, пул `ByteBuffer` и on-demand `Choreographer`).
- Остальные установлены на будущее (адаптивность, формы, focus, Kotlin API,
  concurrency) и не должны считаться применёнными без ссылки в коде/отчёте.

## Ограничения

- Перед публикацией набора `.agents/skills` проверить лицензии каждого
  источника. `android/skills` - Apache-2.0, chrisbanes/skills - MIT,
  wshobson/agents и GuillemRoca - смотреть их LICENSE, tawhidmonowar -
  собственный LICENSE. OpenUI LICENSE в upstream не найден.
- `android init` создал копии навыка `android-cli` во многих глобальных
  каталогах агентов. Это не часть APK и не коммитится в android_app.
