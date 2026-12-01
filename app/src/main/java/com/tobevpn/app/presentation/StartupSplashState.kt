package com.tobevpn.app.presentation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whether the startup splash animation is over, for windows that must not cover it. */
object StartupSplashState {
    private val _done = MutableStateFlow(false)
    val done: StateFlow<Boolean> = _done.asStateFlow()

    /** The splash has begun to fade out (what is under it starts to show). */
    private val _exiting = MutableStateFlow(false)
    val exiting: StateFlow<Boolean> = _exiting.asStateFlow()

    fun exitStarted() {
        _exiting.value = true
    }

    fun finished() {
        _exiting.value = true
        _done.value = true
    }
}
