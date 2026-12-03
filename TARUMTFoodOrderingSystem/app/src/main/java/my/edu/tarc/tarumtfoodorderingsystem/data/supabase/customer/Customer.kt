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
    @SerialName("user_id") val userId: String
)

@Serializable
data class OtpLoginResult(
    @SerialName("user_id")
    val userId: Long,
    val role: String
)


@Serializable
data class CustomerProfile(
    val name: String,
    @SerialName("total_spent") val totalSpent: Double,
    @SerialName("orders_this_month") val ordersThisMonth: Int,
    @SerialName("voucher_count") val voucherCount: Int
)