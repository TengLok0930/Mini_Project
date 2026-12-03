package my.edu.tarc.tarumtfoodorderingsystem.presentation.auth.register

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import my.edu.tarc.tarumtfoodorderingsystem.R
import my.edu.tarc.tarumtfoodorderingsystem.ui.components.AppBackButton

@Composable
fun RegisterScreen(
    uiState: RegisterUiState,
    onAction: (RegisterAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var showTips by remember { mutableStateOf(false) }

    val interactionsEnabled =
        !uiState.isLoading && !uiState.isRegistrationSuccessful

    val submitRegistration: () -> Unit = {
        focusManager.clearFocus()
        onAction(RegisterAction.RegisterClicked)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(colors.primary)
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                val availableHeight = maxHeight

                Column(
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = availableHeight)
                        .padding(
                            horizontal = 18.dp,
                            vertical = 16.dp
                        )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppBackButton(
                            enabled = interactionsEnabled,
                            onClick = {
                                onAction(RegisterAction.BackClicked)
                            }
                        )

                        Spacer(Modifier.weight(1f))

                        IconButton(
                            onClick = { showTips = true },
                            enabled = interactionsEnabled
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.info_40px),
                                contentDescription = "Registration tips",
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "Registration",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onBackground
                    )

                    Spacer(Modifier.height(28.dp))

                    RegisterFieldLabel(text = "Staff or Student ID")

                    Spacer(Modifier.height(8.dp))

                    TextField(
                        value = uiState.userId,
                        onValueChange = {
                            onAction(RegisterAction.UserIdChanged(it))
                        },
                        enabled = interactionsEnabled,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text("Enter your TARUMT ID")
                        },
                        isError = uiState.userIdError != null,
                        supportingText = uiState.userIdError?.let { error ->
                            { Text(error) }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = registerTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        )
                    )

                    Spacer(Modifier.height(20.dp))

                    RegisterFieldLabel(text = "User Name")

                    Spacer(Modifier.height(8.dp))

                    TextField(
                        value = uiState.userName,
                        onValueChange = {
                            onAction(RegisterAction.UserNameChanged(it))
                        },
                        enabled = interactionsEnabled,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text("Enter your Name")
                        },
                        isError = uiState.userNameError != null,
                        supportingText = uiState.userNameError?.let { error ->
                            { Text(error) }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = registerTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        )
                    )

                    Spacer(Modifier.height(20.dp))

                    RegisterFieldLabel(text = "Email Address")

                    Spacer(Modifier.height(8.dp))

                    TextField(
                        value = uiState.email,
                        onValueChange = {
                            onAction(RegisterAction.EmailChanged(it))
                        },
                        enabled = interactionsEnabled,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text("Enter your TARUMT email address")
                        },
                        isError = uiState.emailError != null,
                        supportingText = uiState.emailError?.let { error ->
                            { Text(error) }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = registerTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        )
                    )

                    Spacer(Modifier.height(20.dp))

                    RegisterFieldLabel(text = "Verification Code")

                    Spacer(Modifier.height(8.dp))

                    TextField(
                        value = uiState.otpCode,
                        onValueChange = {
                            onAction(RegisterAction.OtpCodeChanged(it))
                        },
                        enabled = interactionsEnabled &&
                                uiState.isOtpSent &&
                                !uiState.isOtpExpired,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text("Enter the 6-digit code")
                        },
                        trailingIcon = {
                            TextButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    onAction(RegisterAction.SendCodeClicked)
                                },
                                enabled = interactionsEnabled && uiState.canSendOtp
                            ) {
                                Text(
                                    text = when {
                                        !uiState.isOtpSent -> "Send code"
                                        uiState.canSendOtp -> "Resend code"
                                        else -> "Resend in ${uiState.otpResendSeconds}s"
                                    },
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        },
                        isError = uiState.otpError != null || uiState.isOtpExpired,
                        supportingText = run {
                            val message = when {
                                uiState.otpError != null -> uiState.otpError
                                uiState.isOtpExpired ->
                                    "This code has expired. Request a new code."
                                uiState.isOtpSent ->
                                    "Code valid for " +
                                            formatRegisterOtpTime(
                                                uiState.otpRemainingSeconds
                                            ) + "."
                                else -> uiState.otpInfo
                            }
                            message?.let { text -> { Text(text) } }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = registerTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Next
                        )
                    )

                    Spacer(Modifier.height(20.dp))

                    RegisterFieldLabel(text = "Password")

                    Spacer(Modifier.height(8.dp))

                    TextField(
                        value = uiState.password,
                        onValueChange = {
                            onAction(RegisterAction.PasswordChanged(it))
                        },
                        enabled = interactionsEnabled,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text("Enter your password")
                        },
                        visualTransformation =
                            if (uiState.isPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                        trailingIcon = {
                            RegisterVisibilityButton(
                                isVisible = uiState.isPasswordVisible,
                                enabled = interactionsEnabled,
                                onClick = {
                                    onAction(
                                        RegisterAction.TogglePasswordVisibility
                                    )
                                }
                            )
                        },
                        isError = uiState.passwordError != null,
                        supportingText = uiState.passwordError?.let { error ->
                            { Text(error) }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = registerTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        )
                    )

                    Spacer(Modifier.height(20.dp))

                    RegisterFieldLabel(text = "Confirm Password")

                    Spacer(Modifier.height(8.dp))

                    TextField(
                        value = uiState.confirmPassword,
                        onValueChange = {
                            onAction(
                                RegisterAction.ConfirmPasswordChanged(it)
                            )
                        },
                        enabled = interactionsEnabled,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = {
                            Text("Re-enter your password")
                        },
                        visualTransformation =
                            if (uiState.isConfirmPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                        trailingIcon = {
                            RegisterVisibilityButton(
                                isVisible =
                                    uiState.isConfirmPasswordVisible,
                                enabled = interactionsEnabled,
                                onClick = {
                                    onAction(
                                        RegisterAction
                                            .ToggleConfirmPasswordVisibility
                                    )
                                }
                            )
                        },
                        isError = uiState.confirmPasswordError != null,
                        supportingText =
                            uiState.confirmPasswordError?.let { error ->
                                { Text(error) }
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = registerTextFieldColors(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (interactionsEnabled) {
                                    submitRegistration()
                                }
                            }
                        )
                    )

                    uiState.registerError?.let { message ->
                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error
                        )
                    }

                    Spacer(Modifier.height(32.dp))

                    Spacer(Modifier.weight(1f))

                    Button(
                        onClick = submitRegistration,
                        enabled = interactionsEnabled,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = colors.onSurface
                            )
                        } else {
                            Text(
                                text = "Register",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(Modifier.height(80.dp))
                }
            }
        }

        if (showTips) {
            RegisterTipsDialog(onDismiss = { showTips = false })
        }
    }
}

@Composable
private fun RegisterVisibilityButton(
    isVisible: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled
    ) {
        Icon(
            painter = painterResource(R.drawable.visibility_24px),
            contentDescription = if (isVisible) {
                "Hide password"
            } else {
                "Show password"
            },
            tint = if (isVisible) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun RegisterFieldLabel(
    text: String
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun registerTextFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    errorContainerColor = MaterialTheme.colorScheme.surfaceVariant,

    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent
)

@Composable
private fun RegisterTipsDialog(
    onDismiss: () -> Unit
) {
    val tips = listOf(
        "Use your Intranet ID for Staff or Student ID.",
        "Must use your registered TAR UMT email",
        "Look in your email for the Verification Code.",
        "Password must include at least 1 letter and 1 number.",
        "Password must be at least 8 characters long.",
        "Re-enter your password in Confirm Password."
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Registration tips",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                tips.forEach { tip ->
                    Text(
                        text = "•  $tip",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got it")
            }
        }
    )
}

// Helper
private fun formatRegisterOtpTime(seconds: Int): String {
    val minutes = seconds / 60
    val remaining = seconds % 60
    return "$minutes:${remaining.toString().padStart(2, '0')}"
}