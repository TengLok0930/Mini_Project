package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.worker

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.worker.LoginResult

interface WorkerRepository {
    suspend fun getAll(): List<Worker>
    suspend fun getById(id: Int): Worker?
    suspend fun insert(worker: NewWorker)
    suspend fun updateName(id: Int, name: String)
    suspend fun changePassword(
        userId: Int,
        currentPassword: String,
        newPassword: String
    ): Boolean
    suspend fun delete(id: Int)

    suspend fun createStoreWithWorker(
        canteenId: Int,
        storeName: String,
        image: String?,
        workerName: String,
        emailBase: String,
        password: String
    ): CreatedStore

    suspend fun updateStoreWithWorker(
        storeId: Int,
        storeName: String,
        image: String,
        workerName: String,
        emailBase: String
    ): String

    suspend fun deleteStoreWithWorker(storeId: Int)
    suspend fun login(userId: String, password: String): LoginResult?
}

class WorkerRepositoryImpl (
    private val client: SupabaseClient
): WorkerRepository {

    override suspend fun getAll(): List<Worker> =
        client.from("worker")
            .select()
            .decodeList<Worker>()

    override suspend fun getById(id: Int): Worker? =
        client.from("worker")
            .select { filter { eq("userid", id) } }
            .decodeSingleOrNull<Worker>()

    override suspend fun insert(worker: NewWorker) {
        client.from("worker")
            .insert(worker)
    }

    override suspend fun updateName(id: Int, name: String) {
        client.from("worker")
            .update({ set("name", name) }) {
                filter { eq("userid", id) }
            }
    }

    override suspend fun changePassword(userId: Int, currentPassword: String, newPassword: String): Boolean =
        client.postgrest.rpc(
            "change_worker_password",
            ChangeWorkerPasswordParams(userId, currentPassword, newPassword)
        ).decodeAs<Boolean>()

    override suspend fun delete(id: Int) {
        client.from("worker")
            .delete {
                filter { eq("userid", id) }
            }
    }

    // Creates the worker account and its store in one database transaction.
    override suspend fun createStoreWithWorker(
        canteenId: Int,
        storeName: String,
        image: String?,
        workerName: String,
        emailBase: String,
        password: String
    ): CreatedStore =
        client.postgrest.rpc(
            "create_store_with_worker",
            CreateStoreWithWorkerParams(
                canteenId = canteenId,
                storeName = storeName,
                image = image,
                workerName = workerName,
                emailBase = emailBase,
                password = password
            )
        ).decodeAs<CreatedStore>()

    override suspend fun updateStoreWithWorker(
        storeId: Int,
        storeName: String,
        image: String,
        workerName: String,
        emailBase: String
    ): String =
        client.postgrest.rpc(
            "update_store_with_worker",
            UpdateStoreWithWorkerParams(
                storeId = storeId,
                storeName = storeName,
                image = image,
                workerName = workerName,
                emailBase = emailBase
            )
        ).decodeAs<String>()

    override suspend fun deleteStoreWithWorker(storeId: Int) {
        client.postgrest.rpc(
            "delete_store_with_worker",
            DeleteStoreWithWorkerParams(storeId = storeId)
        )
    }

    override suspend fun login(userId: String, password: String): LoginResult? =
        client.postgrest.rpc(
            "login_worker",
            buildJsonObject {
                put("p_user_id", userId)
                put("p_password", password)
            }
        ).decodeList<LoginResult>().firstOrNull()
}