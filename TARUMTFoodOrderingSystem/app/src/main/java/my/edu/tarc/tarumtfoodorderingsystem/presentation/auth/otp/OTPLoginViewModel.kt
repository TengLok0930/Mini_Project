package my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.otp

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.customer.CustomerRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.otpCode.OtpPurpose
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.otpCode.OtpRepositoryImpl

data class OTPLoginUiState(
    val email: String = "",
    val code: String = "",
    val remainingSeconds: Int = 180,
    val resendSeconds: Int = 30,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val isVerificationSuccessful: Boolean = false,
    val isVerifying: Boolean = false,
    val isSendingCode: Boolean = false,
    val loggedInUserId: Long? = null,
    val loggedInRole: String? = null

) {
    val isExpired: Boolean
        get() = remainingSeconds <= 0

    val canResend: Boolean
        get() = resendSeconds <= 0
}

class OTPLoginViewModel(
    email: String,
    private val customerRepositoryImpl: CustomerRepositoryImpl,
    private val otpRepositoryImpl: OtpRepositoryImpl
) : ViewModel() {

    private var expiresAt =
        SystemClock.elapsedRealtime() + CODE_VALIDITY_MILLIS

    private var resendAvailableAt =
        SystemClock.elapsedRealtime() + RESEND_COOLDOWN_MILLIS

    private val _uiState = MutableStateFlow(
        OTPLoginUiState(
            email = email.trim()
        )
    )

    val uiState = _uiState.asStateFlow()

    init {
        updateTimers()

        viewModelScope.launch {
            while (isActive) {
                delay(500)
                updateTimers()
            }
        }
    }

    fun onAction(action: OTPLoginAction) {
        if (_uiState.value.isVerificationSuccessful) {
            return
        }

        when (action) {
            is OTPLoginAction.CodeChanged -> {
                updateCode(action.value)
            }

            OTPLoginAction.VerifyClicked -> {
                verifyCode()
            }

            OTPLoginAction.ResendClicked -> {
                resendCode()
            }

            OTPLoginAction.ChangeEmailClicked,
            OTPLoginAction.BackClicked -> Unit
        }
    }

    private fun updateCode(value: String) {
        updateTimers()

        if (_uiState.value.isExpired) {
            return
        }

        // Allow only up to six ASCII digits.
        if (
            value.length <= CODE_LENGTH &&
            value.all { it in '0'..'9' }
        ) {
            _uiState.update {
                it.copy(
                    code = value,
                    errorMessage = null,
                    infoMessage = null
                )
            }
        }
    }

    private fun verifyCode() {
        updateTimers()

        val state = _uiState.value
        if (state.isVerifying) return

        if (state.email.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Email is missing. Go back and enter it again.")
            }
            return
        }

        if (state.isExpired) {
            _uiState.update {
                it.copy(errorMessage = "This code has expired. Request a new code.")
            }
            return
        }

        if (state.code.length != CODE_LENGTH) {
            _uiState.update { it.copy(errorMessage = "Please enter all 6 digits.") }
            return
        }

        _uiState.update { it.copy(isVerifying = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                val result = customerRepositoryImpl.loginWithOtp(state.email, state.code)

                _uiState.update {
                    if (result != null) {
                        it.copy(
                            isVerifying = false,
                            code = "",
                            loggedInUserId = result.userId,
                            loggedInRole = result.role,
                            isVerificationSuccessful = true
                        )
                    } else {
                        it.copy(
                            isVerifying = false,
                            errorMessage = "Incorrect or expired code."
                        )
                    }


                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isVerifying = false,
                        errorMessage = "Sign in failed. Check your connection and try again." +
                                "Error message : $e"
                    )
                }
            }
        }
    }

    private fun resendCode() {
        updateTimers()

        val state = _uiState.value
        if (!state.canResend) return

        _uiState.update { it.copy(isSendingCode = true, errorMessage = null) }

        viewModelScope.launch {
            try {
                otpRepositoryImpl.sendOtp(state.email, OtpPurpose.LOGIN)

                val now = SystemClock.elapsedRealtime()
                expiresAt = now + CODE_VALIDITY_MILLIS
                resendAvailableAt = now + RESEND_COOLDOWN_MILLIS

                _uiState.update {
                    it.copy(
                        code = "",
                        infoMessage = "A new code was sent. Check your inbox or spam folder."
                    )
                }
                updateTimers()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = "Could not send a new code. Please try again.")
                }
            } finally {
                _uiState.update { it.copy(isSendingCode = false) }
            }
        }
    }

    private fun updateTimers() {
        val now = SystemClock.elapsedRealtime()

        val remainingSeconds = secondsUntil(
            deadline = expiresAt,
            now = now
        )

        val resendSeconds = secondsUntil(
            deadline = resendAvailableAt,
            now = now
        )

        _uiState.update {
            it.copy(
                remainingSeconds = remainingSeconds,
                resendSeconds = resendSeconds,
                code = if (remainingSeconds == 0) "" else it.code
            )
        }
    }

    private fun secondsUntil(
        deadline: Long,
        now: Long
    ): Int {
        val remainingMillis = (deadline - now).coerceAtLeast(0L)

        // Round upward so 1–999 milliseconds displays as one second.
        return ((remainingMillis + 999L) / 1000L).toInt()
    }

    fun onVerificationSuccessHandled() {
        _uiState.update {
            it.copy(isVerificationSuccessful = false)
        }
    }

    private companion object {
        const val CODE_LENGTH = 6
        const val CODE_VALIDITY_MILLIS = 5 * 60 * 1000L
        const val RESEND_COOLDOWN_MILLIS = 60 * 1000L
    }
}