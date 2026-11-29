package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.canteen

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Canteen (
    @SerialName("canteenid")
    val canteenId: Int,
    @SerialName("canteenname")
    val canteenName: String,
    val image: String? = null
)

@Serializable
data class NewCanteen (
    @SerialName("canteenname")
    val canteenName: String,
    val image: String? = null
)

// Store counter
@Serializable
data class StoreCountDto(
    val count: Int = 0
)

@Serializable
data class CanteenWithStoreCount(
    @SerialName("canteenid") val canteenId: Int,
    @SerialName("canteenname") val canteenName: String,
    val image: String? = null,
    val store: List<StoreCountDto> = emptyList()
) {
    val storeCount: Int get() = store.firstOrNull()?.count ?: 0
}