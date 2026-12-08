package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.example.core.detectLanguageTag
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.roundToLong

data class ParsedSpreadsheetItem(
    val name: String,
    val code: String,
    val languageTag: String,
    val unit: String,
    val salePrice: Double,
    val purchasePrice: Double?
)

data class SpreadsheetParseResult(
    val fileName: String,
    val items: List<ParsedSpreadsheetItem>,
    val skippedRows: Int
)

object ExcelCsvParser {

    fun parseUri(context: Context, uri: Uri, maxRows: Int = 20_000): SpreadsheetParseResult {
        val fileName = resolveFileName(context, uri)
        val lowerName = fileName.lowercase(Locale.ROOT)
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)

        val rows: List<List<String>> = context.contentResolver.openInputStream(uri)?.use { stream ->
            if (lowerName.endsWith(".xlsx") || mime.contains("spreadsheetml")) {
                parseXlsxRows(stream, maxRows + 5)
            } else {
                parseDelimitedRows(stream, maxRows + 5)
            }
        } ?: throw IllegalStateException("Unable to open selected file.")

        if (rows.isEmpty()) {
            return SpreadsheetParseResult(fileName, emptyList(), 0)
        }

        return mapRowsToItems(fileName, rows, maxRows)
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx) ?: "items_sheet"
            }
        }
        return uri.lastPathSegment ?: "items_sheet"
    }

    private fun parseDelimitedRows(stream: InputStream, maxRows: Int): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
            var lineCount = 0
            var delimiter: Char? = null
            while (lineCount < maxRows) {
                val rawLine = reader.readLine() ?: break
                val line = rawLine.trimStart('\uFEFF')
                if (line.isBlank()) continue
                if (delimiter == null) {
                    delimiter = when {
                        line.contains('\t') -> '\t'
                        line.contains(';') && !line.contains(',') -> ';'
                        else -> ','
                    }
                }
                rows.add(splitCsvLine(line, delimiter))
                lineCount++
            }
        }
        return rows
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString().trim())
        return result
    }

    private fun parseXlsxRows(stream: InputStream, maxRows: Int): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var firstSheetBytes: ByteArray? = null
        var preferredSheetBytes: ByteArray? = null

        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase(Locale.ROOT)
                when {
                    name == "xl/sharedstrings.xml" -> sharedStringsBytes = zis.readBytes()
                    name == "xl/worksheets/sheet1.xml" -> preferredSheetBytes = zis.readBytes()
                    name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") && firstSheetBytes == null -> {
                        firstSheetBytes = zis.readBytes()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sheetBytes = preferredSheetBytes ?: firstSheetBytes
            ?: throw IllegalStateException("No worksheet found inside .xlsx Excel file.")

        val sharedStrings = sharedStringsBytes?.let { parseSharedStrings(it) } ?: emptyList()
        return parseWorksheetXml(sheetBytes, sharedStrings, maxRows)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")
        var insideSi = false
        var insideT = false
        val sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            insideSi = true
                            sb.clear()
                        }
                        "t" -> if (insideSi) insideT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideSi && insideT) sb.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> insideT = false
                        "si" -> {
                            list.add(sb.toString().trim())
                            insideSi = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseWorksheetXml(
        bytes: ByteArray,
        sharedStrings: List<String>,
        maxRows: Int
    ): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(bytes.inputStream(), "UTF-8")

        var currentRow = mutableListOf<String>()
        var cellType = ""
        var cellRef = ""
        var insideV = false
        var insideIsT = false
        val cellVal = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            if (rows.size >= maxRows) break
                            currentRow = mutableListOf()
                        }
                        "c" -> {
                            cellType = parser.getAttributeValue(null, "t").orEmpty()
                            cellRef = parser.getAttributeValue(null, "r").orEmpty()
                            cellVal.clear()
                        }
                        "v" -> insideV = true
                        "t" -> insideIsT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideV || insideIsT) {
                        cellVal.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> insideV = false
                        "t" -> insideIsT = false
                        "c" -> {
                            val raw = cellVal.toString().trim()
                            val decoded = if (cellType == "s") {
                                val idx = raw.toIntOrNull()
                                if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else raw
                            } else {
                                raw
                            }
                            val colIndex = columnIndexFromRef(cellRef, currentRow.size)
                            while (currentRow.size < colIndex) {
                                currentRow.add("")
                            }
                            currentRow.add(decoded)
                        }
                        "row" -> {
                            if (currentRow.any { it.isNotBlank() }) {
                                rows.add(currentRow)
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnIndexFromRef(ref: String, fallback: Int): Int {
        if (ref.isBlank()) return fallback
        var col = 0
        var hasLetters = false
        for (ch in ref) {
            if (ch in 'A'..'Z') {
                hasLetters = true
                col = col * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                hasLetters = true
                col = col * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return if (hasLetters && col > 0) col - 1 else fallback
    }

    private fun mapRowsToItems(
        fileName: String,
        rows: List<List<String>>,
        maxRows: Int
    ): SpreadsheetParseResult {
        val headerRow = rows.first()
        val lowerHeaders = headerRow.map { it.lowercase(Locale.ROOT).trim() }
        val hasHeader = lowerHeaders.any { h ->
            h.contains("name") || h.contains("item") || h.contains("product") ||
                h.contains("price") || h.contains("rate") || h.contains("mrp")
        }

        val nameIdx: Int
        val saleIdx: Int
        val purchaseIdx: Int
        val unitIdx: Int
        val codeIdx: Int
        val langIdx: Int

        if (hasHeader) {
            nameIdx = lowerHeaders.indexOfFirst {
                it.contains("name") || it.contains("item") || it.contains("product") || it.contains("नाम")
            }.takeIf { it >= 0 } ?: 0
            saleIdx = lowerHeaders.indexOfFirst {
                it.contains("sale") || it.contains("sell") || it.contains("mrp") || it.contains("rate") || it == "price" || it.contains("मूल्य")
            }.takeIf { it >= 0 } ?: 1
            purchaseIdx = lowerHeaders.indexOfFirst {
                it.contains("purchase") || it.contains("cost") || it.contains("buy")
            }
            unitIdx = lowerHeaders.indexOfFirst {
                it.contains("unit") || it.contains("uom") || it.contains("इकाई")
            }
            codeIdx = lowerHeaders.indexOfFirst {
                it.contains("code") || it.contains("sku") || it.contains("hsn") || it.contains("barcode")
            }
            langIdx = lowerHeaders.indexOfFirst {
                it.contains("lang") || it.contains("script")
            }
        } else {
            // Default positional format: Name | SalePrice | PurchasePrice | Unit | Code | Language
            nameIdx = 0
            saleIdx = 1
            purchaseIdx = 2
            unitIdx = 3
            codeIdx = 4
            langIdx = 5
        }

        val dataRows = if (hasHeader) rows.drop(1) else rows
        val items = mutableListOf<ParsedSpreadsheetItem>()
        var skipped = 0

        for (row in dataRows) {
            if (items.size >= maxRows) break
            val name = row.getOrNull(nameIdx)?.trim().orEmpty()
            if (name.isBlank()) {
                skipped++
                continue
            }
            val salePrice = parsePrice(row.getOrNull(saleIdx))
            if (salePrice == null || salePrice < 0.0) {
                skipped++
                continue
            }
            val purchasePrice = if (purchaseIdx >= 0) parsePrice(row.getOrNull(purchaseIdx)) else null
            val unit = (if (unitIdx >= 0) row.getOrNull(unitIdx)?.trim() else null).orEmpty().ifBlank { "pcs" }
            val code = (if (codeIdx >= 0) row.getOrNull(codeIdx)?.trim() else null).orEmpty()
            val explicitLang = if (langIdx >= 0) row.getOrNull(langIdx)?.trim()?.uppercase(Locale.ROOT) else null
            val languageTag = when (explicitLang) {
                "HINDI", "ENGLISH", "HINGLISH" -> explicitLang
                else -> detectLanguageTag(name)
            }
            items.add(
                ParsedSpreadsheetItem(
                    name = name.take(160),
                    code = code.take(64),
                    languageTag = languageTag,
                    unit = unit.take(24),
                    salePrice = (salePrice * 100.0).roundToLong() / 100.0,
                    purchasePrice = purchasePrice?.let { (it * 100.0).roundToLong() / 100.0 }
                )
            )
        }

        return SpreadsheetParseResult(fileName = fileName, items = items, skippedRows = skipped)
    }

    private fun parsePrice(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.replace("₹", "")
            .replace("Rs.", "", ignoreCase = true)
            .replace("Rs", "", ignoreCase = true)
            .replace(",", "")
            .trim()
        return cleaned.toDoubleOrNull()
    }

    fun buildCatalogCsv(items: List<CatalogItemEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("Name,Code,Language,Unit,Sale Price,Purchase Price")
        for (item in items) {
            val safeName = "\"${item.name.replace("\"", "\"\"")}\""
            val safeCode = "\"${item.code.replace("\"", "\"\"")}\""
            val safeUnit = "\"${item.unit.replace("\"", "\"\"")}\""
            val purchase = item.purchasePrice?.toString().orEmpty()
            sb.appendLine("$safeName,$safeCode,${item.languageTag},$safeUnit,${item.salePrice},$purchase")
        }
        return sb.toString()
    }
}
