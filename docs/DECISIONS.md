# Архитектурные решения

## D-001. Один Gradle-модуль `:app` и ручной `AppContainer`
Слои разделены пакетами (`core/*`, `feature/*`, `ui/*`). Это ускоряет сборку,
Preview и рефакторинг без лишней сложности Hilt.

## D-002. Чистый монохромный Graphite по умолчанию
Палитра `GRAPHITE` («Строгий монохром») использует `#F2F2F5` (dark) и
`#18181B` (light) через `scheduleAccent = accent`, без голубого оттенка.
Голубой `#38BDF8` закреплён только за `OBSIDIAN`.

## D-003. Onest и статические TTF
Все 4 файла `res/font/onest_*.ttf` являются настоящими TrueType TTF (веса
400/500/600/700, 658 глифов) для детерминированного рендеринга без проблем
variable-шрифтов. Альтернативы: Manrope, Inter, Montserrat (OFL-1.1).

## D-004. Google Filament 1.82.0 для 3D-онбординга
Вместо JS/WebView/Three.js используется нативный Google Filament (Apache-2.0)
с моделью `assets/intro/cockpit.glb`, 3-slot `ByteBuffer` ring, on-demand
`Choreographer`, `pause()`/`resume()` и безопасным 2D-fallback для Preview.

## D-005. Адаптивная политика анимаций `ZifraMotionPolicy`
Уровни `HIGH` / `BALANCED` / `LOW_POWER` автоматически учитывают настройку
пользователя, `ANIMATOR_DURATION_SCALE`, `PowerManager.isPowerSaveMode` и
`ActivityManager.isLowRamDevice`, перечитываясь на `ON_RESUME` без polling.

## D-006. Демо-данные строго под `BuildConfig.DEBUG`
Release-сборка никогда не подставляет фиктивное расписание или ЭИОС. Без
активного `sessionToken` показывается честный экран входа.

## D-007. Безопасная авторизация без подделки `initData`
Refresh-токены шифруются через Android Keystore AES-GCM, access живёт только
в памяти. Нативный клиент не пытается генерировать `X-Telegram-Init-Data`.

## D-008. Собственный `HorizontalPager`-календарь и AppWidget
Календарь работает на Compose `HorizontalPager` без лишних сторонних
зависимостей; виджет главного экрана реализован на лёгких `RemoteViews` с
`goAsync()` и `updatePeriodMillis=1800000`.

## D-009. Двухканальные авторелизы с обязательной проверкой SHA-256
`push` в `main` публикует Beta pre-release (`v0.1.0-beta.<run_number>`), а
чистый тег `v*` без суффикса публикует Stable (`make_latest: true`).
`AppUpdater` отказывается устанавливать APK без валидной суммы SHA-256 и
сразу удаляет файл при несовпадении.

## D-010. Лицензирование
Клиент распространяется под GPL-3.0-only, шрифты под OFL-1.1, Filament под
Apache-2.0. Сторонние проекты (см. `UI_REFERENCES.md`) используются только
как референсы идей; `.agents/` не попадает в Git.
