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
data class PlaceOrderItem(
    @SerialName("itemid") val itemId: Int,
    val quantity: Int,
    val remark: String
)

@Serializable
data class PlaceOrderParams(
    @SerialName("p_user_id") val userId: Int,
    @SerialName("p_store_id") val storeId: Int,
    @SerialName("p_method") val method: String,
    @SerialName("p_redeem_code") val redeemCode: String?,
    @SerialName("p_items") val items: List<PlaceOrderItem>
)

@Serializable
data class PlacedOrder(
    @SerialName("orderid") val orderId: Int,
    @SerialName("queueno") val queueNo: Int,
    val subtotal: Double,
    val discount: Double,
    val total: Double
)

@Serializable
data class OrderReceiptParams(
    @SerialName("p_user_id")
    val userId: Int,
    @SerialName("p_order_id")
    val orderId: Int
)

@Serializable
data class OrderReceipt(
    @SerialName("orderid")
    val orderId: Int,
    @SerialName("orderstatus")
    val orderStatus: String,
    @SerialName("queueno")
    val queueNo: Int,
    @SerialName("storename")
    val storeName: String,
    @SerialName("canteenname")
    val canteenName: String,
    val subtotal: Double,
    val discount: Double,
    val total: Double,
    val method: String? = null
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

@Serializable
data class OrderLineDto(
    val id: Int,
    val name: String,
    val quantity: Int,
    val remarks: String? = null,
    @SerialName("drink_option")
    val drinkOption: String? = null
)

@Serializable
data class OrderDto(
    val id: Int,
    @SerialName("pickup_number")
    val pickupNumber: String,
    @SerialName("placed_at_millis")
    val placedAtMillis: Long,
    val status: String,
    @SerialName("total_in_sen")
    val totalInSen: Long,
    @SerialName("store_name")
    val storeName: String,
    @SerialName("canteen_name")
    val canteenName: String,
    val items: List<OrderLineDto>
)