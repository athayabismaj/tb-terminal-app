package com.tbterminal.app.ui.dashboard.owner

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.tbterminal.app.data.repository.ReportCsvType
import com.tbterminal.app.ui.export.DataExportUiState
import com.tbterminal.app.ui.theme.TbterminalappTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class OwnerDataExportBehaviorTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w390dp-h844dp")
    fun phoneRendersAllCsvTypesPeriodFilterAndBackCallback() {
        val exportedTypes = mutableListOf<ReportCsvType>()
        var pickedRange: Pair<LocalDate, LocalDate>? = null
        var backClicked = false

        composeRule.setContent {
            TbterminalappTheme {
                OwnerDataExportScreen(
                    uiState = DataExportUiState(
                        startDate = "2026-11-05",
                        endDate = "2026-12-04",
                    ),
                    onDateRangeChanged = { s, e -> pickedRange = s to e },
                    onExportCsv = { exportedTypes += it },
                    onDismissFeedback = {},
                    onBack = { backClicked = true },
                    onNavSelect = {},
                )
            }
        }

        composeRule.onNodeWithTag("owner-data-export-screen").assertIsDisplayed()
        composeRule.onNodeWithText("Ekspor data").assertIsDisplayed()
        composeRule.onNodeWithTag("data-export-hero-range").assertIsDisplayed()
        composeRule.onNodeWithText("Berkas CSV tersedia").assertIsDisplayed()

        ReportCsvType.entries.forEach { type ->
            composeRule.onNodeWithTag("data-export-lazy-list")
                .performScrollToNode(hasTestTag("data-export-item-${type.path}"))
            composeRule.onNodeWithTag("data-export-item-${type.path}").assertIsDisplayed()
        }

        composeRule.onNodeWithTag("data-export-lazy-list")
            .performScrollToNode(hasTestTag("data-export-item-transactions"))
        composeRule.onNodeWithTag("data-export-item-transactions").performClick()

        composeRule.onNodeWithTag("data-export-lazy-list")
            .performScrollToNode(hasTestTag("data-export-item-stock"))
        composeRule.onNodeWithTag("data-export-item-stock").performClick()

        assertEquals(listOf(ReportCsvType.TRANSACTIONS, ReportCsvType.STOCK), exportedTypes)

        composeRule.onNodeWithTag("data-export-open-filter").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reports-control-sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("reports-preset-TUJUH_HARI").performClick()
        val today = LocalDate.now()
        assertEquals(today.minusDays(6) to today, pickedRange)

        val backBounds = composeRule.onNodeWithTag("data-export-back-btn").getBoundsInRoot()
        assertTrue((backBounds.bottom - backBounds.top) >= 48.dp)
        composeRule.onNodeWithTag("data-export-back-btn").performClick()
        assertTrue(backClicked)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp")
    fun exportingStateShowsProgressBlocksOtherClicksAndDisplaysFeedback() {
        val exportedTypes = mutableListOf<ReportCsvType>()

        composeRule.setContent {
            TbterminalappTheme {
                OwnerDataExportScreen(
                    uiState = DataExportUiState(
                        startDate = "2026-11-05",
                        endDate = "2026-12-04",
                        exportingType = ReportCsvType.PAYMENTS,
                        exportMessage = "Ekspor Pembayaran berhasil disimpan",
                        isError = false,
                    ),
                    onDateRangeChanged = { _, _ -> },
                    onExportCsv = { exportedTypes += it },
                    onDismissFeedback = {},
                    onBack = {},
                    onNavSelect = {},
                )
            }
        }

        composeRule.onNodeWithTag("data-export-feedback").assertIsDisplayed()
        composeRule.onNodeWithText("Ekspor Pembayaran berhasil disimpan").assertIsDisplayed()

        composeRule.onNodeWithTag("data-export-lazy-list")
            .performScrollToNode(hasTestTag("data-export-item-payments"))
        composeRule.onNodeWithText("Memproses...").assertIsDisplayed()

        composeRule.onNodeWithTag("data-export-lazy-list")
            .performScrollToNode(hasTestTag("data-export-item-transactions"))
        composeRule.onNodeWithTag("data-export-item-transactions").performClick()
        assertTrue(exportedTypes.isEmpty())
    }

    @Test
    @Config(qualifiers = "w1024dp-h768dp")
    fun tabletLayoutRendersNavRailLeftPanelAndCsvList() {
        composeRule.setContent {
            TbterminalappTheme {
                OwnerDataExportScreen(
                    uiState = DataExportUiState(
                        startDate = "2026-11-05",
                        endDate = "2026-12-04",
                    ),
                    onDateRangeChanged = { _, _ -> },
                    onExportCsv = {},
                    onDismissFeedback = {},
                    onBack = {},
                    onNavSelect = {},
                )
            }
        }

        composeRule.onNodeWithTag("data-export-lazy-list").assertIsDisplayed()
        composeRule.onNodeWithTag("data-export-hero-range").assertIsDisplayed()
        composeRule.onNodeWithTag("data-export-item-transactions").assertIsDisplayed()
    }
}
