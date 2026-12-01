package my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.items

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.local.UserPreferencesRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.ItemRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.items.editItem.WORKER_ITEM_MAX_PRICE_IN_SEN
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.items.editItem.WORKER_ITEM_MAX_STOCK
import my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.items.editItem.WORKER_ITEM_MIN_PRICE_IN_SEN
import kotlin.math.roundToLong

data class WorkerMenuItem(
    val id: Int,
    val storeId: Int,
    val name: String,
    val priceInSen: Long,
    val availableQuantity: Int,
    val soldQuantity: Int
) {
    val isLowStock: Boolean
        get() = availableQuantity < 70
}

data class WorkerItemUiState(
    val storeId: Int = 0,
    val storeName: String = "",
    val canteenName: String = "",
    val items: List<WorkerMenuItem> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val errorMessage: String? = null
) {
    val storeSubtitle: String
        get() = listOf(storeName, canteenName)
            .filter { it.isNotBlank() }
            .joinToString(" · ")

    val visibleItems: List<WorkerMenuItem>
        get() {
            val query = searchQuery.trim()
            return if (query.isEmpty()) {
                items
            } else {
                items.filter { it.name.contains(query, ignoreCase = true) }
            }
        }
}

class WorkerItemViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val storeRepository: StoreRepository,
    private val canteenRepository: CanteenRepository,
    private val itemRepository: ItemRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkerItemUiState())
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    fun onAction(action: WorkerItemAction) {
        when (action) {
            WorkerItemAction.RetryClicked -> load()

            WorkerItemAction.OrdersClicked,
            WorkerItemAction.CompletedOrdersClicked,
            WorkerItemAction.ProfileClicked,
            is WorkerItemAction.EditItemClicked -> Unit
            is WorkerItemAction.SearchChanged -> _uiState.update {it.copy(searchQuery = action.query) }
        }
    }

    private fun load() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val workerId = userPreferencesRepository.userId.first() ?: 0

                if (workerId <= 0) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Your session has expired. " +
                                    "Please log out and sign in again."
                        )
                    }
                    return@launch
                }

                val store = storeRepository.getByOwner(workerId)

                if (store == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "No store is linked to this account."
                        )
                    }
                    return@launch
                }

                val canteenName = canteenRepository.getAll()
                    .firstOrNull { it.canteenId == store.canteenId }
                    ?.canteenName
                    .orEmpty()

                val items = itemRepository.getStoreItemSummaries(store.storeId).map {
                    WorkerMenuItem(
                        id = it.itemId,
                        storeId = store.storeId,
                        name = it.itemName,
                        priceInSen = (it.unitPrice * 100).roundToLong(),
                        availableQuantity = it.stock,
                        soldQuantity = it.sold
                    )
                }

                _uiState.update {
                    it.copy(
                        storeId = store.storeId,
                        storeName = store.storeName,
                        canteenName = canteenName,
                        items = items,
                        isLoading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Unable to load items. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    fun findItem(itemId: Int): WorkerMenuItem? =
        _uiState.value.items.firstOrNull { it.id == itemId }

    suspend fun updateItem(
        itemId: Int,
        priceInSen: Long,
        availableQuantity: Int
    ): Boolean {
        if (priceInSen !in WORKER_ITEM_MIN_PRICE_IN_SEN..WORKER_ITEM_MAX_PRICE_IN_SEN ||
            availableQuantity !in 0..WORKER_ITEM_MAX_STOCK) return false

        val existing = findItem(itemId) ?: return false

        return try {
            itemRepository.updatePriceAndStock(
                id = itemId,
                price = priceInSen / 100.0,
                stock = availableQuantity
            )

            replaceItem(
                existing.copy(
                    priceInSen = priceInSen,
                    availableQuantity = availableQuantity
                )
            )
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    private fun replaceItem(updated: WorkerMenuItem) {
        _uiState.update { state ->
            state.copy(
                items = state.items.map { if (it.id == updated.id) updated else it }
            )
        }
    }
}