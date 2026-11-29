package com.tbterminal.app.data.sync

import android.util.Log
import com.tbterminal.app.BuildConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

internal const val DEFAULT_UNREACHABLE_POLL_INTERVAL_MILLIS = 15_000L
internal const val DEFAULT_CONNECTED_RECALIBRATION_INTERVAL_MILLIS = 5L * 60_000L

internal suspend fun observeAutoSyncTriggers(
    onlineFlow: Flow<Boolean>,
    backendStatusFlow: Flow<BackendStatus>,
    pinUnlockRequiredFlow: Flow<Boolean>,
    logger: (String) -> Unit = ::defaultAutoSyncDebugLog,
    onTriggerSyncNow: suspend () -> Unit,
) {
    combine(
        onlineFlow,
        backendStatusFlow,
        pinUnlockRequiredFlow,
    ) { isOnline, backendStatus, requiresPinUnlock ->
        isOnline && backendStatus == BackendStatus.CONNECTED && !requiresPinUnlock
    }
        .distinctUntilChanged()
        .collect { shouldSync ->
            if (shouldSync) {
                logger("AutoSync transition -> connected & unlocked; scheduling immediate sync")
                onTriggerSyncNow()
            }
        }
}

internal suspend fun observeBackendRecoveryPolling(
    onlineFlow: Flow<Boolean>,
    backendStatusFlow: Flow<BackendStatus>,
    pollIntervalMillis: Long = DEFAULT_UNREACHABLE_POLL_INTERVAL_MILLIS,
    logger: (String) -> Unit = ::defaultAutoSyncDebugLog,
    onRefreshHealth: suspend () -> Unit,
) {
    combine(
        onlineFlow,
        backendStatusFlow,
    ) { online, backendStatus ->
        online && (backendStatus == BackendStatus.UNREACHABLE || backendStatus == BackendStatus.UNKNOWN)
    }
        .distinctUntilChanged()
        .collectLatest { shouldPoll ->
            if (shouldPoll) {
                while (true) {
                    delay(pollIntervalMillis)
                    logger("Polling readiness while backend unreachable")
                    onRefreshHealth()
                }
            }
        }
}

internal suspend fun observeConnectedClockRecalibration(
    onlineFlow: Flow<Boolean>,
    backendStatusFlow: Flow<BackendStatus>,
    intervalMillis: Long = DEFAULT_CONNECTED_RECALIBRATION_INTERVAL_MILLIS,
    logger: (String) -> Unit = ::defaultAutoSyncDebugLog,
    onRefreshHealth: suspend () -> Unit,
) {
    combine(
        onlineFlow,
        backendStatusFlow,
    ) { online, backendStatus ->
        online && backendStatus == BackendStatus.CONNECTED
    }
        .distinctUntilChanged()
        .collectLatest { isConnected ->
            if (isConnected) {
                while (true) {
                    delay(intervalMillis)
                    logger("Periodic connected clock recalibration")
                    onRefreshHealth()
                }
            }
        }
}

private fun defaultAutoSyncDebugLog(message: String) {
    if (BuildConfig.DEBUG) {
        runCatching { Log.d("AutoSync", message) }
    }
}
