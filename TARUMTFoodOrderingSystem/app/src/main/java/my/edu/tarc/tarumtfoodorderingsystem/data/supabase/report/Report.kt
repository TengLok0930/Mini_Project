package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.report

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class ReportType(val label: String) {
    SALES_ONLY("Sales only"),
    ITEM_ONLY("Item sold counts only"),
    BOTH("Sales and item counts");

    val includesSales: Boolean get() = this != ITEM_ONLY
    val includesItems: Boolean get() = this != SALES_ONLY

    companion object {
        fun fromDb(value: String?): ReportType =
            values().firstOrNull { it.name == value } ?: BOTH
    }
}

@Serializable
data class Report (
    @SerialName("reportid")
    val reportId: Int? = null,
    @SerialName("reporttitle")
    val reportTitle: String,
    @SerialName("startdate")
    val startDate: String,
    @SerialName("enddate")
    val endDate: String,
    @SerialName("reporttype")
    val reportType: String,
    @SerialName("storeid")
    val storeId: Int
)

@Serializable
data class NewReport (
    @SerialName("reporttitle")
    val reportTitle: String,
    @SerialName("startdate")
    val startDate: String,
    @SerialName("enddate")
    val endDate: String,
    @SerialName("reporttype")
    val reportType: String,
    @SerialName("storeid")
    val storeId: Int
)

// Report Generation Function
@Serializable
data class SavedReportSummary(
    @SerialName("reportid")
    val reportId: Int,
    @SerialName("storeid")
    val storeId: Int = 0,
    @SerialName("reporttitle")
    val title: String,
    @SerialName("reporttype")
    val reportType: String,
    @SerialName("startms")
    val startMillis: Long,
    @SerialName("endms")
    val endMillis: Long
)

@Serializable
data class SavedReportDetail(
    @SerialName("reportid")
    val reportId: Int,
    @SerialName("storeid")
    val storeId: Int,
    @SerialName("reporttitle")
    val title: String,
    @SerialName("reporttype")
    val reportType: String,
    @SerialName("startms")
    val startMillis: Long,
    @SerialName("endms")
    val endMillis: Long
)

@Serializable
data class SalesReportRow(
    @SerialName("itemid")
    val itemId: Int,
    @SerialName("itemname")
    val itemName: String,
    @SerialName("itemcategory")
    val itemCategory: String,
    val sold: Long,
    val sales: Double
)

@Serializable
data class StoreReportsParams(
    @SerialName("p_store_id")
    val storeId: Int
)

@Serializable
data class SalesReportParams(
    @SerialName("p_store_id")
    val storeId: Int,
    @SerialName("p_start_ms")
    val startMillis: Long,
    @SerialName("p_end_ms")
    val endMillis: Long
)