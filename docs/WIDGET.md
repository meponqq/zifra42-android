# Расписание на рабочем столе и в шторке

## Как включить и настроить

- В профиле откройте **«Виджет расписания»**: там доступен живой предпросмотр `4x2`, выбор темы, переключатель отображения номера группы и кнопка **«Добавить виджет на экран»**.
- Доступны 6 тем оформления:
  - **«Как в приложении»** (по умолчанию): автоматически повторяет активную тему приложения (`Обсидиан`, `Графит`, `Catppuccin`, `Nord`, `Ember`, `Rosé Pine`, `Светлая`, `AMOLED`, `Material You` и свой акцент) и обновляется сразу при смене оформления.
  - **«Система»**, **«Тёмная»**, **«Светлая»**, **«Моно»**, **«Прозрачная»**.
- Потяните за границы виджета, чтобы переключить один из четырёх независимых макетов с учётом `fontScale`.
- В разделе **«Профиль / Уведомления»** выберите канал доставки (`Телефон`, `Оба`, `Telegram`) и включите **«Ход пары в уведомлениях»**.
- При включённой биометрической блокировке или защите экрана данные на виджете и в уведомлении скрыты (`WidgetPhase.PRIVACY`).

## Четыре независимых макета

Корневой контейнер использует `@android:id/background` для плавного morph-перехода запуска на Android 12+. На Android 12+ цвет фона и прогресса окрашиваются динамически под выбранную тему (`setBackgroundTintList`, `setProgressTintList`).

| Формат | Файл макета | Ориентир | Содержимое |
|---|---|---|---|
| `4x1` | `widget_compact.xml` | `344 x 72 dp` | Предмет, интервал и остаток времени (`55 мин`), крупный кабинет справа, полоса прогресса `3dp` |
| `4x2` | `widget_live.xml` | `344 x 156 dp` | Статус и группа, кнопка обновления, предмет, время/остаток, кабинет, прогресс `3dp`, следующая пара (или первая пара завтра) |
| `4x3` | `widget_day.xml` | `344 x 252 dp` | То же плюс плоский список оставшихся пар дня |
| `2x2` | `widget_square.xml` | `156 x 156 dp` | Компактный остаток, кабинет, предмет (до 3 строк), прогресс `3dp`, номер пары и группа |

В обычном онлайн-режиме диагностическая метка `Кэш dd.MM HH:mm` больше не показывается; бейдж `Офлайн` появляется только при фактической работе без сети или ошибке загрузки.

## Состояния и точность времени

`WidgetState` классифицирует 9 фаз (`WidgetPhase`): `ACTIVE`, `BREAK`, `UPCOMING`, `FINISHED`, `EMPTY`, `OFFLINE`, `PRIVACY`, `AUTH_REQUIRED`, `PENDING`.

- Во время активной пары `nextWidgetAlarmMinute` ставит неточный `AlarmManager.RTC` без пробуждения каждые 5 минут (или к концу пары).
- Вне активной пары пересчёт ставится ровно к ближайшей границе звонка или полуночи.
- Кнопка обновления запускает уникальную задачу `WidgetRefreshWorker` с учётом rate limit и cooldown.

## Системное уведомление (Android 16 Live Updates)

`OngoingLessonNotifier` использует нативный `NotificationCompat.ProgressStyle` на API 36+, `VISIBILITY_PRIVATE`, короткий текст (`55 мин` или `11:10`) и кнопку «Скрыть до звонка». `LiveLessonCard` проверяет `canPostPromotedNotifications()` при возврате в экран.

## Локальная проверка

```powershell
Set-Location "d:\zifra42bot\android_app"
$env:JAVA_HOME = "$env:LOCALAPPDATA\Programs\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
.\gradlew.bat --no-daemon --max-workers=2 :app:assembleOfficialDebug :app:testOfficialDebugUnitTest :app:lintOfficialDebug
adb -s emulator-5556 shell am instrument -w -e class ru.zifra42.app.feature.widget.WidgetRenderTest ru.zifra42.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s emulator-5556 shell am instrument -w -e class ru.zifra42.app.feature.widget.WidgetHostTest ru.zifra42.app.test/androidx.test.runner.AndroidJUnitRunner
```
