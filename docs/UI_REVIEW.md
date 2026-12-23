# Визуальный QA Android-клиента

Дата: 23.12.2026. AVD `ZifraAndroidQA` (`emulator-5582`, Android 35,
`1080x2400 @420dpi`, SwiftShader), debug APK
`aa7557500b19f4db9acc925a90cd1862353715e6056d85772c9a2e877ec36766`.

## Актуальная матрица скриншотов (чистый Graphite 1:1 с Mini App)

**OBSERVED.** Все снимки ниже сняты свежо (`task-1150`) и визуально
проверены; `logcat AndroidRuntime:E Filament:E` пуст (`ERR_LOG_LINES=0`).

| Экран | Что проверено | Снимок |
|---|---|---|
| 3D-онбординг 1/4 | Строгий монохром `#F4F4F5` на фоне `#0D0E11`, глубокий чёрный экран в Filament `cockpit.glb`, без голубого оттенка | [onboarding-intro.png](screenshots/onboarding-intro.png) |
| 3D-онбординг 2/4 | Цельная шторка звонков (`09:55 - 16:25`, `15:10-16:25`, `16:35-17:50`) под полной 6-дневной лентой, чистый монохром | [onboarding-group.png](screenshots/onboarding-group.png) |
| 3D-онбординг 3/4 | 1:1 с `appScreens.ts`: `refresh`/`exit`, единая карточка GPA/посещаемости (`4.62` / `72%`), фильтры, чистые оценки, без голубого свечения и лишних чипов | [onboarding-eios.png](screenshots/onboarding-eios.png) |
| 3D-онбординг 4/4 | Палитра `Сапфир`: все 6 свотчей различимы, иконки режимов темы и мини-карточки палитр 1:1 | [onboarding-appearance.png](screenshots/onboarding-appearance.png) |
| Главная (Graphite) | Монохромные белые акценты (`4 пара`, прогресс-бар, активный таб), 2 параллельные подгруппы, нет голубого | [home-dark.png](screenshots/home-dark.png) |
| Шторка звонков | 1:1 с `BellsModal.svelte`: borderless `bell-now` (`13:41 Сейчас в колледже`), личные пары сегодня, `Большая перемена` с `Coffee`, `Все 6 звонков колледжа`, кнопка `Звук звонка` | [bells-sheet.png](screenshots/bells-sheet.png) |
| ЭИОС (demo) | Монохромный сегмент/прогресс-бар, читаемые карточки предметов и бейджи оценок | [eios-dark.png](screenshots/eios-dark.png) |
| Профиль | Карточка аккаунта, `Группа и подгруппа`, живой мини-предпросмотр в монохромном Graphite, карточки палитр | [profile-dark.png](screenshots/profile-dark.png) |

## Дополнительные актуальные снимки

- Экран входа: [auth-screen.png](screenshots/auth-screen.png)
- Уведомление напоминания (`Ц42`): [reminder-notification.png](screenshots/reminder-notification.png)
- Просмотрщик PDF: [material-viewer-page1.png](screenshots/material-viewer-page1.png),
  [material-viewer-page2.png](screenshots/material-viewer-page2.png)

## Ограничения QA

- **OBSERVED:** в нижней части профиля проверены переключатель `Канал
  обновлений` (`Релиз` / `Бета`) и версия `0.1.0-beta.1` (снимок
  `build/profile-updates.png` вне Git).
- **UNKNOWN:** проверка на физическом устройстве (аппаратный GPU 60/90/120 Гц,
  release R8, TalkBack, размещение виджета на launcher).
