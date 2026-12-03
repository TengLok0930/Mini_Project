package my.edu.tarc.tarumtfoodorderingsystem.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.customer.CustomerRepositoryImpl
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.worker.WorkerRepositoryImpl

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
