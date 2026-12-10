package com.tbterminal.app.data.local.model

import com.tbterminal.app.data.local.database.LocalConverters
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncEntityTypeTest {
    @Test
    fun supportedOfflineTypesAreExplicitAndLimited() {
        assertEquals(
            setOf(SyncEntityType.TRANSACTION, SyncEntityType.CASH_SESSION, SyncEntityType.CASH_EXPENSE, SyncEntityType.CUSTOMER),
            SyncEntityType.supported
        )
    }

    @Test
    fun unknownDatabaseValueFallsBackSafely() {
        assertEquals(SyncEntityType.TRANSACTION, LocalConverters().toSyncEntityType("PRODUCT"))
    }
}
