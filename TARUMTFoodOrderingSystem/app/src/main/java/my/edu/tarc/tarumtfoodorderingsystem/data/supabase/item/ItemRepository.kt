package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.rpc

private const val MAX_ITEM_PRICE = 100.0
private const val MAX_ITEM_STOCK = 1_000

interface ItemRepository {
    suspend fun getAll(): List<Item>
    suspend fun getById(id: Int): Item?
    suspend fun getByMenuIds(menuIds: List<Int>): List<Item>
    suspend fun getStoreItemCounts(): List<StoreItemCount>
    suspend fun getSoldByStore(storeId: Int): List<ItemSold>
    suspend fun getStoreItemSummaries(storeId: Int): List<StoreItemSummary>
    suspend fun insert(item: NewItem)
    suspend fun update(id: Int, name: String, category: String, price: Double, stock: Int, image: String?)
    suspend fun updatePrice(id: Int, price: Double)
    suspend fun updateStock(id: Int, stock: Int)
    suspend fun updatePriceAndStock(id: Int, price: Double, stock: Int)
    suspend fun updateImage(id: Int, image: String?)
    suspend fun delete(id: Int)
}

class ItemRepositoryImpl (
    private val client: SupabaseClient
): ItemRepository {

    override suspend fun getAll(): List<Item> =
        client.from("item")
            .select()
            .decodeList<Item>()

    override suspend fun getById(id: Int): Item? =
        client.from("item")
            .select { filter { eq("itemid", id) } }
            .decodeSingleOrNull<Item>()

    override suspend fun getByMenuIds(menuIds: List<Int>): List<Item> {
        if (menuIds.isEmpty()) return emptyList()
        return client.from("item")
            .select {
                filter { isIn("menuid", menuIds) }
                order("itemname", Order.ASCENDING)
            }
            .decodeList<Item>()
    }

    override suspend fun getStoreItemCounts(): List<StoreItemCount> =
        client.postgrest.rpc("get_store_item_counts")
            .decodeList<StoreItemCount>()

    override suspend fun getSoldByStore(storeId: Int): List<ItemSold> =
        client.postgrest.rpc("get_store_item_sold", StoreIdParams(storeId))
            .decodeList<ItemSold>()

    override suspend fun getStoreItemSummaries(storeId: Int): List<StoreItemSummary> =
        client.postgrest.rpc(
            "get_worker_items",
            StoreIdParams(storeId)
        ).decodeList<StoreItemSummary>()

    override suspend fun insert(item: NewItem) {
        requireValidPrice(item.unitPrice)
        requireValidStock(item.stock)
        client.from("item")
            .insert(item)
    }

    override suspend fun update(
        id: Int,
        name: String,
        category: String,
        price: Double,
        stock: Int,
        image: String?
    ) {
        requireValidPrice(price)
        requireValidStock(stock)
        client.from("item")
            .update(
                {
                    set("itemname", name)
                    set("itemcategory", category)
                    set("unitprice", price)
                    set("stock", stock)
                    set("image", image)
                }
            ) {
                filter { eq("itemid", id) }
            }
    }

    override suspend fun updatePrice(id: Int, price: Double) {
        requireValidPrice(price)
        client.from("item")
            .update({ set("unitprice", price) }) {
                filter { eq("itemid", id) }
            }
    }

    override suspend fun updateStock(id: Int, stock: Int) {
        requireValidStock(stock)
        client.from("item")
            .update({ set("stock", stock) }) {
                filter { eq("itemid", id) }
            }
    }

    override suspend fun updatePriceAndStock(id: Int, price: Double, stock: Int) {
        requireValidPrice(price)
        requireValidStock(stock)
        client.from("item")
            .update(
                {
                    set("unitprice", price)
                    set("stock", stock)
                }
            ) {
                filter { eq("itemid", id) }
            }
    }

    override suspend fun updateImage(id: Int, image: String?) {
        client.from("item")
            .update({ set("image", image) }) {
                filter { eq("itemid", id) }
            }
    }

    override suspend fun delete(id: Int) {
        client.from("item")
            .delete {
                filter { eq("itemid", id) }
            }
    }
}

// Helpers
private fun requireValidPrice(price: Double) =
    require(price > 0.0 && price <= MAX_ITEM_PRICE) {
        "Price must be greater than RM0.00 and at most RM100.00."
    }

private fun requireValidStock(stock: Int) =
    require(stock in 0..MAX_ITEM_STOCK) {
        "Stock must be between 0 and $MAX_ITEM_STOCK."
    }