package com.tbterminal.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tbterminal.app.data.di.AppContainer
import com.tbterminal.app.data.session.SessionManager
import com.tbterminal.app.ui.audit.AdminOperationalAuditScreen
import com.tbterminal.app.ui.audit.AdminOperationalAuditViewModel
import com.tbterminal.app.ui.auth.AuthViewModel
import com.tbterminal.app.ui.auth.BiometricPromptMode
import com.tbterminal.app.ui.auth.LoginScreen
import com.tbterminal.app.ui.auth.PinScreen
import com.tbterminal.app.ui.auth.ResetPinScreen
import com.tbterminal.app.ui.auth.rememberOwnerBiometricPromptLauncher
import kotlinx.coroutines.flow.flowOf
import com.tbterminal.app.ui.cash.AdminCashReconciliationScreen
import com.tbterminal.app.ui.cashier.session.CashierCloseShiftScreen
import com.tbterminal.app.ui.cashier.stock.CashierStockCheckScreen
import com.tbterminal.app.ui.cashier.transactions.CashierReceiptDetailScreen
import com.tbterminal.app.ui.cashier.transactions.CashierTransactionHistoryScreen
import com.tbterminal.app.ui.checkout.CashierCartScreen
import com.tbterminal.app.ui.checkout.CashierPosScreen
import com.tbterminal.app.ui.checkout.CheckoutViewModel
import com.tbterminal.app.ui.customers.AdminCustomerDetailScreen
import com.tbterminal.app.ui.customers.AdminCustomerFormScreen
import com.tbterminal.app.ui.customers.AdminCustomerListScreen
import com.tbterminal.app.ui.dashboard.admin.AdminDestination
import com.tbterminal.app.ui.dashboard.cashier.CashierDashboardScreen
import com.tbterminal.app.ui.dashboard.owner.OwnerDashboardScreen
import com.tbterminal.app.ui.incominggoods.AdminIncomingGoodsFormScreen
import com.tbterminal.app.ui.incominggoods.AdminIncomingGoodsScreen
import com.tbterminal.app.ui.payables.AdminSupplierDebtScreen
import com.tbterminal.app.ui.pricemanagement.AdminPriceManagementScreen
import com.tbterminal.app.ui.products.AdminProductCategoriesScreen
import com.tbterminal.app.ui.products.AdminProductDetailScreen
import com.tbterminal.app.ui.products.AdminProductFormScreen
import com.tbterminal.app.ui.products.AdminProductListScreen
import com.tbterminal.app.ui.products.AdminProductUnitsScreen
import com.tbterminal.app.ui.receivables.AdminReceivableScreen
import com.tbterminal.app.ui.reports.AdminReportsScreen
import com.tbterminal.app.ui.reports.AdminReportsViewModel
import com.tbterminal.app.ui.salestransactions.AdminReceiptDetailScreen
import com.tbterminal.app.ui.salestransactions.AdminTransactionHistoryScreen
import com.tbterminal.app.ui.security.OwnerSecurityLogScreen
import com.tbterminal.app.ui.settings.CashierProfileScreen
import com.tbterminal.app.ui.settings.CashierSettingsScreen
import com.tbterminal.app.ui.stockopname.AdminStockOpnameFormScreen
import com.tbterminal.app.ui.stockopname.AdminStockOpnameScreen
import com.tbterminal.app.ui.users.OwnerAddUserScreen
import com.tbterminal.app.ui.users.OwnerEditUserScreen
import com.tbterminal.app.ui.users.OwnerUserCredentialScreen
import com.tbterminal.app.ui.users.OwnerUserManagementScreen
import com.tbterminal.app.ui.users.UserCredentialMode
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
                        AppRoute.Dashboard.route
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
                        navController.navigate(AppRoute.Dashboard.route) {
                            popUpTo(AppRoute.Pin.route) { inclusive = true }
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
                        navController.navigate(AppRoute.Dashboard.route) {
                            popUpTo(AppRoute.ResetPin.route) { inclusive = true }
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
