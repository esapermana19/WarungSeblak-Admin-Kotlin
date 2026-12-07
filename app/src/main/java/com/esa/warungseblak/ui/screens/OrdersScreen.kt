package com.esa.warungseblak.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.esa.warungseblak.data.model.ContractConstants
import com.esa.warungseblak.data.model.Transaction
import com.esa.warungseblak.ui.components.EmptyStateView
import com.esa.warungseblak.ui.components.ErrorBanner
import com.esa.warungseblak.ui.components.FilterChipPill
import com.esa.warungseblak.ui.components.FlatCard
import com.esa.warungseblak.ui.components.StatusBadge
import com.esa.warungseblak.ui.theme.StatusProcessingBg
import com.esa.warungseblak.ui.theme.StatusProcessingText
import com.esa.warungseblak.ui.theme.WarungBg
import com.esa.warungseblak.ui.theme.WarungBorder
import com.esa.warungseblak.ui.theme.WarungRed
import com.esa.warungseblak.ui.theme.WarungSurface
import com.esa.warungseblak.ui.theme.WarungTextPrimary
import com.esa.warungseblak.ui.theme.WarungTextSecondary
import com.esa.warungseblak.ui.viewmodel.OrdersViewModel
import com.esa.warungseblak.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    viewModel: OrdersViewModel,
    onOpenManualOrder: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    var skippedFirstResume by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (skippedFirstResume) {
                    viewModel.refreshOnResume()
                } else {
                    skippedFirstResume = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val filters = listOf("Semua") + ContractConstants.ORDER_STATUSES
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    val filteredOrders = if (state.statusFilter == "Semua") {
        state.orders
    } else {
        state.orders.filter { it.status == state.statusFilter }
    }
    val selectableIds = filteredOrders
        .filter {
            it.status != ContractConstants.STATUS_SELESAI &&
                it.status != ContractConstants.STATUS_DIBATALKAN
        }
        .map { it.trx_id }
        .toSet()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarungBg)
    ) {
        // Header
        Surface(
            color = WarungSurface,
            shadowElevation = 0.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pesanan",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarungTextPrimary
                        )
                        Text(
                            text = "Hari ini (${state.orders.size} transaksi)",
                            fontSize = 12.sp,
                            color = WarungTextSecondary
                        )
                    }
                    IconButton(onClick = { viewModel.refreshOrders() }) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Muat ulang",
                            tint = WarungTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = onOpenManualOrder,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarungRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kasir", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filters.forEach { filter ->
                        FilterChipPill(
                            label = filter,
                            selected = state.statusFilter == filter,
                            onClick = { viewModel.setStatusFilter(filter) }
                        )
                    }
                }
                HorizontalDivider(color = WarungBorder, thickness = 1.dp)
            }
        }

        if (state.isLoading) {
            LinearProgressIndicator(
                color = WarungRed,
                trackColor = WarungBorder,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (state.bannerMessage != null) {
            Surface(
                color = StatusProcessingBg,
                border = BorderStroke(1.dp, StatusProcessingText.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = StatusProcessingText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.bannerMessage!!,
                        color = StatusProcessingText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { viewModel.clearBanner() },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Tutup",
                            tint = StatusProcessingText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (state.errorMessage != null) {
            ErrorBanner(
                message = state.errorMessage!!,
                onRetry = { viewModel.refreshOrders() },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        if (!selectionMode && selectableIds.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daftar Pesanan (${filteredOrders.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = WarungTextSecondary,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        selectionMode = true
                        selectedIds = emptySet()
                    },
                    border = BorderStroke(1.dp, WarungBorder),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Pilih",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = WarungTextPrimary
                    )
                }
            }
        }

        if (selectionMode) {
            val allSelected = selectableIds.isNotEmpty() && selectedIds.containsAll(selectableIds)
            Surface(
                color = WarungSurface,
                border = BorderStroke(1.dp, WarungBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            selectionMode = false
                            selectedIds = emptySet()
                        }
                    ) {
                        Text("Batal", color = WarungTextSecondary, fontSize = 13.sp)
                    }
                    TextButton(
                        onClick = {
                            selectedIds = if (allSelected) emptySet() else selectableIds
                        }
                    ) {
                        Text(
                            text = if (allSelected) "Batal Semua" else "Pilih Semua",
                            color = WarungTextPrimary,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            viewModel.markOrdersCompleted(selectedIds) {
                                selectionMode = false
                                selectedIds = emptySet()
                            }
                        },
                        enabled = selectedIds.isNotEmpty() && !state.isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarungRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Selesai (${selectedIds.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = { viewModel.refreshOrders() },
            modifier = Modifier.fillMaxSize()
        ) {
            if (!state.isLoading && filteredOrders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        title = "Belum ada pesanan",
                        subtitle = if (state.statusFilter == "Semua") {
                            "Pesanan dari Web Pelanggan atau Kasir akan muncul di sini."
                        } else {
                            "Tidak ada pesanan dengan status ${state.statusFilter}."
                        },
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        actionLabel = "Muat Ulang",
                        onAction = { viewModel.refreshOrders() }
                    )
                }
            } else {
                val listState = rememberLazyListState()
                val topTrxId = filteredOrders.firstOrNull()?.trx_id
                LaunchedEffect(topTrxId) {
                    if (topTrxId != null && listState.firstVisibleItemIndex <= 2) {
                        listState.animateScrollToItem(0)
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredOrders, key = { it.trx_id }) { order ->
                        val canSelect = order.status != ContractConstants.STATUS_SELESAI &&
                            order.status != ContractConstants.STATUS_DIBATALKAN
                        val isChecked = order.trx_id in selectedIds
                        OrderListItem(
                            order = order,
                            selectionMode = selectionMode,
                            canSelect = canSelect,
                            isChecked = isChecked,
                            onToggleSelect = {
                                selectedIds = if (isChecked) {
                                    selectedIds - order.trx_id
                                } else {
                                    selectedIds + order.trx_id
                                }
                            },
                            onClick = { viewModel.selectOrder(order) }
                        )
                    }
                }
            }
        }
    }

    val selectedOrder = state.selectedOrder
    if (selectedOrder != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectOrder(null) },
            sheetState = sheetState,
            containerColor = WarungSurface
        ) {
            OrderDetailSheetContent(
                order = selectedOrder,
                isSubmitting = state.isSubmitting,
                onUpdateStatus = { newStatus ->
                    viewModel.updateOrderStatus(selectedOrder.trx_id, newStatus)
                },
                onClose = { viewModel.selectOrder(null) }
            )
        }
    }
}

@Composable
private fun OrderListItem(
    order: Transaction,
    selectionMode: Boolean,
    canSelect: Boolean,
    isChecked: Boolean,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit
) {
    val typeIcon = when (order.order_type) {
        "Delivery" -> Icons.Outlined.DeliveryDining
        "Takeaway" -> Icons.Outlined.ShoppingBag
        else -> Icons.Outlined.Restaurant
    }
    val timeOnly = order.created_at.substringAfter(" ", order.created_at).take(5)

    FlatCard(
        onClick = {
            if (selectionMode) {
                if (canSelect) onToggleSelect()
            } else {
                onClick()
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode && canSelect) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = WarungRed,
                        checkmarkColor = Color.White
                    )
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        color = com.esa.warungseblak.ui.theme.WarungRedLight,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = typeIcon,
                    contentDescription = order.order_type,
                    tint = WarungRed,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = order.customer_name.ifBlank { "Pelanggan" },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarungTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${order.order_type} \u2022 $timeOnly \u2022 ${order.source}",
                    fontSize = 12.sp,
                    color = WarungTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (order.items_summary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = order.items_summary,
                        fontSize = 12.sp,
                        color = WarungTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatRupiah(order.total),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarungTextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                StatusBadge(status = order.status)
            }
        }
    }
}

@Composable
private fun OrderDetailSheetContent(
    order: Transaction,
    isSubmitting: Boolean,
    onUpdateStatus: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val parsedItems = Formatters.parseItemsJson(order.items_json)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = order.trx_id,
                    fontSize = 13.sp,
                    color = WarungTextSecondary
                )
                Text(
                    text = order.customer_name.ifBlank { "Pelanggan" },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarungTextPrimary
                )
            }
            StatusBadge(status = order.status)
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlatCard {
            Column(modifier = Modifier.padding(12.dp)) {
                DetailRow("Tipe Pesanan", "${order.order_type} (${order.source})")
                DetailRow("Level Pedas", order.level)
                DetailRow("Kuah", order.kuah)
                if (order.notes.isNotBlank()) {
                    DetailRow("Catatan", order.notes)
                }
                DetailRow("Waktu Masuk", order.created_at)
                if (order.customer_wa.isNotBlank()) {
                    DetailRow("WhatsApp", order.customer_wa)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            Formatters.openWhatsAppConfirmation(
                                context = context,
                                customerWa = order.customer_wa,
                                customerName = order.customer_name,
                                trxId = order.trx_id,
                                total = order.total,
                                status = order.status,
                                orderType = order.order_type
                            )
                        },
                        border = BorderStroke(1.dp, WarungBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WarungTextPrimary),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Chat,
                            contentDescription = null,
                            tint = WarungRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Chat WA", fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Rincian Menu",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = WarungTextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))

        FlatCard {
            Column(modifier = Modifier.padding(12.dp)) {
                if (parsedItems.isNotEmpty()) {
                    parsedItems.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.qty}x ${item.name}",
                                fontSize = 13.sp,
                                color = WarungTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = Formatters.formatRupiah(item.subtotal),
                                fontSize = 13.sp,
                                color = WarungTextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (index < parsedItems.lastIndex) {
                            HorizontalDivider(color = WarungBorder, thickness = 1.dp)
                        }
                    }
                } else {
                    Text(
                        text = order.items_summary.ifBlank { "-" },
                        fontSize = 13.sp,
                        color = WarungTextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = WarungBorder, thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Total",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarungTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = Formatters.formatRupiah(order.total),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarungRed
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Ubah Status Pesanan",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = WarungTextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (order.status == ContractConstants.STATUS_MENUNGGU) {
                Button(
                    onClick = { onUpdateStatus(ContractConstants.STATUS_DIPROSES) },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD97706),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Proses Pesanan")
                }
            }
            if (order.status == ContractConstants.STATUS_MENUNGGU ||
                order.status == ContractConstants.STATUS_DIPROSES
            ) {
                Button(
                    onClick = { onUpdateStatus(ContractConstants.STATUS_SELESAI) },
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WarungTextPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Selesai")
                }
            }
        }

        if (order.status != ContractConstants.STATUS_DIBATALKAN &&
            order.status != ContractConstants.STATUS_SELESAI
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onUpdateStatus(ContractConstants.STATUS_DIBATALKAN) },
                enabled = !isSubmitting,
                border = BorderStroke(1.dp, WarungBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WarungTextSecondary),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Batalkan Pesanan")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onClose,
            colors = ButtonDefaults.buttonColors(
                containerColor = WarungRed,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Text("Tutup", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = WarungTextSecondary,
            modifier = Modifier.width(108.dp)
        )
        Text(
            text = value,
            fontSize = 13.sp,
            color = WarungTextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}
