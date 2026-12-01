package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

interface StoreRepository {
    suspend fun getAll(): List<Store>
    suspend fun getById(id: Int): Store?
    suspend fun getByOwner(ownerId: Int): Store?
    suspend fun insert(store: NewStore)
    suspend fun update(id: Int, name: String, image: String?)
    suspend fun updateAvailability(id: Int, isAvailable: Boolean)
    suspend fun delete(id: Int)
}

class StoreRepositoryImpl (
    private val client: SupabaseClient
): StoreRepository {

    override suspend fun getAll(): List<Store> =
        client.from("store")
            .select { order("storename", Order.ASCENDING) }
            .decodeList<Store>()

    override suspend fun getById(id: Int): Store? =
        client.from("store")
            .select { filter { eq("storeid", id) } }
            .decodeSingleOrNull<Store>()

    override suspend fun getByOwner(ownerId: Int): Store? =
        client.from("store")
            .select { filter { eq("owner", ownerId) } }
            .decodeSingleOrNull<Store>()

    override suspend fun insert(store: NewStore) {
        client.from("store")
            .insert(store)
    }

    override suspend fun update(id: Int, name: String, image: String?) {
        client.from("store")
            .update(
                {
                    set("storename", name)
                    set("image", image)
                }
            ) {
                filter { eq("storeid", id) }
            }
    }

    override suspend fun updateAvailability(id: Int, isAvailable: Boolean) {
        client.from("store")
            .update({ set("isavailable", isAvailable) }) {
                filter { eq("storeid", id) }
            }
    }
    override suspend fun delete(id: Int) {
        client.from("store")
            .delete {
                filter { eq("storeid", id) }
            }
    }
}