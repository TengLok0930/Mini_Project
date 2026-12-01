package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.worker

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Worker (
    @SerialName("userid")
    val userId: Int,
    @SerialName("name")
    val name: String,
    @SerialName("email")
    val email: String,
    @SerialName("passwordhash")
    val passwordHash: String,
    @SerialName("role")
    val role: String
)

@Serializable
data class NewWorker (
    @SerialName("name")
    val name: String,
    @SerialName("email")
    val email: String,
    @SerialName("passwordhash")
    val passwordHash: String,
    @SerialName("role")
    val role: String
)

// Connecting Store with Worker (Creation)
@Serializable
data class CreateStoreWithWorkerParams(
    @SerialName("p_canteen_id")
    val canteenId: Int,
    @SerialName("p_store_name")
    val storeName: String,
    @SerialName("p_image")
    val image: String?,
    @SerialName("p_worker_name")
    val workerName: String,
    @SerialName("p_email_base")
    val emailBase: String,
    @SerialName("p_password")
    val password: String
)

@Serializable
data class CreatedStore(
    val storeId: Int,
    val userId: Int,
    val email: String
)

// Connecting Store with Worker (Update)
@Serializable
data class UpdateStoreWithWorkerParams(
    @SerialName("p_store_id") val storeId: Int,
    @SerialName("p_store_name") val storeName: String,
    @SerialName("p_image") val image: String,
    @SerialName("p_worker_name") val workerName: String,
    @SerialName("p_email_base") val emailBase: String
)

@Serializable
data class DeleteStoreWithWorkerParams(
    @SerialName("p_store_id") val storeId: Int
)

@Serializable
data class ChangeWorkerPasswordParams(
    @SerialName("p_user_id")
    val userId: Int,
    @SerialName("p_current_password")
    val currentPassword: String,
    @SerialName("p_new_password")
    val newPassword: String
)

@Serializable
data class LoginResult(
    @SerialName("user_id") val userId: String
)