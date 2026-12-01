package com.palestine.tvlauncher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val quranFocusBorder = Color(0xFFFACC15)
private val quranBgColor = Color(0xF20D131F)
private val quranTextPrimary = Color(0xFFF8FAFC)
private val quranTextGold = Color(0xFFFBBF24)
private val quranTextMuted = Color(0xFF94A3B8)
private val quranCardFocusedBg = Color(0xFFFBBF24).copy(alpha = 0.15f)
private val quranSurfaceBg = Color(0xFF0D1320)
private val quranSurfaceBorder = Color(0xFFFBBF24).copy(alpha = 0.3f)
private val quranSurahListBg = Color(0xFF0A0F1A)
private val quranTafsirTextColor = Color(0xFF7DD3FC)

@Composable
fun FullQuranDialog(context: Context, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("quran_cache", Context.MODE_PRIVATE) }

    var surahListJson by remember { mutableStateOf(prefs.getString("surah_list", null)) }
    var selectedSurah by remember { mutableIntStateOf(1) }
    var surahTextJson by remember { mutableStateOf<String?>(prefs.getString("surah_$selectedSurah", null)) }
    var tafsirJson by remember { mutableStateOf<String?>(prefs.getString("tafsir_$selectedSurah", null)) }
    var loading by remember { mutableStateOf(surahListJson == null) }

    LaunchedEffect(Unit) {
        if (surahListJson == null) {
            scope.launch {
                val json = fetchUrl("https://api.alquran.cloud/v1/surah")
                if (json != null) {
                    prefs.edit().putString("surah_list", json).apply()
                    surahListJson = json
                }
                loading = false
            }
        } else {
            loading = false
        }
    }

    LaunchedEffect(selectedSurah) {
        if (prefs.getString("surah_$selectedSurah", null) == null) {
            scope.launch {
                val text = fetchUrl("https://api.alquran.cloud/v1/surah/$selectedSurah/quran-uthmani")
                val tafsir = fetchUrl("https://api.alquran.cloud/v1/surah/$selectedSurah/ar.muyassar")
                if (text != null) prefs.edit().putString("surah_$selectedSurah", text).apply()
                if (tafsir != null) prefs.edit().putString("tafsir_$selectedSurah", tafsir).apply()
                surahTextJson = text ?: prefs.getString("surah_$selectedSurah", null)
                tafsirJson = tafsir ?: prefs.getString("tafsir_$selectedSurah", null)
            }
        } else {
            surahTextJson = prefs.getString("surah_$selectedSurah", null)
            tafsirJson = prefs.getString("tafsir_$selectedSurah", null)
        }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = quranBgColor
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("المصحف الشريف", color = quranTextGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        modifier = Modifier.focusable().clickable { onDismiss() },
                        shape = RoundedCornerShape(12.dp),
                        color = quranSurfaceBg,
                        border = BorderStroke(2.dp, quranSurfaceBorder)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = quranTextPrimary, modifier = Modifier.padding(8.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxSize()) {
                    // Right: surah list (RTL: first column is right visually? We use Row; put list first)
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxHeight().background(quranSurahListBg).padding(8.dp)
                    ) {
                        val surahs = parseSurahNames(surahListJson)
                        items(surahs) { (num, name) ->
                            var focused by remember { mutableStateOf(false) }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusable()
                                    .onFocusChanged { focused = it.isFocused }
                                    .clickable { selectedSurah = num }
                                    .onKeyEvent { ev ->
                                        if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                            // move focus to ayah list (handled by default focus traversal)
                                            false
                                        } else false
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedSurah == num) quranCardFocusedBg else Color.Transparent,
                                border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) quranFocusBorder else quranSurfaceBorder)
                            ) {
                                Text("$num. $name", color = if (focused) quranBgColor else quranTextPrimary, fontSize = 14.sp, modifier = Modifier.padding(8.dp), textAlign = TextAlign.Right)
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    // Left: ayahs
                    LazyColumn(
                        modifier = Modifier.weight(2f).fillMaxHeight().padding(8.dp)
                    ) {
                        val ayahs = parseAyahs(surahTextJson)
                        items(ayahs) { ayah ->
                            var focused by remember { mutableStateOf(false) }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusable()
                                    .onFocusChanged { focused = it.isFocused },
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Transparent,
                                border = BorderStroke(if (focused) 3.dp else 0.dp, quranFocusBorder)
                            ) {
                                Text(ayah, color = quranTextPrimary, fontSize = 18.sp, modifier = Modifier.padding(8.dp), textAlign = TextAlign.Right)
                            }
                        }
                        item {
                            val tafsir = parseTafsir(tafsirJson)
                            if (tafsir.isNotEmpty()) {
                                Text("التفسير الميسر:", color = quranTextGold, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                                Text(tafsir, color = quranTafsirTextColor, fontSize = 14.sp, modifier = Modifier.padding(8.dp), textAlign = TextAlign.Right)
                            }
                        }
                    }
                }
                if (loading) {
                    Text("جاري التحميل...", color = quranTextMuted, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }
}

private suspend fun fetchUrl(url: String): String? = withContext(Dispatchers.IO) {
    try {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.inputStream.bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        null
    }
}

private fun parseSurahNames(json: String?): List<Pair<Int, String>> {
    if (json == null) return emptyList()
    return try {
        val arr = JSONObject(json).getJSONArray("data")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            o.getInt("number") to o.getString("englishName") + " - " + o.optString("name")
        }
    } catch (e: Exception) {
        emptyList()
    }
}

private fun parseAyahs(json: String?): List<String> {
    if (json == null) return emptyList()
    return try {
        val arr = JSONObject(json).getJSONObject("data").getJSONArray("ayahs")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            "${o.optInt("numberInSurah")}. ${o.optString("text")}"
        }
    } catch (e: Exception) {
        emptyList()
    }
}

private fun parseTafsir(json: String?): String {
    if (json == null) return ""
    return try {
        val arr = JSONObject(json).getJSONObject("data").getJSONArray("ayahs")
        (0 until arr.length()).joinToString("\n") { i ->
            arr.getJSONObject(i).optString("text")
        }
    } catch (e: Exception) {
        ""
    }
}

@Composable
fun AthkarDialog(onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("إغلاق") } },
        title = { Text("أذكار الصباح والمساء", fontWeight = FontWeight.Bold, color = quranTextPrimary, fontSize = 20.sp) },
        text = { Text("أذكار", color = quranTextPrimary) }
    )
}
