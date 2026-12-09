package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.canteenMaintenance.editCanteen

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
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenImageStorage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.UploadedImage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.canteenImageBaseName
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.storagePathFromPublicUrl
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.canteenMaintenance.AdminCanteenItem

data class AdminEditCanteenUiState(
    val canteenId: Int? = null,
    val originalName: String = "",
    val name: String = "",
    val imageUri: String? = null,
    val nameError: String? = null,
    val imageError: String? = null,
    val submitError: String? = null,
    val isReadingImage: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val isSaving: Boolean = false,
    val isUpdated: Boolean = false,
    val isDeleted: Boolean = false
)

class AdminEditCanteenViewModel(
    canteen: AdminCanteenItem?,
    private val repository: CanteenRepository,
    private val imageStorage: CanteenImageStorage
) : ViewModel() {

    // The image URL currently stored in the database (null if none).
    private val originalImageUrl: String? = canteen?.imageUri

    private val _uiState = MutableStateFlow(
        AdminEditCanteenUiState(
            canteenId = canteen?.id,
            originalName = canteen?.name.orEmpty(),
            name = canteen?.name.orEmpty(),
            imageUri = canteen?.imageUri
        )
    )

    val uiState = _uiState.asStateFlow()

    private fun isLocked(): Boolean {
        val s = _uiState.value
        return s.isSaving || s.isUpdated || s.isDeleted
    }

    fun onAction(action: AdminEditCanteenAction) {
        if (isLocked()) return

        when (action) {
            AdminEditCanteenAction.DeleteClicked -> {
                val state = _uiState.value

                if (state.canteenId != null && !state.isReadingImage) {
                    _uiState.update {
                        it.copy(showDeleteDialog = true, submitError = null)
                    }
                }
            }

            AdminEditCanteenAction.DismissDeleteClicked -> {
                _uiState.update { it.copy(showDeleteDialog = false) }
            }

            AdminEditCanteenAction.ConfirmDeleteClicked -> deleteCanteen()

            is AdminEditCanteenAction.NameChanged -> {
                _uiState.update {
                    it.copy(name = action.value, nameError = null)
                }
            }

            AdminEditCanteenAction.RemoveImageClicked -> {
                if (!_uiState.value.isReadingImage) {
                    _uiState.update {
                        it.copy(imageUri = null, imageError = null)
                    }
                }
            }

            is AdminEditCanteenAction.ImageFailed -> {
                _uiState.update { it.copy(imageError = action.message) }
            }

            // Handled by the Route.
            AdminEditCanteenAction.UpdateClicked,
            AdminEditCanteenAction.BackClicked,
            AdminEditCanteenAction.PickImageClicked -> Unit
        }
    }

    fun readCroppedImage(uri: Uri, contentResolver: ContentResolver) {
        val state = _uiState.value

        if (state.canteenId == null || state.isReadingImage || isLocked()) {
            return
        }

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

                val width = dimensions.first
                val height = dimensions.second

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
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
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
        val canteenId = state.canteenId ?: return

        if (isLocked() || state.isReadingImage) return

        val name = state.name.trim()
        val imageUri = state.imageUri

        val nameError = when {
            name.isBlank() -> "Please enter a canteen name."
            name.length > 100 -> "Canteen name must not exceed 100 characters."
            else -> null
        }

        val imageError = when {
            imageUri.isNullOrBlank() -> "Please attach a canteen image."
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
            var replacedInPlace = false

            try {
                val imageChanged = !imageUri.startsWith("http")

                val finalImage = if (imageChanged) {
                    val bytes = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(Uri.parse(imageUri))
                            ?.use { it.readBytes() }
                            ?: error("Cannot open image.")
                    }

                    val existingPath = storagePathFromPublicUrl(originalImageUrl)

                    uploaded = if (existingPath != null) {
                        replacedInPlace = true
                        imageStorage.replace(existingPath, bytes)
                    } else {
                        imageStorage.upload(
                            bytes = bytes,
                            baseName = canteenImageBaseName(name)
                        )
                    }

                    uploaded.publicUrl
                } else {
                    imageUri
                }

                repository.update(canteenId, name, finalImage)

                _uiState.update { it.copy(isSaving = false, isUpdated = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Never delete a file we overwrote in place: it is the
                // canteen's live image.
                if (!replacedInPlace) {
                    uploaded?.let { runCatching { imageStorage.delete(it.path) } }
                }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        submitError = "Unable to update the canteen. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    private fun deleteCanteen() {
        val canteenId = _uiState.value.canteenId ?: return

        _uiState.update {
            it.copy(showDeleteDialog = false, isSaving = true, submitError = null)
        }

        viewModelScope.launch {
            try {
                repository.delete(canteenId)

                storagePathFromPublicUrl(originalImageUrl)?.let { path ->
                    runCatching { imageStorage.delete(path) }
                }

                _uiState.update { it.copy(isSaving = false, isDeleted = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        submitError = "Unable to delete the canteen. " +
                                "Remove its stores first, then try again."
                    )
                }
            }
        }
    }

    fun onUpdatedHandled() {
        _uiState.update { it.copy(isUpdated = false) }
    }

    fun onDeletedHandled() {
        _uiState.update { it.copy(isDeleted = false) }
    }
}