package my.edu.tarc.tarumtfoodorderingsystem.presentation.auth

private const val MIN_PASSWORD_LENGTH = 8

fun passwordStrengthError(password: String): String? = when {
    password.length < MIN_PASSWORD_LENGTH ->
        "Password must contain at least $MIN_PASSWORD_LENGTH characters."

    password.none { it.isLetter() } ->
        "Password must contain at least 1 letter."

    password.none { it.isDigit() } ->
        "Password must contain at least 1 number."

    else -> null
}