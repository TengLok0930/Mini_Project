package my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.orders.pendingOrders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.local.UserPreferencesRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order.OrderRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order.PendingOrder
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders.OrderStatus
import java.time.OffsetDateTime
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToLong

data class WorkerOrderLine(
    val id: Int,
    val name: String,
    val quantity: Int,
    val remarks: String = "",
    val drinkOption: String? = null
)

data class WorkerOrder(
    val id: Int,
    val storeId: Int,
    val pickupNumber: Int,
    val createdAtMillis: Long,
    val items: List<WorkerOrderLine>,
    val totalInSen: Long,
    val status: OrderStatus = OrderStatus.ORDERED,
    val isCancelled: Boolean = false,
    val collectedAtMillis: Long? = null
) {
    val formattedPickupNumber: String
        get() = pickupNumber
            .toString()
            .padStart(3, '0')
}

data class WorkerPendingOrderUiState(
    val storeId: Int = 0,
    val storeName: String = "",
    val canteenName: String = "",
    val orders: List<WorkerOrder> = emptyList(),
    val acceptingOrders: Boolean = true,
    val expandedOrderId: Int? = null,
    val managingOrderId: Int? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val storeSubtitle: String
        get() = listOf(
            storeName,
            canteenName
        )
            .filter { it.isNotBlank() }
            .joinToString(" · ")

    val pendingOrders: List<WorkerOrder>
        get() = orders
            .filter { order ->
                order.storeId == storeId &&
                        !order.isCancelled &&
                        order.status == OrderStatus.ORDERED
            }
            .sortedWith(
                compareBy<WorkerOrder> {
                    it.createdAtMillis
                }.thenBy {
                    it.id
                }
            )

    val managingOrder: WorkerOrder?
        get() = pendingOrders.firstOrNull {
            it.id == managingOrderId
        }
}

class WorkerPendingOrderViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val storeRepository: StoreRepository,
    private val canteenRepository: CanteenRepository,
    private val orderRepository: OrderRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkerPendingOrderUiState())
    val uiState = _uiState.asStateFlow()

    private var workerId = 0
    private val processing = mutableSetOf<Int>()

    init {
        viewModelScope.launch {
            loadStore()
            while (isActive) {
                refreshOrders()
                delay(15_000L)
            }
        }
    }

    fun onAction(action: WorkerPendingOrderAction) {
        when (action) {
            is WorkerPendingOrderAction.AcceptingOrdersChanged ->
                setAccepting(action.accepting)

            is WorkerPendingOrderAction.OrderClicked ->
                toggleExpandedOrder(action.orderId)

            is WorkerPendingOrderAction.ManageOrderClicked ->
                openOrderDialog(action.orderId)

            is WorkerPendingOrderAction.AcceptOrderClicked ->
                acceptOrder(action.orderId)

            is WorkerPendingOrderAction.CancelOrderClicked ->
                cancelOrder(action.orderId)

            WorkerPendingOrderAction.DismissOrderDialogClicked ->
                _uiState.update { it.copy(managingOrderId = null) }

            WorkerPendingOrderAction.ProfileClicked,
            WorkerPendingOrderAction.CompletedOrdersClicked,
            WorkerPendingOrderAction.ItemsClicked,
            WorkerPendingOrderAction.ActiveOrdersClicked,
            WorkerPendingOrderAction.PickupsClicked -> {
                // Navigation is handled by the Route.
            }
        }
    }

    private fun toggleExpandedOrder(orderId: Int) {
        _uiState.update { state ->
            if (state.pendingOrders.none { it.id == orderId }) {
                return@update state
            }
            state.copy(
                expandedOrderId = if (state.expandedOrderId == orderId) null else orderId
            )
        }
    }

    private fun openOrderDialog(orderId: Int) {
        _uiState.update { state ->
            if (state.pendingOrders.any { it.id == orderId }) {
                state.copy(managingOrderId = orderId)
            } else {
                state
            }
        }
    }

    fun markOrderReady(orderId: Int): Boolean {
        val state = _uiState.value

        val canMarkReady = state.orders.any {
            it.id == orderId &&
                    it.storeId == state.storeId &&
                    !it.isCancelled &&
                    it.status == OrderStatus.PREPARING
        }
        if (!canMarkReady) return false

        _uiState.update { current ->
            current.copy(
                orders = current.orders.map {
                    if (it.id == orderId) it.copy(status = OrderStatus.READY) else it
                },
                expandedOrderId = null,
                managingOrderId = null
            )
        }
        return true
    }

    fun confirmOrderCollection(orderId: Int): Boolean {
        val state = _uiState.value

        val canCollect = state.orders.any {
            it.id == orderId &&
                    it.storeId == state.storeId &&
                    !it.isCancelled &&
                    it.status == OrderStatus.READY
        }
        if (!canCollect) return false

        val collectedAtMillis = System.currentTimeMillis()

        _uiState.update { current ->
            current.copy(
                orders = current.orders.map {
                    if (it.id == orderId) {
                        it.copy(
                            status = OrderStatus.DELIVERED,
                            collectedAtMillis = collectedAtMillis
                        )
                    } else {
                        it
                    }
                },
                expandedOrderId = null,
                managingOrderId = null
            )
        }
        return true
    }

    private suspend fun loadStore() {
        try {
            workerId = userPreferencesRepository.userId.first() ?: 0
            val store = if (workerId > 0) storeRepository.getByOwner(workerId) else null

            if (store == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "No store is linked to this account."
                    )
                }
                return
            }

            val canteenName = canteenRepository.getAll()
                .firstOrNull { it.canteenId == store.canteenId }
                ?.canteenName.orEmpty()

            _uiState.update {
                it.copy(
                    storeId = store.storeId,
                    storeName = store.storeName,
                    canteenName = canteenName,
                    acceptingOrders = store.isAvailable
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update {
                it.copy(isLoading = false, errorMessage = "Unable to load your store.")
            }
        }
    }

    private suspend fun refreshOrders() {
        val storeId = _uiState.value.storeId
        if (storeId <= 0) return

        try {
            val fetched = orderRepository.getPendingByStore(storeId)
                .map { it.toWorkerOrder(storeId) }

            _uiState.update { state ->
                val inProgress = state.orders.filter {
                    it.status != OrderStatus.ORDERED
                }
                val knownIds = inProgress.map { it.id }.toSet()
                state.copy(
                    orders = inProgress + fetched.filter { it.id !in knownIds },
                    isLoading = false,
                    errorMessage = null
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Unable to load orders. Retrying…"
                )
            }
        }
    }

    private fun setAccepting(accepting: Boolean) {
        val state = _uiState.value
        if (state.storeId <= 0) return
        val previous = state.acceptingOrders

        _uiState.update { it.copy(acceptingOrders = accepting) }

        viewModelScope.launch {
            try {
                storeRepository.updateAvailability(state.storeId, accepting)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        acceptingOrders = previous,
                        errorMessage = "Unable to update store availability."
                    )
                }
            }
        }
    }

    private fun acceptOrder(orderId: Int) {
        if (_uiState.value.pendingOrders.none { it.id == orderId }) return
        if (!processing.add(orderId)) return

        viewModelScope.launch {
            try {
                orderRepository.acceptOrder(workerId, orderId)
                _uiState.update { state ->
                    state.copy(
                        orders = state.orders.map {
                            if (it.id == orderId) it.copy(status = OrderStatus.PREPARING) else it
                        },
                        expandedOrderId = null,
                        managingOrderId = null,
                        errorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = "Unable to accept the order. Please try again.")
                }
            } finally {
                processing.remove(orderId)
            }
        }
    }

    private fun cancelOrder(orderId: Int) {
        if (_uiState.value.pendingOrders.none { it.id == orderId }) return
        if (!processing.add(orderId)) return

        viewModelScope.launch {
            try {
                orderRepository.rejectOrder(workerId, orderId)
                _uiState.update { state ->
                    state.copy(
                        orders = state.orders.filterNot { it.id == orderId },
                        expandedOrderId = null,
                        managingOrderId = null,
                        errorMessage = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = "Unable to cancel the order. Please try again.")
                }
            } finally {
                processing.remove(orderId)
            }
        }
    }
}

private fun PendingOrder.toWorkerOrder(storeId: Int) = WorkerOrder(
    id = orderId,
    storeId = storeId,
    pickupNumber = queueNo,
    createdAtMillis = orderTime
        ?.let { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() }
        ?: 0L,
    items = items.mapIndexed { index, line ->
        WorkerOrderLine(
            id = index + 1,
            name = line.itemName,
            quantity = line.quantity,
            remarks = line.remark.orEmpty()
        )
    },
    totalInSen = (totalAmount * 100).roundToLong()
)