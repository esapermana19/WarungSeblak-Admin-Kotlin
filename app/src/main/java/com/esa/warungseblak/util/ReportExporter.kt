package com.esa.warungseblak.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.esa.warungseblak.data.model.ReportData
import com.esa.warungseblak.data.model.Transaction
import java.io.File

object ReportExporter {

    fun exportToCsvAndShare(
        context: Context,
        startDate: String,
        endDate: String,
        report: ReportData?,
        transactions: List<Transaction>
    ): Result<Unit> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeStart = startDate.replace("/", "-")
            val safeEnd = endDate.replace("/", "-")
            val file = File(exportDir, "laporan_warung_${safeStart}_${safeEnd}.csv")

            val sb = StringBuilder()
            // UTF-8 BOM so Microsoft Excel detects UTF-8 encoding automatically
            sb.append('\uFEFF')

            sb.appendLine("LAPORAN PENJUALAN WARUNG SEBLAK")
            sb.appendLine("Periode,${escapeCsv("$startDate s/d $endDate")}")
            if (report != null) {
                sb.appendLine("Omzet (Selesai),${report.total_revenue}")
                sb.appendLine("Pesanan Selesai,${report.completed_count}")
                sb.appendLine("Rata-rata Order,${report.avg_order}")
                sb.appendLine("Dalam Proses,${report.pending_count}")
                sb.appendLine("Dibatalkan,${report.cancelled_count}")
            }
            sb.appendLine()

            sb.appendLine("RIWAYAT TRANSAKSI")
            sb.appendLine("ID Transaksi,Waktu,Pelanggan,Tipe,Level,Kuah,Menu,Total,Catatan,Status,Sumber")
            transactions.forEach { tx ->
                sb.appendLine(
                    listOf(
                        escapeCsv(tx.trx_id),
                        escapeCsv(tx.created_at),
                        escapeCsv(tx.customer_name),
                        escapeCsv(tx.order_type),
                        escapeCsv(tx.level),
                        escapeCsv(tx.kuah),
                        escapeCsv(tx.items_summary),
                        tx.total.toString(),
                        escapeCsv(tx.notes),
                        escapeCsv(tx.status),
                        escapeCsv(tx.source)
                    ).joinToString(",")
                )
            }

            file.writeText(sb.toString(), Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Laporan Warung Seblak ($startDate s/d $endDate)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Bagikan / Simpan Laporan Excel (CSV)")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\r\n", " ").replace("\n", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
