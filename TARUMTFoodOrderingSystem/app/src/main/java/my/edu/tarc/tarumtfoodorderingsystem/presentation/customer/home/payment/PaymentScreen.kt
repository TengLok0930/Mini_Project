package my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import my.edu.tarc.tarumtfoodorderingsystem.presentation.customer.home.cart.CustomerCartItem
import my.edu.tarc.tarumtfoodorderingsystem.ui.components.AppActionButton
import my.edu.tarc.tarumtfoodorderingsystem.ui.components.AppTopBar

@Composable
fun PaymentScreen(
    uiState: PaymentUiState,
    onAction: (PaymentAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = colors.background,
        topBar = {
            AppTopBar(
                title = "Payment",
                subtitle = uiState.cart.storeSubtitle,
                onBackClick = {
                    onAction(PaymentAction.BackClicked)
                }
            )
        },
        bottomBar = {
            Surface(
                color = colors.background
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.navigationBars.only(
                                WindowInsetsSides.Bottom
                            )
                        )
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AppActionButton(
                        title = "Pay " + formatPaymentAmount(
                            uiState.totalToPayInSen
                        ),
                        enabled = uiState.canPay,
                        isLoading = uiState.isPlacingOrder,
                        onClick = {
                            onAction(PaymentAction.PayClicked)
                        },
                        modifier = Modifier.widthIn(
                            max = 560.dp
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = 20.dp,
                    vertical = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item(key = "summary_heading") {
                    PaymentSectionHeading(
                        title = "Order summary"
                    )
                }

                item(key = "order_summary") {
                    PaymentOrderSummary(
                        uiState = uiState
                    )
                }

                item(key = "voucher") {
                    PaymentVoucherDropdown(
                        uiState = uiState,
                        onAction = onAction
                    )
                }

                val checkoutMessage =
                    uiState.voucherIssue ?: uiState.checkoutError

                if (checkoutMessage != null) {
                    item(key = "checkout_error") {
                        Text(
                            text = checkoutMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error
                        )
                    }
                }

                item(key = "method_heading") {
                    PaymentSectionHeading(
                        title = "Payment method",
                        modifier = Modifier.padding(
                            top = 6.dp
                        )
                    )
                }

                item(key = "payment_methods") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PaymentMethod.values().forEach { method ->
                            PaymentMethodRow(
                                method = method,
                                selected = uiState.selectedMethod == method,
                                onClick = {
                                    onAction(
                                        PaymentAction.PaymentMethodSelected(
                                            method = method
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentSectionHeading(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.secondary,
        modifier = modifier
    )
}

@Composable
private fun PaymentOrderSummary(
    uiState: PaymentUiState
) {
    val colors = MaterialTheme.colorScheme

    val discountColor = if (colors.background.luminance() < 0.5f) {
        Color(0xFF9FE3B3)
    } else {
        Color(0xFF1B6A32)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (uiState.cart.items.isEmpty()) {
                Text(
                    text = "Your cart is empty.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }

            uiState.cart.items.forEach { item ->
                PaymentOrderLine(
                    item = item
                )
            }

            HorizontalDivider(
                color = colors.outlineVariant
            )

            PaymentAmountRow(
                label = "Subtotal",
                amount = formatPaymentAmount(
                    uiState.cart.subtotalInSen
                ),
                labelColor = colors.onSurfaceVariant,
                amountColor = colors.onSurface
            )

            if (
                uiState.appliedVoucher != null &&
                uiState.voucherIssue == null
            ) {
                PaymentAmountRow(
                    label = "${uiState.appliedVoucher.code} discount",
                    amount = "− " + formatPaymentAmount(
                        uiState.discountInSen
                    ),
                    labelColor = discountColor,
                    amountColor = discountColor
                )
            }

            PaymentAmountRow(
                label = "Total to pay",
                amount = formatPaymentAmount(
                    uiState.totalToPayInSen
                ),
                labelColor = colors.onSurface,
                amountColor = discountColor,
                emphasized = true
            )
        }
    }
}

@Composable
private fun PaymentOrderLine(
    item: CustomerCartItem
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${item.quantity} × ${item.name}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface
            )

            item.drinkSummary?.let { summary ->
                Text(
                    text = "Drink: $summary",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            if (item.remarks.isNotBlank()) {
                Text(
                    text = "Remarks: ${item.remarks}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }

        Text(
            text = formatPaymentAmount(
                item.lineTotalInSen
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurface
        )
    }
}

@Composable
private fun PaymentAmountRow(
    label: String,
    amount: String,
    labelColor: Color,
    amountColor: Color,
    emphasized: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (emphasized) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (emphasized) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            },
            color = labelColor,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = amount,
            style = if (emphasized) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (emphasized) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            },
            color = amountColor
        )
    }
}

@Composable
private fun PaymentMethodRow(
    method: PaymentMethod,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton
            ),
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceVariant,
        border = if (selected) {
            BorderStroke(
                width = 1.dp,
                color = colors.secondary
            )
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 56.dp)
                .padding(
                    horizontal = 16.dp,
                    vertical = 12.dp
                ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                modifier = Modifier.size(20.dp)
            )

            Text(
                text = method.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) {
                    FontWeight.Bold
                } else {
                    FontWeight.Normal
                },
                color = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentVoucherDropdown(
    uiState: PaymentUiState,
    onAction: (PaymentAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val applied = uiState.appliedVoucher
    val vouchers = uiState.availableVouchers
    val canOpen = vouchers.isNotEmpty() && uiState.cart.items.isNotEmpty()

    val fieldText = when {
        applied != null -> applied.code
        uiState.isLoadingVouchers && vouchers.isEmpty() -> "Loading vouchers…"
        vouchers.isEmpty() -> "No vouchers available"
        else -> "Select a voucher"
    }

    ExposedDropdownMenuBox(
        expanded = expanded && canOpen,
        onExpandedChange = { if (canOpen) expanded = it }
    ) {
        OutlinedTextField(
            value = fieldText,
            onValueChange = {},
            readOnly = true,
            enabled = canOpen || applied != null,
            label = { Text("Voucher") },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(
                    expanded = expanded && canOpen
                )
            },
            isError = uiState.voucherIssue != null ||
                    uiState.voucherLoadError != null,
            supportingText = uiState.voucherLoadError?.let { error ->
                { Text(error) }
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )

        ExposedDropdownMenu(
            expanded = expanded && canOpen,
            onDismissRequest = { expanded = false }
        ) {
            if (applied != null) {
                DropdownMenuItem(
                    text = { Text("No voucher") },
                    onClick = {
                        onAction(PaymentAction.VoucherSelected(null))
                        expanded = false
                    }
                )
            }

            vouchers.forEach { voucher ->
                val reason = validateVoucher(
                    voucher = voucher,
                    subtotalInSen = uiState.cart.subtotalInSen
                )

                DropdownMenuItem(
                    enabled = reason == null,
                    text = {
                        Column {
                            Text(
                                text = voucher.code,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = reason
                                    ?: voucher.type?.displayName
                                    ?: voucher.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (reason == null) {
                                    colors.onSurfaceVariant
                                } else {
                                    colors.error
                                }
                            )
                        }
                    },
                    onClick = {
                        onAction(PaymentAction.VoucherSelected(voucher))
                        expanded = false
                    }
                )
            }
        }
    }
}