package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders.CustomerOrder
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders.CustomerOrderLine
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.orders.OrderStatus

interface OrderRepository {
    suspend fun getAll(): List<Order>
    suspend fun getById(id: Int): Order?
    suspend fun getOrderReceipt(userId: Int, orderId: Int): OrderReceipt
    suspend fun getPendingByStore(storeId: Int): List<PendingOrder>
    suspend fun getActiveByStore(storeId: Int): List<PendingOrder>
    suspend fun getCompletedByStore(storeId: Int): List<PendingOrder>
    suspend fun insert(order: NewOrder)
    suspend fun placeOrder(params: PlaceOrderParams): PlacedOrder
    suspend fun updateStatus(id: Int, status: String)
    suspend fun updateTotalAmount(id: Int, totalAmount: Double)
    suspend fun acceptOrder(workerId: Int, orderId: Int)
    suspend fun rejectOrder(workerId: Int, orderId: Int)
    suspend fun markOrderReady(workerId: Int, orderId: Int)
    suspend fun markOrderDelivered(workerId: Int, orderId: Int)
    suspend fun delete(id: Int)
    suspend fun getCustomerOrders(userId: Long): List<CustomerOrder>
}

class OrderRepositoryImpl (
    private val client: SupabaseClient
): OrderRepository {

    override suspend fun getAll(): List<Order> =
        client.from("order")
            .select()
            .decodeList<Order>()

    override suspend fun getById(id: Int): Order? =
        client.from("order")
            .select { filter { eq("id", id) } }
            .decodeSingleOrNull<Order>()

    override suspend fun getOrderReceipt(userId: Int, orderId: Int): OrderReceipt =
        client.postgrest.rpc("get_order_receipt", OrderReceiptParams(userId, orderId))
            .decodeAs<OrderReceipt>()

    override suspend fun getPendingByStore(storeId: Int): List<PendingOrder> =
        client.postgrest.rpc("get_pending_orders", StorePendingParams(storeId))
            .decodeList<PendingOrder>()

    override suspend fun getActiveByStore(storeId: Int): List<PendingOrder> =
        client.postgrest.rpc("get_active_orders", StorePendingParams(storeId))
            .decodeList<PendingOrder>()

    override suspend fun getCompletedByStore(storeId: Int): List<PendingOrder> =
        client.postgrest.rpc("get_completed_orders", StorePendingParams(storeId))
            .decodeList<PendingOrder>()

    override suspend fun insert(order: NewOrder) {
        client.from("order")
            .insert(order)
    }

    override suspend fun placeOrder(params: PlaceOrderParams): PlacedOrder =
        client.postgrest.rpc("place_order", params).decodeAs<PlacedOrder>()

    override suspend fun updateStatus(id: Int, status: String) {
        client.from("order")
            .update({ set("orderStatus", status) }) {
                filter { eq("id", id) }
            }
    }

    override suspend fun updateTotalAmount(id: Int, totalAmount: Double) {
        client.from("order")
            .update({ set("totalAmount", totalAmount) }) {
                filter { eq("id", id) }
            }
    }

    override suspend fun acceptOrder(workerId: Int, orderId: Int) {
        client.postgrest.rpc("accept_order", OrderActionParams(workerId, orderId))
    }

    override suspend fun rejectOrder(workerId: Int, orderId: Int) {
        client.postgrest.rpc("reject_order", OrderActionParams(workerId, orderId))
    }

    override suspend fun markOrderReady(workerId: Int, orderId: Int) {
        client.postgrest.rpc("mark_order_ready", OrderActionParams(workerId, orderId))
    }

    override suspend fun markOrderDelivered(workerId: Int, orderId: Int) {
        client.postgrest.rpc("mark_order_delivered", OrderActionParams(workerId, orderId))
    }

    override suspend fun delete(id: Int) {
        client.from("order")
            .delete {
                filter { eq("id", id) }
            }
    }

    override suspend fun getCustomerOrders(userId: Long): List<CustomerOrder> {
        return client.postgrest
            .rpc("get_customer_orders", buildJsonObject { put("p_userid", JsonPrimitive(userId)) })
            .decodeList<OrderDto>()
            .map { it.toCustomerOrder() }
    }
}

private fun OrderDto.toCustomerOrder() = CustomerOrder(
    id = id,
    pickupNumber = pickupNumber,
    placedAtMillis = placedAtMillis,
    status = OrderStatus.valueOf(status),
    items = items.map {
        CustomerOrderLine(it.id, it.name, it.quantity, it.remarks, it.drinkOption)
    },
    totalInSen = totalInSen,
    storeName = storeName,
    canteenName = canteenName
)
