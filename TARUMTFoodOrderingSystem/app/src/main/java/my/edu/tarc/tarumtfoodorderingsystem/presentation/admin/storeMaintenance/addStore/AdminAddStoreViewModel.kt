package my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance.addStore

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
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.CanteenRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.UploadedImage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.canteenImageBaseName
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.StoreImageStorage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store.storeImageBaseName
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.worker.WorkerRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.admin.storeMaintenance.StoreCanteenOption

data class AdminAddStoreUiState(
    val name: String = "",
    val canteens: List<StoreCanteenOption> = emptyList(),
    val selectedCanteenId: Int? = null,
    val imageUri: String? = null,
    val nameError: String? = null,
    val canteenError: String? = null,
    val imageError: String? = null,
    val submitError: String? = null,
    val loadError: String? = null,
    val showPasswordDialog: Boolean = false,
    val password: String = "",
    val confirmPassword: String = "",
    val passwordError: String? = null,
    val isLoadingCanteens: Boolean = true,
    val isReadingImage: Boolean = false,
    val isSaving: Boolean = false,
    val isCreated: Boolean = false,
    val createdWorkerId: String? = null,
    val createdWorkerEmail: String? = null
) {
    val selectedCanteen: StoreCanteenOption?
        get() = canteens.firstOrNull { it.id == selectedCanteenId }
}

class AdminAddStoreViewModel(
    initialCanteenId: Int?,
    private val canteenRepository: CanteenRepository,
    private val workerRepository: WorkerRepository,
    private val imageStorage: StoreImageStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AdminAddStoreUiState(selectedCanteenId = initialCanteenId)
    )
    val uiState = _uiState.asStateFlow()

    init {
        loadCanteens()
    }

    fun loadCanteens() {
        _uiState.update { it.copy(isLoadingCanteens = true, loadError = null) }

        viewModelScope.launch {
            try {
                val options = canteenRepository.getAll().map {
                    StoreCanteenOption(it.canteenId, it.canteenName)
                }

                _uiState.update { state ->
                    state.copy(
                        canteens = options,
                        isLoadingCanteens = false,
                        selectedCanteenId = state.selectedCanteenId
                            ?.takeIf { id -> options.any { it.id == id } }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingCanteens = false,
                        loadError = "Unable to load canteens. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    private fun isLocked(): Boolean {
        val s = _uiState.value
        return s.isSaving || s.isCreated
    }

    fun onAction(action: AdminAddStoreAction) {
        if (isLocked()) return

        when (action) {
            is AdminAddStoreAction.NameChanged -> {
                _uiState.update { it.copy(name = action.value, nameError = null) }
            }

            is AdminAddStoreAction.CanteenSelected -> {
                _uiState.update { state ->
                    if (state.canteens.any { it.id == action.canteenId }) {
                        state.copy(
                            selectedCanteenId = action.canteenId,
                            canteenError = null
                        )
                    } else {
                        state
                    }
                }
            }

            AdminAddStoreAction.ImageReadingStarted -> {
                _uiState.update { it.copy(isReadingImage = true, imageError = null) }
            }

            is AdminAddStoreAction.ImageSelected -> validateImage(action)

            is AdminAddStoreAction.ImageReadingFailed -> {
                _uiState.update {
                    it.copy(isReadingImage = false, imageError = action.message)
                }
            }

            AdminAddStoreAction.RemoveImageClicked -> {
                if (!_uiState.value.isReadingImage) {
                    _uiState.update { it.copy(imageUri = null, imageError = null) }
                }
            }

            AdminAddStoreAction.RetryCanteensClicked -> loadCanteens()

            AdminAddStoreAction.CreateClicked -> requestPassword()

            is AdminAddStoreAction.PasswordChanged -> {
                _uiState.update {
                    it.copy(password = action.value, passwordError = null)
                }
            }

            is AdminAddStoreAction.ConfirmPasswordChanged -> {
                _uiState.update {
                    it.copy(confirmPassword = action.value, passwordError = null)
                }
            }

            AdminAddStoreAction.DismissPasswordDialog -> {
                _uiState.update {
                    it.copy(
                        showPasswordDialog = false,
                        password = "",
                        confirmPassword = "",
                        passwordError = null
                    )
                }
            }

            // Handled by the Route.
            AdminAddStoreAction.ConfirmCreateClicked,
            AdminAddStoreAction.PickImageClicked,
            AdminAddStoreAction.BackClicked -> Unit
        }
    }

    private fun validateImage(action: AdminAddStoreAction.ImageSelected) {
        val error = when {
            action.width <= 0 || action.height <= 0 ->
                "Unable to read this image."

            action.width > MAX_IMAGE_DIMENSION ||
                    action.height > MAX_IMAGE_DIMENSION ->
                "The cropped image must not exceed 100 × 100 pixels."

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

    // Step 1: validate the form, then open the password dialog.
    private fun requestPassword() {
        val state = _uiState.value
        if (state.isReadingImage) return

        val name = state.name.trim()

        val nameError = when {
            name.isBlank() -> "Please enter a store name."
            name.length > MAX_NAME_LENGTH ->
                "Store name must not exceed 100 characters."
            else -> null
        }

        val canteenError =
            if (state.selectedCanteen == null) "Please select a linked canteen." else null

        val imageError = when {
            state.imageUri.isNullOrBlank() -> "Please attach a store image."
            state.imageError != null -> state.imageError
            else -> null
        }

        _uiState.update {
            it.copy(
                name = name,
                nameError = nameError,
                canteenError = canteenError,
                imageError = imageError,
                submitError = null,
                showPasswordDialog =
                    nameError == null && canteenError == null && imageError == null
            )
        }
    }

    // Step 2: check the password, upload the image, create worker + store.
    fun onConfirmCreate(contentResolver: ContentResolver) {
        val state = _uiState.value
        if (isLocked() || state.isReadingImage) return

        val canteen = state.selectedCanteen ?: return
        val imageUri = state.imageUri ?: return
        val name = state.name.trim()
        val password = state.password

        val passwordError = when {
            password.length < MIN_PASSWORD_LENGTH ->
                "Password must be at least 8 characters."
            password != state.confirmPassword ->
                "Passwords do not match."
            else -> null
        }

        if (passwordError != null) {
            _uiState.update { it.copy(passwordError = passwordError) }
            return
        }

        _uiState.update {
            it.copy(
                showPasswordDialog = false,
                password = "",
                confirmPassword = "",
                passwordError = null,
                isSaving = true,
                submitError = null
            )
        }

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
                    baseName = storeImageBaseName(canteen.name, name)
                )

                val created = workerRepository.createStoreWithWorker(
                    canteenId = canteen.id,
                    storeName = name,
                    image = uploaded.publicUrl,
                    workerName = "$name · ${canteen.name}",
                    emailBase = canteenImageBaseName(canteen.name) +
                            canteenImageBaseName(name),
                    password = password
                )

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        isCreated = true,
                        createdWorkerId = created.userId.toString(),
                        createdWorkerEmail = created.email
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                uploaded?.let { runCatching { imageStorage.delete(it.path) } }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        submitError = "Unable to create the store: " +
                                "${e::class.simpleName}: ${e.message}"
                    )
                }
            }
        }
    }

    fun onCreatedHandled() {
        _uiState.update { it.copy(isCreated = false, createdWorkerId = null, createdWorkerEmail = null) }
    }

    private companion object {
        const val MAX_NAME_LENGTH = 100
        const val MAX_IMAGE_DIMENSION = 100
        const val MIN_PASSWORD_LENGTH = 8
    }
}