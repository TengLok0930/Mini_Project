package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.UploadedImage
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen.canteenImageBaseName
import kotlin.coroutines.cancellation.CancellationException

interface ItemImageStorage {
    suspend fun upload(bytes: ByteArray, baseName: String): UploadedImage
    suspend fun replace(path: String, bytes: ByteArray): UploadedImage
    suspend fun delete(path: String)
}

// ("Yum Yum Cafeteria", "Chicken Rice", "Food") -> "YuYuCa_ChRi_Food"
fun itemImageBaseName(
    canteenName: String,
    storeName: String,
    itemTypeLabel: String
): String =
    "${canteenImageBaseName(canteenName)}_" +
            "${canteenImageBaseName(storeName)}_" +
            itemTypeLabel

fun itemStoragePathFromPublicUrl(url: String?): String? =
    url?.substringBefore('?')
        ?.substringAfter("/item-images/", "")
        ?.takeIf { it.isNotBlank() }

class ItemImageStorageImpl(
    private val client: SupabaseClient
) : ItemImageStorage {

    private val bucket by lazy { client.storage.from("item-images") }

    override suspend fun upload(bytes: ByteArray, baseName: String): UploadedImage {
        var next = nextIndex(baseName)
        var lastError: Exception? = null

        repeat(MAX_ATTEMPTS) {
            try {
                return uploadAs("$baseName$next.png", bytes)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                next++
            }
        }

        throw lastError ?: IllegalStateException("Image upload failed.")
    }

    // Highest existing number for this prefix, plus one.
    private suspend fun nextIndex(prefix: String): Int {
        val names = try {
            bucket.list {
                search = prefix
                limit = 1000
            }.map { it.name }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }

        val highest = names
            .filter { it.startsWith(prefix) && it.endsWith(".png") }
            .mapNotNull {
                it.removePrefix(prefix).removeSuffix(".png").toIntOrNull()
            }
            .maxOrNull() ?: 0

        return highest + 1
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

    private companion object {
        const val MAX_ATTEMPTS = 5
    }
}