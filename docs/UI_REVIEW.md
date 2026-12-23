# Визуальный QA Android-клиента

Дата: 23.12.2026. AVD `ZifraAndroidQA` (`emulator-5582`, Android 35,
`1080x2400 @420dpi`, SwiftShader), debug APK
`e25f86605aca02578f1aeee642304a5396e244bd9d858cc33f3c4abfdd606622`.

## Актуальная матрица скриншотов (P1-P5 + Round 2)

**OBSERVED.** Все снимки проверены визуально (`task-1382`/`task-1387`/
`task-1396`/`task-1428`); `logcat AndroidRuntime:E Filament:E` пуст
(`ERR_LOG_LINES=0`, `BG_LOG_LINES=0`).

| Экран | Что проверено | Снимок |
|---|---|---|
| 3D-онбординг 1/4 | Строгий монохром `#F4F4F5` на фоне `#0D0E11`, глубокий чёрный экран в Filament `cockpit.glb`, без голубого оттенка | [onboarding-intro.png](screenshots/onboarding-intro.png) |
| 3D-онбординг 2/4 | Воздушная borderless шторка звонков, расчётные часы `10:58` (`11:10 - 12 мин`), динамическая подсказка под кнопкой | [onboarding-group.png](screenshots/onboarding-group.png) |
| 3D-онбординг 3/4 | 1:1 с `appScreens.ts`: `refresh`/`exit`, «Что делать сегодня», единая карточка GPA/посещаемости (`4.62` / `72%`), цветные оценки | [onboarding-eios.png](screenshots/onboarding-eios.png) |
| 3D-онбординг 4/4 | Палитра `Сапфир`: все 6 свотчей различимы, иконки режимов темы и мини-карточки палитр 1:1 | [onboarding-appearance.png](screenshots/onboarding-appearance.png) |
| Главная (Graphite) | 6-дневная полоса `DayStrip`, скользящий `День`/`Неделя`, плоские вложенные карточки, отступ `6.dp` между параллельными подгруппами, акцент-полоса `isCurrent` вписана внутрь скруглений | [home-dark.png](screenshots/home-dark.png) |
| Шторка звонков | 1:1 с `BellsModal.svelte`: borderless `bell-now` (`14:02 Сейчас в колледже`), воздух у перемены перед `4-й парой`, `Coffee` на большой перемене, `Все 6 звонков колледжа`, без кнопки звука звонка | [bells-sheet.png](screenshots/bells-sheet.png) |
| ЭИОС (demo) | Карточка «Что делать сегодня», выровненная по верху сводка GPA/посещаемости, цветовая кодировка `4,67` / `4,50` / `4,25` | [eios-dark.png](screenshots/eios-dark.png) |
| Профиль | Чистый монохромный верх без цветового glow, аккаунт, группа/подгруппа, живой мини-предпросмотр Graphite, карточки палитр | [profile-dark.png](screenshots/profile-dark.png) |

## Дополнительные актуальные снимки

- Экран входа: [auth-screen.png](screenshots/auth-screen.png)
- Уведомление напоминания (`Ц42`): [reminder-notification.png](screenshots/reminder-notification.png)
- Просмотрщик PDF: [material-viewer-page1.png](screenshots/material-viewer-page1.png),
  [material-viewer-page2.png](screenshots/material-viewer-page2.png)

## Ограничения QA

- **OBSERVED:** проверена светлая тема Graphite (временный снимок удалён
  после проверки): контрастный монохром, чёткие границы карточек и дока.
- **UNKNOWN:** проверка на физическом устройстве (аппаратный GPU 60/90/120 Гц,
  release R8, TalkBack, размещение виджета на launcher).
