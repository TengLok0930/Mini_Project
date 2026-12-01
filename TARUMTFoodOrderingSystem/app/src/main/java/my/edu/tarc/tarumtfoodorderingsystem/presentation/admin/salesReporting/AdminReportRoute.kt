package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AdminReportRoute(
    viewModel: AdminReportViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToReportDetails: (reportId: Int) -> Unit,
    onNavigateToSaveReport: (
        storeId: Int,
        startDateMillis: Long,
        endDateMillis: Long
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.reloadReports()
    }

    AdminReportScreen(
        uiState = uiState,
        modifier = modifier,
        onAction = { action ->
            when (action) {
                AdminReportAction.BackClicked -> {
                    onNavigateBack()
                }

                is AdminReportAction.ViewReportClicked -> {
                    onNavigateToReportDetails(action.reportId)
                }

                is AdminReportAction.SaveReportClicked -> {
                    onNavigateToSaveReport(
                        action.storeId,
                        action.startDateMillis,
                        action.endDateMillis
                    )
                }

                else -> viewModel.onAction(action)
            }
        }
    )
}