package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.report

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

interface ReportRepository {
    suspend fun getAll(): List<Report>
    suspend fun getById(id: Int): Report?
    suspend fun getSavedReports(storeId: Int): List<SavedReportSummary>
    suspend fun getSalesReport(
        storeId: Int,
        startMillis: Long,
        endMillis: Long
    ): List<SalesReportRow>
    suspend fun insert(report: NewReport)
    suspend fun updateType(id: Int, type: String)
    suspend fun delete(id: Int)

    // Functions
    suspend fun getReport(reportId: Int): SavedReportDetail
    suspend fun createReport(
        storeId: Int,
        title: String,
        type: ReportType,
        startMilis: Long,
        endMilis: Long
    )

    suspend fun updateReport(reportId: Int, title: String, type: ReportType)
    suspend fun deleteReport(reportId: Int)
}

class ReportRepositoryImpl (
    private val client: SupabaseClient
): ReportRepository {

    override suspend fun getAll(): List<Report> =
        client.from("report")
            .select()
            .decodeList<Report>()

    override suspend fun getById(id: Int): Report? =
        client.from("report")
            .select { filter { eq("reportid", id) } }
            .decodeSingleOrNull<Report>()

    override suspend fun getSavedReports(storeId: Int): List<SavedReportSummary> =
        client.postgrest.rpc(
            "get_store_reports",
            StoreReportsParams(storeId)
        ).decodeList<SavedReportSummary>()

    override suspend fun getSalesReport(
        storeId: Int,
        startMillis: Long,
        endMillis: Long
    ): List<SalesReportRow> =
        client.postgrest.rpc(
            "get_sales_report",
            SalesReportParams(storeId, startMillis, endMillis)
        ).decodeList<SalesReportRow>()

    override suspend fun insert(report: NewReport) {
        client.from("report")
            .insert(report)
    }

    override suspend fun updateType(id: Int, type: String) {
        client.from("report")
            .update({ set("reporttype", type) }) {
                filter { eq("reportid", id) }
            }
    }

    override suspend fun delete(id: Int) {
        client.from("report")
            .delete {
                filter { eq("reportid", id) }
            }
    }

    // Functions
    override suspend fun getReport(reportId: Int): SavedReportDetail =
        client.postgrest.rpc(
            "get_report",
            buildJsonObject { put("p_report_id", reportId) }
        ).decodeList<SavedReportDetail>().firstOrNull()
            ?: throw NoSuchElementException("Report not found")

    override suspend fun createReport(
        storeId: Int,
        title: String,
        type: ReportType,
        startMilis: Long,
        endMilis: Long
    ) {
        client.postgrest.rpc(
            "save_report",
            buildJsonObject {
                put("p_store_id", storeId)
                put("p_title", title)
                put("p_type", type.name)
                put("p_start_ms", startMilis)
                put("p_end_ms", endMilis)
            }
        )
    }

    override suspend fun updateReport(
        reportId: Int,
        title: String,
        type: ReportType
    ) {
        client.postgrest.rpc(
            "update_report",
            buildJsonObject {
                put("p_report_id", reportId)
                put("p_title", title)
                put("p_type", type.name)
            }
        )
    }

    override suspend fun deleteReport(reportId: Int) {
        client.postgrest.rpc(
            "delete_report",
            buildJsonObject { put("p_report_id", reportId) }
        )
    }
}