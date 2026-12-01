package my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.orders.pickupOrders

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@Composable
fun WorkerPickupOrderRoute(
    viewModel: WorkerPickupOrderViewModel,
    onNavigateToPendingOrders: () -> Unit,
    onNavigateToActiveOrders: () -> Unit,
    onNavigateToCompletedOrders: () -> Unit,
    onNavigateToItems: () -> Unit,
    onAcceptingOrdersChanged: (Boolean) -> Unit,
    onConfirmCollection: suspend (Int) -> Boolean,
    onNavigateToWorkerProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    WorkerPickupOrderScreen(
        uiState = uiState,
        modifier = modifier,
        onAction = { action ->
            when (action) {
                WorkerPickupOrderAction.PendingOrdersClicked -> {
                    onNavigateToPendingOrders()
                }

                WorkerPickupOrderAction.ActiveOrdersClicked -> {
                    onNavigateToActiveOrders()
                }

                WorkerPickupOrderAction.CompletedOrdersClicked -> {
                    onNavigateToCompletedOrders()
                }

                WorkerPickupOrderAction.ItemsClicked -> {
                    onNavigateToItems()
                }

                is WorkerPickupOrderAction.AcceptingOrdersChanged -> {
                    onAcceptingOrdersChanged(
                        action.accepting
                    )
                }

                is WorkerPickupOrderAction.ConfirmCollectionClicked -> {
                    scope.launch {
                        if (onConfirmCollection(action.orderId)) {
                            viewModel.onAction(action)
                        }
                    }
                }

                WorkerPickupOrderAction.ProfileClicked -> {
                    onNavigateToWorkerProfile()
                }

                else -> {
                    viewModel.onAction(action)
                }
            }
        }
    )
}