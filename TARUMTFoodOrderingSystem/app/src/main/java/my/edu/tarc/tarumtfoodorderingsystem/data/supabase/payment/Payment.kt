package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.payment

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Payment (
    @SerialName("paymentid")
    val paymentId: Int,
    @SerialName("orderid")
    val orderId: Int,
    val method: String,
    val status: String,
    @SerialName("paidat")
    val paidAt: String ?= null
)

@Serializable
data class NewPayment (
    @SerialName("orderid")
    val orderId: Int,
    val method: String
)
