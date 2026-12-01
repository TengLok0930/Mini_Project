package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.editReport

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.report.ReportRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.report.ReportType
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.loadStoreDisplayName
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.saveReport.AdminReportSaveType
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.saveReport.MAX_SAVED_REPORT_NAME_LENGTH
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.saveReport.toReportType
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.saveReport.toSaveTypes
import kotlin.coroutines.cancellation.CancellationException

data class AdminEditReportUiState(
    val reportId: Int,
    val storeDisplayName: String = "",
    val reportName: String = "",
    val selectedTypes: Set<AdminReportSaveType> = emptySet(),
    val showDeleteDialog: Boolean = false,
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val errorMessage: String? = null
) {
    val canSave: Boolean
        get() = !isLoading && !isBusy &&
                reportName.isNotBlank() && selectedTypes.isNotEmpty()
}

class AdminEditReportViewModel(
    private val reportId: Int,
    private val reportRepository: ReportRepository,
    private val storeRepository: StoreRepository,
    private val canteenRepository: CanteenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminEditReportUiState(reportId = reportId))
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val report = reportRepository.getReport(reportId)
                val storeName = loadStoreDisplayName(
                    storeRepository, canteenRepository, report.storeId
                )
                _uiState.update {
                    it.copy(
                        storeDisplayName = storeName,
                        reportName = report.title.take(MAX_SAVED_REPORT_NAME_LENGTH),
                        selectedTypes = ReportType.fromDb(report.reportType).toSaveTypes(),
                        isLoading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = "Unable to load the report.")
                }
            }
        }
    }

    fun onAction(action: AdminEditReportAction) {
        when (action) {
            is AdminEditReportAction.ReportNameChanged -> _uiState.update {
                it.copy(reportName = action.name.take(MAX_SAVED_REPORT_NAME_LENGTH))
            }
            is AdminEditReportAction.TypeToggled -> _uiState.update { state ->
                state.copy(
                    selectedTypes = if (action.selected) state.selectedTypes + action.type
                    else state.selectedTypes - action.type
                )
            }
            AdminEditReportAction.DeleteClicked ->
                _uiState.update { it.copy(showDeleteDialog = true) }
            AdminEditReportAction.DismissDeleteClicked ->
                _uiState.update { it.copy(showDeleteDialog = false) }
            AdminEditReportAction.BackClicked,
            AdminEditReportAction.SaveReportClicked,
            AdminEditReportAction.ConfirmDeleteClicked -> Unit
        }
    }

    fun saveReport(onSaved: (String) -> Unit) {
        val state = _uiState.value
        val type = state.selectedTypes.toReportType()
        if (!state.canSave || type == null) return
        val name = state.reportName.trim()
        runBusy("Unable to update the report.") {
            reportRepository.updateReport(reportId, name, type)
            onSaved(name)
        }
    }

    fun deleteReport(onDeleted: () -> Unit) {
        runBusy("Unable to delete the report.") {
            reportRepository.deleteReport(reportId)
            onDeleted()
        }
    }

    private fun runBusy(failure: String, block: suspend () -> Unit) {
        _uiState.update { it.copy(isBusy = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                block()
                _uiState.update { it.copy(isBusy = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isBusy = false, errorMessage = failure) }
            }
        }
    }
}