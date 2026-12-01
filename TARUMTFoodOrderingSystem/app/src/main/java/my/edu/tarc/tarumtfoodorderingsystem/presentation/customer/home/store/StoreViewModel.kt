package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.store

import androidx.annotation.DrawableRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.canteen.CustomerCanteenItem


data class CustomerStoreItem(
    val id: Int,
    val canteenId: Int,
    val name: String,
    val foodCount: Int,
    val beverageCount: Int,
    val imageUrl: String? = null,
    @DrawableRes val imageRes: Int? = null,
    val isAvailable: Boolean = true
)

data class StoreUiState(
    val canteen: CustomerCanteenItem? = null,
    val stores: List<CustomerStoreItem> = emptyList()
) {
    val availableStores: List<CustomerStoreItem>
        get() {
            val selectedCanteen = canteen ?: return emptyList()

            return stores.filter {
                it.canteenId == selectedCanteen.id &&
                        it.isAvailable
            }
        }
}

class StoreViewModel(
    private val canteenId: Int,
    private val canteenRepository: CanteenRepository,
    private val storeRepository: StoreRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        StoreUiState()
    )

    val uiState = _uiState.asStateFlow()

    init{
        loadStores()
    }

    private fun loadStores(){
        viewModelScope.launch{
            try {
                val canteen = canteenRepository.getById(canteenId)

                var canteenItem: CustomerCanteenItem? = null
                if (canteen != null) {
                    canteenItem = CustomerCanteenItem(
                        id = canteen.canteenId,
                        name = canteen.canteenName,
                        imageUrl = canteen.image
                    )
                }

                val storeList = storeRepository.getAll()

                val itemList = mutableListOf<CustomerStoreItem>()
                for (store in storeList) {
                    if (store.canteenId == canteenId) {
                        itemList.add(
                            CustomerStoreItem(
                                id = store.storeId,
                                canteenId = store.canteenId,
                                name = store.storeName,
                                foodCount = 0,
                                beverageCount = 0,
                                imageUrl = store.image,
                                isAvailable = store.isAvailable
                            )
                        )
                    }
                }

                _uiState.value = StoreUiState(
                    canteen = canteenItem,
                    stores = itemList
                )
            } catch (e: Exception) {
                _uiState.value = StoreUiState()
            }
        }
    }
}

