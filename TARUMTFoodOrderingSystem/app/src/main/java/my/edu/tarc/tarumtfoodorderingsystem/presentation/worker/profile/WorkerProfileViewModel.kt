package my.edu.tarc.tarumtfoodorderingsystem.presentation.worker.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.local.UserPreferencesRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.worker.WorkerRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.passwordStrengthError
import kotlin.coroutines.cancellation.CancellationException

data class WorkerProfileUiState(
    val accountTitle: String = "",
    val accountRole: String = "",
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val showLogoutDialog: Boolean = false,
    val showChangePasswordDialog: Boolean = false,
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmNewPassword: String = "",
    val passwordError: String? = null,
    val isSubmittingPassword: Boolean = false,
    val showPasswordChangedMessage: Boolean = false
)

class WorkerProfileViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val workerRepository: WorkerRepository
) : ViewModel() {

    private var workerId = 0

    private val _uiState = MutableStateFlow(WorkerProfileUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    private fun loadProfile() {
        _uiState.update { it.copy(isLoading = true, loadError = null) }

        viewModelScope.launch {
            try {
                workerId = userPreferencesRepository.userId.first() ?: 0

                if (workerId <= 0) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = "Your session has expired. " +
                                    "Please log out and sign in again."
                        )
                    }
                    return@launch
                }

                val worker = workerRepository.getById(workerId)

                if (worker == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = "This account could not be found."
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            accountTitle = worker.name,
                            accountRole = worker.role.lowercase()
                                .replaceFirstChar { c -> c.uppercase() },
                            isLoading = false
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = "Unable to load your account. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    fun onAction(action: WorkerProfileAction) {
        when (action) {
            WorkerProfileAction.RetryClicked -> loadProfile()

            WorkerProfileAction.LogoutClicked ->
                _uiState.update { it.copy(showLogoutDialog = true) }

            WorkerProfileAction.DismissLogoutClicked ->
                _uiState.update { it.copy(showLogoutDialog = false) }

            WorkerProfileAction.ChangePasswordClicked ->
                _uiState.update { it.copy(showChangePasswordDialog = true) }

            WorkerProfileAction.DismissChangePasswordClicked ->
                _uiState.update {
                    it.copy(
                        showChangePasswordDialog = false,
                        currentPassword = "",
                        newPassword = "",
                        confirmNewPassword = "",
                        passwordError = null
                    )
                }

            is WorkerProfileAction.CurrentPasswordChanged ->
                _uiState.update {
                    it.copy(currentPassword = action.value, passwordError = null)
                }

            is WorkerProfileAction.NewPasswordChanged ->
                _uiState.update {
                    it.copy(newPassword = action.value, passwordError = null)
                }

            is WorkerProfileAction.ConfirmNewPasswordChanged ->
                _uiState.update {
                    it.copy(confirmNewPassword = action.value, passwordError = null)
                }

            WorkerProfileAction.SubmitPasswordChangeClicked -> submitPasswordChange()

            WorkerProfileAction.PasswordChangedMessageShown ->
                _uiState.update { it.copy(showPasswordChangedMessage = false) }

            // Handled by the Route.
            WorkerProfileAction.BackClicked,
            WorkerProfileAction.ConfirmLogoutClicked,
            is WorkerProfileAction.ThemeSelected -> Unit
        }
    }

    private fun submitPasswordChange() {
        val state = _uiState.value
        if (state.isSubmittingPassword) return

        val error = when {
            state.currentPassword.isBlank() ->
                "Enter your current password."

            else -> passwordStrengthError(state.newPassword) ?: when {
                state.newPassword == state.currentPassword ->
                    "New password must be different from the current one."

                state.newPassword != state.confirmNewPassword ->
                    "New passwords do not match."

                else -> null
            }
        }

        if (error != null) {
            _uiState.update { it.copy(passwordError = error) }
            return
        }

        _uiState.update { it.copy(isSubmittingPassword = true, passwordError = null) }

        viewModelScope.launch {
            try {
                val changed = workerRepository.changePassword(
                    userId = workerId,
                    currentPassword = state.currentPassword,
                    newPassword = state.newPassword
                )

                if (changed) {
                    _uiState.update {
                        it.copy(
                            showChangePasswordDialog = false,
                            currentPassword = "",
                            newPassword = "",
                            confirmNewPassword = "",
                            passwordError = null,
                            isSubmittingPassword = false,
                            showPasswordChangedMessage = true
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isSubmittingPassword = false,
                            passwordError = "Current password is incorrect."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmittingPassword = false,
                        passwordError = "Unable to change the password. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }
}