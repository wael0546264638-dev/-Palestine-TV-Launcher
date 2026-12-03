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
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontFamily
import com.palestine.tvlauncher.network.LiveRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.input.key.onPreviewKeyEvent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.PowerManager
import com.palestine.tvlauncher.data.LauncherPreferences
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.network.QuranRadio

private val quranFocusBorder = Color(0xFFFACC15)
private val quranBgColor = Color(0xCC111111)
private val quranTextPrimary = Color(0xFFF8FAFC)
private val quranTextGold = Color(0xFFFBBF24)
private val quranTextMuted = Color(0xFF94A3B8)
private val quranCardFocusedBg = Color(0xFFFBBF24).copy(alpha = 0.15f)
private val quranSurfaceBg = Color(0x801A1A1A)
private val quranSurfaceBorder = Color(0xFFFBBF24).copy(alpha = 0.3f)
private val quranSurahListBg = Color(0x55000000)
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

private data class Ayah(val numberInSurah: Int, val text: String, val juz: Int, val page: Int)

// بيانات القرآن المحلية المحمّلة مباشرة من assets/quran (بدون شبكة)
private data class QuranLocalData(
    val ayahsBySurah: Map<Int, List<Ayah>>,
    val tafsirBySurah: Map<Int, List<String>>
)

// تحميل السور الـ 114 والآيات العثمانية والتفسير الميسر وأرقام الصفحات/الأجزاء من الأصول
private fun loadQuranLocalData(context: Context): QuranLocalData {
    val pageMap = HashMap<Int, IntArray>()
    runCatching {
        context.assets.open("quran/pages.txt").bufferedReader().use { reader ->
            reader.forEachLine { line ->
                if (line.isBlank() || line.startsWith("#")) return@forEachLine
                val p = line.split("|")
                if (p.size >= 4) {
                    val surah = p[1].toIntOrNull() ?: return@forEachLine
                    val aya = p[2].toIntOrNull() ?: return@forEachLine
                    val page = p[0].toIntOrNull() ?: return@forEachLine
                    val juz = p[3].toIntOrNull() ?: return@forEachLine
                    pageMap[surah * 1000 + aya] = intArrayOf(page, juz)
                }
            }
        }
    }

    val ayahs = HashMap<Int, MutableList<Ayah>>()
    var currentPage = 1
    var currentJuz = 1
    runCatching {
        context.assets.open("quran/quran-uthmani.txt").bufferedReader().use { reader ->
            reader.forEachLine { line ->
                if (line.isBlank()) return@forEachLine
                val p = line.split("|", limit = 3)
                if (p.size < 3) return@forEachLine
                val surah = p[0].toIntOrNull() ?: return@forEachLine
                val aya = p[1].toIntOrNull() ?: return@forEachLine
                pageMap[surah * 1000 + aya]?.let { currentPage = it[0]; currentJuz = it[1] }
                val list = ayahs.getOrPut(surah) { ArrayList() }
                list.add(Ayah(aya, p[2], currentJuz, currentPage))
            }
        }
    }

    val tafsir = HashMap<Int, MutableList<String>>()
    runCatching {
        context.assets.open("quran/muyassar.txt").bufferedReader().use { reader ->
            reader.forEachLine { line ->
                if (line.isBlank()) return@forEachLine
                val p = line.split("|", limit = 3)
                if (p.size < 3) return@forEachLine
                val surah = p[0].toIntOrNull() ?: return@forEachLine
                tafsir.getOrPut(surah) { ArrayList() }.add(p[2])
            }
        }
    }

    return QuranLocalData(ayahs, tafsir)
}

