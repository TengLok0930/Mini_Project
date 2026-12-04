package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.payment

import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.voucher.Voucher

sealed interface PaymentAction {

    data object BackClicked : PaymentAction

    data class PaymentMethodSelected(
        val method: PaymentMethod
    ) : PaymentAction

    data class VoucherSelected(
        val voucher: Voucher?
    ) : PaymentAction

    data object PayClicked : PaymentAction
}