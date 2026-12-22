package ru.zifra42.app.data.backend

import java.util.concurrent.CancellationException

/**
 * Репозиторий стартового экрана. Сейчас умеет только health-check.
 *
 * Сетевой слой не должен знать про Compose. Он возвращает `Result`, чтобы
 * ViewModel показала отдельное состояние ошибки, а не пустой успех.
 */
class HomeRepository(private val api: ZifraApi) {
    /**
     * Возвращает доменную модель только при `status == "ok"`.
     *
     * [CancellationException] пробрасывается: отмененная корутина не должна
     * превращаться в ошибку сети. Остальные исключения становятся
     * `Result.failure` без текста для пользователя, его выбирает ViewModel.
     */
    suspend fun checkHealth(): Result<BackendHealth> = try {
        val response = api.health()
        if (response.status == "ok") {
            Result.success(
                BackendHealth(
                    engine = response.engine,
                    serverTime = response.time,
                ),
            )
        } else {
            Result.failure(IllegalStateException("Backend status is not ok"))
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
}
