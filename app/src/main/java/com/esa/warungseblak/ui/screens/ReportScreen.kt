package com.esa.warungseblak.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.esa.warungseblak.data.model.Transaction
import com.esa.warungseblak.ui.components.EmptyStateView
import com.esa.warungseblak.ui.components.ErrorBanner
import com.esa.warungseblak.ui.components.FilterChipPill
import com.esa.warungseblak.ui.components.FlatCard
import com.esa.warungseblak.ui.components.StatusBadge
import com.esa.warungseblak.ui.theme.StatusDoneBg
import com.esa.warungseblak.ui.theme.StatusDoneText
import com.esa.warungseblak.ui.theme.WarungBg
import com.esa.warungseblak.ui.theme.WarungBorder
import com.esa.warungseblak.ui.theme.WarungRed
import com.esa.warungseblak.ui.theme.WarungSurface
import com.esa.warungseblak.ui.theme.WarungTextPrimary
import com.esa.warungseblak.ui.theme.WarungTextSecondary
import com.esa.warungseblak.ui.viewmodel.ReportPeriod
import com.esa.warungseblak.ui.viewmodel.ReportViewModel
import com.esa.warungseblak.util.ExportResult
import com.esa.warungseblak.util.Formatters
import com.esa.warungseblak.util.ReportExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(viewModel: ReportViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    var showDateRangePicker by remember { mutableStateOf(false) }
    var exportError by remember { mutableStateOf<String?>(null) }
    var exportSuccess by remember { mutableStateOf<ExportResult?>(null) }
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ReportExporter.XLSX_MIME)
    ) { uri ->
        if (uri != null) {
            val fileName = ReportExporter.defaultFileName(state.startDate, state.endDate)
            ReportExporter.writeXlsxToUri(
                context = context,
                uri = uri,
                fileName = fileName,
                startDate = state.startDate,
                endDate = state.endDate,
                report = state.report,
                transactions = state.transactions
            ).fold(
                onSuccess = { res -> exportSuccess = res },
                onFailure = { err ->
                    exportError = err.message ?: "Gagal menyimpan laporan"
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarungBg)
    ) {
        Surface(color = WarungSurface, shadowElevation = 0.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Laporan Penjualan",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarungTextPrimary
                        )
                        Text(
                            text = "${state.startDate} s/d ${state.endDate}",
                            fontSize = 12.sp,
                            color = WarungTextSecondary
                        )
                    }
                    IconButton(onClick = { viewModel.loadReport() }) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Muat ulang",
                            tint = WarungTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Button(
                        onClick = {
                            exportError = null
                            exportSuccess = null
                            val defaultName = ReportExporter.defaultFileName(
                                state.startDate,
                                state.endDate
                            )
                            createDocumentLauncher.launch(defaultName)
                        },
                        enabled = !state.isLoading && (state.report != null || state.transactions.isNotEmpty()),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarungRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Excel", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReportPeriod.entries.forEach { period ->
                        FilterChipPill(
                            label = period.label,
                            selected = state.period == period,
                            onClick = {
                                if (period == ReportPeriod.CUSTOM) {
                                    showDateRangePicker = true
                                } else {
                                    viewModel.loadReport(period)
                                }
                            }
                        )
                    }
                }

                if (state.period == ReportPeriod.CUSTOM) {
                    val labelText = if (state.startDate == state.endDate) {
                        "Tanggal: ${state.startDate}"
                    } else {
                        "Rentang: ${state.startDate} s/d ${state.endDate}"
                    }
                    DateFieldButton(
                        label = "Ketuk untuk ubah (1 tanggal atau rentang)",
                        date = labelText,
                        onClick = { showDateRangePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                    )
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

        if (exportSuccess != null) {
            Surface(
                color = StatusDoneBg,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, StatusDoneText.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircleOutline,
                        contentDescription = null,
                        tint = StatusDoneText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Laporan tersimpan (${exportSuccess!!.fileName})",
                        color = StatusDoneText,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            ReportExporter.openExportedFile(context, exportSuccess!!.uri)
                        }
                    ) {
                        Text("Buka", color = StatusDoneText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (exportError != null) {
            ErrorBanner(
                message = exportError!!,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        if (state.errorMessage != null) {
            ErrorBanner(
                message = state.errorMessage!!,
                onRetry = { viewModel.loadReport() },
                modifier = Modifier.padding(16.dp)
            )
        }

        val report = state.report
        if (report == null && !state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyStateView(
                    title = "Belum ada data laporan",
                    subtitle = "Tekan muat ulang untuk mengambil ringkasan penjualan.",
                    icon = Icons.Outlined.BarChart,
                    actionLabel = "Muat Ulang",
                    onAction = { viewModel.loadReport() }
                )
            }
        } else if (report != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Omzet (Selesai)",
                        value = Formatters.formatRupiah(report.total_revenue),
                        valueColor = WarungRed,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Pesanan Selesai",
                        value = "${report.completed_count}",
                        valueColor = WarungTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Rata-rata Order",
                        value = Formatters.formatRupiah(report.avg_order),
                        valueColor = WarungTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Proses / Batal",
                        value = "${report.pending_count} / ${report.cancelled_count}",
                        valueColor = WarungTextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Menu Terlaris (Top 10)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarungTextPrimary
                )

                val topItems = report.top_items.take(10)
                FlatCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (topItems.isEmpty()) {
                            Text(
                                text = "Belum ada penjualan selesai pada periode ini.",
                                fontSize = 13.sp,
                                color = WarungTextSecondary
                            )
                        } else {
                            topItems.forEachIndexed { index, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${index + 1}. ${item.name}",
                                        fontSize = 14.sp,
                                        color = WarungTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${item.qty}x",
                                        fontSize = 13.sp,
                                        color = WarungTextSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    )
                                    Text(
                                        text = Formatters.formatRupiah(item.revenue),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = WarungRed
                                    )
                                }
                                if (index < topItems.lastIndex) {
                                    HorizontalDivider(color = WarungBorder, thickness = 1.dp)
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Rekap Harian",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarungTextPrimary
                )

                FlatCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (report.daily_breakdown.isEmpty()) {
                            Text(
                                text = "Belum ada rekap harian pada periode ini.",
                                fontSize = 13.sp,
                                color = WarungTextSecondary
                            )
                        } else {
                            report.daily_breakdown.forEachIndexed { index, day ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = day.date,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = WarungTextPrimary
                                        )
                                        Text(
                                            text = "${day.count} pesanan selesai",
                                            fontSize = 12.sp,
                                            color = WarungTextSecondary
                                        )
                                    }
                                    Text(
                                        text = Formatters.formatRupiah(day.revenue),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = WarungRed
                                    )
                                }
                                if (index < report.daily_breakdown.lastIndex) {
                                    HorizontalDivider(color = WarungBorder, thickness = 1.dp)
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Riwayat Transaksi (${state.transactions.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarungTextPrimary
                )

                FlatCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (state.transactions.isEmpty()) {
                            Text(
                                text = "Tidak ada transaksi pada rentang tanggal ini.",
                                fontSize = 13.sp,
                                color = WarungTextSecondary
                            )
                        } else {
                            state.transactions.forEachIndexed { index, tx ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedTransaction = tx }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${tx.trx_id} \u2022 ${tx.customer_name.ifBlank { "Pelanggan" }}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = WarungTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusBadge(status = tx.status)
                                    }
                                    if (tx.items_summary.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = tx.items_summary,
                                            fontSize = 12.sp,
                                            color = WarungTextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "${tx.created_at} (${tx.order_type} \u2022 ${tx.source})",
                                            fontSize = 11.sp,
                                            color = WarungTextSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = Formatters.formatRupiah(tx.total),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = WarungRed
                                        )
                                    }
                                }
                                if (index < state.transactions.lastIndex) {
                                    HorizontalDivider(color = WarungBorder, thickness = 1.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDateRangePicker) {
        val rangePickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val startMillis = rangePickerState.selectedStartDateMillis
                        val endMillis = rangePickerState.selectedEndDateMillis
                        if (startMillis != null) {
                            val startIso = Formatters.epochMillisToIsoDate(startMillis)
                            if (endMillis != null) {
                                val endIso = Formatters.epochMillisToIsoDate(endMillis)
                                viewModel.loadCustomRange(startIso, endIso)
                            } else {
                                viewModel.loadSingleDate(startIso)
                            }
                        }
                        showDateRangePicker = false
                    },
                    enabled = rangePickerState.selectedStartDateMillis != null
                ) {
                    Text("Terapkan", color = WarungRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) {
                    Text("Batal", color = WarungTextSecondary)
                }
            }
        ) {
            DateRangePicker(
                state = rangePickerState,
                title = {
                    Text(
                        text = "Pilih Tanggal / Rentang",
                        modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                modifier = Modifier.height(460.dp)
            )
        }
    }

    val txDetail = selectedTransaction
    if (txDetail != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val parsedItems = Formatters.parseItemsJson(txDetail.items_json)
        ModalBottomSheet(
            onDismissRequest = { selectedTransaction = null },
            sheetState = sheetState,
            containerColor = WarungSurface
        ) {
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
                        Text(text = txDetail.trx_id, fontSize = 13.sp, color = WarungTextSecondary)
                        Text(
                            text = txDetail.customer_name.ifBlank { "Pelanggan" },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = WarungTextPrimary
                        )
                    }
                    StatusBadge(status = txDetail.status)
                }

                Spacer(modifier = Modifier.height(12.dp))
                FlatCard {
                    Column(modifier = Modifier.padding(12.dp)) {
                        ReportDetailRow("Tipe & Sumber", "${txDetail.order_type} (${txDetail.source})")
                        ReportDetailRow("Level Pedas", txDetail.level)
                        ReportDetailRow("Kuah", txDetail.kuah)
                        if (txDetail.notes.isNotBlank()) {
                            ReportDetailRow("Catatan", txDetail.notes)
                        }
                        ReportDetailRow("Waktu", txDetail.created_at)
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
                                        fontWeight = FontWeight.Medium,
                                        color = WarungTextPrimary
                                    )
                                }
                                if (index < parsedItems.lastIndex) {
                                    HorizontalDivider(color = WarungBorder, thickness = 1.dp)
                                }
                            }
                        } else {
                            Text(
                                text = txDetail.items_summary.ifBlank { "-" },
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
                                text = Formatters.formatRupiah(txDetail.total),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarungRed
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { selectedTransaction = null },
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
    }
}

@Composable
private fun ReportDetailRow(label: String, value: String) {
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

@Composable
private fun DateFieldButton(
    label: String,
    date: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = WarungBg,
        border = BorderStroke(1.dp, WarungBorder),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.DateRange,
                contentDescription = null,
                tint = WarungRed,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(text = label, fontSize = 10.sp, color = WarungTextSecondary)
                Text(
                    text = date,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = WarungTextPrimary
                )
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    FlatCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                fontSize = 12.sp,
                color = WarungTextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
        }
    }
}
