# Визуальный QA Android-клиента

Дата: 23.12.2026. AVD `ZifraAndroidQA` (`emulator-5582`, Android 35,
`1080x2400 @420dpi`, SwiftShader), debug APK
`ccdd1a2acbd6fd985fa54ed622d3f26d26069b7a35e4fdacf57da5c67fa2bdd7`.

## Актуальная матрица скриншотов (v0.1.0: P1-P5 + Motion/3D + Telemetry)

**OBSERVED.** Все снимки проверены визуально (`task-1629`/`task-1646`);
`logcat AndroidRuntime:E Filament:E` пуст (`ERR_LOG_LINES=0`, `BG_LOG_LINES=0`).

| Экран | Что проверено | Снимок |
|---|---|---|
| 3D-онбординг 1/4 | Строгий монохром `#F4F4F5` на `#0D0E11`, нейтральный титановый свет в Filament `cockpit.glb`, без голубого отлива | [onboarding-intro.png](screenshots/onboarding-intro.png) |
| 3D-онбординг 2/4 | Воздушная borderless шторка звонков, расчётные часы `10:58` (`11:10 - 12 мин`), динамическая подсказка под кнопкой | [onboarding-group.png](screenshots/onboarding-group.png) |
| 3D-онбординг 3/4 | 1:1 с `appScreens.ts`: `refresh`/`exit`, «Что делать сегодня», единая карточка GPA/посещаемости (`4.62` / `72%`), цветные оценки | [onboarding-eios.png](screenshots/onboarding-eios.png) |
| 3D-онбординг 4/4 | Палитра `Сапфир`: все 6 свотчей различимы, иконки режимов темы и мини-карточки палитр 1:1 | [onboarding-appearance.png](screenshots/onboarding-appearance.png) |
| Главная (Graphite) | 6-дневная полоса `DayStrip` со скользящей пилюлей, `День`/`Неделя`, отступ `6.dp` между активными подгруппами, вписанная акцент-полоса `isCurrent`, dock-пилюля с 1dp rim | [home-dark.png](screenshots/home-dark.png) |
| Шторка звонков | 1:1 с `BellsModal.svelte`: верхний 1dp rim, borderless `bell-now` (`14:22 Сейчас в колледже`), `LiveBreathingDot`, воздух у перемены, `Coffee`, `Все 6 звонков колледжа` | [bells-sheet.png](screenshots/bells-sheet.png) |
| ЭИОС (demo) | Карточка «Что делать сегодня», 1:1 трекинг сегмента с пейджером, выровненная по верху сводка GPA/посещаемости, цветовая кодировка `4,67` / `4,50` / `4,25` | [eios-dark.png](screenshots/eios-dark.png) |
| Профиль | Чистый монохромный верх, живой 3D-tilt предпросмотр с монохромным specular sheen, карточки палитр, телеметрия и `TelemetryDiagnosticsSheet` | [profile-dark.png](screenshots/profile-dark.png) |

## Дополнительные актуальные снимки (v0.3.0)

- Экран входа (чистый монохром Graphite без синего отлива): [auth-screen.png](screenshots/auth-screen.png)
- Главная (`24 декабря` с иконкой поиска в `ScheduleSummaryRow`, баннером замен и большой переменой): [home-dark.png](screenshots/home-dark.png)
- Профиль (исправленная подпись `ИС-251 · Вся группа · демо`, выделенная карточка «Безопасность и приватность»): [profile-dark.png](screenshots/profile-dark.png)
- Уведомление напоминания (`Ц42`): [reminder-notification.png](screenshots/reminder-notification.png)
- Просмотрщик PDF: [material-viewer-page1.png](screenshots/material-viewer-page1.png),
  [material-viewer-page2.png](screenshots/material-viewer-page2.png)

## Ограничения QA

- **OBSERVED:** проверена светлая тема Graphite (временный снимок удалён
  после проверки): контрастный монохром, чёткие границы карточек и дока.
- **UNKNOWN:** проверка на физическом устройстве (аппаратный GPU 60/90/120 Гц,
  release R8, TalkBack, размещение виджета на launcher).
