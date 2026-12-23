# Zifra 42 - Android

Нативный Android-клиент Zifra 42. Публичный репозиторий содержит только
клиент; закрытый Rust-бэкенд, Telegram-бот и инфраструктура остаются в
`meponqq/zifra42bot`.

Статус: **alpha `0.1.0-alpha.1`, локальная переработка**. Главный экран
теперь показывает расписание, а не рекламный hero. Визуальный язык -
тёмный Graphite старого Mini App: Onest, монохромные поверхности, тонкие
границы, компактная иерархия, нижняя панель из трёх разделов.

> Debug demo mode использует синтетическое расписание и примеры ЭИОС и
> помечен «демо». Release-клиент без серверной авторизации показывает
> состояние входа, а не выдуманные данные.

## Стек

| Слой | Технология |
|---|---|
| Язык и UI | Kotlin, Jetpack Compose, Material 3 Expressive |
| Навигация | Navigation 3 |
| Архитектура | MVVM + Repository + UDF, StateFlow, Coroutines |
| DI | ручной `AppContainer` |
| HTTP/JSON | Retrofit, OkHttp, kotlinx.serialization |
| Настройки | DataStore Preferences |
| Изображения / 3D | Coil 3, Google Filament 1.82.0 (Apache-2.0, `gltfio`) |
| Сборка | Gradle Kotlin DSL, version catalog, JDK 21, AGP 9.5.3 |
| Backend | закрытый Rust API `https://zifra42.dpdns.org/` |

Room 2.8.5 + KSP хранит последнее успешное дневное и недельное расписание
(TTL 30 дней); при сетевой ошибке UI показывает кэш с offline-баннером.
Node.js не нужен.

## Что работает сейчас

- Дизайн-система Graphite: тёмная/светлая/OLED/системная темы, 6 палитр с
  миниатюрными карточками предпросмотра, Onest/Manrope/Inter/Montserrat,
  плотность карточек, масштаб текста, анимации, haptic, реальный логотип `Ц42`.
- Нативный 3D-онбординг из 4 шагов (`InteractivePhoneStage` +
  `PhoneScreenCanvas`): реальная PBR-модель `assets/intro/cockpit.glb` через
  Google Filament 1.82.0 на прозрачном `TextureView`, `HorizontalPager` с
  непрерывным поворотом корпуса, drag-to-orbit с пружинным возвратом,
  нажатие для переключения примера пары или раздела ЭИОС и живые `786x1572`
  экраны расписания, группы/подгруппы, ЭИОС и 6 палитр.
- Нативные свайпы: `HorizontalPager` в онбординге и ЭИОС (с тактильным
  откликом), а в расписании direction-locked свайп с живым смещением и
  направленным переходом `AnimatedContent`.
- Гибридный экран входа (`AuthScreen`): подтверждение через Telegram-бота
  (deep-link `zifra42://auth/callback`) или логин/пароль ЭИОС с исправлением
  русской раскладки; refresh-токены шифруются в Android Keystore (AES-GCM),
  access-токен живёт только в памяти. Серверные `/api/app-auth/*` ожидают
  активации на бэкенде.
- Главная-расписание: группа/подгруппа, день/неделя, горизонтальная неделя,
  месячный календарь (именительный падеж), шторка звонков (`BellsSheet`) с
  подсветкой текущей пары, живая пульсирующая метка «Сейчас», градиентный
  прогресс-бар, ожидание следующей пары, сворачиваемые прошедшие пары,
  экспорт `.ics`, pull-to-refresh и ограничение ширины `840dp` на планшетах.
- ЭИОС: demo-вкладки Оценки (сводка GPA + посещаемость)/Задания/Курсы/Чат,
  прокручиваемые чипы при крупном шрифте, открытие демо-PDF и демо-чатов с
  вложениями; реальные данные ждут серверной авторизации.
- Профиль: карточка аккаунта, живой мини-предпросмотр оформления, 4 канала
  уведомлений, настройка времени напоминания (5/10/15/30 мин),
  автонапоминания на день, живое уведомление текущей пары, переключатели
  изменений/дедлайнов, кнопка «Проверить уведомление», системные настройки
  и подтверждаемая очистка Room-кэша.
- Адаптивная навигация: плавающая нижняя панель с мягким fade-градиентом и
  пружинным индикатором (<600dp) и вертикальный `ZifraNavigationRail` (>=600dp).
- `MaterialViewer`: полноэкранный просмотр PDF (`PdfRenderer`) и локальных
  изображений, zoom/double tap, скачивание в `Downloads/Zifra 42` и Share.
- Тесты: **63 JVM unit-теста** (15 suites) + **12 instrumented-тестов**
  (2 Room DAO + 5 Compose UI расписания + 3 Compose UI onboarding + 2
  `AppStressInstrumentedTest`).
