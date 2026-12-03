package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.payment.paymentSuccess

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.local.UserPreferencesRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order.OrderRepository

data class PaymentSuccessUiState(
    val orderId: Int,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val amountPaidInSen: Long = 0L,
    val storeName: String = "",
    val canteenName: String = "",
    val pickupNumber: String = "",
    val statusText: String = ""
) {
    val storeSubtitle: String
        get() = listOf(storeName, canteenName)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
}

class PaymentSuccessViewModel(
    private val orderId: Int,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val orderRepository: OrderRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PaymentSuccessUiState(orderId = orderId)
    )
    val uiState = _uiState.asStateFlow()

    init {
        loadReceipt()
    }

    private fun loadReceipt() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            try {
                val userId = userPreferencesRepository.userId.first() ?: 0
                val receipt = orderRepository.getOrderReceipt(userId, orderId)

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        amountPaidInSen = Math.round(receipt.total * 100),
                        storeName = receipt.storeName,
                        canteenName = receipt.canteenName,
                        pickupNumber = receipt.queueNo.toString().padStart(3, '0'),
                        statusText = statusLabel(receipt.orderStatus)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "We couldn't load your receipt. " +
                                "Your order was placed, so check the Orders tab."
                    )
                }
            }
        }
    }

    private fun statusLabel(raw: String): String = when (raw.uppercase(Locale.ROOT)) {
        "ORDERED" -> "Waiting for the store to accept"
        "PREPARING" -> "Preparing"
        "READY" -> "Ready for pickup"
        else -> raw.lowercase(Locale.ROOT)
            .replace('_', ' ')
            .replaceFirstChar { it.uppercase() }
    }
}