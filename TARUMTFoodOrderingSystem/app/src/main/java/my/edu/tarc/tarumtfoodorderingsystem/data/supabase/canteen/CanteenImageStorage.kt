package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.storage.storage
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

data class UploadedImage(
    val path: String,
    val publicUrl: String
)

interface CanteenImageStorage {
    suspend fun upload(bytes: ByteArray, baseName: String): UploadedImage
    suspend fun replace(path: String, bytes: ByteArray): UploadedImage
    suspend fun delete(path: String)
}

// "Yum Yum Cafeteria" -> "YuYuCa", "FM Café" -> "FMCa"
fun canteenImageBaseName(canteenName: String): String =
    canteenName
        .trim()
        .split(Regex("\\s+"))
        .map { word ->
            word.filter { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' }
                .take(2)
        }
        .filter { it.isNotEmpty() }
        .joinToString("")
        .ifEmpty { "canteen" }

class CanteenImageStorageImpl(
    private val client: SupabaseClient
) : CanteenImageStorage {

    private val bucket by lazy { client.storage.from("canteen-images") }

    override suspend fun upload(
        bytes: ByteArray,
        baseName: String
    ): UploadedImage {
        return try {
            uploadAs("$baseName.png", bytes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Most likely a name clash with another canteen's image.
            val suffix = UUID.randomUUID().toString().take(4)
            uploadAs("${baseName}_$suffix.png", bytes)
        }
    }

    private suspend fun uploadAs(
        path: String,
        bytes: ByteArray
    ): UploadedImage {
        bucket.upload(path, bytes) {
            upsert = false
        }

        return UploadedImage(
            path = path,
            publicUrl = bucket.publicUrl(path)
        )
    }

    override suspend fun replace(
        path: String,
        bytes: ByteArray
    ): UploadedImage {
        bucket.upload(path, bytes) {
            upsert = true
        }

        return UploadedImage(
            path = path,
            publicUrl = "${bucket.publicUrl(path)}?v=${System.currentTimeMillis()}"
        )
    }

    override suspend fun delete(path: String) {
        bucket.delete(path)
    }
}

// ".../object/public/canteen-images/YuYuCa.png" -> "YuYuCa.png"
fun storagePathFromPublicUrl(url: String?): String? =
    url?.substringBefore('?')
        ?.substringAfter("/canteen-images/", "")
        ?.takeIf { it.isNotBlank() }