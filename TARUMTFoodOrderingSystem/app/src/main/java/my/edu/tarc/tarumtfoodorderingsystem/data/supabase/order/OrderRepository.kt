package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc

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
}
