package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.ItemRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.menu.MenuRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreRepository

data class StoreCanteenOption(
    val id: Int,
    val name: String
)

data class AdminStoreItem(
    val id: Int,
    val canteenId: Int,
    val name: String,
    val foodCount: Int = 0,
    val beverageCount: Int = 0,
    val imageUri: String? = null
)

data class AdminStoreUiState(
    val canteens: List<StoreCanteenOption> = emptyList(),
    val stores: List<AdminStoreItem> = emptyList(),
    val selectedCanteenId: Int? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
) {
    val selectedCanteen: StoreCanteenOption?
        get() = canteens.firstOrNull { it.id == selectedCanteenId }

    val visibleStores: List<AdminStoreItem>
        get() = if (selectedCanteen == null) {
            emptyList()
        } else {
            stores.filter { it.canteenId == selectedCanteenId }
        }
}

class AdminStoreViewModel(
    private val canteenRepository: CanteenRepository,
    private val storeRepository: StoreRepository,
    private val menuRepository: MenuRepository,
    private val itemRepository: ItemRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminStoreUiState(isLoading = true))
    val uiState = _uiState.asStateFlow()

    init {
        loadAll()
    }

    fun loadAll() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val canteens: List<StoreCanteenOption>
                val stores: List<AdminStoreItem>

                coroutineScope {
                    val canteenJob = async { canteenRepository.getAll() }
                    val storeJob = async { storeRepository.getAll() }
                    val menuJob = async { menuRepository.getAll() }
                    val itemJob = async { itemRepository.getAll() }

                    val storeIdByMenuId = menuJob.await()
                        .associate { it.menuId to it.storeId }

                    val itemsByStore = itemJob.await()
                        .groupBy { storeIdByMenuId[it.menuId] }

                    canteens = canteenJob.await().map {
                        StoreCanteenOption(it.canteenId, it.canteenName)
                    }

                    stores = storeJob.await().map { store ->
                        val storeItems = itemsByStore[store.storeId].orEmpty()

                        AdminStoreItem(
                            id = store.storeId,
                            canteenId = store.canteenId,
                            name = store.storeName,
                            foodCount = storeItems.count {
                                it.itemType.equals("FOOD", ignoreCase = true)
                            },
                            beverageCount = storeItems.count {
                                it.itemType.equals("BEVERAGE", ignoreCase = true)
                            },
                            imageUri = store.image
                        )
                    }
                }

                _uiState.update { state ->
                    state.copy(
                        canteens = canteens,
                        stores = stores,
                        isLoading = false,
                        selectedCanteenId = state.selectedCanteenId
                            ?.takeIf { id -> canteens.any { it.id == id } }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Unable to load stores. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    fun onAction(action: AdminStoreAction) {
        when (action) {
            is AdminStoreAction.CanteenSelected -> selectCanteen(action.canteenId)
            AdminStoreAction.RetryClicked -> loadAll()

            // Navigation is handled by AdminStoreRoute.
            AdminStoreAction.BackClicked,
            AdminStoreAction.CreateStoreClicked,
            is AdminStoreAction.EditStoreClicked -> Unit
        }
    }

    private fun selectCanteen(canteenId: Int) {
        _uiState.update { state ->
            if (state.canteens.none { it.id == canteenId }) {
                state
            } else {
                state.copy(selectedCanteenId = canteenId)
            }
        }
    }
}