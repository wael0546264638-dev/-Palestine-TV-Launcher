package com.palestine.tvlauncher.data

import android.content.Context

/**
 * قاعدة بيانات الدول والمدن العربية المستخرجة من assets/geo/ (countries.tsv + cities/*.tsv).
 * تُستخدم للبحث عن المدن والقرى وربطها بالإحداثيات والمنطقة الزمنية.
 */
object GeoRepository {

    data class GeoCity(
        val nameAr: String,
        val nameEn: String,
        val countryCode: String,
        val countryAr: String,
        val lat: Double,
        val lon: Double,
        val tz: String
    )

    private var countries: Map<String, String>? = null
    private var cities: List<GeoCity>? = null

    private fun ensureLoaded(context: Context) {
        if (cities != null && countries != null) return

        // الدول: code -> short Arabic
        val countryMap = LinkedHashMap<String, String>()
        runCatching {
            context.assets.open("geo/countries.tsv").bufferedReader().use { reader ->
                reader.forEachLine { line ->
                    if (line.isBlank() || line.startsWith("#")) return@forEachLine
                    val p = line.split("\t")
                    if (p.size >= 3) {
                        val code = p[0].trim()
                        val shortAr = p[2].trim().ifBlank { p[1].trim() }
                        if (code.isNotBlank()) countryMap[code] = shortAr
                    }
                }
            }
        }
        countries = countryMap

        // المدن: ملف لكل دولة
        val list = ArrayList<GeoCity>()
        val files = runCatching { context.assets.list("geo/cities") }.getOrNull() ?: emptyArray()
        for (file in files) {
            if (!file.endsWith(".tsv")) continue
            val code = file.removeSuffix(".tsv")
            val countryAr = countryMap[code] ?: code
            var tz = "Asia/Hebron"
            runCatching {
                context.assets.open("geo/cities/$file").bufferedReader().use { reader ->
                    reader.forEachLine { line ->
                        if (line.isBlank()) return@forEachLine
                        if (line.startsWith("#tz")) {
                            val p = line.split("\t")
                            if (p.size >= 2 && p[1].isNotBlank()) tz = p[1].trim()
                            return@forEachLine
                        }
                        if (line.startsWith("#")) return@forEachLine
                        val p = line.split("\t")
                        if (p.size >= 5) {
                            val nameAr = p[0].trim()
                            val nameEn = p[1].trim()
                            val lat = p[2].toDoubleOrNull() ?: return@forEachLine
                            val lon = p[3].toDoubleOrNull() ?: return@forEachLine
                            if (nameAr.isNotBlank()) {
                                list.add(GeoCity(nameAr, nameEn, code, countryAr, lat, lon, tz))
                            }
                        }
                    }
                }
            }
        }
        cities = list
    }

    @Synchronized
    fun search(context: Context, query: String, limit: Int = 40): List<PalestinianCity> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        ensureLoaded(context)
        val all = cities ?: return emptyList()
        return all.asSequence()
            .filter { it.nameAr.contains(q, ignoreCase = true) || it.nameEn.contains(q, ignoreCase = true) }
            .sortedWith(
                compareByDescending<GeoCity> { it.nameAr.startsWith(q, ignoreCase = true) }
                    .thenByDescending { it.nameAr == q }
            )
            .take(limit)
            .map { PalestinianCity(it.nameAr, it.countryAr, it.lat, it.lon, it.tz) }
            .toList()
    }
}