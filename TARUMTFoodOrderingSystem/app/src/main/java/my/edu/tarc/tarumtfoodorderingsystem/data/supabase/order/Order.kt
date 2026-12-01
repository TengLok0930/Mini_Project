package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Order (
    @SerialName("orderid")
    val orderId: Int,
    @SerialName("userid")
    val userId: Int,
    @SerialName("storeid")
    val storeId: Int,
    @SerialName("ordertime")
    val orderTime: String? = null,
    @SerialName("orderstatus")
    val orderStatus: String,
    @SerialName("queueno")
    val queueNo: Int,
    @SerialName("totalamount")
    val totalAmount: Double
)

@Serializable
data class NewOrder (
    @SerialName("userid")
    val userId: Int,
    @SerialName("storeid")
    val storeId: Int,
    @SerialName("queueno")
    val queueNo: Int,
    @SerialName("totalamount")
    val totalAmount: Double
)

@Serializable
data class PendingOrderLine(
    @SerialName("itemid")
    val itemId: Int,
    @SerialName("itemname")
    val itemName: String,
    val quantity: Int,
    val remark: String? = null
)

@Serializable
data class PendingOrder(
    @SerialName("orderid")
    val orderId: Int,
    @SerialName("orderstatus")
    val orderStatus: String = "ORDERED",
    @SerialName("queueno")
    val queueNo: Int,
    @SerialName("ordertime")
    val orderTime: String? = null,
    @SerialName("totalamount")
    val totalAmount: Double,
    @SerialName("collectedat")
    val collectedAt: String? = null,
    val items: List<PendingOrderLine> = emptyList()
)

@Serializable
data class StorePendingParams(
    @SerialName("p_store_id")
    val storeId: Int
)

@Serializable
data class OrderActionParams(
    @SerialName("p_worker_id")
    val workerId: Int,
    @SerialName("p_order_id")
    val orderId: Int
)