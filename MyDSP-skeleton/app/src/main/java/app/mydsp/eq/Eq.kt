package app.mydsp.eq

import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class FilterType(val code: String) {
    PEAK("PK"),
    LOW_SHELF("LSC"),
    HIGH_SHELF("HSC"),
}

data class EqFilter(
    val enabled: Boolean,
    val type: FilterType,
    val freq: Double,
    val gainDb: Double,
    val q: Double,
)

data class EqProfile(
    val preampDb: Double = 0.0,
    val filters: List<EqFilter> = emptyList(),
)

data class ParseResult(val profile: EqProfile, val skipped: Int)

/** Reads Equalizer APO style text, which is what Squiglink, PEQdb and AutoEq hand out. */
object EqParser {
    const val MAX_FILTERS = 64
    private const val NUM = """[0-9]+(?:[.,][0-9]+)?"""
    private val preampRe = Regex("""^\s*preamp\s*:\s*(-?$NUM)\s*db""", RegexOption.IGNORE_CASE)
    private val filterRe = Regex("""^\s*filter\s*[0-9]*\s*:\s*(on|off)\s+([a-z]+)\b(.*)$""", RegexOption.IGNORE_CASE)
    private val fcRe = Regex("""\bfc\s+($NUM)""", RegexOption.IGNORE_CASE)
    private val gainRe = Regex("""\bgain\s+(-?$NUM)""", RegexOption.IGNORE_CASE)
    private val qRe = Regex("""\bq\s+($NUM)""", RegexOption.IGNORE_CASE)

    private val thousands = Regex("""^[0-9]{1,3}(,[0-9]{3})+$""")

    private fun toNum(s: String): Double? = s.replace(',', '.').toDoubleOrNull()

    /** For frequencies a comma such as in "1,000" is a thousands separator. */
    private fun toFreq(s: String): Double? =
        if (thousands.matches(s)) s.replace(",", "").toDoubleOrNull() else toNum(s)

    private fun typeOf(code: String): FilterType? = when (code.lowercase(Locale.ROOT)) {
        "pk", "peq", "peak" -> FilterType.PEAK
        "lsc", "ls", "lsq" -> FilterType.LOW_SHELF
        "hsc", "hs", "hsq" -> FilterType.HIGH_SHELF
        else -> null
    }

    fun parse(text: String): ParseResult {
        var preamp = 0.0
        var skipped = 0
        val filters = mutableListOf<EqFilter>()
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            val pm = preampRe.find(line)
            if (pm != null) {
                preamp = toNum(pm.groupValues[1]) ?: 0.0
                continue
            }
            val fm = filterRe.find(line) ?: continue
            val type = typeOf(fm.groupValues[2])
            val rest = fm.groupValues[3]
            val fc = fcRe.find(rest)?.let { toFreq(it.groupValues[1]) }
            val gain = gainRe.find(rest)?.let { toNum(it.groupValues[1]) }
            if (type == null || fc == null || gain == null || filters.size >= MAX_FILTERS) {
                skipped++
                continue
            }
            val q = qRe.find(rest)?.let { toNum(it.groupValues[1]) }
                ?: if (type == FilterType.PEAK) 1.0 else 0.707
            filters += EqFilter(
                enabled = fm.groupValues[1].equals("on", ignoreCase = true),
                type = type,
                freq = fc.coerceIn(10.0, 24000.0),
                gainDb = gain.coerceIn(-30.0, 30.0),
                q = q.coerceIn(0.05, 30.0),
            )
        }
        return ParseResult(EqProfile(preamp.coerceIn(-30.0, 30.0), filters), skipped)
    }
}

object EqFormat {
    /** Fixed number of decimals, then trailing zeros are removed. digits must be 1 or more. */
    fun num(d: Double, digits: Int = 2): String =
        String.format(Locale.ROOT, "%.${digits}f", d).trimEnd('0').trimEnd('.')

