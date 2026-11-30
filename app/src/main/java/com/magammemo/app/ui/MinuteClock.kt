package com.magammemo.app.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow

internal fun minuteClock() = flow {
    while (true) {
        val now = System.currentTimeMillis()
        emit(now)
        delay(60_000L - now.mod(60_000L))
    }
}
