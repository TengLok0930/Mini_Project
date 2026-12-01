package my.edu.tarc.tarumtfoodorderingsystem.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.customer.CustomerRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.worker.WorkerRepositoryImpl
import kotlin.coroutines.cancellation.CancellationException

// Temporary frontend role login
enum class UserRole {
    CUSTOMER,
    WORKER,
    ADMIN
}

data class LoginUiState(
    val userId: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val userIdError: String? = null,
    val passwordError: String? = null,
    val loginError: String? = null,
    val isLoginSuccessful: Boolean = false,
    val loggedInRole: UserRole? = null,
    val loggedInUserId: Int? = null
)

class LoginViewModel(
    private val customerRepositoryImpl: CustomerRepositoryImpl,
    private val workerRepositoryImpl: WorkerRepositoryImpl
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    fun onAction(action: LoginAction) {
        if (
            _uiState.value.isLoading || _uiState.value.isLoginSuccessful
        ) {
            return
        }

        when (action) {
            is LoginAction.UserIdChanged -> {
                _uiState.update {
                    it.copy(
                        userId = action.value,
                        userIdError = null,
                        loginError = null
                    )
                }
            }

            is LoginAction.PasswordChanged -> {
                _uiState.update {
                    it.copy(
                        password = action.value,
                        passwordError = null,
                        loginError = null
                    )
                }
            }

            LoginAction.TogglePasswordVisibility -> {
                _uiState.update {
                    it.copy(
                        isPasswordVisible = !it.isPasswordVisible
                    )
                }
            }

            LoginAction.LoginClicked -> login()

            LoginAction.EmailCodeClicked,
            LoginAction.RegisterClicked -> Unit
        }
    }

    private fun login() {
        val currentState = _uiState.value
        val userIdText = currentState.userId.trim()

        val userIdError = when {
            userIdText.isBlank() ->
                "Please enter your User ID."

            !USER_ID_REGEX.matches(userIdText) ->
                "Please enter a valid User ID."

            else -> null
        }

        val passwordError = when {
            currentState.password.isBlank() ->
                "Please enter your password."

            else -> null
        }

        if (userIdError != null || passwordError != null) {
            _uiState.update {
                it.copy(
                    userIdError = userIdError,
                    passwordError = passwordError,
                    loginError = null,
                    loggedInRole = null
                )
            }
            return
        }

        val validUserId = userIdText.toIntOrNull() ?: return

        _uiState.update {
            it.copy(
                isLoading = true,
                userIdError = null,
                passwordError = null,
                loginError = null,
                loggedInRole = null
            )
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, loginError = null)
            }

            try {
                val user = currentState.userId
                val password = currentState.password
                if (user == "99999" && password == "ADMIN") {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            password = "",
                            isPasswordVisible = false,
                            loggedInUserId = (user).toIntOrNull(),
                            loggedInRole = UserRole.ADMIN,
                            isLoginSuccessful = true
                        )
                    }

                    return@launch
                }

                val customer = customerRepositoryImpl.login(currentState.userId, currentState.password)
                if (customer != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            password = "",
                            isPasswordVisible = false,
                            loggedInUserId = (customer.userId).toIntOrNull(),
                            loggedInRole = UserRole.CUSTOMER,
                            isLoginSuccessful = true
                        )
                    }

                    return@launch
                }

                val worker = workerRepositoryImpl.login(currentState.userId, currentState.password)
                if (worker != null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            password = "",
                            isPasswordVisible = false,
                            loggedInUserId = (worker.userId).toIntOrNull(),
                            loggedInRole = UserRole.WORKER,
                            isLoginSuccessful = true
                        )
                    }

                    return@launch
                }

                _uiState.update {
                    it.copy(
                        isLoading = false, loginError = "Invalid user ID or password!!"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false, loginError = "Login failed!!"
                    )
                }
            }
            /*try {
                val role = authenticator.login(
                    userId = validUserId,
                    password = currentState.password
                )

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        password = "",
                        isPasswordVisible = false,
                        loggedInRole = role,
                        loggedInUserId = validUserId,
                        isLoginSuccessful = true
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loggedInRole = null,
                        loginError = "Incorrect User ID or password. Please try again."
                    )
                }
            }*/
        }
    }

    fun onLoginSuccessHandled() {
        _uiState.update {
            it.copy(
                isLoginSuccessful = false,
                loggedInRole = null
            )
        }
    }

    private companion object {
        val USER_ID_REGEX = Regex("""[1-9][0-9]{3,5}|2[2-7][0-9]{5}""")
    }
}

// Front-end Validation (Should remove later)
/*
object AuthValidation {

    const val ADMIN_USER_ID = 99999

    // 4 digits  -> Customer (or Admin if 99999)
    // 6 digits  -> Worker
    // 7 digits  -> Customer, first 2 digits from 22 to 27
    // IDs cannot start with 0, so they convert to Int without losing digits.

    fun roleForUserId(userId: Int): TestLoginRole? = when (userId) {
        ADMIN_USER_ID -> TestLoginRole.ADMIN
        in 1000..9999 -> TestLoginRole.CUSTOMER
        in 100000..999999 -> TestLoginRole.WORKER
        in 2200000..2799999 -> TestLoginRole.CUSTOMER
        else -> null
    }
}*/
