package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders.purchaseHistory

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.local.UserPreferencesRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order.OrderRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders.CustomerOrder
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders.OrderStatus

data class PurchaseHistoryUiState(
    val orders: List<CustomerOrder> = emptyList()
) {
    val previousOrders: List<CustomerOrder>
        get() = orders
            .filter {
                it.status == OrderStatus.DELIVERED
            }
            .sortedByDescending {
                it.placedAtMillis
            }
}

class PurchaseHistoryViewModel(
    private val orderRepositoryImpl: OrderRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PurchaseHistoryUiState())

    val uiState = _uiState.asStateFlow()

    init {
        loadOrders()
    }

    fun loadOrders() {
        viewModelScope.launch {
            try {
                val userId = userPreferencesRepository.userId.first()
                    ?: return@launch

                val orders = orderRepositoryImpl.getCustomerOrders(userId.toLong())
                _uiState.update { it.copy(orders = orders) }
            } catch (e: Exception) {
                Log.e("PurchaseHistoryVM", "Failed to load orders", e)
            }
        }
    }
}