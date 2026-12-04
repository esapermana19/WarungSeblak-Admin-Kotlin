package com.esa.warungseblak.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.esa.warungseblak.data.model.ReportData
import com.esa.warungseblak.data.model.Transaction
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportResult(
    val fileName: String,
    val uri: Uri
)

object ReportExporter {

    const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    fun defaultFileName(startDate: String, endDate: String): String {
        val safeStart = startDate.replace("/", "-")
        val safeEnd = endDate.replace("/", "-")
        return "laporan_warung_${safeStart}_${safeEnd}.xlsx"
    }

    fun writeXlsxToUri(
        context: Context,
        uri: Uri,
        fileName: String,
        startDate: String,
        endDate: String,
        report: ReportData?,
        transactions: List<Transaction>
    ): Result<ExportResult> {
        return try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                writeXlsxZip(out, startDate, endDate, report, transactions)
            } ?: throw IllegalStateException("Gagal menulis file ke folder yang dipilih")

            Result.success(ExportResult(fileName = fileName, uri = uri))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openExportedFile(context: Context, uri: Uri): Result<Unit> {
        return try {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, XLSX_MIME)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(viewIntent, "Buka Laporan Excel"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun writeXlsxZip(
        outputStream: OutputStream,
        startDate: String,
        endDate: String,
        report: ReportData?,
        transactions: List<Transaction>
    ) {
        ZipOutputStream(outputStream).use { zip ->
            addZipEntry(zip, "[Content_Types].xml", contentTypesXml())
            addZipEntry(zip, "_rels/.rels", rootRelsXml())
            addZipEntry(zip, "xl/workbook.xml", workbookXml())
            addZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            addZipEntry(zip, "xl/styles.xml", stylesXml())
            addZipEntry(zip, "xl/worksheets/sheet1.xml", sheet1Xml(startDate, endDate, report, transactions))
        }
    }

    private fun addZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Laporan Warung" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="&quot;Rp &quot;#,##0"/>
  </numFmts>
  <fonts count="5">
    <font><sz val="10"/><color rgb="FF1F2937"/><name val="Calibri"/></font>
    <font><b/><sz val="14"/><color rgb="FFAB0E0E"/><name val="Calibri"/></font>
    <font><sz val="10"/><color rgb="FF6B7280"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF1F2937"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="10"/><color rgb="FFAB0E0E"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFAB0E0E"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFF8F9FA"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFE5E7EB"/></left>
      <right style="thin"><color rgb="FFE5E7EB"/></right>
      <top style="thin"><color rgb="FFE5E7EB"/></top>
      <bottom style="thin"><color rgb="FFE5E7EB"/></bottom>
      <diagonal/>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="9">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="3" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="0" fontId="4" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="left" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment vertical="center" wrapText="1"/></xf>
    <xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="5" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""

    private fun sheet1Xml(
        startDate: String,
        endDate: String,
        report: ReportData?,
        transactions: List<Transaction>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.appendLine("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")

        // Generous column widths
        val widths = listOf(20, 20, 22, 14, 10, 14, 38, 16, 24, 14, 12)
        sb.appendLine("""  <cols>""")
        widths.forEachIndexed { idx, w ->
            val colNum = idx + 1
            sb.appendLine("""    <col min="$colNum" max="$colNum" width="$w" customWidth="1"/>""")
        }
        sb.appendLine("""  </cols>""")

        sb.appendLine("""  <sheetData>""")
        var rowIdx = 1

        // Title
        sb.appendLine(rowXml(rowIdx++, 28, listOf(strCell(1, rowIdx - 1, "LAPORAN PENJUALAN WARUNG SEBLAK", 1))))
        sb.appendLine(rowXml(rowIdx++, 20, listOf(strCell(1, rowIdx - 1, "Periode: $startDate s/d $endDate", 2))))
        rowIdx++ // Blank spacer row

        if (report != null) {
            sb.appendLine(rowXml(rowIdx++, 22, listOf(strCell(1, rowIdx - 1, "RINGKASAN LAPORAN", 3))))
            sb.appendLine(
                rowXml(
                    rowIdx++,
                    22,
                    listOf(
                        strCell(1, rowIdx - 1, "Keterangan", 4),
                        strCell(2, rowIdx - 1, "Nilai", 4)
                    )
                )
            )
            sb.appendLine(rowXml(rowIdx++, 20, listOf(strCell(1, rowIdx - 1, "Omzet (Selesai)", 6), numCell(2, rowIdx - 1, report.total_revenue, 8))))
            sb.appendLine(rowXml(rowIdx++, 20, listOf(strCell(1, rowIdx - 1, "Pesanan Selesai", 6), numCell(2, rowIdx - 1, report.completed_count, 5))))
            sb.appendLine(rowXml(rowIdx++, 20, listOf(strCell(1, rowIdx - 1, "Rata-rata Order", 6), numCell(2, rowIdx - 1, report.avg_order, 7))))
            sb.appendLine(rowXml(rowIdx++, 20, listOf(strCell(1, rowIdx - 1, "Dalam Proses", 6), numCell(2, rowIdx - 1, report.pending_count, 5))))
            sb.appendLine(rowXml(rowIdx++, 20, listOf(strCell(1, rowIdx - 1, "Dibatalkan", 6), numCell(2, rowIdx - 1, report.cancelled_count, 5))))
            rowIdx++ // Blank spacer row

            val top10 = report.top_items.take(10)
            if (top10.isNotEmpty()) {
                sb.appendLine(rowXml(rowIdx++, 22, listOf(strCell(1, rowIdx - 1, "MENU TERLARIS (TOP 10)", 3))))
                sb.appendLine(
                    rowXml(
                        rowIdx++,
                        22,
                        listOf(
                            strCell(1, rowIdx - 1, "No", 4),
                            strCell(2, rowIdx - 1, "Nama Menu", 4),
                            strCell(3, rowIdx - 1, "Terjual", 4),
                            strCell(4, rowIdx - 1, "Pendapatan", 4)
                        )
                    )
                )
                top10.forEachIndexed { idx, item ->
                    val r = rowIdx++
                    sb.appendLine(
                        rowXml(
                            r,
                            20,
                            listOf(
                                numCell(1, r, idx + 1, 5),
                                strCell(2, r, item.name, 5),
                                strCell(3, r, "${item.qty}x", 5),
                                numCell(4, r, item.revenue, 8)
                            )
                        )
                    )
                }
                rowIdx++ // Blank spacer row
            }
        }

        // Riwayat Transaksi
        sb.appendLine(rowXml(rowIdx++, 22, listOf(strCell(1, rowIdx - 1, "RIWAYAT TRANSAKSI (${transactions.size})", 3))))
        val txHeaders = listOf("ID Transaksi", "Waktu", "Pelanggan", "Tipe", "Level", "Kuah", "Menu", "Total", "Catatan", "Status", "Sumber")
        val headerRow = rowIdx++
        sb.appendLine(
            rowXml(
                headerRow,
                22,
                txHeaders.mapIndexed { idx, title -> strCell(idx + 1, headerRow, title, 4) }
            )
        )

        transactions.forEach { tx ->
            val r = rowIdx++
            sb.appendLine(
                rowXml(
                    r,
                    24,
                    listOf(
                        strCell(1, r, tx.trx_id, 5),
                        strCell(2, r, tx.created_at, 5),
                        strCell(3, r, tx.customer_name, 5),
                        strCell(4, r, tx.order_type, 5),
                        strCell(5, r, tx.level, 5),
                        strCell(6, r, tx.kuah, 5),
                        strCell(7, r, tx.items_summary, 5),
                        numCell(8, r, tx.total, 8),
                        strCell(9, r, tx.notes, 5),
                        strCell(10, r, tx.status, 5),
                        strCell(11, r, tx.source, 5)
                    )
                )
            )
        }

        sb.appendLine("""  </sheetData>""")
        sb.appendLine("""</worksheet>""")
        return sb.toString()
    }

    private fun rowXml(rowNum: Int, height: Int, cells: List<String>): String {
        return """    <row r="$rowNum" ht="$height" customHeight="1">${cells.joinToString("")}</row>"""
    }

    private fun strCell(colIndex: Int, rowNum: Int, value: String, styleId: Int): String {
        val ref = "${colLetter(colIndex)}$rowNum"
        return """<c r="$ref" t="inlineStr" s="$styleId"><is><t>${escapeXml(value)}</t></is></c>"""
    }

    private fun numCell(colIndex: Int, rowNum: Int, value: Int, styleId: Int): String {
        val ref = "${colLetter(colIndex)}$rowNum"
        return """<c r="$ref" t="n" s="$styleId"><v>$value</v></c>"""
    }

    private fun colLetter(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(value: String): String {
        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
            .replace("\r\n", " ")
            .replace("\n", " ")
    }
}
