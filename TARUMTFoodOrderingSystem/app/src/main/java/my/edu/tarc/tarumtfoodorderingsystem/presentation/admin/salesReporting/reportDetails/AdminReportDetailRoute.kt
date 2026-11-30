package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.salesReporting.reportDetails

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AdminReportDetailRoute(
    viewModel: AdminReportDetailViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToEditReport: (reportId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }

    AdminReportDetailScreen(
        uiState = uiState,
        modifier = modifier,
        onAction = { action ->
            when (action) {
                AdminReportDetailAction.BackClicked -> {
                    onNavigateBack()
                }

                is AdminReportDetailAction.EditReportClicked -> {
                    onNavigateToEditReport(
                        action.reportId
                    )
                }
            }
        }
    )
}