package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order

interface CanteenRepository {
    suspend fun getAll(): List<Canteen>
    suspend fun getAllWithStoreCount(): List<CanteenWithStoreCount>
    suspend fun getById(id: Int): Canteen?
    suspend fun insert(canteen: NewCanteen)
    suspend fun updateName(id: Int, name: String)
    suspend fun update(id: Int, name: String, image: String?)
    suspend fun delete(id: Int)
}

class CanteenRepositoryImpl (
    private val client: SupabaseClient
): CanteenRepository {

    override suspend fun getAll(): List<Canteen> =
        client.from("canteen")
            .select{ order("canteenname", Order.ASCENDING) }
            .decodeList<Canteen>()

    override suspend fun getAllWithStoreCount(): List<CanteenWithStoreCount> = client.from("canteen")
        .select(
            columns = Columns.raw(
                "canteenid, canteenname, image, store(count)"
            )
        ) {
            order("canteenname", Order.ASCENDING)
        }
        .decodeList<CanteenWithStoreCount>()

    override suspend fun getById(id: Int): Canteen? =
        client.from("canteen")
            .select { filter { eq("canteenid", id) } }
            .decodeSingleOrNull<Canteen>()

    override suspend fun insert(canteen: NewCanteen) {
        client.from("canteen")
            .insert(canteen)
    }

    override suspend fun updateName(id: Int, name: String) {
        client.from("canteen")
            .update({ set("canteenname", name) }) {
                filter { eq("canteenid", id) }
            }
    }

    override suspend fun update(id: Int, name: String, image: String?) {
        client.from("canteen").update(
            {
                set("canteenname", name)
                set("image", image)
            }
        ) {
            filter { eq("canteenid", id) }
        }
    }

    override suspend fun delete(id: Int) {
        client.from("canteen")
            .delete {
                filter { eq("canteenid", id) }
            }
    }
}