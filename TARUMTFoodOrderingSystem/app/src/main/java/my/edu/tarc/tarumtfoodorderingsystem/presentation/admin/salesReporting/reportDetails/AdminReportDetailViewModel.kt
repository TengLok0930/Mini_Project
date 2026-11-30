package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.reportDetails

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import java.util.TimeZone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.report.ReportRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.report.ReportType
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.AdminReportSoldItem
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.AdminReportUiState
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.loadStoreDisplayName
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToLong

data class AdminReportDetailUiState(
    val reportId: Int,
    val storeId: Int = 0,
    val storeDisplayName: String = "",
    val reportTitle: String = "",
    val reportType: ReportType = ReportType.BOTH,
    val startDateMillis: Long = 0L,
    val endDateMillis: Long = 0L,
    val salesInSen: Long = 0L,
    val soldItemGroups: Map<String, List<AdminReportSoldItem>> = emptyMap(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class AdminReportDetailViewModel(
    private val reportId: Int,
    private val reportRepository: ReportRepository,
    private val storeRepository: StoreRepository,
    private val canteenRepository: CanteenRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminReportDetailUiState(reportId = reportId))
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null

    fun load() {
        loadJob?.cancel()
        _uiState.update {
            it.copy(isLoading = it.reportTitle.isBlank(), errorMessage = null)
        }

        loadJob = viewModelScope.launch {
            try {
                val report = reportRepository.getReport(reportId)
                val storeName = loadStoreDisplayName(
                    storeRepository, canteenRepository, report.storeId
                )
                val rows = reportRepository.getSalesReport(
                    report.storeId, report.startMillis, report.endMillis
                )
                val items = rows.map {
                    AdminReportSoldItem(
                        id = it.itemId, storeId = report.storeId, name = it.itemName,
                        category = it.itemCategory, soldCount = it.sold
                    )
                }

                _uiState.update {
                    it.copy(
                        storeId = report.storeId,
                        storeDisplayName = storeName,
                        reportTitle = report.title,
                        reportType = ReportType.fromDb(report.reportType),
                        startDateMillis = report.startMillis,
                        endDateMillis = report.endMillis,
                        salesInSen = rows.sumOf { r -> (r.sales * 100).roundToLong() },
                        soldItemGroups = AdminReportUiState(soldItems = items)
                            .groupedSoldItems,
                        isLoading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Unable to load the report. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }
}