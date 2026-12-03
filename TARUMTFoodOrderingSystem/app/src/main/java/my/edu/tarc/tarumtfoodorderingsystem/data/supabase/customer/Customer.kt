package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.customer

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Customer (
    val userId: Int,
    val name: String,
    val email: String,
    val passwordHash: String,
    val role: String
)

@Serializable
data class NewCustomer (
    val name: String,
    val email: String,
    val passwordHash: String,
    val role: String
)
@Serializable
data class LoginResult(
    @SerialName("userid") val userId: String
)
@Serializable
data class OtpLoginResult(
    @SerialName("userid")
    val userId: Long,
    val role: String
)
