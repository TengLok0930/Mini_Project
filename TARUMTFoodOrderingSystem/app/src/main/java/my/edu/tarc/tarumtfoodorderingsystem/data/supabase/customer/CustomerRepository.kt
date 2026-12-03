package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.customer

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

interface CustomerRepository {
    suspend fun getAll(): List<Customer>
    suspend fun getById(id: Int): Customer?
    suspend fun getProfile(userId: Int): CustomerProfile
    suspend fun insert(customer: NewCustomer)
    suspend fun updateName(id: Int, name: String)
    suspend fun changePassword(userId: Int, currentPassword: String, newPassword: String): Boolean
    suspend fun delete(id: Int)
    suspend fun deleteAccount(userId: Int)
    suspend fun login(userId: String, password: String): LoginResult?
    suspend fun register(userId: Long, name: String, email: String, password: String, otpCode: String): String
    suspend fun loginWithOtp(email: String, code: String): OtpLoginResult?
}

class CustomerRepositoryImpl (
    private val client: SupabaseClient
): CustomerRepository {

    override suspend fun getAll(): List<Customer> =
        client.from("customer")
            .select()
            .decodeList<Customer>()

    override suspend fun getById(id: Int): Customer? =
        client.from("customer")
            .select { filter { eq("id", id) } }
            .decodeSingleOrNull<Customer>()

    override suspend fun getProfile(userId: Int): CustomerProfile =
        client.postgrest.rpc("get_customer_profile", buildJsonObject { put("p_user_id", userId) }
        ).decodeAs<CustomerProfile>()

    override suspend fun insert(customer: NewCustomer) {
        client.from("customer")
            .insert(customer)
    }

    override suspend fun updateName(id: Int, name: String) {
        client.from("customer")
            .update({ set("name", name) }) {
                filter { eq("id", id) }
            }
    }

    override suspend fun changePassword(userId: Int, currentPassword: String, newPassword: String): Boolean =
        client.postgrest.rpc("change_customer_password",
            buildJsonObject {
                put("p_user_id", userId)
                put("p_current", currentPassword)
                put("p_new", newPassword)
            }
        ).decodeAs<Boolean>()

    override suspend fun delete(id: Int) {
        client.from("customer")
            .delete {
                filter { eq("id", id) }
            }
    }

    override suspend fun deleteAccount(userId: Int) {
        client.postgrest.rpc(
            "delete_customer_account",
            buildJsonObject { put("p_user_id", userId) }
        )
    }
    override suspend fun login(userId: String, password: String): LoginResult? =
        client.postgrest.rpc(
            "login_customer",
            buildJsonObject {
                put("p_user_id", userId)
                put("p_password", password)
            }
        ).decodeList<LoginResult>().firstOrNull()

    override suspend fun register(
        userId: Long,
        name: String,
        email: String,
        password: String,
        otpCode: String
    ): String =
        client.postgrest.rpc(
            "register_customer",
            buildJsonObject {
                put("p_user_id", userId)
                put("p_name", name)
                put("p_email", email)
                put("p_password", password)
                put("p_code", otpCode)
            }
        ).decodeAs<String>()

    override suspend fun loginWithOtp(email: String, code: String): OtpLoginResult? =
        client.postgrest.rpc(
            "login_with_otp",
            buildJsonObject {
                put("p_email", email.trim().lowercase())
                put("p_code", code.trim())
            }
        ).decodeList<OtpLoginResult>().firstOrNull()
}