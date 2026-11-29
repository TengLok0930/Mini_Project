package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.UploadedImage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.canteenImageBaseName
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

interface StoreImageStorage {
    suspend fun upload(bytes: ByteArray, baseName: String): UploadedImage
    suspend fun replace(path: String, bytes: ByteArray): UploadedImage
    suspend fun delete(path: String)
}

fun storeImageBaseName(canteenName: String, storeName: String): String =
    "${canteenImageBaseName(canteenName)}_${canteenImageBaseName(storeName)}"

fun storeStoragePathFromPublicUrl(url: String?): String? =
    url?.substringBefore('?')
        ?.substringAfter("/store-images/", "")
        ?.takeIf { it.isNotBlank() }

class StoreImageStorageImpl(
    private val client: SupabaseClient
) : StoreImageStorage {

    private val bucket by lazy { client.storage.from("store-images") }

    override suspend fun upload(
        bytes: ByteArray,
        baseName: String
    ): UploadedImage {
        return try {
            uploadAs("$baseName.png", bytes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val suffix = UUID.randomUUID().toString().take(4)
            uploadAs("${baseName}_$suffix.png", bytes)
        }
    }

    private suspend fun uploadAs(path: String, bytes: ByteArray): UploadedImage {
        bucket.upload(path, bytes) { upsert = false }
        return UploadedImage(path, bucket.publicUrl(path))
    }

    override suspend fun replace(path: String, bytes: ByteArray): UploadedImage {
        bucket.upload(path, bytes) { upsert = true }
        return UploadedImage(
            path = path,
            publicUrl = "${bucket.publicUrl(path)}?v=${System.currentTimeMillis()}"
        )
    }

    override suspend fun delete(path: String) {
        bucket.delete(path)
    }
}