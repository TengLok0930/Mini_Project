package my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.emailLogin

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.otpCode.OtpPurpose
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.otpCode.OtpRepositoryImpl

data class EmailLoginUiState(
    val email: String = "",
    val emailError: String? = null,
    val pendingEmail: String? = null,
    val isSending: Boolean = false
)

class EmailLoginViewModel(
    private val otpRepositoryImpl: OtpRepositoryImpl
): ViewModel() {

    private val _uiState = MutableStateFlow(EmailLoginUiState())
    val uiState = _uiState.asStateFlow()

    fun onAction(action: EmailLoginAction) {
        if (_uiState.value.pendingEmail != null || _uiState.value.isSending) {
            return
        }

        when (action) {
            is EmailLoginAction.EmailChanged -> {
                _uiState.update {
                    it.copy(
                        email = action.value,
                        emailError = null
                    )
                }
            }

            EmailLoginAction.SendVerificationCodeClicked -> {
                sendCode()
            }

            EmailLoginAction.BackToPasswordClicked -> Unit
        }
    }

/*    private fun validateEmail() { // Need to add check email is in database
        val email = _uiState.value.email.trim()

        val error = when {
            email.isBlank() -> "Please enter your registered email."

            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Please enter a valid email address."

            else -> null
        }

        _uiState.update {
            it.copy(
                email = email,
                emailError = error,
                pendingEmail = if (error == null) email else null
            )
        }

        sendCode()
    }*/

    private fun sendCode() {
        val email = _uiState.value.email.trim()

        val error = when {
            email.isBlank() -> "Please enter your registered email."

            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                "Please enter a valid email address."

            else -> null
        }

        if (error != null) {
            _uiState.update { it.copy(email = email, emailError = error) }
            return
        }

        _uiState.update {
            it.copy(email = email, emailError = null, isSending = true)
        }

        viewModelScope.launch {
            try {
                otpRepositoryImpl.sendOtp(email, OtpPurpose.LOGIN)
                _uiState.update {
                    it.copy(isSending = false, pendingEmail = email)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSending = false,
                        emailError = "Could not send the code. " +
                                "Check your connection and try again."
                    )
                }
            }
        }
    }

    fun onEmailNavigationHandled() {
        _uiState.update {
            it.copy(pendingEmail = null)
        }
    }
}