@Composable
fun FullQuranDialog(context: Context, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("quran_cache", Context.MODE_PRIVATE) }

    var selectedSurah by remember { mutableIntStateOf(prefs.getInt("last_surah", 1).coerceIn(1, 114)) }
    var selectedAyah by remember { mutableIntStateOf(prefs.getInt("last_ayah", 1).coerceAtLeast(1)) }
    var localQuran by remember { mutableStateOf<QuranLocalData?>(null) }
    val loading = localQuran == null
    var fullPage by remember { mutableStateOf(false) }
    var showTafsir by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showReciterPicker by remember { mutableStateOf(false) }

    var radios by remember { mutableStateOf<List<QuranRadio>>(emptyList()) }
    var reciterIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }

    val listFocus = remember { FocusRequester() }
    val ayahListState = rememberLazyListState()
    val mediaPlayer = remember { MediaPlayer() }
    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val wakeLock = remember {
        powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PalestineTV:QuranDialogAudio")
    }
    val launcherPrefs = remember { LauncherPreferences(context) }

    LaunchedEffect(Unit) {
        radios = LiveRepository.fetchQuranRadios(context)
        runCatching { listFocus.requestFocus() }
    }

    // تحميل القرآن كاملاً من الأصول المحلية فور فتح النافذة (بلا شاشة «جاري الاتصال...»)
    LaunchedEffect(Unit) {
        localQuran = withContext(Dispatchers.IO) { loadQuranLocalData(context) }
    }

    // خط الآيات العثمانية (AmiriQuran)
    val quranFontFamily = remember(context) {
        runCatching { FontFamily(Typeface.createFromAsset(context.assets, "fonts/AmiriQuran-Regular.ttf")) }
            .getOrNull()
    }

    // حفظ آخر سورة/آية للمتابعة تلقائياً عند الفتح
    LaunchedEffect(selectedSurah, selectedAyah) {
        prefs.edit().putInt("last_surah", selectedSurah).putInt("last_ayah", selectedAyah).apply()
        runCatching { launcherPrefs.saveLastQuranPosition(selectedSurah, selectedAyah) }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { if (wakeLock.isHeld) wakeLock.release() } catch (_: Exception) {}
            try { mediaPlayer.release() } catch (_: Exception) {}
        }
    }

    fun playReciter(index: Int) {
        if (radios.isEmpty()) return
        try {
            mediaPlayer.reset()
            mediaPlayer.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            val headers = HashMap<String, String>()
            headers["User-Agent"] = "urtv/2 (Android TV)"
            mediaPlayer.setDataSource(context, Uri.parse(radios[index].url), headers)
            mediaPlayer.setOnPreparedListener {
                try { if (!wakeLock.isHeld) wakeLock.acquire() } catch (_: Exception) {}
                it.start()
                isPlaying = true
            }
            mediaPlayer.setOnCompletionListener {
                isPlaying = false
                try { if (wakeLock.isHeld) wakeLock.release() } catch (_: Exception) {}
            }
            mediaPlayer.setOnErrorListener { _, _, _ ->
                isPlaying = false
                try { if (wakeLock.isHeld) wakeLock.release() } catch (_: Exception) {}
                true
            }
            mediaPlayer.prepareAsync()
        } catch (_: Exception) {
            isPlaying = false
            try { if (wakeLock.isHeld) wakeLock.release() } catch (_: Exception) {}
        }
    }

    fun togglePlay() {
        if (isPlaying) {
            try { if (mediaPlayer.isPlaying) mediaPlayer.pause() } catch (_: Exception) {}
            isPlaying = false
            try { if (wakeLock.isHeld) wakeLock.release() } catch (_: Exception) {}
        } else if (radios.isNotEmpty()) {
            playReciter(reciterIndex)
        }
    }

    fun handleBack() {
        if (fullPage) fullPage = false else onDismiss()
    }

    val ayahs = remember(localQuran, selectedSurah) { localQuran?.ayahsBySurah?.get(selectedSurah) ?: emptyList() }
    val tafsirLines = remember(localQuran, selectedSurah) { localQuran?.tafsirBySurah?.get(selectedSurah) ?: emptyList() }
    val surahName = quranSurahNames.firstOrNull { it.first == selectedSurah }?.second ?: ""
    val filteredSurahs = remember(searchQuery) {
        if (searchQuery.isBlank()) quranSurahNames
        else quranSurahNames.filter {
            it.second.contains(searchQuery, ignoreCase = true) || it.first.toString() == searchQuery.trim()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Dialog(
            onDismissRequest = { handleBack() },
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
        ) {
            BackHandler(onBack = { handleBack() })
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF50B101B))
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                            handleBack()
                            true
                        } else false
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    // ===== الرأس العلوي =====
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("القرآن الكريم", color = quranTextGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "تابع: $surahName ${PalestineData.toArabicDigits(selectedAyah.toString())}",
                                color = quranTextMuted,
                                fontSize = 13.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            QuranHeaderButton("بحث", showSearch) { showSearch = !showSearch; if (!showSearch) searchQuery = "" }
                            QuranHeaderButton(if (showTafsir) "إخفاء التفسير" else "إظهار التفسير", showTafsir) { showTafsir = !showTafsir }
                            QuranHeaderButton(if (fullPage) "إلغاء ملء الصفحة" else "ملء الصفحة", fullPage) { fullPage = !fullPage }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    Spacer(Modifier.height(8.dp))

                    // ===== المحتوى =====
                    if (fullPage) {
                        AyahPage(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            surahName = surahName,
                            ayahs = ayahs,
                            selectedAyah = selectedAyah,
                            listState = ayahListState,
                            loading = loading,
                            fontFamily = quranFontFamily,
                            onAyahClick = { selectedAyah = it.numberInSurah }
                        )
                    } else {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(quranSurahListBg)
                                    .padding(8.dp)
                            ) {
                                if (showTafsir) {
                                    TafsirPanel(tafsirLines = tafsirLines)
                                } else {
                                    if (showSearch) {
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            placeholder = { Text("ابحث عن سورة...", color = Color.Gray) },
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                            singleLine = true
                                        )
                                    }
                                    LazyColumn(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .focusRequester(listFocus)
                                    ) {
                                        items(filteredSurahs) { (num, name) ->
                                            SurahRow(
                                                num = num,
                                                name = name,
                                                selected = selectedSurah == num,
                                                onClick = { selectedSurah = num; selectedAyah = 1 }
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            AyahPage(
                                modifier = Modifier.weight(2f).fillMaxHeight(),
                                surahName = surahName,
                                ayahs = ayahs,
                                selectedAyah = selectedAyah,
                                listState = ayahListState,
                                loading = loading,
                                fontFamily = quranFontFamily,
                                onAyahClick = { selectedAyah = it.numberInSurah }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))

                    // ===== الشريط السفلي =====
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            QuranHeaderButton("السابق", false) {
                                if (radios.isNotEmpty()) {
                                    reciterIndex = (reciterIndex - 1 + radios.size) % radios.size
                                    if (isPlaying) playReciter(reciterIndex)
                                }
                            }
                            QuranHeaderButton(if (isPlaying) "إيقاف" else "تشغيل", isPlaying) { togglePlay() }
                            QuranHeaderButton("التالي", false) {
                                if (radios.isNotEmpty()) {
                                    reciterIndex = (reciterIndex + 1) % radios.size
                                    if (isPlaying) playReciter(reciterIndex)
                                }
                            }
                            QuranHeaderButton("متابعة", false) {
                                scope.launch {
                                    val idx = ayahs.indexOfFirst { it.numberInSurah == selectedAyah }
                                    if (idx >= 0) ayahListState.scrollToItem(idx)
                                }
                            }
                        }
                        QuranHeaderButton("اختر القارئ", showReciterPicker) { showReciterPicker = !showReciterPicker }
                    }
                }

                if (showReciterPicker) {
                    ReciterPickerOverlay(
                        radios = radios,
                        selectedIndex = reciterIndex,
                        onSelect = { idx ->
                            reciterIndex = idx
                            showReciterPicker = false
                            if (isPlaying) playReciter(idx)
                        },
                        onDismiss = { showReciterPicker = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuranHeaderButton(label: String, active: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (active) quranTextGold.copy(alpha = 0.20f) else quranSurfaceBg,
        border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) quranFocusBorder else quranSurfaceBorder)
    ) {
        Text(
            label,
            color = if (focused) quranFocusBorder else quranTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SurahRow(num: Int, name: String, selected: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (selected) quranCardFocusedBg else Color.Transparent,
        border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) quranFocusBorder else quranSurfaceBorder)
    ) {
        Text(
            "$num. $name",
            color = if (focused) quranFocusBorder else quranTextPrimary,
            fontSize = 14.sp,
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            textAlign = TextAlign.Right
        )
    }
}

@Composable
private fun AyahRow(ayah: Ayah, selected: Boolean, fontFamily: FontFamily?, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (selected) quranCardFocusedBg else Color.Transparent,
        border = BorderStroke(if (focused) 3.dp else 0.dp, quranFocusBorder)
    ) {
        Text(
            ayah.text,
            color = if (focused) quranFocusBorder else quranTextPrimary,
            fontSize = 22.sp,
            fontFamily = fontFamily,
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            textAlign = TextAlign.Right
        )
    }
}

