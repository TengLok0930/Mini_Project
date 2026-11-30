package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.item

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Item (
    @SerialName("itemid")
    val itemId: Int,
    @SerialName("menuid")
    val menuId: Int,
    @SerialName("canteenid")
    val canteenId: Int,
    @SerialName("itemname")
    val itemName: String,
    @SerialName("itemtype")
    val itemType: String,
    @SerialName("itemcategory")
    val itemCategory: String,
    val stock: Int,
    @SerialName("unitprice")
    val unitPrice: Double,
    val image: String? = null
)

@Serializable
data class NewItem (
    @SerialName("menuid")
    val menuId: Int,
    @SerialName("canteenid")
    val canteenId: Int,
    @SerialName("itemname")
    val itemName: String,
    @SerialName("itemtype")
    val itemType: String,
    @SerialName("itemcategory")
    val itemCategory: String,
    val stock: Int,
    @SerialName("unitprice")
    val unitPrice: Double,
    val image: String? = null
)
