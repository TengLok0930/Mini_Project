package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.otpCode

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class otpCode (
    @SerialName("id")
    val id: Int,
    @SerialName("email")
    val email: String,
    @SerialName("code_hash")
    val codeHash: String,
    @SerialName("purpose")
    val purpose: String,
    @SerialName("expires_at")
    val expiresAt: String ?= null,
    @SerialName("attempts")
    val attempts: Int,
    @SerialName("used")
    val used: Boolean,
    @SerialName("created_at")
    val createdAt: String ?= null,
)

