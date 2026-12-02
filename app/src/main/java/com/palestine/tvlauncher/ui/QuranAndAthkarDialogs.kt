package com.palestine.tvlauncher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import com.palestine.tvlauncher.network.LiveRepository
import kotlinx.coroutines.launch
import org.json.JSONObject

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

// قائمة السور الـ 114 — تُعرض فوراً دون انتظار الشبكة
private val quranSurahNames: List<Pair<Int, String>> = listOf(
    1 to "الفاتحة", 2 to "البقرة", 3 to "آل عمران", 4 to "النساء", 5 to "المائدة",
    6 to "الأنعام", 7 to "الأعراف", 8 to "الأنفال", 9 to "التوبة", 10 to "يونس",
    11 to "هود", 12 to "يوسف", 13 to "الرعد", 14 to "إبراهيم", 15 to "الحجر",
    16 to "النحل", 17 to "الإسراء", 18 to "الكهف", 19 to "مريم", 20 to "طه",
    21 to "الأنبياء", 22 to "الحج", 23 to "المؤمنون", 24 to "النور", 25 to "الفرقان",
    26 to "الشعراء", 27 to "النمل", 28 to "القصص", 29 to "العنكبوت", 30 to "الروم",
    31 to "لقمان", 32 to "السجدة", 33 to "الأحزاب", 34 to "سبأ", 35 to "فاطر",
    36 to "يس", 37 to "الصافات", 38 to "ص", 39 to "الزمر", 40 to "غافر",
    41 to "فصلت", 42 to "الشورى", 43 to "الزخرف", 44 to "الدخان", 45 to "الجاثية",
    46 to "الأحقاف", 47 to "محمد", 48 to "الفتح", 49 to "الحجرات", 50 to "ق",
    51 to "الذاريات", 52 to "الطور", 53 to "النجم", 54 to "القمر", 55 to "الرحمن",
    56 to "الواقعة", 57 to "الحديد", 58 to "المجادلة", 59 to "الحشر", 60 to "الممتحنة",
    61 to "الصف", 62 to "الجمعة", 63 to "المنافقون", 64 to "التغابن", 65 to "الطلاق",
    66 to "التحريم", 67 to "الملك", 68 to "القلم", 69 to "الحاقة", 70 to "المعارج",
    71 to "نوح", 72 to "الجن", 73 to "المزمل", 74 to "المدثر", 75 to "القيامة",
    76 to "الإنسان", 77 to "المرسلات", 78 to "النبأ", 79 to "النازعات", 80 to "عبس",
    81 to "التكوير", 82 to "الانفطار", 83 to "المطففين", 84 to "الانشقاق", 85 to "البروج",
    86 to "الطارق", 87 to "الأعلى", 88 to "الغاشية", 89 to "الفجر", 90 to "البلد",
    91 to "الشمس", 92 to "الليل", 93 to "الضحى", 94 to "الشرح", 95 to "التين",
    96 to "العلق", 97 to "القدر", 98 to "البينة", 99 to "الزلزلة", 100 to "العاديات",
    101 to "القارعة", 102 to "التكاثر", 103 to "العصر", 104 to "الهمزة", 105 to "الفيل",
    106 to "قريش", 107 to "الماعون", 108 to "الكوثر", 109 to "الكافرون", 110 to "النصر",
    111 to "المسد", 112 to "الإخلاص", 113 to "الفلق", 114 to "الناس"
)

@Composable
fun FullQuranDialog(context: Context, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("quran_cache", Context.MODE_PRIVATE) }

    var selectedSurah by remember { mutableIntStateOf(1) }
    var surahTextJson by remember { mutableStateOf<String?>(prefs.getString("surah_1", null)) }
    var tafsirJson by remember { mutableStateOf<String?>(prefs.getString("tafsir_1", null)) }
    var loading by remember { mutableStateOf(false) }
    val listFocus = remember { FocusRequester() }
    val ayahFocus = remember { FocusRequester() }

    // تحميل السورة المختارة: من SharedPreferences للأبد، وإلا تُجلب وتحفظ
    LaunchedEffect(selectedSurah) {
        val cachedText = prefs.getString("surah_$selectedSurah", null)
        val cachedTafsir = prefs.getString("tafsir_$selectedSurah", null)
        surahTextJson = cachedText
        tafsirJson = cachedTafsir
        if (cachedText == null || cachedTafsir == null) {
            loading = true
            scope.launch {
                val text = if (cachedText == null) LiveRepository.fetchSurahUthmani(selectedSurah) else cachedText
                val tafsir = if (cachedTafsir == null) LiveRepository.fetchSurahTafsir(selectedSurah) else cachedTafsir
                if (text != null) prefs.edit().putString("surah_$selectedSurah", text).apply()
                if (tafsir != null) prefs.edit().putString("tafsir_$selectedSurah", tafsir).apply()
                surahTextJson = text ?: cachedText
                tafsirJson = tafsir ?: cachedTafsir
                loading = false
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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
                        // عمود السور (يُدرك يميناً في RTL لأنه أول عنصر)
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .focusRequester(listFocus)
                                .background(quranSurahListBg)
                                .padding(8.dp)
                        ) {
                            items(quranSurahNames) { (num, name) ->
                                var focused by remember { mutableStateOf(false) }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusable()
                                        .onFocusChanged { focused = it.isFocused }
                                        .clickable { selectedSurah = num }
                                        .onKeyEvent { ev ->
                                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionLeft) {
                                                ayahFocus.requestFocus()
                                                true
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
                        // عمود الآيات
                        LazyColumn(
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                                .focusRequester(ayahFocus)
                                .padding(8.dp)
                        ) {
                            val ayahs = parseAyahs(surahTextJson)
                            items(ayahs) { ayah ->
                                var focused by remember { mutableStateOf(false) }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusable()
                                        .onFocusChanged { focused = it.isFocused }
                                        .onKeyEvent { ev ->
                                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionRight) {
                                                listFocus.requestFocus()
                                                true
                                            } else false
                                        },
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
                            if (loading && ayahs.isEmpty()) {
                                item {
                                    Text("جاري تحميل السورة...", color = quranTextMuted, fontSize = 14.sp, modifier = Modifier.padding(8.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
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