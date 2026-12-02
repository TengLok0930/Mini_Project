package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.voucher

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from

interface VoucherRepository {
    suspend fun getByOwner(userId: Int): List<Voucher>
    suspend fun getByCode(userId: Int, code: String): Voucher?
}

class VoucherRepositoryImpl(
    private val client: SupabaseClient
) : VoucherRepository {

    override suspend fun getByOwner(userId: Int): List<Voucher> =
        client.from("voucher")
            .select { filter { eq("ownby", userId) } }
            .decodeList<Voucher>()

    override suspend fun getByCode(userId: Int, code: String): Voucher? =
        client.from("voucher")
            .select {
                filter {
                    eq("ownBy", userId)
                    eq("redeemcode", code.trim().uppercase())
                }
            }
            .decodeSingleOrNull<Voucher>()
}