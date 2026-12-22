package ru.zifra42.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.zifra42.app.data.backend.HomeRepository

/**
 * Состояния проверки backend. `Error` не содержит текст исключения: UI не
 * должен случайно показать токен или внутреннюю деталь сетевого слоя.
 * `Online` хранит только безопасные поля ответа `/api/health`.
 */
sealed interface HealthUiState {
    data object Idle : HealthUiState
    data object Loading : HealthUiState
    data class Online(val engine: String, val serverTime: String) : HealthUiState
    data object Error : HealthUiState
}

/**
 * ViewModel экрана «Сегодня». Держит состояние health-check и переживает
 * пересоздание Activity. Сетевые детали скрыты в [HomeRepository].
 */
class HomeViewModel(private val repository: HomeRepository) : ViewModel() {
    private val _health = MutableStateFlow<HealthUiState>(HealthUiState.Idle)
    val health: StateFlow<HealthUiState> = _health.asStateFlow()

    /**
     * Запускает одну проверку. Повторный вызов во время загрузки игнорируется,
     * чтобы пользователь не создал очередь запросов частыми нажатиями.
     */
    fun checkHealth() {
        if (_health.value is HealthUiState.Loading) return
        _health.value = HealthUiState.Loading
        viewModelScope.launch {
            val result = repository.checkHealth()
            _health.value = result.fold(
                onSuccess = { HealthUiState.Online(it.engine, it.serverTime) },
                onFailure = { HealthUiState.Error },
            )
        }
    }
}
