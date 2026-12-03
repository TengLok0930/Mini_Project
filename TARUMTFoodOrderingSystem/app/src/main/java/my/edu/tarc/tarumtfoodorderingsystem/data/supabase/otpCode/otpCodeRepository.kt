package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.otpCode

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

enum class OtpPurpose(val value: String) {
    REGISTER("register"),
    LOGIN("login")
}

interface OtpRepository {
    suspend fun sendOtp(email: String, purpose: OtpPurpose)
    suspend fun verifyOtp(email: String, code: String, purpose: OtpPurpose): Boolean
}

class OtpRepositoryImpl(
    private val client: SupabaseClient
) : OtpRepository {

    override suspend fun sendOtp(email: String, purpose: OtpPurpose) {
        client.functions.invoke(
            function = "send-otp",
            body = buildJsonObject {
                put("email", email.trim().lowercase())
                put("purpose", purpose.value)
            },
            headers = Headers.build {
                append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            }
        )
    }

    override suspend fun verifyOtp(email: String, code: String, purpose: OtpPurpose): Boolean =
        client.postgrest.rpc(
            "verify_otp",
            buildJsonObject {
                put("p_email", email.trim().lowercase())
                put("p_code", code.trim())
                put("p_purpose", purpose.value)
            }
        ).decodeAs<Boolean>()
}