package my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.register

import android.os.SystemClock
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.customer.CustomerRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.otpCode.OtpPurpose
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.otpCode.OtpRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.otpCode.otpCode

data class RegisterUiState(
    val userId: String = "",
    val userName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val userIdError: String? = null,
    val userNameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val registerError: String? = null,
    val isRegistrationSuccessful: Boolean = false,
    val otpCode: String = "",
    val otpError: String? = null,
    val otpInfo: String? = null,
    val isOtpSent: Boolean = false,
    val otpRemainingSeconds: Int = 0,
    val otpResendSeconds: Int = 0,
    val isSendingOtp: Boolean = false
) {
    val isOtpExpired: Boolean
        get() = isOtpSent && otpRemainingSeconds <= 0

    val isEmailValid: Boolean
        get() = isValidTarcEmail(email.trim())

    val canSendOtp: Boolean
        get() = otpResendSeconds <= 0 && isEmailValid && !isSendingOtp
}

private fun isValidTarcEmail(email: String): Boolean =
    Patterns.EMAIL_ADDRESS.matcher(email).matches()

private fun emailErrorFor(email: String): String? = when {
    email.isBlank() ->
        "Please enter your email address."

    !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
        "Please enter a valid email address."

    else -> null
}

class RegisterViewModel(
    private val customerRepositoryImpl: CustomerRepositoryImpl,
    private val otpRepositoryImpl: OtpRepositoryImpl
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState = _uiState.asStateFlow()

    private var otpEmail: String? = null
    private var otpExpiresAt = 0L
    private var otpResendAt = 0L
    private var otpTimerJob: Job? = null

    fun onAction(action: RegisterAction) {
        if (_uiState.value.isLoading || _uiState.value.isRegistrationSuccessful) {
            return
        }

        when (action) {
            is RegisterAction.UserIdChanged -> {
                _uiState.update {
                    it.copy(
                        userId = action.value,
                        userIdError = null,
                        registerError = null
                    )
                }
            }

            is RegisterAction.UserNameChanged -> {
                _uiState.update {
                    it.copy(
                        userName = action.value,
                        userNameError = null,
                        registerError = null,
                    )
                }
            }

            is RegisterAction.EmailChanged -> {
                _uiState.update {
                    it.copy(
                        email = action.value,
                        emailError = null,
                        registerError = null
                    )
                }

                val sentTo = otpEmail
                if (sentTo != null && action.value.trim() != sentTo) {
                    invalidateOtp("Email changed. Request a new code.")
                }
            }

            is RegisterAction.PasswordChanged -> {
                _uiState.update {
                    it.copy(
                        password = action.value,
                        passwordError = null,
                        confirmPasswordError = null,
                        registerError = null
                    )
                }
            }

            is RegisterAction.ConfirmPasswordChanged -> {
                _uiState.update {
                    it.copy(
                        confirmPassword = action.value,
                        confirmPasswordError = null,
                        registerError = null
                    )
                }
            }

            is RegisterAction.OtpCodeChanged -> updateOtpCode(action.value)

            RegisterAction.TogglePasswordVisibility -> {
                _uiState.update {
                    it.copy(
                        isPasswordVisible = !it.isPasswordVisible
                    )
                }
            }

            RegisterAction.ToggleConfirmPasswordVisibility -> {
                _uiState.update {
                    it.copy(
                        isConfirmPasswordVisible =
                            !it.isConfirmPasswordVisible
                    )
                }
            }

            RegisterAction.SendCodeClicked -> sendCode()

            RegisterAction.RegisterClicked -> register()

            RegisterAction.BackClicked -> Unit
        }
    }

    private fun register() {
        updateOtpTimers()

        val currentState = _uiState.value
        val userIdText = currentState.userId.trim()
        val userName = currentState.userName.trim()
        val email = currentState.email.trim()
        val password = currentState.password.trim()
        val confirmPassword = currentState.confirmPassword.trim()
        val otpCode = currentState.otpCode.trim()

        val userIdError = when {
            userIdText.isBlank() ->
                "Please enter your User ID."

            !USER_ID_REGEX.matches(userIdText) ->
                "Please enter a valid User ID."

            else -> null
        }

        val userNameError = when {
            userName.isBlank() ->
                "Please enter your name."

            userName.length < MIN_USER_NAME_LENGTH ->
                "Name must contain at least $MIN_USER_NAME_LENGTH characters."

            userName.length > MAX_USER_NAME_LENGTH ->
                "Name must not exceed $MAX_USER_NAME_LENGTH characters."

            else -> null
        }

        val parsedUserId = if (userIdError == null) {
            userIdText.toIntOrNull()
        } else {
            null
        }

        val emailError = emailErrorFor(email)

        val passwordError = when {
            currentState.password.isBlank() ->
                "Please enter a password."

            currentState.password.length < MIN_PASSWORD_LENGTH ->
                "Password must contain at least " +
                        "$MIN_PASSWORD_LENGTH characters."

            else -> null
        }

        val confirmPasswordError = when {
            currentState.confirmPassword.isBlank() ->
                "Please confirm your password."

            currentState.confirmPassword != currentState.password ->
                "Passwords do not match."

            else -> null
        }

        _uiState.update {
            it.copy(
                userIdError = userIdError,
                userNameError = userNameError,
                emailError = emailError,
                passwordError = passwordError,
                confirmPasswordError = confirmPasswordError,
                registerError = null
            )
        }

        if (
            userIdError != null ||
            userNameError != null ||
            emailError != null ||
            passwordError != null ||
            confirmPasswordError != null
        ) {
            return
        }

        val validUserId = parsedUserId ?: return

        val otpState = _uiState.value
        val otpError = when {
            !otpState.isOtpSent -> "Tap Send code to receive a verification code."
            otpState.isOtpExpired -> "This code has expired. Request a new code."
            otpState.otpCode.length != OTP_LENGTH -> "Enter the 6-digit code."
            else -> null
        }

        if (otpError != null) {
            _uiState.update { it.copy(otpError = otpError) }
            return
        }

        _uiState.update {
            it.copy(isLoading = true)
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true, registerError = null
                )
            }

            try {
                val result = customerRepositoryImpl.register(
                    userId = userIdText.toLong(),
                    name = userName.trim(),
                    email = email.trim(),
                    password = password.trim(),
                    otpCode = otpCode.trim()
                )

                _uiState.update {
                    when (result) {
                        "ok" -> it.copy(
                            isLoading = false,
                            isRegistrationSuccessful = true
                        )
                        "invalid_code" -> it.copy(
                            isLoading = false,
                            otpError = "Incorrect or expired code."
                        )
                        "user_exists" -> it.copy(
                            isLoading = false,
                            registerError = "User already existed!!"
                        )
                        "email_exists" -> it.copy(
                            isLoading = false,
                            emailError = "This email is already registered."
                        )
                        else -> it.copy(
                            isLoading = false,
                            registerError = "Registration failed!!"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, registerError = "Registration failed!!")
                }
            }
        }
    }

    private fun sendCode() {
        updateOtpTimers()
        val state = _uiState.value
        if (state.otpResendSeconds > 0 || state.isSendingOtp) return

        val email = state.email.trim()
        val emailError = emailErrorFor(email)

        if (emailError != null) {
            _uiState.update { it.copy(emailError = emailError) }
            return
        }

        _uiState.update {
            it.copy(emailError = null, registerError = null, isSendingOtp = true)
        }

        viewModelScope.launch {
            try {
                otpRepositoryImpl.sendOtp(email, OtpPurpose.REGISTER)
                startOtpTimers(email)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        emailError = "Could not send the code. " +
                                "This email may already be registered."
                    )
                }
            } finally {
                _uiState.update { it.copy(isSendingOtp = false) }
            }
        }
    }
    private fun updateOtpCode(value: String) {
        val state = _uiState.value
        if (!state.isOtpSent || state.isOtpExpired) return

        if (value.length <= OTP_LENGTH && value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(otpCode = value, otpError = null, registerError = null)
            }
        }
    }

    private fun startOtpTimers(email: String) {
        otpEmail = email
        val now = SystemClock.elapsedRealtime()
        otpExpiresAt = now + OTP_VALIDITY_MILLIS
        otpResendAt = now + OTP_RESEND_MILLIS

        _uiState.update {
            it.copy(
                isOtpSent = true,
                otpCode = "",
                otpError = null,
                otpInfo = "Code sent to $email. Check your inbox or spam folder."
            )
        }

        updateOtpTimers()

        otpTimerJob?.cancel()
        otpTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(500)
                if (updateOtpTimers()) break
            }
        }

        _uiState.update { it.copy(emailError = null, registerError = null) }
        sendDummyOtp(email)
    }

    private fun updateOtpCode(value: String) {
        val state = _uiState.value
        if (!state.isOtpSent || state.isOtpExpired) return

        if (value.length <= OTP_LENGTH && value.all { it in '0'..'9' }) {
            _uiState.update {
                it.copy(otpCode = value, otpError = null, registerError = null)
            }
        }
    }

    // Dummy: no email is sent. Replace the body when the backend exists.
    private fun sendDummyOtp(email: String) {
        otpEmail = email
        val now = SystemClock.elapsedRealtime()
        otpExpiresAt = now + OTP_VALIDITY_MILLIS
        otpResendAt = now + OTP_RESEND_MILLIS

        _uiState.update {
            it.copy(
                isOtpSent = true,
                otpCode = "",
                otpError = null,
                otpInfo = "Test mode: use $DUMMY_OTP_CODE. No email was sent."
            )
        }

        updateOtpTimers()

        otpTimerJob?.cancel()
        otpTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(500)
                if (updateOtpTimers()) break
            }
        }
    }

    // Returns true when both timers have finished.
    private fun updateOtpTimers(): Boolean {
        if (!_uiState.value.isOtpSent) return true

        val now = SystemClock.elapsedRealtime()
        val remaining = otpSecondsUntil(otpExpiresAt, now)
        val resend = otpSecondsUntil(otpResendAt, now)

        _uiState.update {
            it.copy(
                otpRemainingSeconds = remaining,
                otpResendSeconds = resend,
                otpCode = if (remaining == 0) "" else it.otpCode
            )
        }
        return remaining == 0 && resend == 0
    }

    private fun invalidateOtp(message: String?) {
        otpTimerJob?.cancel()
        otpEmail = null
        _uiState.update {
            it.copy(
                otpCode = "",
                otpError = null,
                otpInfo = message,
                isOtpSent = false,
                otpRemainingSeconds = 0,
                otpResendSeconds = 0
            )
        }
    }

    private fun otpSecondsUntil(deadline: Long, now: Long): Int {
        val millis = (deadline - now).coerceAtLeast(0L)
        return ((millis + 999L) / 1000L).toInt()
    }

    // Returns true when both timers have finished.
    private fun updateOtpTimers(): Boolean {
        if (!_uiState.value.isOtpSent) return true

        val now = SystemClock.elapsedRealtime()
        val remaining = otpSecondsUntil(otpExpiresAt, now)
        val resend = otpSecondsUntil(otpResendAt, now)

        _uiState.update {
            it.copy(
                otpRemainingSeconds = remaining,
                otpResendSeconds = resend,
                otpCode = if (remaining == 0) "" else it.otpCode
            )
        }
        return remaining == 0 && resend == 0
    }

    private fun invalidateOtp(message: String?) {
        otpTimerJob?.cancel()
        otpEmail = null
        _uiState.update {
            it.copy(
                otpCode = "",
                otpError = null,
                otpInfo = message,
                isOtpSent = false,
                otpRemainingSeconds = 0,
                otpResendSeconds = 0
            )
        }
    }

    private fun otpSecondsUntil(deadline: Long, now: Long): Int {
        val millis = (deadline - now).coerceAtLeast(0L)
        return ((millis + 999L) / 1000L).toInt()
    }

    fun onRegistrationSuccessHandled() {
        _uiState.update {
            it.copy(isRegistrationSuccessful = false)
        }
    }

    private companion object {
        const val MIN_PASSWORD_LENGTH = 8
        const val MIN_USER_NAME_LENGTH = 2
        const val MAX_USER_NAME_LENGTH = 50

        const val OTP_LENGTH = 6
        const val DUMMY_OTP_CODE = "123456"
        const val OTP_VALIDITY_MILLIS = 3 * 60 * 1000L
        const val OTP_RESEND_MILLIS = 30 * 1000L

        // Staff: exactly 4 digits (e.g. 1023)
        // Student: 7 digits, first 2 digits from 22 to 27 (e.g. 2509582)
        val USER_ID_REGEX = Regex("""[0-9]{4}|2[2-7][0-9]{5}""")
    }
}