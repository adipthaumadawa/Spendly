package com.spendly.app.domain.export

import java.io.Writer
import java.math.BigDecimal
import java.math.BigInteger

internal sealed interface CsvCell {
    data class Text(val value: String) : CsvCell
    data class Money(val minor: BigInteger) : CsvCell
}

internal fun writeCsv(writer: Writer, header: List<String>, rows: Sequence<List<CsvCell>>, active: () -> Unit = {}) {
    writer.write("\uFEFF")
    writer.write(header.joinToString(",", transform = ::csvText))
    writer.write("\r\n")
    for (row in rows) {
        active()
        require(row.size == header.size)
        writer.write(row.joinToString(",") { cell ->
            when (cell) {
                is CsvCell.Text -> csvText(cell.value)
                is CsvCell.Money -> BigDecimal(cell.minor, 2).toPlainString()
            }
        })
        writer.write("\r\n")
    }
}

private fun csvText(value: String): String {
    val trimmed = value.dropWhile { it.isWhitespace() || Character.isISOControl(it) ||
        Character.getType(it) == Character.FORMAT.toInt() }
    val protect = value.firstOrNull() in setOf('\t', '\r', '\n') ||
        trimmed.firstOrNull() in setOf('=', '+', '-', '@', '＝', '＋', '－', '＠')
    return "\"" + (if (protect) "'" else "") + value.replace("\"", "\"\"") + "\""
}
