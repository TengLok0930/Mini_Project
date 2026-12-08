package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.menuMaintenance.addMenuItem

import android.content.ContentResolver
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.UploadedImage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.ItemImageStorage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.ItemRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.NewItem
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item.itemImageBaseName
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.menu.MenuRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.menuMaintenance.AdminMenuStoreOption

private const val MIN_PRICE_IN_SEN = 1
private const val MAX_PRICE_IN_SEN = 10_000
const val MAX_ITEM_NAME_LENGTH = 40
const val MAX_ITEM_CATEGORY_LENGTH = 15

enum class MenuItemType(
    val displayName: String,
    val dbValue: String
) {
    FOOD("Food", "FOOD"),
    BEVERAGE("Beverage", "BEVERAGE")
}

data class PublishedItem(
    val storeId: Int,
    val name: String
)

data class AdminAddItemUiState(
    val name: String = "",
    val store: AdminMenuStoreOption? = null,
    val category: String = "",
    val itemType: MenuItemType? = null,
    val price: String = "",
    val imageUri: String? = null,

    val nameError: String? = null,
    val categoryError: String? = null,
    val itemTypeError: String? = null,
    val priceError: String? = null,
    val imageError: String? = null,
    val loadError: String? = null,
    val submitError: String? = null,

    val isLoadingStore: Boolean = true,
    val isReadingImage: Boolean = false,
    val isSaving: Boolean = false,
    val published: PublishedItem? = null
)