@Composable
private fun AyahPage(
    modifier: Modifier,
    surahName: String,
    ayahs: List<Ayah>,
    selectedAyah: Int,
    listState: LazyListState,
    loading: Boolean,
    fontFamily: FontFamily?,
    onAyahClick: (Ayah) -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = quranSurfaceBg,
        border = BorderStroke(1.dp, quranSurfaceBorder)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = quranCardFocusedBg,
                border = BorderStroke(1.dp, quranSurfaceBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("سورة $surahName", color = quranTextGold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    val juz = ayahs.firstOrNull()?.juz ?: 0
                    val page = ayahs.firstOrNull()?.page ?: 0
                    Text(
                        PalestineData.toArabicDigits("الجزء $juz  •  الصفحة $page"),
                        color = quranTextMuted,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            if (loading && ayahs.isEmpty()) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("جاري تحميل السورة...", color = quranTextMuted, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    items(ayahs) { ayah ->
                        AyahRow(
                            ayah = ayah,
                            selected = ayah.numberInSurah == selectedAyah,
                            fontFamily = fontFamily,
                            onClick = { onAyahClick(ayah) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TafsirPanel(tafsirLines: List<String>) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "التفسير الميسر",
            color = quranTextGold,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        if (tafsirLines.isEmpty()) {
            Text("لا يوجد تفسير متاح", color = quranTextMuted, fontSize = 13.sp)
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(tafsirLines) { line ->
                    Text(
                        line,
                        color = quranTafsirTextColor,
                        fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        textAlign = TextAlign.Right
                    )
                }
            }
        }
    }
}

@Composable
private fun ReciterPickerOverlay(
    radios: List<QuranRadio>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC000000)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.7f).fillMaxHeight(0.7f),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0B101B),
            border = BorderStroke(1.dp, quranSurfaceBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اختر القارئ", color = quranTextGold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    QuranHeaderButton("إغلاق", false) { onDismiss() }
                }
                Spacer(Modifier.height(8.dp))
                if (radios.isEmpty()) {
                    Text("لا توجد قرّاء متاحون", color = quranTextMuted, fontSize = 13.sp)
                } else {
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        itemsIndexed(radios) { index, radio ->
                            SurahRow(
                                num = index + 1,
                                name = radio.name,
                                selected = index == selectedIndex,
                                onClick = { onSelect(index) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ===== نافذة الأذكار الكاملة =====
private val athkarBgColor = Color(0xF50B101B)
private val athkarCardBg = Color(0xFF121A2B)
private val athkarGold = Color(0xFFFACC15)
private val athkarText = Color(0xFFF8FAFC)
private val athkarMuted = Color(0xFF94A3B8)
private val athkarVirtueColor = Color(0xFF7DD3FC)
private val athkarDoneColor = Color(0xFF34D399)

private data class AthkarItem(val text: String, val virtue: String, val count: Int)

private val morningAthkar: List<AthkarItem> = listOf(
    AthkarItem(
        "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ. اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ... (آية الكرسي)",
        "من قالها حين يصبح أُجير من الجن حتى يمسي.",
        1
    ),
    AthkarItem(
        "قُلْ هُوَ اللَّهُ أَحَدٌ ... (الإخلاص) + قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ... + قُلْ أَعُوذُ بِرَبِّ النَّاسِ ... (المعوذات)",
        "من قالها حين يصبح وحين يمسي كفته من كل شيء.",
        3
    ),
    AthkarItem(
        "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ.",
        "من قالها موقناً بها فتح الله له أبواب الجنة.",
        1
    ),
    AthkarItem(
        "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ.",
        "دعاء جامع للتفويض إلى الله.",
        1
    ),
    AthkarItem(
        "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.",
        "كلمات يحصيها الرحمن ويثقل بها الميزان.",
        3
    ),
    AthkarItem(
        "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
        "من قالها ثلاثاً حين يصبح وحين يمسي لم يضره شيء.",
        3
    ),
    AthkarItem(
        "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
        "من قالها حين يمسي ثلاثاً لم تضره حُمَة تلك الليلة.",
        3
    ),
    AthkarItem(
        "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.",
        "من قالها مائة مرة حين يصبح وحين يمسي غُفرت خطاياه وإن كانت مثل زبد البحر.",
        100
    ),
    AthkarItem(
        "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
        "من قالها عشراً حين يصبح كان له عدل رقبة من ولد إسماعيل.",
        10
    ),
    AthkarItem(
        "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ.",
        "من لزم الاستغفار جعل الله له من كل ضيق مخرجاً.",
        100
    )
)

private val eveningAthkar: List<AthkarItem> = listOf(
    AthkarItem(
        "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ. اللَّهُ لَا إِلَهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ... (آية الكرسي)",
        "من قالها حين يمسي أُجير من الجن حتى يصبح.",
        1
    ),
    AthkarItem(
        "قُلْ هُوَ اللَّهُ أَحَدٌ ... (الإخلاص) + المعوذتان.",
        "من قالها حين يمسي ثلاثاً كفته من كل شيء.",
        3
    ),
    AthkarItem(
        "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ.",
        "من قالها موقناً بها فُتحت له أبواب الجنة.",
        1
    ),
    AthkarItem(
        "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.",
        "تفويض الأمر إلى الله في المساء.",
        1
    ),
    AthkarItem(
        "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.",
        "كلمات ثقيلة في الميزان.",
        3
    ),
    AthkarItem(
        "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.",
        "من قالها ثلاثاً حين يمسي لم يضره شيء.",
        3
    ),
    AthkarItem(
        "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.",
        "من قالها حين يمسي ثلاثاً لم تضره حُمَة تلك الليلة.",
        3
    ),
    AthkarItem(
        "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.",
        "من قالها مائة مرة حين يمسي غُفرت خطاياه وإن كانت مثل زبد البحر.",
        100
    ),
    AthkarItem(
        "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ.",
        "من قالها عشراً حين يمسي كان له عدل رقبة.",
        10
    ),
    AthkarItem(
        "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ.",
        "لزوم الاستغفار سبب للفرج.",
        100
    )
)

private val afterPrayerAthkar: List<AthkarItem> = listOf(
    AthkarItem(
        "أَسْتَغْفِرُ اللَّهَ (ثلاثاً)، اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ، تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ.",
        "أذكار تُقال عقب كل صلاة مفروضة.",
        1
    ),
    AthkarItem(
        "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، اللَّهُمَّ لَا مَانِعَ لِمَا أَعْطَيْتَ، وَلَا مُعْطِيَ لِمَا مَنَعْتَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ.",
        "من قالها دبر كل صلاة غُفرت ذنوبه وإن كانت مثل زبد البحر.",
        1
    ),
    AthkarItem(
        "سُبْحَانَ اللَّهِ.",
        "التسبيح دبر الصلوات.",
        33
    ),
    AthkarItem(
        "الْحَمْدُ لِلَّهِ.",
        "التحميد دبر الصلوات.",
        33
    ),
    AthkarItem(
        "اللَّهُ أَكْبَرُ.",
        "التكبير دبر الصلوات (تمام المائة).",
        34
    ),
    AthkarItem(
        "آيَةُ الْكُرْسِيِّ دُبُرَ كُلِّ صَلَاةٍ مَكْتُوبَةٍ.",
        "من قرأها دبر كل صلاة لم يمنعه من دخول الجنة إلا الموت.",
        1
    ),
    AthkarItem(
        "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا (عند النوم).",
        "يُقال عند أخذ المضجع للنوم.",
        1
    ),
    AthkarItem(
        "اللَّهُمَّ قَنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ (ثلاثاً).",
        "من قالها عند النوم ثلاثاً.",
        3
    ),
    AthkarItem(
        "سُبْحَانَ اللَّهِ (ثلاثاً وثلاثين)، وَالْحَمْدُ لِلَّهِ (ثلاثاً وثلاثين)، وَاللَّهُ أَكْبَرُ (ثلاثاً وثلاثين)، وَلَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ ... (تمام المائة).",
        "من قالها عند النوم خير له من خادم يخدمه.",
        1
    )
)

private val athkarTabs: List<Pair<String, List<AthkarItem>>> = listOf(
    "أذكار الصباح" to morningAthkar,
    "أذكار المساء" to eveningAthkar,
    "أذكار بعد الصلاة والنوم" to afterPrayerAthkar
)

@Composable
private fun AthkarRow(item: AthkarItem) {
    var remaining by remember(item) { mutableIntStateOf(item.count) }
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable { if (remaining > 0) remaining -= 1 },
        shape = RoundedCornerShape(14.dp),
        color = if (focused) athkarGold.copy(alpha = 0.16f) else athkarCardBg,
        border = BorderStroke(
            if (focused) 3.dp else 1.dp,
            if (focused) athkarGold else athkarGold.copy(alpha = 0.22f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(item.text, color = athkarText, fontSize = 16.sp, textAlign = TextAlign.Right)
            if (item.virtue.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text("فضله: ${item.virtue}", color = athkarVirtueColor, fontSize = 13.sp, textAlign = TextAlign.Right)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "المتبقي: ${remaining}",
                    color = if (remaining == 0) athkarDoneColor else athkarGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                if (remaining == 0) {
                    Text("✓ تمّ", color = athkarDoneColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text("اضغط للإنقاص", color = athkarMuted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun AthkarPanel(modifier: Modifier = Modifier) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }
    Surface(modifier = modifier.fillMaxSize(), color = athkarBgColor) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("أذكار الصباح والمساء", color = athkarGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("اضغط على الذكر للإنقاص", color = athkarMuted, fontSize = 13.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                athkarTabs.forEachIndexed { idx, (title, _) ->
                    val active = selectedTab == idx
                    Surface(
                        modifier = Modifier
                            .then(if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                            .focusable()
                            .onFocusChanged { if (it.isFocused) selectedTab = idx }
                            .clickable { selectedTab = idx },
                        shape = RoundedCornerShape(50),
                        color = if (active) athkarGold else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, if (active) athkarGold else Color.White.copy(alpha = 0.15f))
                    ) {
                        Text(
                            title,
                            color = if (active) athkarBgColor else athkarText,
                            fontSize = 14.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(athkarTabs[selectedTab].second) { item ->
                    AthkarRow(item)
                }
            }
        }
    }
}

@Composable
fun AthkarDialog(onDismiss: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
        ) {
            BackHandler(onBack = onDismiss)
            AthkarPanel(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
fun AdhkarExpandedDialog(onDismiss: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BackHandler(onBack = onDismiss)
        AthkarPanel(modifier = Modifier.fillMaxSize())
    }
}