    fun format(p: EqProfile): String {
        val sb = StringBuilder()
        sb.append("Preamp: ").append(String.format(Locale.ROOT, "%.1f", p.preampDb)).append(" dB\n")
        p.filters.forEachIndexed { i, f ->
            sb.append("Filter ").append(i + 1).append(": ")
                .append(if (f.enabled) "ON " else "OFF ")
                .append(f.type.code)
                .append(" Fc ").append(num(f.freq, 1)).append(" Hz")
                .append(" Gain ").append(String.format(Locale.ROOT, "%.1f", f.gainDb)).append(" dB")
                .append(" Q ").append(String.format(Locale.ROOT, "%.2f", f.q))
                .append('\n')
        }
        return sb.toString()
    }
}

/** Standard biquad (RBJ cookbook) frequency response. The same filters can drive the real audio later. */
object EqMath {
    const val FS = 48000.0

    private class Bq(val b0: Double, val b1: Double, val b2: Double, val a0: Double, val a1: Double, val a2: Double)

    private fun design(f: EqFilter): Bq {
        val a = 10.0.pow(f.gainDb / 40.0)
        val w0 = 2.0 * PI * f.freq.coerceAtMost(FS * 0.45) / FS
        val cw = cos(w0)
        val alpha = sin(w0) / (2.0 * f.q)
        return when (f.type) {
            FilterType.PEAK -> Bq(
                b0 = 1.0 + alpha * a, b1 = -2.0 * cw, b2 = 1.0 - alpha * a,
                a0 = 1.0 + alpha / a, a1 = -2.0 * cw, a2 = 1.0 - alpha / a,
            )
            FilterType.LOW_SHELF -> {
                val s = 2.0 * sqrt(a) * alpha
                Bq(
                    b0 = a * ((a + 1) - (a - 1) * cw + s),
                    b1 = 2.0 * a * ((a - 1) - (a + 1) * cw),
                    b2 = a * ((a + 1) - (a - 1) * cw - s),
                    a0 = (a + 1) + (a - 1) * cw + s,
                    a1 = -2.0 * ((a - 1) + (a + 1) * cw),
                    a2 = (a + 1) + (a - 1) * cw - s,
                )
            }
            FilterType.HIGH_SHELF -> {
                val s = 2.0 * sqrt(a) * alpha
                Bq(
                    b0 = a * ((a + 1) + (a - 1) * cw + s),
                    b1 = -2.0 * a * ((a - 1) + (a + 1) * cw),
                    b2 = a * ((a + 1) + (a - 1) * cw - s),
                    a0 = (a + 1) - (a - 1) * cw + s,
                    a1 = 2.0 * ((a - 1) - (a + 1) * cw),
                    a2 = (a + 1) - (a - 1) * cw - s,
                )
            }
        }
    }

    fun filterResponseDb(f: EqFilter, freq: Double): Double {
        val q = design(f)
        val w = 2.0 * PI * freq / FS
        val cw = cos(w)
        val c2w = cos(2.0 * w)
        fun mag2(x0: Double, x1: Double, x2: Double): Double =
            x0 * x0 + x1 * x1 + x2 * x2 + 2.0 * (x0 * x1 + x1 * x2) * cw + 2.0 * x0 * x2 * c2w
        return 10.0 * log10(mag2(q.b0, q.b1, q.b2) / mag2(q.a0, q.a1, q.a2))
    }

    fun responseDb(p: EqProfile, freq: Double): Double =
        p.filters.filter { it.enabled }.sumOf { filterResponseDb(it, freq) }

    /** Log-spaced points from 20 Hz to 20 kHz. */
    fun curve(p: EqProfile, n: Int = 160): List<Pair<Double, Double>> {
        val lo = log10(20.0)
        val hi = log10(20000.0)
        return List(n) { i ->
            val f = 10.0.pow(lo + (hi - lo) * i / (n - 1))
            f to responseDb(p, f)
        }
    }
}
