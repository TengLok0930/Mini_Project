package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.payment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import my.edu.tarc.tarumtfoodorderingsystem.data.local.UserPreferencesRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order.OrderRepository
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order.PlaceOrderItem
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order.PlaceOrderParams
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.order.PlacedOrder
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.voucher.Voucher
import my.edu.tarc.tarumtfoodorderingsystem.data.supabase.voucher.VoucherRepository
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.cart.CartUiState
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.cart.CustomerCartItem
import kotlin.coroutines.cancellation.CancellationException

enum class PaymentMethod(
    val displayName: String
) {
    TOUCH_N_GO_EWALLET("Touch and Go e-Wallet"),
    FPX("Online banking (FPX)")
}

data class PaymentUiState(
    val cart: CartUiState,
    val selectedMethod: PaymentMethod = PaymentMethod.TOUCH_N_GO_EWALLET,
    val appliedVoucher: Voucher? = null,
    val availableVouchers: List<Voucher> = emptyList(),
    val isLoadingVouchers: Boolean = false,
    val voucherLoadError: String? = null,
    val discountInSen: Long = 0L,
    val voucherIssue: String? = null,
    val checkoutError: String? = null,
    val isPlacingOrder: Boolean = false
) {
    val totalToPayInSen: Long
        get() = (cart.subtotalInSen - discountInSen).coerceAtLeast(0L)

    val canPay: Boolean
        get() = cart.canProceedToPayment &&
                cart.subtotalInSen > 0L &&
                voucherIssue == null &&
                !isPlacingOrder
}

private data class PaymentFormState(
    val selectedMethod: PaymentMethod = PaymentMethod.TOUCH_N_GO_EWALLET,
    val appliedVoucher: Voucher? = null,
    val availableVouchers: List<Voucher> = emptyList(),
    val isLoadingVouchers: Boolean = false,
    val voucherLoadError: String? = null,
    val checkoutError: String? = null,
    val isPlacingOrder: Boolean = false,
    val lastValidationAtMillis: Long = System.currentTimeMillis()
)

