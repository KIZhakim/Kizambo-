package com.example.export

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

sealed interface XlsxCell {
    data class Text(val value: String) : XlsxCell
    data class NumberVal(val value: Double) : XlsxCell
    data object Empty : XlsxCell
}

object XlsxWriter {
    const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    private const val XML_HEAD = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""

    private fun xmlEscape(value: String): String {
        val sb = StringBuilder(value.length)
        for (ch in value) {
            val code = ch.code
            if (code in 0x00..0x08 || code == 0x0B || code == 0x0C || code in 0x0E..0x1F) continue
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun columnName(index: Int): String {
        var n = index
        val sb = StringBuilder()
        do {
            sb.insert(0, ('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        } while (n >= 0)
        return sb.toString()
    }

    private fun cleanSheetName(name: String): String {
        val clean = name.replace(Regex("[\\\\/?*\\[\\]:]"), " ").trim().take(31)
        return clean.ifEmpty { "Feuille1" }
    }

    fun buildXlsx(
        sheetName: String,
        headers: List<String>,
        rows: List<List<XlsxCell>>,
    ): ByteArray {
        fun cellXml(cell: XlsxCell, rowNum: Int, colIdx: Int, bold: Boolean = false): String {
            val ref = "${columnName(colIdx)}$rowNum"
            val style = if (bold) """ s="1"""" else ""
            return when (cell) {
                XlsxCell.Empty -> """<c r="$ref"$style/>"""
                is XlsxCell.NumberVal -> {
                    if (cell.value.isFinite()) {
                        """<c r="$ref"$style><v>${cell.value}</v></c>"""
                    } else {
                        """<c r="$ref"$style/>"""
                    }
                }
                is XlsxCell.Text -> {
                    if (cell.value.isEmpty()) {
                        """<c r="$ref"$style/>"""
                    } else {
                        """<c r="$ref"$style t="inlineStr"><is><t xml:space="preserve">${xmlEscape(cell.value)}</t></is></c>"""
                    }
                }
            }
        }

        val sheetRows = StringBuilder()
        sheetRows.append("""<row r="1">""")
        headers.forEachIndexed { c, h ->
            sheetRows.append(cellXml(XlsxCell.Text(h), 1, c, bold = true))
        }
        sheetRows.append("</row>")

        rows.forEachIndexed { r, row ->
            val rowNum = r + 2
            sheetRows.append("""<row r="$rowNum">""")
            headers.indices.forEach { c ->
                val cell = row.getOrElse(c) { XlsxCell.Empty }
                sheetRows.append(cellXml(cell, rowNum, c, bold = false))
            }
            sheetRows.append("</row>")
        }

        val colsXml = headers.mapIndexed { i, h ->
            val w = (h.length + 4).coerceIn(12, 40)
            """<col min="${i + 1}" max="${i + 1}" width="$w" customWidth="1"/>"""
        }.joinToString("")

        val safeSheet = xmlEscape(cleanSheetName(sheetName))
        val entries = mapOf(
            "[Content_Types].xml" to """$XML_HEAD<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>""",
            "_rels/.rels" to """$XML_HEAD<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
            "xl/workbook.xml" to """$XML_HEAD<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="$safeSheet" sheetId="1" r:id="rId1"/></sheets></workbook>""",
            "xl/_rels/workbook.xml.rels" to """$XML_HEAD<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>""",
            "xl/styles.xml" to """$XML_HEAD<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts><fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills><borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs><cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/></cellXfs><cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>""",
            "xl/worksheets/sheet1.xml" to """$XML_HEAD<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><cols>$colsXml</cols><sheetData>$sheetRows</sheetData></worksheet>""",
        )

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.setLevel(Deflater.DEFAULT_COMPRESSION)
            entries.forEach { (name, xml) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(xml.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }
}
