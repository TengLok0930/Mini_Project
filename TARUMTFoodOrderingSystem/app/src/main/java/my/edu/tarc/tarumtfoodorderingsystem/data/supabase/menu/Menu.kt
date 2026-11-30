package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.menu

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Menu (
    @SerialName("menuid")
    val menuId: Int,
    @SerialName("storeid")
    val storeId: Int
)

@Serializable
data class NewMenu (
    @SerialName("storeid")
    val storeId: Int
)