class PaymentViewModel(
    private val cartState: StateFlow<CartUiState>,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val voucherRepository: VoucherRepository,
    private val orderRepository: OrderRepository
) : ViewModel() {

    private var paymentSubmitted = false

    fun allowPaymentRetry() {
        paymentSubmitted = false
    }

    private val formState = MutableStateFlow(PaymentFormState())

    val uiState: StateFlow<PaymentUiState> = combine(
        cartState,
        formState
    ) { cart, form ->
        buildUiState(cart = cart, form = form)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = buildUiState(
            cart = cartState.value,
            form = formState.value
        )
    )

    fun refreshValidation() {
        formState.update {
            it.copy(lastValidationAtMillis = System.currentTimeMillis())
        }
        loadVouchers()
    }

    private fun loadVouchers() {
        viewModelScope.launch {
            formState.update {
                it.copy(isLoadingVouchers = true, voucherLoadError = null)
            }

            try {
                val userId = userPreferencesRepository.userId.first() ?: 0
                val vouchers = if (userId > 0) {
                    voucherRepository.getByOwner(userId)
                } else {
                    emptyList()
                }

                formState.update { form ->
                    form.copy(
                        availableVouchers = vouchers,
                        // Drop an applied voucher that is no longer available.
                        appliedVoucher = form.appliedVoucher?.takeIf { applied ->
                            vouchers.any { it.voucherId == applied.voucherId }
                        },
                        isLoadingVouchers = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                formState.update {
                    it.copy(
                        isLoadingVouchers = false,
                        voucherLoadError = "Unable to load your vouchers."
                    )
                }
            }
        }
    }

    fun onAction(action: PaymentAction) {
        when (action) {
            is PaymentAction.PaymentMethodSelected -> {
                formState.update {
                    it.copy(selectedMethod = action.method, checkoutError = null)
                }
            }

            is PaymentAction.VoucherSelected -> {
                formState.update {
                    it.copy(appliedVoucher = action.voucher, checkoutError = null)
                }
            }

            PaymentAction.BackClicked,
            PaymentAction.PayClicked -> {
                // Handled by PaymentRoute.
            }
        }
    }

    /** Creates the order, payment (PENDING), item rows and receipt. */
    suspend fun placeOrder(): PlacedOrder? {
        if (paymentSubmitted) return null

        val current = buildUiState(
            cart = cartState.value,
            form = formState.value
        )

        if (!current.canPay) {
            formState.update {
                it.copy(
                    checkoutError = current.voucherIssue
                        ?: "Your cart is unavailable or contains invalid quantities.",
                    lastValidationAtMillis = System.currentTimeMillis()
                )
            }
            return null
        }

        val userId = userPreferencesRepository.userId.first() ?: 0

        if (userId <= 0) {
            formState.update {
                it.copy(
                    checkoutError = "Your session has expired. " +
                            "Please log out and sign in again."
                )
            }
            return null
        }

        paymentSubmitted = true
        formState.update { it.copy(isPlacingOrder = true, checkoutError = null) }

        return try {
            val placed = orderRepository.placeOrder(
                PlaceOrderParams(
                    userId = userId,
                    storeId = current.cart.storeId,
                    method = current.selectedMethod.displayName,
                    redeemCode = current.appliedVoucher?.code,
                    items = current.cart.items.map { item ->
                        PlaceOrderItem(
                            itemId = item.menuItemId,
                            quantity = item.quantity,
                            remark = remarkFor(item)
                        )
                    }
                )
            )

            formState.update { it.copy(isPlacingOrder = false) }
            placed
        } catch (e: CancellationException) {
            paymentSubmitted = false
            formState.update { it.copy(isPlacingOrder = false) }
            throw e
        } catch (e: Exception) {
            paymentSubmitted = false
            formState.update {
                it.copy(isPlacingOrder = false, checkoutError = checkoutMessage(e))
            }
            null
        }
    }

    private fun buildUiState(
        cart: CartUiState,
        form: PaymentFormState
    ): PaymentUiState {
        val voucherIssue = form.appliedVoucher?.let { voucher ->
            validateVoucher(voucher, cart.subtotalInSen)
        }

        val discount = if (form.appliedVoucher != null && voucherIssue == null) {
            calculateDiscount(form.appliedVoucher, cart.subtotalInSen)
        } else {
            0L
        }

        return PaymentUiState(
            cart = cart,
            selectedMethod = form.selectedMethod,
            appliedVoucher = form.appliedVoucher,
            availableVouchers = form.availableVouchers,
            isLoadingVouchers = form.isLoadingVouchers,
            voucherLoadError = form.voucherLoadError,
            discountInSen = discount,
            voucherIssue = voucherIssue,
            checkoutError = form.checkoutError,
            isPlacingOrder = form.isPlacingOrder
        )
    }
}

private fun remarkFor(item: CustomerCartItem): String =
    listOfNotNull(
        item.drinkSummary?.takeIf { it.isNotBlank() },
        item.remarks.takeIf { it.isNotBlank() }
    ).joinToString(" · ")

private fun checkoutMessage(e: Exception): String {
    val text = e.message.orEmpty()

    return when {
        "not accepting orders" in text ->
            "This store is not accepting orders right now."

        "stock" in text || "no longer available" in text ->
            "Some items are out of stock. Please update your cart."

        "voucher" in text.lowercase(Locale.ROOT) || "Spend at least" in text ->
            "This voucher can no longer be used. Remove it and try again."

        else ->
            "Unable to place your order. Check your connection and try again."
    }
}

internal fun validateVoucher(
    voucher: Voucher,
    subtotalInSen: Long
): String? {
    val type = voucher.type ?: return "This voucher type is not supported."

    return if (subtotalInSen < type.minimumSpendInSen) {
        "Spend at least " +
                formatPaymentAmount(type.minimumSpendInSen) +
                " to use this voucher."
    } else {
        null
    }
}

private fun calculateDiscount(
    voucher: Voucher,
    subtotalInSen: Long
): Long {
    val type = voucher.type ?: return 0L

    val discount = if (type.percentageOff > 0) {
        BigDecimal.valueOf(subtotalInSen)
            .multiply(BigDecimal.valueOf(type.percentageOff.toLong()))
            .divide(BigDecimal.valueOf(100L), 0, RoundingMode.DOWN)
            .longValueExact()
    } else {
        type.fixedDiscountInSen
    }

    return discount.coerceIn(0L, subtotalInSen.coerceAtLeast(0L))
}

internal fun formatPaymentAmount(amountInSen: Long): String {
    return String.format(
        Locale.US,
        "RM %,.2f",
        BigDecimal.valueOf(amountInSen, 2)
    )
}