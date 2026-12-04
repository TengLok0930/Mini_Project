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

@Serializable
data class StoreItemSummary(
    @SerialName("itemid")
    val itemId: Int,
    @SerialName("itemname")
    val itemName: String,
    @SerialName("unitprice")
    val unitPrice: Double,
    val stock: Int,
    val sold: Int
)

@Serializable
data class StoreIdParams(
    @SerialName("p_store_id")
    val storeId: Int
)

@Serializable
data class StoreItemCount(
    @SerialName("storeid")
    val storeId: Int,
    @SerialName("food_count")
    val foodCount: Int,
    @SerialName("beverage_count")
    val beverageCount: Int
)

@Serializable
data class ItemSold(
    @SerialName("itemid")
    val itemId: Int,
    val sold: Int
)