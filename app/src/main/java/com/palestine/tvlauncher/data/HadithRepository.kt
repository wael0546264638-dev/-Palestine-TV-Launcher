package com.palestine.tvlauncher.data

import android.content.Context
import com.palestine.tvlauncher.network.HadithItem
import java.util.Calendar
import java.util.TimeZone

/**
 * موسوعة الحديث النبوي المحلية المستخرجة من assets/hadith/ (index.txt + sharh.txt).
 * يُختار حديث اليوم حسب يوم السنة من الأحاديث التي لها متن وشرح.
 */
object HadithRepository {

    data class HadithEntry(
        val id: Int,
        val text: String,
        val explanation: String,
        val benefits: String,
        val source: String
    )

    private val attMap = mapOf(
        "a" to "متفق عليه",
        "b" to "رواه البخاري",
        "m" to "رواه مسلم"
    )

    private var cached: List<HadithEntry>? = null

    @Synchronized
    fun load(context: Context): List<HadithEntry> {
        cached?.let { return it }
        val order = LinkedHashMap<Int, HadithEntry>()

        // 1) المتون: id | att | num | grade | brief | full
        runCatching {
            context.assets.open("hadith/index.txt").bufferedReader().use { reader ->
                reader.forEachLine { line ->
                    if (line.isBlank()) return@forEachLine
                    val p = line.split("\t")
                    if (p.size >= 6) {
                        val id = p[0].toIntOrNull() ?: return@forEachLine
                        val att = attMap[p[1]] ?: p[1]
                        val num = p[2]
                        val brief = p[4].trim()
                        val full = p[5]
                        val text = extractMatn(full).ifBlank { brief }
                        if (text.isNotBlank()) {
                            order[id] = HadithEntry(id, text, "", "", "$att رقم $num")
                        }
                    }
                }
            }
        }

        // 2) الشروح: id | att | explanation | benefits | glossary | sources
        runCatching {
            context.assets.open("hadith/sharh.txt").bufferedReader().use { reader ->
                reader.forEachLine { line ->
                    if (line.isBlank()) return@forEachLine
                    val p = line.split("\t")
                    if (p.size >= 4) {
                        val id = p[0].toIntOrNull() ?: return@forEachLine
                        val exp = p[2].trim()
                        val benefits = p[3].trim()
                        val e = order[id]
                        if (e != null) {
                            order[id] = e.copy(explanation = exp, benefits = benefits)
                        }
                    }
                }
            }
        }

        val list = order.values.toList()
        cached = list
        return list
    }

    private fun extractMatn(full: String): String {
        val start = full.indexOf('«')
        val end = full.lastIndexOf('»')
        return if (start >= 0 && end > start) full.substring(start, end + 1).trim() else ""
    }

    fun daily(context: Context, timeZoneId: String = "Asia/Hebron"): HadithItem? {
        val list = load(context)
        if (list.isEmpty()) return null
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId))
        val idx = ((cal.get(Calendar.DAY_OF_YEAR) - 1) % list.size).coerceAtLeast(0)
        val e = list[idx]
        return HadithItem(e.id, e.text, e.explanation, e.benefits, e.source)
    }
}