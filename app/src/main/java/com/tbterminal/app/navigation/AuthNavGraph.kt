package com.tbterminal.app.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.tbterminal.app.data.di.AppContainer
import com.tbterminal.app.data.session.SessionManager
import com.tbterminal.app.ui.auth.AuthViewModel
import com.tbterminal.app.ui.auth.BiometricPromptMode
import com.tbterminal.app.ui.auth.LoginScreen
import com.tbterminal.app.ui.auth.PinScreen
import com.tbterminal.app.ui.auth.ResetPinScreen
import com.tbterminal.app.ui.auth.rememberOwnerBiometricPromptLauncher
import kotlinx.coroutines.flow.flowOf
internal fun NavGraphBuilder.authGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    sessionManager: SessionManager,
    appContainer: AppContainer? = null,
) {
        composable(AppRoute.Login.route) {
            val pendingForgotPinReset by authViewModel.pendingForgotPinReset.collectAsState()
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = { _, _ ->
                    val nextRoute = if (pendingForgotPinReset) {
                        AppRoute.ResetPin.route
                    } else {
                        resolveLandingRouteForRole(sessionManager.readSessionUser()?.role)
                    }
                    navController.navigate(nextRoute) {
                        popUpTo(AppRoute.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(AppRoute.Pin.route) {
            val sessionUser = sessionManager.readSessionUser()

            if (sessionUser == null) {
                LaunchedEffect(Unit) {
                    sessionManager.logout()
                    navController.navigate(AppRoute.Login.route) {
                        popUpTo(0)
                        launchSingleTop = true
                    }
                }
            } else {
                val isOwner = sessionUser.role.trim().equals("OWNER", ignoreCase = true)
                val ownerBiometricEnabled by remember(appContainer) {
                    appContainer?.localAppSettingsDataSource?.observeOwnerBiometricUnlock() ?: flowOf(false)
                }.collectAsState(initial = false)
                val (biometricMode, launchBiometric) = rememberOwnerBiometricPromptLauncher(
                    onSuccess = {
                        authViewModel.unlockWithOwnerBiometric(
                            isOwnerRole = isOwner,
                            isBiometricEnabled = ownerBiometricEnabled,
                        )
                    },
                    onError = { message ->
                        authViewModel.reportBiometricError(message)
                    },
                )
                val canShowBiometric = isOwner &&
                    ownerBiometricEnabled &&
                    biometricMode != BiometricPromptMode.UNAVAILABLE

                PinScreen(
                    viewModel = authViewModel,
                    userName = sessionUser.name,
                    onUnlockSuccess = {
                        navController.navigate(resolveLandingRouteForRole(sessionUser.role)) {
                            popUpTo(AppRoute.Pin.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onBackToLogin = {
                        authViewModel.cancelForgotPinFlow()
                        sessionManager.logout()
                        navController.navigate(AppRoute.Login.route) {
                            popUpTo(0)
                            launchSingleTop = true
                        }
                    },
                    onForgotPin = {
                        authViewModel.startForgotPinFlow()
                        sessionManager.logout()
                        navController.navigate(AppRoute.Login.route) {
                            popUpTo(0)
                            launchSingleTop = true
                        }
                    },
                    onBiometricClick = if (canShowBiometric) launchBiometric else null,
                )
            }
        }

        composable(AppRoute.ResetPin.route) {
            val sessionUser = sessionManager.readSessionUser()
            if (sessionUser == null) {
                LaunchedEffect(Unit) {
                    authViewModel.cancelForgotPinFlow()
                    sessionManager.logout()
                    navController.navigate(AppRoute.Login.route) {
                        popUpTo(0)
                        launchSingleTop = true
                    }
                }
            } else {
                ResetPinScreen(
                    viewModel = authViewModel,
                    onResetSuccess = {
                        navController.navigate(resolveLandingRouteForRole(sessionUser.role)) {
                            popUpTo(AppRoute.ResetPin.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onCancelToLogin = {
                        sessionManager.logout()
                        navController.navigate(AppRoute.Login.route) {
                            popUpTo(0)
                            launchSingleTop = true
                        }
                    }
                )
            }
        }

}
