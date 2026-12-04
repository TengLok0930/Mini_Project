package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.itemOrder

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from

interface ItemOrderRepository {
    suspend fun getAll(): List<ItemOrder>
    suspend fun getByOrderId(orderId: Int): List<ItemOrder>
    suspend fun getById(id: Int): ItemOrder?
    suspend fun insert(itemOrder: NewItemOrder)
    suspend fun updateQuantity(orderId: Int, itemId: Int, quantity: Int)
    suspend fun updateRemark(orderId: Int, itemId: Int, remark: String?)
    suspend fun delete(orderId: Int, itemId: Int)
}

class ItemOrderRepositoryImpl (
    private val client: SupabaseClient
): ItemOrderRepository {

    override suspend fun getAll(): List<ItemOrder> =
        client.from("itemOrder")
            .select()
            .decodeList<ItemOrder>()

    override suspend fun getByOrderId(orderId: Int): List<ItemOrder> =
        client.from("itemOrder")
            .select { filter { eq("orderid", orderId) } }
            .decodeList<ItemOrder>()

    override suspend fun getById(id: Int): ItemOrder? =
        client.from("itemOrder")
            .select { filter { eq("orderid", id) } }
            .decodeSingleOrNull<ItemOrder>()

    override suspend fun insert(itemOrder: NewItemOrder) {
        client.from("itemOrder")
            .insert(itemOrder)
    }

    override suspend fun updateQuantity(orderId: Int, itemId: Int, quantity: Int) {
        client.from("itemOrder")
            .update({ set("quantity", quantity) }) {
                filter {
                    eq("orderid", orderId)
                    eq("itemid", itemId)
                }
            }
    }

    override suspend fun updateRemark(orderId: Int, itemId: Int, remark: String?) {
        client.from("itemOrder")
            .update({ set("remark", remark) }) {
                filter {
                    eq("orderid", orderId)
                    eq("itemid", itemId)
                }
            }
    }

    override suspend fun delete(orderId: Int, itemId: Int) {
        client.from("itemOrder")
            .delete {
                filter {
                    eq("orderid", orderId)
                    eq("itemid", itemId)
                }
            }
    }


}