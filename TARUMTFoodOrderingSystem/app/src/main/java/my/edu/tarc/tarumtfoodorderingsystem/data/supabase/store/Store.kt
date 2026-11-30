package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.store

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Store (
    @SerialName("storeid")
    val storeId: Int,
    @SerialName("canteenid")
    val canteenId: Int,
    @SerialName("storename")
    val storeName: String,
    val owner: Int? = null,
    val image: String? = null,
    @SerialName("isavailable")
    val isAvailable: Boolean = true
)

@Serializable
data class NewStore (
    @SerialName("canteenid")
    val canteenId: Int,
    @SerialName("storename")
    val storeName: String,
    val owner: Int? = null,
    val image: String? = null
)