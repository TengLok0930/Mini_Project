package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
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
    private val storeRepository: StoreRepository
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
                val canteens = canteenRepository.getAll().map {
                    StoreCanteenOption(it.canteenId, it.canteenName)
                }

                val stores = storeRepository.getAll().map {
                    AdminStoreItem(
                        id = it.storeId,
                        canteenId = it.canteenId,
                        name = it.storeName,
                        imageUri = it.image
                    )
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

    // Temporary: replaced by the Edit Store backend, which will upload the
    // image and handle failures itself.
    fun updateStore(storeId: Int, name: String, imageUri: String) {
        viewModelScope.launch {
            try {
                storeRepository.update(storeId, name, imageUri)
                loadAll()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = "Unable to update the store.")
                }
            }
        }
    }

    // Temporary: see updateStore.
    fun deleteStore(storeId: Int) {
        viewModelScope.launch {
            try {
                storeRepository.delete(storeId)
                loadAll()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = "Unable to delete the store.")
                }
            }
        }
    }
}