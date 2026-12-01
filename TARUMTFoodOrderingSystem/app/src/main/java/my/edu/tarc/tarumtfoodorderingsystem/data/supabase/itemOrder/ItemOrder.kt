package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.itemOrder

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ItemOrder (
    @SerialName("orderid")
    val orderId: Int,
    @SerialName("itemid")
    val itemId: Int,
    @SerialName("quantity")
    val quantity: Int,
    @SerialName("unitprice")
    val unitPrice: Double,
    val subtotal: Double,
    val remark: String? = null
)

@Serializable
data class NewItemOrder (
    @SerialName("orderid")
    val orderId: Int,
    @SerialName("itemid")
    val itemId: Int,
    @SerialName("quantity")
    val quantity: Int,
    @SerialName("unitprice")
    val unitPrice: Double,
    val subtotal: Double,
    val remark: String? = null
)