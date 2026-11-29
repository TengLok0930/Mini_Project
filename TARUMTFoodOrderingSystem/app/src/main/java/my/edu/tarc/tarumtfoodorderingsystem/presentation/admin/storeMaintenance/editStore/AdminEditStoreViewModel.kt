package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance.editStore

import android.content.ContentResolver
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.UploadedImage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.canteenImageBaseName
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreImageStorage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.storeImageBaseName
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.worker.WorkerRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance.AdminStoreItem
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance.StoreCanteenOption

enum class EditStoreResult { UPDATED, DELETED }

data class AdminEditStoreUiState(
    val storeId: Int? = null,
    val originalName: String = "",
    val canteenName: String = "",
    val name: String = "",
    val imageUri: String? = null,
    val nameError: String? = null,
    val imageError: String? = null,
    val submitError: String? = null,
    val isReadingImage: Boolean = false,
    val isSaving: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val result: EditStoreResult? = null
)

class AdminEditStoreViewModel(
    store: AdminStoreItem?,
    canteen: StoreCanteenOption?,
    private val workerRepository: WorkerRepository,
    private val imageStorage: StoreImageStorage
) : ViewModel() {

    private val originalImageUrl: String? = store?.imageUri

    private val _uiState = MutableStateFlow(
        AdminEditStoreUiState(
            storeId = store?.id?.takeIf {
                canteen != null && store.canteenId == canteen.id
            },
            originalName = store?.name.orEmpty(),
            canteenName = canteen?.name.orEmpty(),
            name = store?.name.orEmpty(),
            imageUri = store?.imageUri
        )
    )
    val uiState = _uiState.asStateFlow()

    private fun isLocked(): Boolean {
        val s = _uiState.value
        return s.isSaving || s.result != null
    }

    fun onAction(action: AdminEditStoreAction) {
        if (isLocked()) return

        when (action) {
            AdminEditStoreAction.DeleteClicked -> {
                val state = _uiState.value
                if (state.storeId != null && !state.isReadingImage) {
                    _uiState.update { it.copy(showDeleteDialog = true) }
                }
            }

            AdminEditStoreAction.DismissDeleteClicked -> {
                _uiState.update { it.copy(showDeleteDialog = false) }
            }

            AdminEditStoreAction.ConfirmDeleteClicked -> deleteStore()

            is AdminEditStoreAction.NameChanged -> {
                _uiState.update {
                    it.copy(name = action.value, nameError = null)
                }
            }

            AdminEditStoreAction.RemoveImageClicked -> {
                if (!_uiState.value.isReadingImage) {
                    _uiState.update {
                        it.copy(imageUri = null, imageError = null)
                    }
                }
            }

            is AdminEditStoreAction.ImageFailed -> {
                _uiState.update { it.copy(imageError = action.message) }
            }

            // Handled by AdminEditStoreRoute.
            AdminEditStoreAction.UpdateClicked,
            AdminEditStoreAction.BackClicked,
            AdminEditStoreAction.PickImageClicked -> Unit
        }
    }

    fun readCroppedImage(uri: Uri, contentResolver: ContentResolver) {
        val state = _uiState.value
        if (state.storeId == null || state.isReadingImage || isLocked()) return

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
                    width > 100 || height > 100 ->
                        "The image must not exceed 100 × 100 pixels."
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

    fun onUpdateClicked(contentResolver: ContentResolver) {
        val state = _uiState.value
        val storeId = state.storeId ?: return
        if (isLocked() || state.isReadingImage) return

        val name = state.name.trim()
        val imageUri = state.imageUri
        val canteenName = state.canteenName

        val nameError = when {
            name.isBlank() -> "Please enter a store name."
            name.length > 100 -> "Store name must not exceed 100 characters."
            else -> null
        }
        val imageError = when {
            imageUri.isNullOrBlank() -> "Please attach a store image."
            state.imageError != null -> state.imageError
            else -> null
        }

        _uiState.update {
            it.copy(
                name = name,
                nameError = nameError,
                imageError = imageError,
                submitError = null
            )
        }
        if (nameError != null || imageError != null || imageUri == null) return

        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            var uploaded: UploadedImage? = null

            try {
                val isNewImage = !imageUri.startsWith("http")

                val imageUrl = if (isNewImage) {
                    val bytes = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(Uri.parse(imageUri))
                            ?.use { it.readBytes() }
                            ?: error("Cannot open image.")
                    }
                    uploaded = imageStorage.upload(
                        bytes = bytes,
                        baseName = storeImageBaseName(canteenName, name)
                    )
                    uploaded!!.publicUrl
                } else {
                    imageUri
                }

                workerRepository.updateStoreWithWorker(
                    storeId = storeId,
                    storeName = name,
                    image = imageUrl,
                    workerName = "$name · $canteenName",
                    emailBase = canteenImageBaseName(canteenName) +
                            canteenImageBaseName(name)
                )

                // Replace, don't accumulate: remove the previous file.
                if (isNewImage) {
                    val oldPath = originalImageUrl?.let(::storagePathFromPublicUrl)
                    if (oldPath != null && oldPath != uploaded?.path) {
                        runCatching { imageStorage.delete(oldPath) }
                    }
                }

                _uiState.update {
                    it.copy(isSaving = false, result = EditStoreResult.UPDATED)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uploaded?.let { runCatching { imageStorage.delete(it.path) } }
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        submitError = "Unable to update the store: " +
                                "${e::class.simpleName}: ${e.message}"
                    )
                }
            }
        }
    }

    private fun deleteStore() {
        val storeId = _uiState.value.storeId ?: return

        _uiState.update {
            it.copy(showDeleteDialog = false, isSaving = true, submitError = null)
        }

        viewModelScope.launch {
            try {
                workerRepository.deleteStoreWithWorker(storeId)

                originalImageUrl
                    ?.let(::storagePathFromPublicUrl)
                    ?.let { path -> runCatching { imageStorage.delete(path) } }

                _uiState.update {
                    it.copy(isSaving = false, result = EditStoreResult.DELETED)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        submitError = "Unable to delete the store: " +
                                "${e::class.simpleName}: ${e.message}"
                    )
                }
            }
        }
    }

    fun onResultHandled() {
        _uiState.update { it.copy(result = null) }
    }

    private fun storagePathFromPublicUrl(url: String): String? =
        url.substringAfter("/store-images/", "")
            .substringBefore('?')
            .takeIf { it.isNotBlank() }
}