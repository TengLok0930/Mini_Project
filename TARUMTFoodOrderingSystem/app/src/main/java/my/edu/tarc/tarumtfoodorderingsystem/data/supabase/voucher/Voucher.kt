package my.edu.tarc.tarumtfoodorderingsystem.data.supabase.voucher

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class VoucherType(
    val dbValue: String,
    val displayName: String,
    val fixedDiscountInSen: Long,
    val percentageOff: Int,
    val minimumSpendInSen: Long
) {
    OFF2("OFF2", "RM 2 off", 200L, 0, 1_000L),
    OFF5("OFF5", "RM 5 off", 500L, 0, 1_500L),
    DISCOUNT5("DISCOUNT5", "5% off", 0L, 5, 1_000L),
    DISCOUNT10("DISCOUNT10", "10% off", 0L, 10, 1_000L);

    companion object {
        fun fromDb(value: String): VoucherType? =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) }
    }
}

@Serializable
data class Voucher(
    @SerialName("voucherid")
    val voucherId: Int,
    @SerialName("redeemcode")
    val redeemCode: String,
    val description: String,
    @SerialName("vouchertype")
    val voucherType: String,
    @SerialName("ownby")
    val ownBy: Int
) {
    val code: String get() = redeemCode
    val type: VoucherType? get() = VoucherType.fromDb(voucherType)
}