package my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.orders

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@Composable
fun WorkerOrderRoute(
    viewModel: WorkerOrderViewModel,
    onNavigateToPendingOrders: () -> Unit,
    onNavigateToPickups: () -> Unit,
    onNavigateToCompletedOrders: () -> Unit,
    onNavigateToItems: () -> Unit,
    onAcceptingOrdersChanged: (Boolean) -> Unit,
    onMarkReadyForPickup: suspend (Int) -> Boolean,
    onNavigateToWorkerProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    WorkerOrderScreen(
        uiState = uiState,
        modifier = modifier,
        onAction = { action ->
            when (action) {
                WorkerOrderAction.PendingOrdersClicked -> {
                    onNavigateToPendingOrders()
                }

                WorkerOrderAction.PickupsClicked -> {
                    onNavigateToPickups()
                }

                WorkerOrderAction.CompletedOrdersClicked -> {
                    onNavigateToCompletedOrders()
                }

                WorkerOrderAction.ItemsClicked -> {
                    onNavigateToItems()
                }

                is WorkerOrderAction.AcceptingOrdersChanged -> {
                    onAcceptingOrdersChanged(
                        action.accepting
                    )
                }

                is WorkerOrderAction.MarkReadyForPickupClicked -> {
                    scope.launch {
                        if (onMarkReadyForPickup(action.orderId)) {
                            viewModel.onAction(action)
                        }
                    }
                }

                WorkerOrderAction.ProfileClicked -> {
                    onNavigateToWorkerProfile()
                }

                else -> {
                    viewModel.onAction(action)
                }
            }
        }
    )
}