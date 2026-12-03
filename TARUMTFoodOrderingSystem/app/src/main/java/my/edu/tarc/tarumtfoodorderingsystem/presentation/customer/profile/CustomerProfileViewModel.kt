package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.local.UserPreferencesRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.customer.CustomerRepository

data class CustomerProfileUiState(
    val accountName: String = "",
    val accountRole: String = "",
    val totalSpentInSen: Long = 0L,
    val ordersThisMonth: Int = 0,
    val availableVoucherCount: Int = 0,
    val loadError: String? = null,
    val showLogoutConfirmation: Boolean = false,
    val showChangePasswordDialog: Boolean = false,
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmNewPassword: String = "",
    val passwordError: String? = null,
    val isChangingPassword: Boolean = false,
    val showPasswordChangedMessage: Boolean = false,
    val showDeleteConfirmation: Boolean = false,
    val isDeleting: Boolean = false,
    val deleteError: String? = null
)

private const val MIN_PASSWORD_LENGTH = 8

class CustomerProfileViewModel(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val customerRepository: CustomerRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerProfileUiState())
    val uiState = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                val userId = userPreferencesRepository.userId.first() ?: 0

                if (userId <= 0) {
                    _uiState.update {
                        it.copy(loadError = "Please log out and sign in again.")
                    }
                    return@launch
                }

                val profile = customerRepository.getProfile(userId)

                _uiState.update {
                    it.copy(
                        accountName = profile.name,
                        accountRole = if (userId.toString().length == 4) {
                            "Staff"
                        } else {
                            "Student"
                        },
                        totalSpentInSen = Math.round(profile.totalSpent * 100),
                        ordersThisMonth = profile.ordersThisMonth,
                        availableVoucherCount = profile.voucherCount,
                        loadError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(loadError = "Unable to load your profile right now.")
                }
            }
        }
    }

    fun showLogoutConfirmation() {
        _uiState.update { it.copy(showLogoutConfirmation = true) }
    }

    fun dismissLogoutConfirmation() {
        _uiState.update { it.copy(showLogoutConfirmation = false) }
    }

    fun showChangePassword() {
        _uiState.update { it.copy(showChangePasswordDialog = true) }
    }

    fun dismissChangePassword() {
        _uiState.update {
            it.copy(
                showChangePasswordDialog = false,
                currentPassword = "",
                newPassword = "",
                confirmNewPassword = "",
                passwordError = null
            )
        }
    }

    fun onCurrentPasswordChanged(value: String) {
        _uiState.update { it.copy(currentPassword = value, passwordError = null) }
    }

    fun onNewPasswordChanged(value: String) {
        _uiState.update { it.copy(newPassword = value, passwordError = null) }
    }

    fun onConfirmNewPasswordChanged(value: String) {
        _uiState.update { it.copy(confirmNewPassword = value, passwordError = null) }
    }

    fun submitPasswordChange() {
        val state = _uiState.value
        if (state.isChangingPassword) return

        val error = when {
            state.currentPassword.isBlank() ->
                "Enter your current password."

            state.newPassword.length < MIN_PASSWORD_LENGTH ->
                "New password must be at least $MIN_PASSWORD_LENGTH characters."

            state.newPassword == state.currentPassword ->
                "New password must be different from the current one."

            state.newPassword != state.confirmNewPassword ->
                "New passwords do not match."

            else -> null
        }

        if (error != null) {
            _uiState.update { it.copy(passwordError = error) }
            return
        }

        _uiState.update { it.copy(isChangingPassword = true, passwordError = null) }

        viewModelScope.launch {
            try {
                val userId = userPreferencesRepository.userId.first() ?: 0

                val changed = userId > 0 && customerRepository.changePassword(
                    userId = userId,
                    currentPassword = state.currentPassword.trim(),
                    newPassword = state.newPassword.trim()
                )

                if (!changed) {
                    _uiState.update {
                        it.copy(
                            isChangingPassword = false,
                            passwordError = "Current password is incorrect."
                        )
                    }
                    return@launch
                }

                _uiState.update {
                    it.copy(
                        isChangingPassword = false,
                        showChangePasswordDialog = false,
                        currentPassword = "",
                        newPassword = "",
                        confirmNewPassword = "",
                        passwordError = null,
                        showPasswordChangedMessage = true
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isChangingPassword = false,
                        passwordError = "Unable to change password. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    fun passwordChangedMessageShown() {
        _uiState.update { it.copy(showPasswordChangedMessage = false) }
    }

    fun showDeleteConfirmation() {
        _uiState.update { it.copy(showDeleteConfirmation = true, deleteError = null) }
    }

    fun dismissDeleteConfirmation() {
        _uiState.update { it.copy(showDeleteConfirmation = false, deleteError = null) }
    }

    fun confirmDeleteAccount(onDeleted: () -> Unit) {
        if (_uiState.value.isDeleting) return

        _uiState.update { it.copy(isDeleting = true, deleteError = null) }

        viewModelScope.launch {
            try {
                val userId = userPreferencesRepository.userId.first() ?: 0
                if (userId <= 0) error("Not signed in")

                customerRepository.deleteAccount(userId)

                _uiState.update {
                    it.copy(isDeleting = false, showDeleteConfirmation = false)
                }
                onDeleted()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = if ("active orders" in e.message.orEmpty()) {
                    "You still have active orders. Wait until they are " +
                            "collected before deleting your account."
                } else {
                    "Unable to delete your account. Please try again."
                }

                _uiState.update {
                    it.copy(isDeleting = false, deleteError = message)
                }
            }
        }
    }
}