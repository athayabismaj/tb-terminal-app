package com.tbterminal.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.tbterminal.app.data.local.model.AppDataMode
import com.tbterminal.app.data.session.SessionEvent
import com.tbterminal.app.data.sync.BackendStatus
import com.tbterminal.app.data.sync.observeAutoSyncTriggers
import com.tbterminal.app.data.sync.observeBackendRecoveryPolling
import com.tbterminal.app.data.sync.observeConnectedClockRecalibration
import com.tbterminal.app.data.sync.runSuspendCatching
import com.tbterminal.app.navigation.AppNavGraph
import com.tbterminal.app.navigation.AppRoute
import com.tbterminal.app.navigation.resolveStartDestination
import com.tbterminal.app.ui.auth.AuthViewModel
import com.tbterminal.app.ui.auth.SplashScreen
import com.tbterminal.app.ui.theme.TbterminalappTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun shouldNavigateToPinOnStart(
    requiresPinUnlock: Boolean,
    currentRoute: String?,
): Boolean = requiresPinUnlock && currentRoute != AppRoute.Pin.route

class MainActivity : ComponentActivity() {
    private companion object {
        const val CONNECTED_RECALIBRATION_INTERVAL_MILLIS = 5L * 60_000L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as TbTerminalApplication).appContainer
        setContent {
            TbterminalappTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navigationReady = remember { mutableStateOf(false) }
                    val showSplash = rememberSaveable { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        // Render a lightweight splash frame before loading the full navigation graph.
                        // This keeps cold startup responsive on devices experiencing high disk I/O.
                        withFrameNanos { }
                        navigationReady.value = true
                        if (showSplash.value) {
                            delay(850L)
                            showSplash.value = false
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (navigationReady.value) {
                    val navController = rememberNavController()
                    val authViewModel: AuthViewModel = viewModel(
                        factory = AuthViewModel.factory(appContainer.authRepository)
                    )
                    val sessionManager = appContainer.sessionManager
                    val startDestination = remember {
                        sessionManager.resolveStartDestination()
                    }

                    LaunchedEffect(navController) {
                        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                            sessionManager.events.collect { event ->
                                when (event) {
                                    SessionEvent.PasswordChanged -> {
                                        authViewModel.notifyPasswordChanged()
                                        navController.navigate(AppRoute.Login.route) {
                                            popUpTo(0)
                                            launchSingleTop = true
                                        }
                                    }
                                    is SessionEvent.Unauthorized -> {
                                        authViewModel.notifySessionExpired(event.reason)
                                        navController.navigate(AppRoute.Login.route) {
                                            popUpTo(0)
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            }
                        }
                    }

                    LaunchedEffect(appContainer, sessionManager) {
                        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                            withContext(Dispatchers.IO) {
                                val onlineState = appContainer.networkMonitor
                                    .observeOnline()
                                    .stateIn(this)
                                appContainer.trustedOfflineClock.refreshAndNotifyClockCheck()
                                appContainer.backendHealthMonitor.refreshAsync(force = true)
                                launch {
                                    sessionManager.pinUnlockRequiredFlow
                                        .collect { requiresPin ->
                                            if (!requiresPin) {
                                                appContainer.trustedOfflineClock.refreshAndNotifyClockCheck()
                                                appContainer.backendHealthMonitor.refreshAsync(force = true)
                                            }
                                        }
                                }
                                launch {
                                    observeAutoSyncTriggers(
                                        onlineFlow = onlineState,
                                        backendStatusFlow = appContainer.backendHealthMonitor.status,
                                        pinUnlockRequiredFlow = sessionManager.pinUnlockRequiredFlow,
                                        onTriggerSyncNow = {
                                            appContainer.offlineSyncScheduler.scheduleSyncNowIfConnected(includeFailed = false)
                                        },
                                    )
                                }
                                launch {
                                    combine(
                                        onlineState,
                                        sessionManager.pinUnlockRequiredFlow,
                                        appContainer.backendHealthMonitor.status,
                                    ) { isOnline, requiresPin, backendStatus ->
                                        isOnline && !requiresPin && backendStatus != BackendStatus.CONNECTED
                                    }
                                        .distinctUntilChanged()
                                        .collect { shouldScheduleFallback ->
                                            if (shouldScheduleFallback) {
                                                appContainer.offlineSyncScheduler.scheduleIfEnabled()
                                            }
                                        }
                                }
                                launch {
                                    observeBackendRecoveryPolling(
                                        onlineFlow = onlineState,
                                        backendStatusFlow = appContainer.backendHealthMonitor.status,
                                        onRefreshHealth = {
                                            appContainer.backendHealthMonitor.refresh(force = true)
                                        },
                                    )
                                }
                                launch {
                                    observeConnectedClockRecalibration(
                                        onlineFlow = onlineState,
                                        backendStatusFlow = appContainer.backendHealthMonitor.status,
                                        onRefreshHealth = {
                                            appContainer.backendHealthMonitor.refresh(force = true)
                                        },
                                    )
                                }
                                launch {
                                    appContainer.transactionHistoryCacheStore.runThrottledRetentionIfDue()
                                }
                                launch {
                                    runSuspendCatching {
                                        appContainer.localDataRetentionManager.runThrottledRetentionIfDue()
                                    }
                                }
                                launch {
                                    combine(
                                        onlineState,
                                        appContainer.backendHealthMonitor.status,
                                        sessionManager.pinUnlockRequiredFlow,
                                        sessionManager.activeUserIdFlow,
                                        appContainer.localAppSettingsDataSource.observeDataMode(),
                                    ) { isOnline, backendStatus, requiresPin, activeUserId, dataMode ->
                                        isOnline &&
                                            backendStatus == BackendStatus.CONNECTED &&
                                            !requiresPin &&
                                            !activeUserId.isNullOrBlank() &&
                                            dataMode != AppDataMode.OFFLINE_ONLY
                                    }
                                        .distinctUntilChanged()
                                        .collectLatest { shouldPrefetch ->
                                            if (shouldPrefetch) {
                                                appContainer.transactionHistoryDetailPrefetcher.prefetchRecentMissingDetails()
                                            }
                                        }
                                }
                            }
                        }
                    }

                    DisposableEffect(appContainer) {
                        val timeChangeReceiver = object : BroadcastReceiver() {
                            override fun onReceive(context: Context?, intent: Intent?) {
                                val action = intent?.action ?: return
                                if (action == Intent.ACTION_TIME_CHANGED || action == Intent.ACTION_TIMEZONE_CHANGED) {
                                    appContainer.trustedOfflineClock.notifySystemTimeChanged()
                                    appContainer.backendHealthMonitor.refreshAsync(force = true)
                                }
                            }
                        }
                        val timeFilter = IntentFilter().apply {
                            addAction(Intent.ACTION_TIME_CHANGED)
                            addAction(Intent.ACTION_TIMEZONE_CHANGED)
                        }
                        var receiverRegistered = false
                        val lifecycleObserver = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_START -> {
                                    if (!receiverRegistered) {
                                        ContextCompat.registerReceiver(
                                            this@MainActivity,
                                            timeChangeReceiver,
                                            timeFilter,
                                            ContextCompat.RECEIVER_NOT_EXPORTED,
                                        )
                                        receiverRegistered = true
                                    }
                                }
                                Lifecycle.Event.ON_STOP -> {
                                    if (receiverRegistered) {
                                        runCatching { unregisterReceiver(timeChangeReceiver) }
                                        receiverRegistered = false
                                    }
                                }
                                else -> Unit
                            }
                        }
                        lifecycle.addObserver(lifecycleObserver)
                        onDispose {
                            lifecycle.removeObserver(lifecycleObserver)
                            if (receiverRegistered) {
                                runCatching { unregisterReceiver(timeChangeReceiver) }
                                receiverRegistered = false
                            }
                        }
                    }

                    DisposableEffect(navController, sessionManager) {
                        val observer = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_STOP -> sessionManager.lockForResume()
                                Lifecycle.Event.ON_START -> {
                                    val currentRoute = navController.currentDestination?.route
                                    if (shouldNavigateToPinOnStart(sessionManager.requiresPinUnlock(), currentRoute)) {
                                        navController.navigate(AppRoute.Pin.route) {
                                            popUpTo(navController.graph.id) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                    if (sessionManager.requiresPinUnlock() || currentRoute == AppRoute.Pin.route) {
                                        authViewModel.refreshPersistedLockout()
                                    }
                                }

                                else -> Unit
                            }
                        }

                        lifecycle.addObserver(observer)

                        onDispose {
                            lifecycle.removeObserver(observer)
                        }
                    }

                    AppNavGraph(
                        navController = navController,
                        startDestination = startDestination,
                        authViewModel = authViewModel,
                        sessionManager = sessionManager,
                        appContainer = appContainer
                    )
                        }

                        AnimatedVisibility(
                            visible = !navigationReady.value || showSplash.value,
                            exit = fadeOut(animationSpec = tween(durationMillis = 280))
                        ) {
                            SplashScreen()
                        }
                    }
                }
            }
        }
    }
}

