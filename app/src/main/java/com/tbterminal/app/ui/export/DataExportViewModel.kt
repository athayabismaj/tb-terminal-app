package com.tbterminal.app.ui.export

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tbterminal.app.data.repository.AnalyticsFilter
import com.tbterminal.app.data.repository.AnalyticsRepository
import com.tbterminal.app.data.repository.ReportCsvType
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DataExportUiState(
    val startDate: String = LocalDate.now().minusDays(29).format(DateTimeFormatter.ISO_LOCAL_DATE),
    val endDate: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val exportingType: ReportCsvType? = null,
    val lastExportedType: ReportCsvType? = null,
    val exportMessage: String? = null,
    val isError: Boolean = false,
) {
    val isExporting: Boolean
        get() = exportingType != null
}

/**
 * Coordinates date-range selection and CSV downloads on the dedicated owner Data Export screen.
 */
class DataExportViewModel(
    private val analyticsRepository: AnalyticsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DataExportUiState())
    val uiState: StateFlow<DataExportUiState> = _uiState.asStateFlow()

    fun setDateRange(start: LocalDate, end: LocalDate) {
        val (normalizedStart, normalizedEnd) = if (start.isAfter(end)) end to start else start to end
        _uiState.update {
            it.copy(
                startDate = normalizedStart.format(DateTimeFormatter.ISO_LOCAL_DATE),
                endDate = normalizedEnd.format(DateTimeFormatter.ISO_LOCAL_DATE),
                exportMessage = null,
                isError = false,
            )
        }
    }

    fun exportCsv(type: ReportCsvType, output: OutputStream) {
        if (_uiState.value.isExporting) {
            runCatching { output.close() }
            return
        }
        val state = _uiState.value
        _uiState.update {
            it.copy(
                exportingType = type,
                exportMessage = null,
                isError = false,
            )
        }
        viewModelScope.launch {
            try {
                analyticsRepository.exportCsv(
                    type = type,
                    filter = AnalyticsFilter(startDate = state.startDate, endDate = state.endDate),
                    output = output,
                )
                _uiState.update {
                    it.copy(
                        exportingType = null,
                        lastExportedType = type,
                        exportMessage = "Ekspor ${type.label} berhasil disimpan",
                        isError = false,
                    )
                }
            } catch (e: Exception) {
                runCatching { output.close() }
                _uiState.update {
                    it.copy(
                        exportingType = null,
                        exportMessage = e.message ?: "Ekspor gagal",
                        isError = true,
                    )
                }
            }
        }
    }

    fun notifyExportOpenFailed() {
        _uiState.update {
            it.copy(
                exportMessage = "Lokasi penyimpanan berkas tidak bisa dibuka",
                isError = true,
            )
        }
    }

    fun clearFeedback() {
        _uiState.update {
            it.copy(
                exportMessage = null,
                isError = false,
            )
        }
    }

    companion object {
        fun factory(analyticsRepository: AnalyticsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DataExportViewModel(analyticsRepository = analyticsRepository) as T
                }
            }
    }
}
