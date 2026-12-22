package ru.zifra42.app

import android.app.Application

/**
 * Процессный объект приложения.
 *
 * Создает [AppContainer] один раз на процесс. Activity может быть пересоздана
 * при повороте или смене темы, а сетевой клиент и DataStore остаются живы.
 * Секреты сюда не добавлять: публичный клиент не хранит серверные ключи.
 */
class ZifraApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