class AdminAddItemViewModel(
    private val storeId: Int,
    private val storeRepository: StoreRepository,
    private val canteenRepository: CanteenRepository,
    private val menuRepository: MenuRepository,
    private val itemRepository: ItemRepository,
    private val imageStorage: ItemImageStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminAddItemUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadStore()
    }

    fun loadStore() {
        _uiState.update { it.copy(isLoadingStore = true, loadError = null) }

        viewModelScope.launch {
            try {
                val store = storeRepository.getById(storeId)
                    ?: error("Store not found.")
                val canteen = canteenRepository.getById(store.canteenId)

                _uiState.update {
                    it.copy(
                        isLoadingStore = false,
                        store = AdminMenuStoreOption(
                            id = store.storeId,
                            canteenId = store.canteenId,
                            name = store.storeName,
                            canteenName = canteen?.canteenName.orEmpty()
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingStore = false,
                        loadError = "Unable to load the store. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    private fun isLocked(): Boolean {
        val s = _uiState.value
        return s.isSaving || s.published != null
    }

    fun onAction(action: AdminAddItemAction) {
        if (isLocked()) return

        when (action) {
            is AdminAddItemAction.NameChanged -> {
                _uiState.update {
                    it.copy(
                        name = action.value.take(MAX_ITEM_NAME_LENGTH),
                        nameError = null
                    )
                }
            }

            is AdminAddItemAction.CategoryChanged -> {
                _uiState.update {
                    it.copy(
                        category = action.value.take(MAX_ITEM_CATEGORY_LENGTH),
                        categoryError = null
                    )
                }
            }

            is AdminAddItemAction.ItemTypeSelected -> {
                _uiState.update {
                    it.copy(itemType = action.itemType, itemTypeError = null)
                }
            }

            is AdminAddItemAction.PriceChanged -> {
                val value = action.value
                val acceptable = value.length <= 6 &&
                        TYPING_PATTERN.matches(value) &&
                        withinMaxPrice(value)

                if (acceptable) {
                    _uiState.update { it.copy(price = value, priceError = null) }
                }
            }

            AdminAddItemAction.RemoveImageClicked -> {
                if (!_uiState.value.isReadingImage) {
                    _uiState.update { it.copy(imageUri = null, imageError = null) }
                }
            }

            is AdminAddItemAction.ImageFailed -> {
                _uiState.update { it.copy(imageError = action.message) }
            }

            // Handled by AdminAddItemRoute.
            AdminAddItemAction.RetryStoresClicked,
            AdminAddItemAction.PublishClicked,
            AdminAddItemAction.PickImageClicked,
            AdminAddItemAction.BackClicked -> Unit
        }
    }

    fun readCroppedImage(uri: Uri, contentResolver: ContentResolver) {
        if (isLocked() || _uiState.value.isReadingImage) return

        _uiState.update { it.copy(isReadingImage = true, imageError = null) }

        viewModelScope.launch {
            try {
                val dimensions = withContext(Dispatchers.IO) {
                    val options = BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                    }
                    val stream = contentResolver.openInputStream(uri)
                        ?: error("Cannot open image.")
                    stream.use { BitmapFactory.decodeStream(it, null, options) }
                    options.outWidth to options.outHeight
                }

                val (width, height) = dimensions
                val error = when {
                    width <= 0 || height <= 0 -> "Unable to read this image."
                    width != height -> "Please crop the image to a square."
                    width > 400 || height > 400 ->
                        "The image must not exceed 400 × 400 pixels."
                    else -> null
                }

                _uiState.update {
                    it.copy(
                        imageUri = if (error == null) uri.toString() else it.imageUri,
                        imageError = error
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        imageError = "Unable to read the cropped image. " +
                                "Please choose another image."
                    )
                }
            } finally {
                _uiState.update { it.copy(isReadingImage = false) }
            }
        }
    }

    private class ValidForm(
        val store: AdminMenuStoreOption,
        val name: String,
        val category: String,
        val type: MenuItemType,
        val priceInSen: Int,
        val imageUri: String
    )

    private fun validate(): ValidForm? {
        val state = _uiState.value
        if (state.isReadingImage) return null

        val store = state.store
        if (store == null) {
            _uiState.update {
                it.copy(submitError = "The store is still loading. Please wait.")
            }
            return null
        }

        val name = state.name.trim()
        val category = state.category.trim()
        val price = state.price.trim()

        val itemType = state.itemType
        val imageUri = state.imageUri
        val priceInSen = parsePriceInSen(price)

        val nameError = when {
            name.isBlank() -> "Please enter an item name."
            name.length > MAX_ITEM_NAME_LENGTH ->
                "Item name must not exceed $MAX_ITEM_NAME_LENGTH characters."
            else -> null
        }
        val categoryError = when {
            category.isBlank() -> "Please enter a category."
            category.length > MAX_ITEM_CATEGORY_LENGTH ->
                "Category must not exceed $MAX_ITEM_CATEGORY_LENGTH characters."
            else -> null
        }
        val itemTypeError =
            if (itemType == null) "Please select an item type." else null
        val priceError = when {
            price.isBlank() -> "Please enter a price."
            priceInSen == null ->
                "Enter a price from RM 0.01 to RM 100.00 " +
                        "with up to 2 decimal places."
            else -> null
        }
        val imageError = when {
            imageUri.isNullOrBlank() -> "Please attach an item image."
            state.imageError != null -> state.imageError
            else -> null
        }

        _uiState.update {
            it.copy(
                name = name,
                category = category,
                price = price,
                nameError = nameError,
                categoryError = categoryError,
                itemTypeError = itemTypeError,
                priceError = priceError,
                imageError = imageError,
                submitError = null
            )
        }

        if (listOf(
                nameError, categoryError, itemTypeError, priceError, imageError
            ).any { it != null }
        ) return null

        return ValidForm(
            store = store,
            name = name,
            category = category,
            type = itemType ?: return null,
            priceInSen = priceInSen ?: return null,
            imageUri = imageUri?.takeIf { it.isNotBlank() } ?: return null
        )
    }

    fun onPublishClicked(contentResolver: ContentResolver) {
        if (isLocked()) return
        val form = validate() ?: return

        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            var uploaded: UploadedImage? = null

            try {
                val bytes = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(Uri.parse(form.imageUri))
                        ?.use { it.readBytes() }
                        ?: error("Cannot open image.")
                }

                uploaded = imageStorage.upload(
                    bytes = bytes,
                    baseName = itemImageBaseName(
                        canteenName = form.store.canteenName,
                        storeName = form.store.name,
                        itemTypeLabel = form.type.displayName
                    )
                )

                val menu = menuRepository.getOrCreateForStore(form.store.id)

                itemRepository.insert(
                    NewItem(
                        menuId = menu.menuId,
                        canteenId = form.store.canteenId,
                        itemName = form.name,
                        itemType = form.type.dbValue,
                        itemCategory = form.category,
                        stock = 0,
                        unitPrice = form.priceInSen / 100.0,
                        image = uploaded.publicUrl
                    )
                )

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        published = PublishedItem(form.store.id, form.name)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uploaded?.let { runCatching { imageStorage.delete(it.path) } }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        submitError = "Unable to publish the item: " +
                                "${e::class.simpleName}: ${e.message}"
                    )
                }
            }
        }
    }

    fun onPublishedHandled() {
        _uiState.update { it.copy(published = null) }
    }

    private fun parsePriceInSen(value: String): Int? {
        if (!PRICE_PATTERN.matches(value)) return null

        return try {
            val sen = BigDecimal(value)
                .movePointRight(2)
                .setScale(0, RoundingMode.UNNECESSARY)
                .intValueExact()

            sen.takeIf { it in MIN_PRICE_IN_SEN..MAX_PRICE_IN_SEN }
        } catch (e: ArithmeticException) {
            null
        } catch (e: NumberFormatException) {
            null
        }
    }

    private fun withinMaxPrice(value: String): Boolean {
        if (value.isEmpty()) return true
        val sen = runCatching { BigDecimal(value).movePointRight(2) }
            .getOrNull() ?: return value == "."
        return sen.compareTo(BigDecimal.valueOf(MAX_PRICE_IN_SEN.toLong())) <= 0
    }

    private companion object {
        val PRICE_PATTERN = Regex("""\d{1,3}(\.\d{1,2})?""")
        val TYPING_PATTERN = Regex("""[0-9]*(\.[0-9]{0,2})?""")
    }
}