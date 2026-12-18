package com.muzrc.mydatahub.core.updater

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object UpdateStateHolder {
    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    fun update(newState: UpdateUiState) {
        _state.value = newState
    }

    fun markAutoInstallLaunched() {
        val current = _state.value
        if (current is UpdateUiState.ReadyToInstall && !current.autoInstallLaunched) {
            _state.value = current.copy(autoInstallLaunched = true)
        }
    }

    fun reset() {
        _state.value = UpdateUiState.Idle
    }
}
