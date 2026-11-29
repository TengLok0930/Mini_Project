package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.canteenMaintenance.addCanteen

import android.content.ContentResolver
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
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.NewCanteen
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.UploadedImage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.canteenImageBaseName

data class AdminAddCanteenUiState(
    val name: String = "",
    val imageUri: String? = null,
    val nameError: String? = null,
    val imageError: String? = null,
    val submitError: String? = null,
    val isReadingImage: Boolean = false,
    val isSaving: Boolean = false,
    val isCreated: Boolean = false
)

class AdminAddCanteenViewModel(
    private val repository: CanteenRepository,
    private val imageStorage: CanteenImageStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminAddCanteenUiState())
    val uiState = _uiState.asStateFlow()

    fun onAction(action: AdminAddCanteenAction) {
        val current = _uiState.value
        if (current.isSaving || current.isCreated) return

        when (action) {
            is AdminAddCanteenAction.NameChanged -> {
                _uiState.update {
                    it.copy(name = action.value, nameError = null)
                }
            }

            AdminAddCanteenAction.ImageReadingStarted -> {
                _uiState.update {
                    it.copy(isReadingImage = true, imageError = null)
                }
            }

            is AdminAddCanteenAction.ImageSelected -> validateImage(action)

            is AdminAddCanteenAction.ImageReadingFailed -> {
                _uiState.update {
                    it.copy(
                        isReadingImage = false,
                        imageError = action.message
                    )
                }
            }

            AdminAddCanteenAction.RemoveImageClicked -> {
                if (!current.isReadingImage) {
                    _uiState.update {
                        it.copy(imageUri = null, imageError = null)
                    }
                }
            }

            // Handled by the Route.
            AdminAddCanteenAction.CreateClicked,
            AdminAddCanteenAction.PickImageClicked,
            AdminAddCanteenAction.BackClicked -> Unit
        }
    }

    fun onCreateClicked(contentResolver: ContentResolver) {
        val state = _uiState.value
        if (state.isSaving || state.isCreated || state.isReadingImage) return

        val name = state.name.trim()
        val imageUri = state.imageUri

        val nameError = when {
            name.isBlank() -> "Please enter a canteen name."
            name.length > MAX_NAME_LENGTH ->
                "Canteen name must not exceed 100 characters."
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

        if (nameError != null || imageError != null || imageUri == null) {
            return
        }

        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            var uploaded: UploadedImage? = null

            try {
                val bytes = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(Uri.parse(imageUri))
                        ?.use { it.readBytes() }
                        ?: error("Cannot open image.")
                }

                uploaded = imageStorage.upload(
                    bytes = bytes,
                    baseName = canteenImageBaseName(name)
                )

                repository.insert(
                    NewCanteen(
                        canteenName = name,
                        image = uploaded.publicUrl
                    )
                )

                _uiState.update {
                    it.copy(isSaving = false, isCreated = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Remove the orphaned image if the row was not created.
                uploaded?.let { runCatching { imageStorage.delete(it.path) } }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        submitError = "Unable to create the canteen. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    fun onCreatedHandled() {
        _uiState.update { it.copy(isCreated = false) }
    }

    private fun validateImage(action: AdminAddCanteenAction.ImageSelected) {
        val error = when {
            action.width <= 0 || action.height <= 0 ->
                "Unable to read this image."

            action.width > MAX_IMAGE_DIMENSION ||
                    action.height > MAX_IMAGE_DIMENSION ->
                "Image must be no larger than 100 × 100 pixels."

            else -> null
        }

        _uiState.update {
            it.copy(
                imageUri = if (error == null) action.uri else it.imageUri,
                imageError = error,
                isReadingImage = false
            )
        }
    }

    private companion object {
        const val MAX_IMAGE_DIMENSION = 100
        const val MAX_NAME_LENGTH = 100
    }
}