## Что изменено

-

## Тип изменения

- [ ] `fix` (исправление ошибки / утечки)
- [ ] `feat` (новая функция)
- [ ] `perf` / `style` (анимации, дизайн, оптимизация)
- [ ] `ci` / `docs` (автоматизация или документация)

## Проверка

- [ ] `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`
- [ ] В diff нет секретов, ключей, токенов и `local.properties`
- [ ] UI проверен на светлой и тёмной темах (чистый Graphite без лишних акцентов)
- [ ] Анимации уважают `LocalZifraAnimationsEnabled` и `ZifraMotionPolicy`
- [ ] В новых строках нет длинных тире `U+2013` / `U+2014`
