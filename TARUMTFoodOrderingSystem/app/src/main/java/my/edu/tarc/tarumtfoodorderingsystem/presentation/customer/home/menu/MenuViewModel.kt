package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.ItemRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.menu.MenuRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.cart.CartUiState

const val MAX_QUANTITY_PER_ITEM = 9

enum class CustomerItemType {
    FOOD,
    BEVERAGE
}

data class CustomerMenuItem(
    val id: Int,
    val storeId: Int,
    val name: String,
    val category: String,
    val priceInSen: Long,
    val quantitySold: Int,
    val quantityRemaining: Int,
    val quantityInCart: Int = 0,
    val imageUrl: String? = null,
    val imageRes: Int? = null,
    val itemType: CustomerItemType = CustomerItemType.FOOD
) {
    val availableQuantity: Int
        get() = (quantityRemaining - quantityInCart).coerceAtLeast(0)

    val isSoldOut: Boolean
        get() = quantityRemaining <= 0

    val isAvailable: Boolean
        get() = availableQuantity > 0
}

data class MenuUiState(
    val storeId: Int,
    val storeName: String,
    val canteenName: String,
    val items: List<CustomerMenuItem> = emptyList()
) {
    val storeSubtitle: String
        get() = listOf(
            storeName,
            canteenName
        )
            .filter { it.isNotBlank() }
            .joinToString(" · ")

    val storeItems: List<CustomerMenuItem>
        get() = items.filter {
            it.storeId == storeId
        }

    val topSellingItems: List<CustomerMenuItem>
        get() = storeItems
            .filter {
                it.quantitySold > 0
            }
            .sortedWith(
                compareByDescending<CustomerMenuItem> {
                    it.quantitySold
                }.thenBy {
                    it.id
                }
            )
            .take(3)

    val itemsByCategory: Map<String, List<CustomerMenuItem>>
        get() = storeItems.groupBy {
            it.category
        }
}

class MenuViewModel(
    private val storeId: Int,
    private val storeName: String,
    private val canteenName: String,
    private val menuRepository: MenuRepository,
    private val itemRepository: ItemRepository,
    private val cartState: StateFlow<CartUiState>
) : ViewModel() {

    private val menuState = MutableStateFlow(
        MenuUiState(
            storeId = storeId,
            storeName = storeName,
            canteenName = canteenName
        )
    )

    val uiState: StateFlow<MenuUiState> = combine(
        menuState,
        cartState
    ) { menu, cart ->
        val inCart = cart.items
            .groupBy { it.menuItemId }
            .mapValues { (_, lines) -> lines.sumOf { it.quantity } }

        menu.copy(
            items = menu.items.map {
                it.copy(quantityInCart = inCart[it.id] ?: 0)
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = menuState.value
    )

    init {
        loadMenu()
    }

    private fun loadMenu() {
        viewModelScope.launch {
            try {
                val menuList = menuRepository.getByStoreId(storeId)

                val menuIds = mutableListOf<Int>()
                for (menu in menuList){
                    menuIds.add(menu.menuId)
                }

                val itemList = itemRepository.getByMenuIds(menuIds)

                val sold = try {
                    itemRepository.getSoldByStore(storeId).associate { it.itemId to it.sold }
                } catch (e: Exception) {
                    emptyMap()
                }

                val menuItems = mutableListOf<CustomerMenuItem>()
                for (item in itemList) {
                    var type = CustomerItemType.FOOD
                    if (item.itemType.equals("Beverage", ignoreCase = true)) {
                        type = CustomerItemType.BEVERAGE
                    }

                    menuItems.add(
                        CustomerMenuItem(
                            id = item.itemId,
                            storeId = storeId,
                            name = item.itemName,
                            category = item.itemCategory,
                            priceInSen = Math.round(item.unitPrice * 100),
                            quantitySold = sold[item.itemId] ?: 0,
                            quantityRemaining = item.stock,
                            imageUrl = item.image,
                            itemType = type
                        )
                    )
                }

                menuState.value = MenuUiState(
                    storeId = storeId,
                    storeName = storeName,
                    canteenName = canteenName,
                    items = menuItems
                )
            } catch (e: Exception) {

            }
        }
    }
}

