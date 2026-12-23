package ru.zifra42.app

import android.app.Application
import ru.zifra42.app.core.notifications.ZifraNotificationChannels

/**
 * Процессный объект приложения.
 *
 * Создает [AppContainer] один раз на процесс и регистрирует каналы уведомлений.
 * Activity может быть пересоздана при повороте или смене темы, а сетевой
 * клиент и DataStore остаются живы. Секреты сюда не добавлять.
 */
class ZifraApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        ZifraNotificationChannels.ensureCreated(this)
        container = AppContainer(this)
        container.prewarmAsync()
    }
}
