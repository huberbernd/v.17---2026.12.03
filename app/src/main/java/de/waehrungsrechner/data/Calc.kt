package de.waehrungsrechner.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Einfacher Rechner mit Punkt-vor-Strich. Operatoren: + − × ÷ */
object Expr {
    const val PLUS = '+'
    const val MINUS = '−'
    const val TIMES = '×'
    const val DIV = '÷'

    fun isOp(c: Char) = c == PLUS || c == MINUS || c == TIMES || c == DIV

    fun hasOps(s: String) = s.any { isOp(it) }

    fun evaluate(input: String): Double? {
        if (input.isEmpty()) return 0.0
        val nums = ArrayList<Double>()
        val ops = ArrayList<Char>()
        val sb = StringBuilder()
        for (ch in input) {
            if (isOp(ch)) {
                nums.add(sb.toString().toDoubleOrNull() ?: return null)
                sb.clear()
                ops.add(ch)
            } else {
                sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) {
            nums.add(sb.toString().toDoubleOrNull() ?: return null)
        } else if (ops.isNotEmpty()) {
            ops.removeAt(ops.lastIndex) // Operator am Ende ignorieren
        }
        if (nums.isEmpty()) return 0.0

        val n2 = ArrayList<Double>()
        val o2 = ArrayList<Char>()
        n2.add(nums[0])
        for (i in ops.indices) {
            val b = nums[i + 1]
            when (ops[i]) {
                TIMES -> n2[n2.lastIndex] = n2[n2.lastIndex] * b
                DIV -> {
                    if (b == 0.0) return null
                    n2[n2.lastIndex] = n2[n2.lastIndex] / b
                }
                else -> {
                    n2.add(b)
                    o2.add(ops[i])
                }
            }
        }
        var r = n2[0]
        for (i in o2.indices) r = if (o2[i] == PLUS) r + n2[i + 1] else r - n2[i + 1]
        return if (r.isFinite()) r else null
    }
}

object Fmt {
    private val symbols = DecimalFormatSymbols(Locale.US)

    /** 23136.85781 -> "23,136.8578" */
    fun number(v: Double, decimals: Int): String {
        val df = DecimalFormat("#,##0", symbols)
        df.maximumFractionDigits = decimals
        df.minimumFractionDigits = 0
        df.roundingMode = RoundingMode.HALF_UP
        return df.format(v)
    }

    /** Rohwert für die Eingabezeile, ohne Tausendertrennzeichen */
    fun plain(v: Double, decimals: Int): String {
        if (!v.isFinite()) return "0"
        val s = BigDecimal(v).setScale(decimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        return if (s == "-0") "0" else s
    }

    /** Eingabe "12345.5+300" -> "12,345.5 + 300" */
    fun input(expr: String): String {
        val out = StringBuilder()
        val tok = StringBuilder()
        fun flush() {
            if (tok.isNotEmpty()) {
                out.append(group(tok.toString()))
                tok.clear()
            }
        }
        for (c in expr) {
            if (Expr.isOp(c)) {
                flush()
                out.append(' ').append(c).append(' ')
            } else {
                tok.append(c)
            }
        }
        flush()
        return out.toString().trimEnd()
    }

    private fun group(t: String): String {
        val neg = t.startsWith("-")
        val body = t.removePrefix("-")
        val dot = body.indexOf('.')
        val intPart = if (dot >= 0) body.substring(0, dot) else body
        val frac = if (dot >= 0) body.substring(dot) else ""
        val grouped = intPart.reversed().chunked(3).joinToString(",").reversed()
        return (if (neg) "-" else "") + grouped + frac
    }
}
