package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.saveReport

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
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.adminReportSampleState
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.loadStoreDisplayName
import kotlin.coroutines.cancellation.CancellationException

internal const val MAX_SAVED_REPORT_NAME_LENGTH = 40

enum class AdminReportSaveType(val displayName: String) {
    SALES("Sales"),
    ITEM_SOLD_COUNT("Item Sold Count")
}

fun Set<AdminReportSaveType>.toReportType(): ReportType? = when {
    AdminReportSaveType.SALES in this &&
            AdminReportSaveType.ITEM_SOLD_COUNT in this -> ReportType.BOTH
    AdminReportSaveType.SALES in this -> ReportType.SALES_ONLY
    AdminReportSaveType.ITEM_SOLD_COUNT in this -> ReportType.ITEM_ONLY
    else -> null
}

fun ReportType.toSaveTypes(): Set<AdminReportSaveType> = when (this) {
    ReportType.BOTH -> AdminReportSaveType.entries.toSet()
    ReportType.SALES_ONLY -> setOf(AdminReportSaveType.SALES)
    ReportType.ITEM_ONLY -> setOf(AdminReportSaveType.ITEM_SOLD_COUNT)
}

data class AdminSaveReportUiState(
    val storeId: Int,
    val storeDisplayName: String = "",
    val startDateMillis: Long,
    val endDateMillis: Long,
    val reportName: String = "",
    val selectedTypes: Set<AdminReportSaveType> = emptySet(),
    val isSaving: Boolean = false,
    val errorMessage: String? = null
) {
    val canSave: Boolean
        get() = !isSaving && reportName.isNotBlank() && selectedTypes.isNotEmpty()
}

class AdminSaveReportViewModel(
    private val storeId: Int,
    private val startDateMillis: Long,
    private val endDateMillis: Long,
    private val reportRepository: ReportRepository,
    private val storeRepository: StoreRepository,
    private val canteenRepository: CanteenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminSaveReportUiState(
            storeId = storeId,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis
        )
    )
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val name = try {
                loadStoreDisplayName(storeRepository, canteenRepository, storeId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ""
            }
            _uiState.update { it.copy(storeDisplayName = name) }
        }
    }

    fun onAction(action: AdminSaveReportAction) {
        when (action) {
            is AdminSaveReportAction.ReportNameChanged -> _uiState.update {
                it.copy(reportName = action.name.take(MAX_SAVED_REPORT_NAME_LENGTH))
            }
            is AdminSaveReportAction.TypeToggled -> _uiState.update { state ->
                state.copy(
                    selectedTypes = if (action.selected) state.selectedTypes + action.type
                    else state.selectedTypes - action.type
                )
            }
            AdminSaveReportAction.BackClicked,
            AdminSaveReportAction.SaveReportClicked -> Unit
        }
    }

    fun saveReport(onSaved: (String) -> Unit) {
        val state = _uiState.value
        val type = state.selectedTypes.toReportType()
        if (!state.canSave || type == null) return

        val name = state.reportName.trim()
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                reportRepository.createReport(
                    storeId, name, type, startDateMillis, endDateMillis
                )
                _uiState.update { it.copy(isSaving = false) }
                onSaved(name)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = "Unable to save the report. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }
}