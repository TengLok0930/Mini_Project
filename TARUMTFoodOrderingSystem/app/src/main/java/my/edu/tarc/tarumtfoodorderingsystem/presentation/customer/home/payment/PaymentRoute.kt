package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.payment

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@Composable
fun PaymentRoute(
    viewModel: PaymentViewModel,
    onNavigateBack: () -> Unit,
    onPaymentCompleted: (orderId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshValidation()
    }

    PaymentScreen(
        uiState = uiState,
        modifier = modifier,
        onAction = { action ->
            when (action) {
                PaymentAction.BackClicked -> onNavigateBack()

                PaymentAction.PayClicked -> {
                    scope.launch {
                        viewModel.placeOrder()?.let { placed ->
                            onPaymentCompleted(placed.orderId)
                        }
                    }
                }

                else -> viewModel.onAction(action)
            }
        }
    )
}