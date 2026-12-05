package com.palestine.tvlauncher.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class TvAppInfo(
    val label: String,
    val packageName: String,
    val bannerOrIcon: Drawable,
    val dominantColor: Color
)

object AppManager {

    // ذاكرة مؤقتة للألوان السائدة لكل تطبيق (تُحسب مرة واحدة وتُعاد استخدامها)
    private val colorCache = ConcurrentHashMap<String, Color>()

    suspend fun loadInstalledApps(
        context: Context
    ): List<TvAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val i1 = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val i2 = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
        val list = pm.queryIntentActivities(i1, 0) +
                pm.queryIntentActivities(i2, 0)

        // المرحلة 1: جمع التطبيقات والأيقونات بسرعة (دون Palette)
        val seen = linkedSetOf<String>()
        val entries = ArrayList<Triple<String, String, Drawable>>()
        for (info in list) {
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName || !seen.add(pkg)) {
                continue
            }
            val label = info.loadLabel(pm).toString()
            val icon = try {
                pm.getApplicationBanner(pkg) ?: info.loadIcon(pm)
            } catch (_: Exception) {
                info.loadIcon(pm)
            }
            entries.add(Triple(pkg, label, icon))
        }

        // المرحلة 2: استخراج الألوان (Palette) بالتوازي في الخلفية مع التخزين المؤقت
        coroutineScope {
            entries.map { (pkg, label, icon) ->
                async {
                    val color = colorCache[pkg] ?: getColor(icon).also { colorCache[pkg] = it }
                    TvAppInfo(
                        label = label,
                        packageName = pkg,
                        bannerOrIcon = icon,
                        dominantColor = color
                    )
                }
            }.awaitAll()
        }
    }

    private fun getColor(d: Drawable): Color {
        return try {
            val bmp = Bitmap.createBitmap(
                32, 32, Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, 32, 32)
            d.draw(canvas)
            val p = Palette.from(bmp).generate()
            val c = p.getVibrantColor(
                p.getDominantColor(android.graphics.Color.WHITE)
            )
            bmp.recycle()
            Color(c)
        } catch (_: Exception) {
            Color.White
        }
    }

    fun launchApp(context: Context, pkg: String) {
        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(pkg)
            ?: pm.getLaunchIntentForPackage(pkg)
        intent?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(it)
        }
    }
}
