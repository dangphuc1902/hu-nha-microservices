package com.ptd.fpm_client.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ptd.fpm_client.data.remote.models.BudgetComparisonDto
import com.ptd.fpm_client.data.remote.models.ChartDataResponse
import com.ptd.fpm_client.data.repository.RemoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.YearMonth

sealed class ReportUiState {
    object Idle : ReportUiState()
    object Loading : ReportUiState()
    data class Error(val message: String) : ReportUiState()
    object Success : ReportUiState()
    data class ExportReady(val format: String, val body: okhttp3.ResponseBody) : ReportUiState()
}

class ReportViewModel(
    private val remoteRepository: RemoteRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ReportUiState>(ReportUiState.Idle)
    val uiState: StateFlow<ReportUiState> = _uiState

    // Spending-by-category (Pie Chart)
    private val _spendingChart = MutableStateFlow<ChartDataResponse?>(null)
    val spendingChart: StateFlow<ChartDataResponse?> = _spendingChart

    // Monthly trends (Line Chart)
    private val _trendsChart = MutableStateFlow<ChartDataResponse?>(null)
    val trendsChart: StateFlow<ChartDataResponse?> = _trendsChart

    // Budget comparison list
    private val _budgetComparison = MutableStateFlow<List<BudgetComparisonDto>>(emptyList())
    val budgetComparison: StateFlow<List<BudgetComparisonDto>> = _budgetComparison

    // Tháng đang xem (default = tháng hiện tại)
    private val _selectedYearMonth = MutableStateFlow(YearMonth.now().toString())
    val selectedYearMonth: StateFlow<String> = _selectedYearMonth

    fun setYearMonth(ym: String) {
        _selectedYearMonth.value = ym
        loadAll()
    }

    fun loadAll() {
        loadSpendingByCategory()
        loadTrends()
        loadBudgetComparison()
    }

    fun loadSpendingByCategory(type: String = "EXPENSE") {
        viewModelScope.launch {
            _uiState.value = ReportUiState.Loading
            remoteRepository.getSpendingByCategory(_selectedYearMonth.value, type)
                .onSuccess {
                    _spendingChart.value = it
                    _uiState.value = ReportUiState.Success
                }
                .onFailure {
                    val msg = it.message
                    _uiState.value = ReportUiState.Error(if (msg.isNullOrBlank()) "Lỗi kết nối hoặc không xác định" else msg)
                }
        }
    }

    fun loadTrends(months: Int = 6) {
        viewModelScope.launch {
            remoteRepository.getTrends(months)
                .onSuccess { _trendsChart.value = it }
                .onFailure { /* already shown from loadSpendingByCategory */ }
        }
    }

    fun loadBudgetComparison() {
        viewModelScope.launch {
            remoteRepository.getBudgetComparison(_selectedYearMonth.value)
                .onSuccess { _budgetComparison.value = it }
                .onFailure { /* non-critical */ }
        }
    }

    fun exportPdf() {
        viewModelScope.launch {
            _uiState.value = ReportUiState.Loading
            remoteRepository.exportPdf(_selectedYearMonth.value)
                .onSuccess { _uiState.value = ReportUiState.ExportReady("PDF", it) }
                .onFailure { _uiState.value = ReportUiState.Error("Export PDF thất bại: ${it.message}") }
        }
    }

    fun exportExcel() {
        viewModelScope.launch {
            _uiState.value = ReportUiState.Loading
            remoteRepository.exportExcel(_selectedYearMonth.value)
                .onSuccess { _uiState.value = ReportUiState.ExportReady("Excel", it) }
                .onFailure { _uiState.value = ReportUiState.Error("Export Excel thất bại: ${it.message}") }
        }
    }

    fun resetState() {
        _uiState.value = ReportUiState.Idle
    }
}
