package com.example.service

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CaffeineRuntimeState(
    val isActive: Boolean = false,
    val activatedAtElapsedMs: Long? = null,
    val expiresAtElapsedMs: Long? = null,
    val dimDisplayMode: Boolean = false,
    val timeoutMinutes: Int = 0,
)

/**
 * Process-local single source of truth shared between CaffeineKeepAwakeService,
 * CaffeineTileService, and the Caffeine preferences UI.
 */
object CaffeineStateHolder {

    private val _state = MutableStateFlow(CaffeineRuntimeState())
    val state: StateFlow<CaffeineRuntimeState> = _state.asStateFlow()

    val isActive: Boolean
        get() = _state.value.isActive

    fun markActive(
        dimDisplayMode: Boolean,
        timeoutMinutes: Int,
        nowElapsedMs: Long = SystemClock.elapsedRealtime(),
    ) {
        val expiresAt = if (timeoutMinutes > 0) {
            nowElapsedMs + timeoutMinutes * 60_000L
        } else {
            null
        }
        _state.value = CaffeineRuntimeState(
            isActive = true,
            activatedAtElapsedMs = nowElapsedMs,
            expiresAtElapsedMs = expiresAt,
            dimDisplayMode = dimDisplayMode,
            timeoutMinutes = timeoutMinutes,
        )
    }

    fun markInactive() {
        _state.value = CaffeineRuntimeState(isActive = false)
    }
}
