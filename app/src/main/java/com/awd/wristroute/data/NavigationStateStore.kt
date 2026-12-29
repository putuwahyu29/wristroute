package com.awd.wristroute.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class NavigationStateStore {

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

    private val _activeInstruction = MutableStateFlow<com.awd.wristroute.model.NavigationInstruction?>(null)
    val activeInstruction: StateFlow<com.awd.wristroute.model.NavigationInstruction?> = _activeInstruction.asStateFlow()

    private val _forwardedCount = MutableStateFlow(0)
    val forwardedCount: StateFlow<Int> = _forwardedCount.asStateFlow()

    fun setListenerConnected(connected: Boolean) {
        _listenerConnected.value = connected
    }

    fun setActiveInstruction(instruction: com.awd.wristroute.model.NavigationInstruction?) {
        _activeInstruction.value = instruction
    }

    fun incrementForwarded() {
        _forwardedCount.update { it + 1 }
    }
}