- Раунд 16: цельная шторка 3D-онбординга (полная 6-дневная лента + глубокий
  OLED-контраст Filament + async `cockpit.glb` + `pause()`/`resume()`),
  `repeatOnLifecycle` для таймеров и тикеров, 4-нотный звонок `AudioTrack` в
  `BellsSheet`, личные заметки к парам (`LessonNotesStore`), свайпаемый
  `HorizontalPager`-календарь, `ACTION_VIEW` в `MaterialViewer`, shimmer на
  `ZifraSkeleton`, Home Screen AppWidget, 4 app shortcuts,
  `profileinstaller:1.4.1`, opt-in `-PreleaseAbiSplits=true` и встроенное
  обновление через GitHub Releases с обязательной проверкой SHA-256
  (`AppUpdater` + `.github/workflows/release.yml`).
- Оптимизация анимаций для любых Android-устройств: `ZifraMotionPolicy`
  (`HIGH`/`BALANCED`/`LOW_POWER`, системный `ANIMATOR_DURATION_SCALE`, режим
  энергосбережения и `isLowRamDevice`), пул из 3 direct `ByteBuffer` и
  on-demand `Choreographer` в Filament, переиспользование `Path`/`Paint`/
  `LinearGradient` в `PhoneScreenCanvas`, `ON_PAUSE`/`ON_RESUME` для датчика
  наклона, `snapshotFlow` и `graphicsLayer`/`drawWithCache` для 0 лишних
  рекомпозиций при свайпах и переходах.

Реальные пользовательские данные требуют активации серверных `/api/app-auth/*`;
см. [KNOWN_ISSUES](docs/KNOWN_ISSUES.md) и [API_MAPPING](docs/API_MAPPING.md).

## Сборка и проверки

```powershell
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Нужны JDK 17+ (используется 21), Android SDK API 37.2 и build-tools 36.0.0.
APK: `app/build/outputs/apk/debug/app-debug.apk`. `local.properties`, ключи
подписи и `build/` в Git не добавляются.

Preview и эмулятор описаны в [AGENTS.md](AGENTS.md) и [docs/UI_REVIEW.md](docs/UI_REVIEW.md).
Официальный Android CLI уже установлен в SDK (`cmdline-tools/latest/bin`),
`preview list :app` находит 25 Preview (включая планшетный). В Windows PowerShell stdout CLI
лучше перенаправлять в файл (иначе пайп может зависнуть).

## Как выглядит

| 3D-онбординг | Главная (Graphite) | Вход (Telegram / ЭИОС) |
|---|---|---|
| ![3D-онбординг](docs/screenshots/onboarding-intro.png) | ![Главная, тёмный Graphite](docs/screenshots/home-dark.png) | ![Экран входа](docs/screenshots/auth-screen.png) |

Дополнительные снимки: [онбординг: группа](docs/screenshots/onboarding-group.png),
[онбординг: ЭИОС](docs/screenshots/onboarding-eios.png),
[онбординг: Сапфир](docs/screenshots/onboarding-appearance.png),
[звонки](docs/screenshots/bells-sheet.png),
[ЭИОС](docs/screenshots/eios-dark.png),
[профиль](docs/screenshots/profile-dark.png),
[уведомление](docs/screenshots/reminder-notification.png).
Полный визуальный разбор - в [docs/UI_REVIEW.md](docs/UI_REVIEW.md).

## Документация

- [HANDOFF](docs/HANDOFF.md) - краткий вход для нового агента.
- [SESSION_STATE](docs/SESSION_STATE.md) - текущее состояние и проверки.
- [ROADMAP](ROADMAP.md) - полный план с чекбоксами.
- [DESIGN](docs/DESIGN.md) - дизайн-система и запрещённые паттерны.
- [ARCHITECTURE](docs/ARCHITECTURE.md) - слои, потоки данных, границы.
- [PROJECT_CONTEXT](docs/PROJECT_CONTEXT.md) - контекст и связь с Mini App.
- [FEATURE_PARITY](docs/FEATURE_PARITY.md) - матрица переноса.
- [API_MAPPING](docs/API_MAPPING.md) - реальные endpoints и статус.
- [DECISIONS](docs/DECISIONS.md), [KNOWN_ISSUES](docs/KNOWN_ISSUES.md).
- [UI_REFERENCES](docs/UI_REFERENCES.md), [SKILLS](docs/SKILLS.md).
- [Релиз и подпись](docs/RELEASE.md), [Участие](CONTRIBUTING.md),
  [Безопасность](SECURITY.md).

## Лицензия

Код клиента - **GPL-3.0-only** ([LICENSE](LICENSE)). 3D-движок **Google
Filament 1.82.0** - Apache-2.0. Шрифты - под OFL-1.1
(`third_party/fonts/OFL-*.txt`, `third_party/manrope/OFL.txt`). Изученные
сторонние проекты не копировались; их лицензии перечислены в
`docs/UI_REFERENCES.md`.
