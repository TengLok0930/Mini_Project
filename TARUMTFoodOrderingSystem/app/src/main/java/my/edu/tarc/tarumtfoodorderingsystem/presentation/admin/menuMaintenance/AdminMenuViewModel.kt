package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.menuMaintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.ItemImageStorage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.ItemRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.itemStoragePathFromPublicUrl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.menu.MenuRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreRepository
import kotlin.math.roundToInt

data class AdminMenuStoreOption(
    val id: Int,
    val canteenId: Int,
    val name: String,
    val canteenName: String
) {
    val displayName: String
        get() = "$canteenName · $name"
}

data class AdminMenuItem(
    val id: Int,
    val storeId: Int,
    val name: String,
    val category: String,
    val priceInSen: Int,
    val imageUrl: String? = null
)

data class AdminMenuUiState(
    val stores: List<AdminMenuStoreOption> = emptyList(),
    val menuItems: List<AdminMenuItem> = emptyList(),
    val selectedStoreId: Int? = null,
    val pendingRemoval: AdminMenuItem? = null,
    val isLoadingStores: Boolean = true,
    val isLoadingItems: Boolean = false,
    val isRemoving: Boolean = false,
    val errorMessage: String? = null
) {
    val selectedStore: AdminMenuStoreOption?
        get() = stores.firstOrNull { it.id == selectedStoreId }

    val publishedItems: List<AdminMenuItem>
        get() = if (selectedStore == null) emptyList()
        else menuItems.filter { it.storeId == selectedStoreId }

    val groupedPublishedItems: Map<String, List<AdminMenuItem>>
        get() = publishedItems.groupBy { item ->
            item.category.trim().ifBlank { "Uncategorized" }
        }
}

class AdminMenuViewModel(
    private val storeRepository: StoreRepository,
    private val canteenRepository: CanteenRepository,
    private val menuRepository: MenuRepository,
    private val itemRepository: ItemRepository,
    private val imageStorage: ItemImageStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminMenuUiState())
    val uiState = _uiState.asStateFlow()


    // menuId -> storeId, filled by loadStores().
    private var storeIdByMenuId: Map<Int, Int> = emptyMap()
    private var itemsJob: Job? = null

    init {
        loadStores()
    }

    fun loadStores() {
        _uiState.update { it.copy(isLoadingStores = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val (stores, canteens, menus) = coroutineScope {
                    val s = async { storeRepository.getAll() }
                    val c = async { canteenRepository.getAll() }
                    val m = async { menuRepository.getAll() }
                    Triple(s.await(), c.await(), m.await())
                }

                val canteenNames = canteens.associate { it.canteenId to it.canteenName }
                storeIdByMenuId = menus.associate { it.menuId to it.storeId }

                val options = stores
                    .map {
                        AdminMenuStoreOption(
                            id = it.storeId,
                            canteenId = it.canteenId,
                            name = it.storeName,
                            canteenName = canteenNames[it.canteenId].orEmpty()
                        )
                    }
                    .sortedWith(
                        compareBy<AdminMenuStoreOption, String>(
                            String.CASE_INSENSITIVE_ORDER
                        ) { it.canteenName }
                            .thenBy(String.CASE_INSENSITIVE_ORDER) { it. name }
                    )

                val keepSelected = _uiState.value.selectedStoreId
                    ?.takeIf { id -> options.any { it.id == id } }

                _uiState.update {
                    it.copy(
                        stores = options,
                        selectedStoreId = keepSelected,
                        isLoadingStores = false
                    )
                }

                keepSelected?.let(::loadItems)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingStores = false,
                        errorMessage = "Unable to load stores. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    // Call again after a menu item is created.
    fun reloadSelectedStore() {
        _uiState.value.selectedStoreId?.let(::loadItems)
    }

    private fun loadItems(storeId: Int) {
        itemsJob?.cancel()
        _uiState.update { it.copy(isLoadingItems = true, errorMessage = null) }

        itemsJob = viewModelScope.launch {
            try {
                val menus = menuRepository.getAll()
                storeIdByMenuId = menus.associate { it.menuId to it.storeId }

                val menuIds = menus
                    .filter { it.storeId == storeId }
                    .map { it.menuId }

                val items = if (menuIds.isEmpty()) {
                    emptyList()
                } else {
                    itemRepository.getByMenuIds(menuIds).map {
                        AdminMenuItem(
                            id = it.itemId,
                            storeId = storeIdByMenuId[it.menuId] ?: storeId,
                            name = it.itemName,
                            category = it.itemCategory,
                            priceInSen = (it.unitPrice * 100).roundToInt(),
                            imageUrl = it.image
                        )
                    }
                }

                _uiState.update { state ->
                    if (state.selectedStoreId != storeId) state
                    else state.copy(menuItems = items, isLoadingItems = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingItems = false,
                        errorMessage = "Unable to load menu items. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    fun onAction(action: AdminMenuAction) {
        when (action) {
            is AdminMenuAction.StoreSelected -> selectStore(action.storeId)

            is AdminMenuAction.RemoveMenuItemClicked -> requestRemoval(action.menuItemId)

            AdminMenuAction.ConfirmRemoveClicked -> removeSelectedItem()

            AdminMenuAction.DismissRemoveClicked -> {
                if (!_uiState.value.isRemoving) {
                    _uiState.update { it.copy(pendingRemoval = null) }
                }
            }

            AdminMenuAction.RetryClicked -> {
                if (_uiState.value.selectedStoreId == null) loadStores()
                else reloadSelectedStore()
            }

            // Handled by AdminMenuRoute.
            AdminMenuAction.BackClicked,
            AdminMenuAction.CreateMenuItemClicked -> Unit
        }
    }

    private fun selectStore(storeId: Int) {
        val state = _uiState.value
        if (state.stores.none { it.id == storeId } || state.isRemoving) return

        _uiState.update {
            it.copy(
                selectedStoreId = storeId,
                menuItems = emptyList(),
                pendingRemoval = null
            )
        }
        loadItems(storeId)
    }

    private fun requestRemoval(menuItemId: Int) {
        _uiState.update { state ->
            state.copy(
                pendingRemoval = state.publishedItems.firstOrNull { it.id == menuItemId }
            )
        }
    }

    private fun removeSelectedItem() {
        val state = _uiState.value
        val item = state.pendingRemoval ?: return
        if (state.isRemoving) return

        if (item.storeId != state.selectedStoreId) {
            _uiState.update { it.copy(pendingRemoval = null) }
            return
        }

        _uiState.update { it.copy(isRemoving = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                itemRepository.delete(item.id)
                itemStoragePathFromPublicUrl(item.imageUrl)
                    ?.let { path -> runCatching { imageStorage.delete(path) } }

                _uiState.update { s ->
                    s.copy(
                        menuItems = s.menuItems.filterNot { it.id == item.id },
                        pendingRemoval = null,
                        isRemoving = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        pendingRemoval = null,
                        isRemoving = false,
                        errorMessage = "Unable to remove \"${item.name}\": " +
                                "${e::class.simpleName}: ${e.message}"
                    )
                }
            }
        }
    }
}