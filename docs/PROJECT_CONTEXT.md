# Zifra 42: контекст проекта

## Назначение

Zifra 42 - нативный Android-клиент учебного сервиса колледжа. Основная задача
студента утром - быстро увидеть, когда и где начинается пара, что изменилось
и что нужно сдать. Поэтому главный экран открывается сразу на расписании, а
не на рекламном лендинге или техническом статусе.

Публичный репозиторий `meponqq/zifra42-android` содержит только Kotlin/
Compose-клиент. Закрытый Rust-бэкенд, Telegram-бот, EIOS-сессии и серверные
секреты остаются в приватном `meponqq/zifra42bot`. В APK не должно быть
серверных ключей, паролей, cookie и токенов.

Публичный домен API и Mini App: `https://zifra42.dpdns.org/`. `shield` -
имя сервера, а не адрес для клиента.

## Что уже есть

Состояние на 23.12.2026, рабочее дерево без публикации:

- собственная дизайн-система Graphite: светлая, тёмная, AMOLED-тема и шесть
  палитр (Обсидиан, Сапфир, Графит, Изумруд, Терракота, Рубин);
- типографика Onest с альтернативными Manrope, Inter, Montserrat и
  статическими весами 400/500/600/700;
- нижняя навигация на три раздела: Главная, ЭИОС, Профиль; состояние
  вкладок сохраняется в Navigation 3;
- главный экран расписания: переключение день/неделя, стрелки дат,
  горизонтальная неделя, месячный календарь, выбор группы и подгруппы,
  карточки пар со всеми основными состояниями, перемена с обратным отсчётом,
  подробная шторка, копирование кабинета, системный Sharesheet;
- debug demo mode с синтетическим расписанием и примерами ЭИОС;
- профиль: тема, палитра, шрифт, плотность карточек, масштаб текста,
  анимации, haptic, сброс оформления, ссылки GitHub/релизы/issues, версия;
- debug UI Gallery с локальным переключением темы, палитры, шрифта, масштаба
  и ширины витрины; в release навигация в галерею не добавляется;
- 18 JVM unit-тестов, список Preview-функций и первый отрендеренный Preview
  через официальный Android CLI.

## Что ещё не подключено

Боевой `app-auth` на Rust-сервере не реализован. В Android-клиенте есть
`RemoteScheduleRepository` с реальными Retrofit-методами
`/api/schedule`, `/api/week`, `/api/groups`, `/api/bells` и заголовком
`X-Session-Token`, но источник сессии пока возвращает `null`. Поэтому
release-сборка показывает состояние «нужен вход», а не выдуманные пары.

Debug demo mode не равен реальному продукту. Он явно помечен «демо» и
используется только для визуальной проверки. EIOS-оценки, задания, курсы и
чат в demo-виде являются примерами интерфейса, а не ответом сервера.

## Стек

| Слой | Решение |
|---|---|
| Язык и UI | Kotlin 2.4.21, Jetpack Compose, Material 3 Expressive |
| Сборка | AGP 9.5.3, Gradle 9.6.0, Kotlin DSL, version catalog |
| Навигация | Navigation 3 1.2.2, три корневых маршрута |
| Архитектура | MVVM + Repository + UDF, StateFlow, Coroutines |
| DI | ручной `AppContainer`, без Hilt |
| HTTP | Retrofit 3.0.0, OkHttp 5.5.1 |
| JSON | kotlinx.serialization 1.13.0 |
| Настройки | DataStore Preferences 1.3.0 |
| Изображения | Coil 3.7.0 (подключён, в текущем demo-экране ещё не используется) |
| Room/KSP | зарезервированы в каталоге, к модулю пока не подключены |
| SDK | minSdk 26, compileSdk 37.2, targetSdk 37 |
| CI | GitHub Actions, задача `Build` |

Node.js для сборки Android не нужен. Текущая версия в Gradle -
`0.1.0-alpha.1` (`versionCode 1`), это не релиз.

## Карта каталогов

```
android_app/
  app/src/main/java/ru/zifra42/app/
    AppContainer.kt
    MainActivity.kt
    core/
      data/           ScheduleRepository, RemoteScheduleRepository, DemoData
      datastore/      SettingsStore (DataStore)
      designsystem/   ZifraTheme, ZifraColors, ZifraTypography, ...
      model/          Schedule models, UserSettings
      network/        ZifraApi (Retrofit)
    feature/
      schedule/       ScheduleViewModel, экран, карточки, шторки, таймлайн
      eios/           демо-раздел и переиспользуемые карточки ЭИОС
      profile/        темы, палитры, настройки, о приложении
      gallery/        debug-only UI Gallery
    ui/
      ZifraApp.kt     корневой Scaffold + Navigation 3
      navigation/     NavKey-маршруты
  app/src/debug/java/.../previews/  Compose Preview
  app/src/test/java/...             JVM unit-тесты
  .agents/skills/                   установленные skill-файлы
  docs/                             память проекта и отчёты
```

## Связь с Mini App

Визуальный источник - Svelte Mini App (`webapp_svelte5` в приватном
репозитории): графитовый тёмный фон, компактная композиция, Onest,
трёхкнопочная нижняя панель, колонка времени слева. Системная шапка
Telegram, его кнопки, фон и брендовые элементы не переносятся.

Функциональный источник - существующий Rust API и Svelte stores. В
[FEATURE_PARITY.md](FEATURE_PARITY.md) отмечено, что перенесено, что сделано
только как demo-интерфейс и что заблокировано отсутствием серверного входа.
[API_MAPPING.md](API_MAPPING.md) содержит только реальные пути из
`server_rs/src/main.rs`; фантазийные endpoints запрещены.

## Порядок чтения документации

1. [HANDOFF.md](HANDOFF.md) - что делать дальше и что нельзя ломать.
2. [SESSION_STATE.md](SESSION_STATE.md) - самые свежие результаты проверок.
3. [../ROADMAP.md](../ROADMAP.md) - полный план с чекбоксами.
4. [DESIGN.md](DESIGN.md) и [ARCHITECTURE.md](ARCHITECTURE.md).
5. [FEATURE_PARITY.md](FEATURE_PARITY.md), [DECISIONS.md](DECISIONS.md),
   [KNOWN_ISSUES.md](KNOWN_ISSUES.md).
6. [UI_REFERENCES.md](UI_REFERENCES.md) и [SKILLS.md](SKILLS.md).
