package com.esa.warungseblak.ui.screens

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
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.esa.warungseblak.ui.components.EmptyStateView
import com.esa.warungseblak.ui.components.ErrorBanner
import com.esa.warungseblak.ui.components.FilterChipPill
import com.esa.warungseblak.ui.components.FlatCard
import com.esa.warungseblak.ui.components.StatusBadge
import com.esa.warungseblak.ui.theme.WarungBg
import com.esa.warungseblak.ui.theme.WarungBorder
import com.esa.warungseblak.ui.theme.WarungRed
import com.esa.warungseblak.ui.theme.WarungSurface
import com.esa.warungseblak.ui.theme.WarungTextPrimary
import com.esa.warungseblak.ui.theme.WarungTextSecondary
import com.esa.warungseblak.ui.viewmodel.ReportPeriod
import com.esa.warungseblak.ui.viewmodel.ReportViewModel
import com.esa.warungseblak.util.Formatters
import com.esa.warungseblak.util.ReportExporter

private enum class DatePickerTarget {
    START, END
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(viewModel: ReportViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    var activeDatePicker by remember { mutableStateOf<DatePickerTarget?>(null) }
    var exportError by remember { mutableStateOf<String?>(null) }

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
                            ReportExporter.exportToCsvAndShare(
                                context = context,
                                startDate = state.startDate,
                                endDate = state.endDate,
                                report = state.report,
                                transactions = state.transactions
                            ).onFailure { err ->
                                exportError = err.message ?: "Gagal mengekspor laporan"
                            }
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
                                    activeDatePicker = DatePickerTarget.START
                                } else {
                                    viewModel.loadReport(period)
                                }
                            }
                        )
                    }
                }

                if (state.period == ReportPeriod.CUSTOM) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DateFieldButton(
                            label = "Dari",
                            date = state.startDate,
                            onClick = { activeDatePicker = DatePickerTarget.START },
                            modifier = Modifier.weight(1f)
                        )
                        DateFieldButton(
                            label = "Sampai",
                            date = state.endDate,
                            onClick = { activeDatePicker = DatePickerTarget.END },
                            modifier = Modifier.weight(1f)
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
                    text = "Menu Terlaris",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarungTextPrimary
                )

                FlatCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (report.top_items.isEmpty()) {
                            Text(
                                text = "Belum ada penjualan selesai pada periode ini.",
                                fontSize = 13.sp,
                                color = WarungTextSecondary
                            )
                        } else {
                            report.top_items.forEachIndexed { index, item ->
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
                                if (index < report.top_items.lastIndex) {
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

    if (activeDatePicker != null) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { activeDatePicker = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val picked = Formatters.epochMillisToIsoDate(millis)
                            when (activeDatePicker) {
                                DatePickerTarget.START -> viewModel.loadCustomRange(picked, state.endDate)
                                DatePickerTarget.END -> viewModel.loadCustomRange(state.startDate, picked)
                                null -> Unit
                            }
                        }
                        activeDatePicker = null
                    }
                ) {
                    Text("Pilih", color = WarungRed, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePicker = null }) {
                    Text("Batal", color = WarungTextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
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
