package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.Calendar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.local.UserPreferencesRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order.OrderRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order.OrderRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.payment.PaymentRequest

enum class OrderStatus(
    val displayName: String
) {
    ORDERED("Ordered"),
    PREPARING("Preparing"),
    READY("Ready"),
    DELIVERED("Delivered")
}

data class CustomerOrderLine(
    val id: Int,
    val name: String,
    val quantity: Int,
    val remarks: String? = null,
    val drinkOption: String? = null
)

data class CustomerOrder(
    val id: Int,
    val pickupNumber: String,
    val placedAtMillis: Long,
    val status: OrderStatus,
    val items: List<CustomerOrderLine>,
    val totalInSen: Long,
    val storeName: String,
    val canteenName: String,
    val estimatedWaitMinutes: Int? = null
)

data class OrdersUiState(
    val orders: List<CustomerOrder> = emptyList()
) {
    val activeOrders: List<CustomerOrder>
        get() {
            val estimatesByOrderId = orders
                .filter { order ->
                    order.status == OrderStatus.ORDERED ||
                            order.status == OrderStatus.PREPARING
                }
                .groupBy { order ->
                    order.storeName to order.canteenName
                }
                .values
                .flatMap { storeQueue ->
                    storeQueue
                        .sortedWith(
                            compareBy<CustomerOrder> {
                                it.placedAtMillis
                            }.thenBy {
                                it.id
                            }
                        )
                        .mapIndexed { ordersAhead, order ->
                            val preparationMinutes =
                                order.items.sumOf { item ->
                                    item.quantity
                                } * 3

                            order.id to (
                                    preparationMinutes + ordersAhead
                                    )
                        }
                }
                .toMap()

            return orders
                .filter { order ->
                    order.status != OrderStatus.DELIVERED
                }
                .map { order ->
                    order.copy(
                        estimatedWaitMinutes =
                            estimatesByOrderId[order.id]
                    )
                }
                .sortedWith(
                    compareByDescending<CustomerOrder> {
                        it.status == OrderStatus.READY
                    }.thenBy {
                        it.placedAtMillis
                    }.thenBy {
                        it.id
                    }
                )
        }
}

class OrdersViewModel(
    private val orderRepositoryImpl: OrderRepository,
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrdersUiState())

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
                Log.e("OrdersViewModel", "Failed to load orders", e)
            }
        }
    }
}

