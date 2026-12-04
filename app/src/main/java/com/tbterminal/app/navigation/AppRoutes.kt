package com.tbterminal.app.navigation

import com.tbterminal.app.data.session.SessionManager
import java.net.URLDecoder
import java.net.URLEncoder

internal fun encodeRoutePathSegment(value: String): String =
    URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")

internal fun decodeRoutePathSegment(value: String): String =
    runCatching { URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrDefault(value)

sealed interface AppRoute {
    data object AdminReceiptDetail : AppRoute {
        override val route = "admin/sales/receipt/{transactionId}"
        fun createRoute(transactionId: String) = "admin/sales/receipt/${encodeRoutePathSegment(transactionId)}"
    }
    val route: String

    data object Login : AppRoute {
        override val route = "login"
    }

    data object Pin : AppRoute {
        override val route = "pin"
    }

    data object ResetPin : AppRoute {
        override val route = "reset_pin"
    }

    data object Dashboard : AppRoute {
        override val route = "dashboard"
    }

    data object BackofficeTransactions : AppRoute {
        override val route = "backoffice/transactions"
    }

    data object BackofficeFinance : AppRoute {
        override val route = "backoffice/finance"
    }

    data object BackofficeStock : AppRoute {
        override val route = "backoffice/stock"
    }

    data object BackofficeMore : AppRoute {
        override val route = "backoffice/more"
    }

    data object CashReconciliation : AppRoute {
        override val route = "admin/cash-reconciliation"
    }

    data object SalesTransactions : AppRoute {
        override val route = "admin/sales-transactions"
    }

    data object Quotations : AppRoute {
        override val route = "sales/quotations"
    }

    data object Reports : AppRoute {
        const val OPEN_EXPORT_ARG = "openExport"
        override val route = "admin/reports"
        const val ROUTE_PATTERN = "admin/reports?$OPEN_EXPORT_ARG={$OPEN_EXPORT_ARG}"

        fun createRoute(openExport: Boolean = false): String {
            return if (openExport) {
                "$route?$OPEN_EXPORT_ARG=true"
            } else {
                route
            }
        }
    }

    data object OfflineReports : AppRoute {
        override val route = "admin/reports/local"
    }

    data object StockReport : AppRoute {
        override val route = "admin/reports/stock"
    }

    data object PriceManagement : AppRoute {
        override val route = "admin/price-management"
    }

    data object OperationalAudit : AppRoute {
        override val route = "admin/operational-audit"
    }

    data object SyncCenter : AppRoute {
        override val route = "admin/sync-center"
    }

    data object CashierProfile : AppRoute { override val route = "cashier_profile" }
    data object CashierEditProfile : AppRoute { override val route = "cashier_profile/edit" }
    data object CashierSettings : AppRoute { override val route = "cashier_settings" }
    
    data object AdminProfile : AppRoute { override val route = "admin/profile" }
    data object AdminEditProfile : AppRoute { override val route = "admin/profile/edit" }
    data object AdminSettings : AppRoute {
        override val route = "admin/settings"
    }

    data object AdminStoreSettings : AppRoute {
        override val route = "admin/settings/store"
    }

    data object AdminDeviceSettings : AppRoute {
        override val route = "admin/settings/device"
    }

    data object AdminReceiptSettings : AppRoute {
        override val route = "admin/settings/receipt"
    }

    data object CashierPos : AppRoute {
        override val route = "cashier/pos"
    }

    data object CashierCashSession : AppRoute {
        override val route = "cashier/cash-session"
    }

    data object CashierCart : AppRoute {
        override val route = "cashier/cart"
    }

    data object CashierPayment : AppRoute {
        override val route = "cashier/payment"
    }

    data object CashierStockCheck : AppRoute {
        override val route = "cashier/stock-check"
    }

    data object CashierSync : AppRoute {
        override val route = "cashier/sync"
    }

    data object CashierTransactionHistory : AppRoute {
        override val route = "cashier/transactions"
    }

    data object CashierReceiptDetail : AppRoute {
        const val TRANSACTION_ID_ARG = "transactionId"
        override val route = "cashier/transactions/{$TRANSACTION_ID_ARG}"

        fun createRoute(transactionId: String): String {
            return "cashier/transactions/${encodeRoutePathSegment(transactionId)}"
        }
    }

    data object UserManagement : AppRoute {
        override val route = "user-management"
    }

    data object SecurityLog : AppRoute {
        override val route = "security-log"
    }

    data object Products : AppRoute {
        override val route = "admin/products"
    }

    data object AddProduct : AppRoute {
        override val route = "admin/products/add"
    }

    data object EditProduct : AppRoute {
        const val PRODUCT_ID_ARG = "productId"
        override val route = "admin/products/edit/{$PRODUCT_ID_ARG}"

        fun createRoute(productId: String): String {
            return "admin/products/edit/$productId"
        }
    }

    data object ProductDetail : AppRoute {
        const val PRODUCT_ID_ARG = "productId"
        override val route = "admin/products/detail/{$PRODUCT_ID_ARG}"

        fun createRoute(productId: String): String {
            return "admin/products/detail/$productId"
        }
    }

    data object ProductCategories : AppRoute {
        override val route = "admin/products/categories"
    }

    data object ProductUnits : AppRoute {
        override val route = "admin/products/units"
    }

    data object StockOpname : AppRoute {
        override val route = "admin/stock-opname"
    }

    data object StockOpnameForm : AppRoute {
        const val PRODUCT_ID_ARG = "productId"
        override val route = "admin/stock-opname/form?$PRODUCT_ID_ARG={$PRODUCT_ID_ARG}"

        fun createRoute(productId: String? = null): String {
            return if (productId.isNullOrBlank()) {
                "admin/stock-opname/form"
            } else {
                "admin/stock-opname/form?$PRODUCT_ID_ARG=$productId"
            }
        }
    }

    data object IncomingGoods : AppRoute {
        override val route = "admin/incoming-goods"
    }

    data object Suppliers : AppRoute {
        override val route = "admin/suppliers"
    }

    data object SupplierDetail : AppRoute {
        const val SUPPLIER_ID_ARG = "supplierId"
        override val route = "admin/suppliers/detail/{$SUPPLIER_ID_ARG}"

        fun createRoute(supplierId: String): String = "admin/suppliers/detail/$supplierId"
    }

    data object SupplierForm : AppRoute {
        override val route = "admin/suppliers/form"
    }

    data object PurchaseHistory : AppRoute {
        override val route = "admin/purchases"
    }

    data object PurchaseDetail : AppRoute {
        const val PURCHASE_ID_ARG = "purchaseId"
        override val route = "admin/purchases/detail/{$PURCHASE_ID_ARG}"

        fun createRoute(purchaseId: String): String = "admin/purchases/detail/$purchaseId"
    }

    data object IncomingGoodsForm : AppRoute {
        const val PRODUCT_ID_ARG = "productId"
        override val route = "admin/incoming-goods/form?$PRODUCT_ID_ARG={$PRODUCT_ID_ARG}"

        fun createRoute(productId: String? = null): String {
            return if (productId.isNullOrBlank()) {
                "admin/incoming-goods/form"
            } else {
                "admin/incoming-goods/form?$PRODUCT_ID_ARG=$productId"
            }
        }
    }

    data object SupplierDebts : AppRoute {
        override val route = "admin/supplier-debts"
    }

    data object SupplierDebtDetail : AppRoute {
        const val SUPPLIER_ID_ARG = "supplierId"
        override val route = "admin/supplier-debts/supplier/{$SUPPLIER_ID_ARG}"

        fun createRoute(supplierId: String): String {
            return "admin/supplier-debts/supplier/$supplierId"
        }
    }
    data object OpeningSupplierDebtForm : AppRoute {
        const val SUPPLIER_ID_ARG = "supplierId"
        override val route = "admin/supplier-debts/opening-balance?$SUPPLIER_ID_ARG={$SUPPLIER_ID_ARG}"

        fun createRoute(supplierId: String? = null): String {
            return if (supplierId.isNullOrBlank()) {
                "admin/supplier-debts/opening-balance"
            } else {
                "admin/supplier-debts/opening-balance?$SUPPLIER_ID_ARG=$supplierId"
            }
        }
    }

    data object AdjustmentSupplierDebtForm : AppRoute {
        const val SUPPLIER_ID_ARG = "supplierId"
        override val route = "admin/supplier-debts/adjustment?$SUPPLIER_ID_ARG={$SUPPLIER_ID_ARG}"

        fun createRoute(supplierId: String? = null): String {
            return if (supplierId.isNullOrBlank()) {
                "admin/supplier-debts/adjustment"
            } else {
                "admin/supplier-debts/adjustment?$SUPPLIER_ID_ARG=$supplierId"
            }
        }
    }


    data object CashSessionHistory : AppRoute {
        override val route = "admin/cash-sessions"
    }

    data object CashReconciliationDetail : AppRoute {
        const val SESSION_ID_ARG = "sessionId"
        override val route = "admin/cash-reconciliation/detail?$SESSION_ID_ARG={$SESSION_ID_ARG}"

        fun createRoute(sessionId: String? = null): String {
            return if (sessionId.isNullOrBlank()) {
                "admin/cash-reconciliation/detail"
            } else {
                "admin/cash-reconciliation/detail?$SESSION_ID_ARG=$sessionId"
            }
        }
    }

    data object CashExpenses : AppRoute {
        override val route = "admin/cash-expenses"
    }

    data object Receivables : AppRoute {
        override val route = "admin/receivables"
    }

    data object OpeningReceivableForm : AppRoute {
        const val CUSTOMER_ID_ARG = "customerId"
        override val route = "admin/receivables/opening-balance?$CUSTOMER_ID_ARG={$CUSTOMER_ID_ARG}"

        fun createRoute(customerId: String? = null): String {
            return if (customerId.isNullOrBlank()) {
                "admin/receivables/opening-balance"
            } else {
                "admin/receivables/opening-balance?$CUSTOMER_ID_ARG=$customerId"
            }
        }
    }

    data object AdjustmentReceivableForm : AppRoute {
        const val CUSTOMER_ID_ARG = "customerId"
        override val route = "admin/receivables/adjustment?$CUSTOMER_ID_ARG={$CUSTOMER_ID_ARG}"

        fun createRoute(customerId: String? = null): String {
            return if (customerId.isNullOrBlank()) {
                "admin/receivables/adjustment"
            } else {
                "admin/receivables/adjustment?$CUSTOMER_ID_ARG=$customerId"
            }
        }
    }

    data object ReceivableCustomerDetail : AppRoute {
        const val CUSTOMER_ID_ARG = "customerId"
        override val route = "admin/receivables/customer/{$CUSTOMER_ID_ARG}"

        fun createRoute(customerId: String): String {
            return "admin/receivables/customer/$customerId"
        }
    }

    data object ReceivablePayments : AppRoute {
        override val route = "admin/receivables/payments"
    }

    data object Customers : AppRoute {
        override val route = "admin/customers"
    }

    data object AddCustomer : AppRoute {
        override val route = "admin/customers/add"
    }

    data object EditCustomer : AppRoute {
        const val CUSTOMER_ID_ARG = "customerId"
        override val route = "admin/customers/edit/{$CUSTOMER_ID_ARG}"

        fun createRoute(customerId: String): String {
            return "admin/customers/edit/$customerId"
        }
    }

    data object CustomerDetail : AppRoute {
        const val CUSTOMER_ID_ARG = "customerId"
        override val route = "admin/customers/detail/{$CUSTOMER_ID_ARG}"

        fun createRoute(customerId: String): String {
            return "admin/customers/detail/$customerId"
        }
    }

    data object AddUser : AppRoute {
        override val route = "user-management/add"
    }

    data object UserDetail : AppRoute {
        const val USER_ID_ARG = "userId"
        override val route = "user-management/detail/{$USER_ID_ARG}"

        fun createRoute(userId: String): String {
            return "user-management/detail/$userId"
        }
    }

    data object EditUser : AppRoute {
        const val USER_ID_ARG = "userId"
        override val route = "user-management/edit/{$USER_ID_ARG}"

        fun createRoute(userId: String): String {
            return "user-management/edit/$userId"
        }
    }

    data object ChangeUserPassword : AppRoute {
        const val USER_ID_ARG = "userId"
        override val route = "user-management/edit/{$USER_ID_ARG}/password"

        fun createRoute(userId: String): String {
            return "user-management/edit/$userId/password"
        }
    }

    data object ChangeUserPin : AppRoute {
        const val USER_ID_ARG = "userId"
        override val route = "user-management/edit/{$USER_ID_ARG}/pin"

        fun createRoute(userId: String): String {
            return "user-management/edit/$userId/pin"
        }
    }
}


internal fun SessionManager.resolveStartDestination(): String {
    if (!hasAccessToken()) {
        return AppRoute.Login.route
    }

    val sessionUser = readSessionUser()
    if (sessionUser == null || !AppAccessPolicy.isSupportedRole(sessionUser.role)) {
        clearSession()
        return AppRoute.Login.route
    }

    return if (requiresPinUnlock()) {
        AppRoute.Pin.route
    } else {
        AppRoute.Dashboard.route
    }
}
