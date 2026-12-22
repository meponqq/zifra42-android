package ru.zifra42.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.zifra42.app.data.backend.HomeRepository

sealed interface HealthUiState {
    data object Idle : HealthUiState
    data object Loading : HealthUiState
    data class Online(val engine: String, val serverTime: String) : HealthUiState
    data object Error : HealthUiState
}

class HomeViewModel(private val repository: HomeRepository) : ViewModel() {
    private val _health = MutableStateFlow<HealthUiState>(HealthUiState.Idle)
    val health: StateFlow<HealthUiState> = _health.asStateFlow()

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

