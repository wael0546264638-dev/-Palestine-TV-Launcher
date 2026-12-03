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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.content.Context
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.PowerManager
import androidx.activity.compose.BackHandler
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.data.LauncherPreferences
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.network.LiveRepository
import com.palestine.tvlauncher.network.QuranRadio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ===================== لوحة ألوان SaudiTV (مستخرجة من :root في saudi-tv.html) =====================
private val svBg = Color(0xF50B101B)          // خلفية هادئة تغطي كامل الشاشة
private val svText = Color(0xFFE6ECF7)        // --pt  النص الأساسي
private val svMuted = Color(0xFF98A3B8)       // --ps  النص الثانوي
private val svAccent = Color(0xFF9DB8F2)      // --pa  العناوين والمصدر
private val svBorder = Color(0xFF2E374A)      // --pd  الفواصل والحدود
private val svPanel = Color(0xA8161C2A)       // rgba(22,28,42,.66) خلفية البطاقات
private val svPanelSolid = Color(0xFF161C2A)  // --pn
private val svGold = Color(0xFFFACC15)        // إطار التركيز الذهبي الساطع
private val svGood = Color(0xFF57D294)        // --green-lt
private val svRed = Color(0xFFEE6A50)         // --red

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

// ===================== مكوّن الزر المخصّص (إصلاح التركيز بالريموت) =====================
// onFocusChanged + focusable() قبل clickable ليظهر إطار ذهبي ساطع (3.dp) فور المرور بالأسهم.
@Composable
private fun SvButton(
    label: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onFocus: (Boolean) -> Unit = {},
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .focusable()
            .onFocusChanged { focused = it.isFocused; onFocus(it.isFocused) }
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = when {
            focused -> svGold.copy(alpha = 0.18f)
            active -> svAccent.copy(alpha = 0.20f)
            else -> svPanel
        },
        border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) svGold else svBorder)
    ) {
        Text(
            label,
            color = if (focused) svGold else svText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

// ===================== بيانات القرآن المحلية =====================
private data class Ayah(val numberInSurah: Int, val text: String, val juz: Int, val page: Int)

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

// ===================== المصحف الشريف =====================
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

    LaunchedEffect(Unit) {
        localQuran = withContext(Dispatchers.IO) { loadQuranLocalData(context) }
    }

    // خط المصحف العثماني (AmiriQuran) من الذاكرة المؤقتة — يُقرأ مرة واحدة لا أثناء الرسم
    val quranFontFamily = AppFontCache.amiriQuran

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
        if (showReciterPicker) showReciterPicker = false
        else if (fullPage) fullPage = false
        else onDismiss()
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
                    .background(svBg)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                            handleBack()
                            true
                        } else false
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 18.dp)) {
                    // ===== الرأس العلوي: العنوان يميناً وأزرار التحكم يساراً =====
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("القرآن الكريم", color = svAccent, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "تابع: $surahName ${PalestineData.toArabicDigits(selectedAyah.toString())}",
                                color = svMuted,
                                fontSize = 14.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SvButton("بحث", showSearch) { showSearch = !showSearch; if (!showSearch) searchQuery = "" }
                            SvButton(if (showTafsir) "إخفاء التفسير" else "إظهار التفسير", showTafsir) { showTafsir = !showTafsir }
                            SvButton(if (fullPage) "إلغاء ملء الصفحة" else "ملء الصفحة", fullPage) { fullPage = !fullPage }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = svBorder)
                    Spacer(Modifier.height(10.dp))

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
                            // العمود الأيمن: قائمة السور أو لوحة التفسير الميسّر
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(svPanel)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (showTafsir) {
                                    TafsirPanel(tafsirLines = tafsirLines)
                                } else {
                                    if (showSearch) {
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            placeholder = { Text("ابحث عن سورة...", color = svMuted) },
                                            modifier = Modifier.fillMaxWidth(),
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
                            Spacer(Modifier.width(10.dp))
                            // الوسط واليسار: صفحة الآيات بالرسم العثماني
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
                    Spacer(Modifier.height(10.dp))

                    // ===== الشريط السفلي للتلاوة =====
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SvButton("السابق") {
                                if (radios.isNotEmpty()) {
                                    reciterIndex = (reciterIndex - 1 + radios.size) % radios.size
                                    if (isPlaying) playReciter(reciterIndex)
                                }
                            }
                            SvButton(if (isPlaying) "إيقاف" else "تشغيل", isPlaying) { togglePlay() }
                            SvButton("التالي") {
                                if (radios.isNotEmpty()) {
                                    reciterIndex = (reciterIndex + 1) % radios.size
                                    if (isPlaying) playReciter(reciterIndex)
                                }
                            }
                            SvButton("متابعة") {
                                scope.launch {
                                    val idx = ayahs.indexOfFirst { it.numberInSurah == selectedAyah }
                                    if (idx >= 0) ayahListState.scrollToItem(idx)
                                }
                            }
                        }
                        SvButton("اختر القارئ", showReciterPicker) { showReciterPicker = !showReciterPicker }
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
        color = when {
            focused -> svGold.copy(alpha = 0.16f)
            selected -> svAccent.copy(alpha = 0.16f)
            else -> Color.Transparent
        },
        border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) svGold else svBorder)
    ) {
        Text(
            "$num. $name",
            color = if (focused) svGold else svText,
            fontSize = 15.sp,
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
        color = when {
            focused -> svGold.copy(alpha = 0.16f)
            selected -> svAccent.copy(alpha = 0.10f)
            else -> Color.Transparent
        },
        border = BorderStroke(if (focused) 3.dp else 0.dp, svGold)
    ) {
        Text(
            ayah.text,
            color = if (focused) svGold else svText,
            fontSize = 24.sp,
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
        color = svPanel,
        border = BorderStroke(1.dp, svBorder)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = svPanelSolid,
                border = BorderStroke(1.dp, svBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("سورة $surahName", color = svAccent, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    val juz = ayahs.firstOrNull()?.juz ?: 0
                    val page = ayahs.firstOrNull()?.page ?: 0
                    Text(
                        PalestineData.toArabicDigits("الجزء $juz  •  الصفحة $page"),
                        color = svMuted,
                        fontSize = 13.sp
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (loading && ayahs.isEmpty()) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("جاري تحميل السورة...", color = svMuted, fontSize = 15.sp)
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
            color = svAccent,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        if (tafsirLines.isEmpty()) {
            Text("لا يوجد تفسير متاح", color = svMuted, fontSize = 14.sp)
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(tafsirLines) { line ->
                    Text(
                        line,
                        color = svText,
                        fontSize = 15.sp,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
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
            color = svPanelSolid,
            border = BorderStroke(1.dp, svBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اختر القارئ", color = svAccent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    SvButton("إغلاق") { onDismiss() }
                }
                Spacer(Modifier.height(8.dp))
                if (radios.isEmpty()) {
                    Text("لا توجد قرّاء متاحون", color = svMuted, fontSize = 14.sp)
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

// ===================== موسوعة الأحاديث النبوية =====================
private data class HadithEx(
    val id: Int,
    val category: Int,
    val att: String,
    val brief: String,
    val fullText: String,
    val explanation: String,
    val benefits: String,
    val takhrij: String
)

private val hadithAttMap = mapOf("a" to "متفق عليه", "b" to "رواه البخاري", "m" to "رواه مسلم")

// تنظيف رموز التحكم والفواصل غير المقروءة واستبدالها بفواصل أسطر نظيفة
private fun cleanHadithText(raw: String): String {
    val sb = StringBuilder(raw.length)
    raw.forEach { ch ->
        when {
            ch == '\uFFFD' || ch == '\u0000' -> sb.append('\n')
            ch.isISOControl() && ch != '\n' && ch != '\t' -> sb.append('\n')
            else -> sb.append(ch)
        }
    }
    return sb.toString().replace(Regex("\n{3,}"), "\n\n").trim()
}

// تحميل الأحاديث من assets/hadith/ (index.txt للمتن والملخص + sharh.txt للشرح والتخريج)
private fun loadHadithEntries(context: Context): List<HadithEx> {
    val order = LinkedHashMap<Int, HadithEx>()
    runCatching {
        context.assets.open("hadith/index.txt").bufferedReader().use { reader ->
            reader.forEachLine { line ->
                if (line.isBlank()) return@forEachLine
                val p = line.split("\t")
                if (p.size >= 6) {
                    val id = p[0].toIntOrNull() ?: return@forEachLine
                    val category = p[2].toIntOrNull() ?: 0
                    val att = hadithAttMap[p[1]] ?: p[1]
                    val brief = cleanHadithText(p[4])
                    val full = cleanHadithText(p[5])
                    if (full.isNotBlank() || brief.isNotBlank()) {
                        order[id] = HadithEx(id, category, att, brief, full, "", "", "")
                    }
                }
            }
        }
    }
    runCatching {
        context.assets.open("hadith/sharh.txt").bufferedReader().use { reader ->
            reader.forEachLine { line ->
                if (line.isBlank()) return@forEachLine
                val p = line.split("\t")
                if (p.size >= 4) {
                    val id = p[0].toIntOrNull() ?: return@forEachLine
                    val exp = cleanHadithText(p[2])
                    val benefits = cleanHadithText(p[3])
                    val takhrij = cleanHadithText(p.getOrNull(5) ?: "")
                    val e = order[id]
                    if (e != null) {
                        order[id] = e.copy(explanation = exp, benefits = benefits, takhrij = takhrij)
                    }
                }
            }
        }
    }
    return order.values.toList()
}

private fun loadHadithFavorites(context: Context): Set<Int> {
    val raw = context.getSharedPreferences("hadith_fav", Context.MODE_PRIVATE)
        .getStringSet("ids", emptySet()) ?: emptySet()
    return raw.mapNotNull { it.toIntOrNull() }.toSet()
}

private fun saveHadithFavorites(context: Context, ids: Set<Int>) {
    context.getSharedPreferences("hadith_fav", Context.MODE_PRIVATE).edit()
        .putStringSet("ids", ids.map { it.toString() }.toSet()).apply()
}

@Composable
fun HadithDialog(config: LauncherConfig, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // خط الحديث (Noto Naskh) من الذاكرة المؤقتة
    val hadithFont = AppFontCache.notoNaskh

    var all by remember { mutableStateOf<List<HadithEx>>(emptyList()) }
    var favorites by remember { mutableStateOf<Set<Int>>(emptySet()) }
    LaunchedEffect(Unit) {
        all = withContext(Dispatchers.IO) { loadHadithEntries(context) }
        favorites = withContext(Dispatchers.IO) { loadHadithFavorites(context) }
    }

    var topic by remember { mutableIntStateOf(0) }      // 0 = الكل
    var source by remember { mutableIntStateOf(0) }     // 0 = الكل، 1 البخاري، 2 مسلم، 3 متفق عليه
    var onlyFav by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var selected by remember { mutableIntStateOf(0) }
    var toolbarFocus by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val detailState = rememberLazyListState()
    val searchFocus = remember { FocusRequester() }
    val rootFocus = remember { FocusRequester() }

    val filtered = remember(all, topic, source, onlyFav, favorites, query) {
        all.filter { e ->
            (topic == 0 || e.category == topic) &&
                (source == 0 ||
                    (source == 1 && e.att.contains("البخاري")) ||
                    (source == 2 && e.att.contains("مسلم")) ||
                    (source == 3 && e.att.contains("متفق"))) &&
                (!onlyFav || favorites.contains(e.id)) &&
                (query.isBlank() || e.brief.contains(query, true) || e.fullText.contains(query, true))
        }
    }
    val current = filtered.getOrNull(selected.coerceIn(0, (filtered.size - 1).coerceAtLeast(0)))

    LaunchedEffect(Unit) { runCatching { rootFocus.requestFocus() } }
    LaunchedEffect(showSearch) { if (showSearch) runCatching { searchFocus.requestFocus() } }

    fun move(step: Int) {
        if (filtered.isEmpty()) return
        selected = ((selected + step) % filtered.size + filtered.size) % filtered.size
        scope.launch { listState.scrollToItem(selected) }
    }

    fun toggleFavorite() {
        val id = current?.id ?: return
        favorites = if (favorites.contains(id)) favorites - id else favorites + id
        saveHadithFavorites(context, favorites)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
        ) {
            BackHandler(onBack = onDismiss)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(svBg)
                    .focusRequester(rootFocus)
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionDown -> {
                                scope.launch { detailState.scroll { scrollBy(140f) } }
                                true
                            }
                            Key.DirectionUp -> {
                                scope.launch { detailState.scroll { scrollBy(-140f) } }
                                true
                            }
                            Key.DirectionLeft -> { if (!toolbarFocus) { move(-1); true } else false }
                            Key.DirectionRight -> { if (!toolbarFocus) { move(1); true } else false }
                            Key.Enter, Key.DirectionCenter -> {
                                if (!toolbarFocus) { toggleFavorite(); true } else false
                            }
                            Key.Back -> { onDismiss(); true }
                            else -> false
                        }
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // ===== العمود الأيمن: العنوان + التصفية + العداد + قائمة الأحاديث =====
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight().background(svPanel).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("الأحاديث", color = svAccent, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SvButton("الموضوع: ${topicLabel(topic)}", topic != 0, onFocus = { toolbarFocus = it }) {
                                    topic = (topic + 1) % hadithTopics.size
                                    selected = 0
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SvButton("المصدر: ${sourceLabel(source)}", source != 0, onFocus = { toolbarFocus = it }) {
                                    source = (source + 1) % 4
                                    selected = 0
                                }
                                SvButton("المفضلة", onlyFav, onFocus = { toolbarFocus = it }) { onlyFav = !onlyFav; selected = 0 }
                            }
                            Text(
                                PalestineData.toArabicDigits("${filtered.size} حديثاً"),
                                color = svMuted,
                                fontSize = 14.sp
                            )
                            HorizontalDivider(color = svBorder)
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                itemsIndexed(filtered) { index, e ->
                                    HadithListRow(
                                        entry = e,
                                        selected = index == selected,
                                        favorite = favorites.contains(e.id),
                                        onClick = { selected = index }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(2.dp))
                        // ===== اللوحة اليسرى الكبيرة: الرأس + الحديث الكامل + الشرح + الفوائد =====
                        Column(
                            modifier = Modifier.weight(2f).fillMaxHeight().background(svPanel).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SvButton("بحث", showSearch, onFocus = { toolbarFocus = it }) {
                                        showSearch = !showSearch
                                        if (!showSearch) query = ""
                                    }
                                    SvButton("أضف إلى المفضلة", current?.let { favorites.contains(it.id) } ?: false, onFocus = { toolbarFocus = it }) {
                                        toggleFavorite()
                                    }
                                }
                                current?.let {
                                    Text(it.att, color = svAccent, fontSize = 14.sp)
                                }
                            }
                            if (showSearch) {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = { query = it; selected = 0 },
                                    placeholder = { Text("ابحث في الأحاديث...", color = svMuted) },
                                    modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                                    singleLine = true
                                )
                            }
                            HorizontalDivider(color = svBorder)
                            if (current == null) {
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    Text("لا توجد أحاديث", color = svMuted, fontSize = 15.sp)
                                }
                            } else {
                                LazyColumn(
                                    state = detailState,
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                ) {
                                    item {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            color = svPanelSolid,
                                            border = BorderStroke(1.dp, svBorder)
                                        ) {
                                            Text(
                                                current.fullText.ifBlank { current.brief },
                                                color = svText,
                                                fontSize = 24.sp,
                                                lineHeight = 44.sp,
                                                fontFamily = hadithFont,
                                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                                textAlign = TextAlign.Right
                                            )
                                        }
                                    }
                                    if (current.takhrij.isNotBlank()) {
                                        item {
                                            Text(
                                                "التخريج: ${current.takhrij}",
                                                color = svAccent,
                                                fontSize = 15.sp,
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                                textAlign = TextAlign.Right
                                            )
                                        }
                                    }
                                    if (current.explanation.isNotBlank()) {
                                        item { SectionHeader("الشرح") }
                                        item {
                                            Text(
                                                current.explanation,
                                                color = svText,
                                                fontSize = 19.sp,
                                                lineHeight = 34.sp,
                                                fontFamily = hadithFont,
                                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                                textAlign = TextAlign.Right
                                            )
                                        }
                                    }
                                    if (current.benefits.isNotBlank()) {
                                        item { SectionHeader("من فوائد الحديث") }
                                        item {
                                            Text(
                                                "• ${current.benefits.replace("\n", "\n• ")}",
                                                color = svText,
                                                fontSize = 18.sp,
                                                lineHeight = 32.sp,
                                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                                textAlign = TextAlign.Right
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val hadithTopics = listOf(
    "الكل", "القرآن الكريم وعلومه", "الحديث وعلومه", "العقيدة", "الفقه وأصوله",
    "الفضائل والآداب", "الدعوة والحسبة", "السيرة والتاريخ"
)

private fun topicLabel(t: Int): String = hadithTopics.getOrElse(t) { "الكل" }

private fun sourceLabel(s: Int): String = when (s) {
    1 -> "البخاري"
    2 -> "مسلم"
    3 -> "متفق عليه"
    else -> "الكل"
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        color = svAccent,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
        textAlign = TextAlign.Right
    )
}

@Composable
private fun HadithListRow(entry: HadithEx, selected: Boolean, favorite: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = when {
            focused -> svGold.copy(alpha = 0.16f)
            selected -> svAccent.copy(alpha = 0.16f)
            else -> Color.Transparent
        },
        border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) svGold else svBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            Text(
                entry.brief.ifBlank { entry.fullText.take(80) },
                color = if (focused) svGold else svText,
                fontSize = 14.sp,
                maxLines = 2,
                textAlign = TextAlign.Right
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(entry.att, color = svMuted, fontSize = 12.sp)
                if (favorite) Text("★", color = svGold, fontSize = 12.sp)
            }
        }
    }
}

// ===================== نظام الأذكار =====================
private data class AthkarItem(val text: String, val virtue: String, val count: Int)

// تحميل أذكار الصباح (المشترك + الصباح) من assets/adhkar/adhkar.txt
private fun loadMorningAthkar(context: Context): List<AthkarItem> {
    val list = mutableListOf<AthkarItem>()
    runCatching {
        context.assets.open("adhkar/adhkar.txt").bufferedReader().use { reader ->
            reader.forEachLine { line ->
                if (line.isBlank()) return@forEachLine
                val p = line.split("|")
                if (p.size >= 4) {
                    val type = p[1].toIntOrNull() ?: 0
                    val count = p[2].toIntOrNull() ?: 1
                    val text = p[3].trim()
                    val virtue = p.getOrNull(4)?.trim() ?: ""
                    if (text.isNotBlank() && (type == 0 || type == 1)) {
                        list += AthkarItem(text, virtue, count)
                    }
                }
            }
        }
    }
    return list
}

private fun arDigits(n: Int): String = PalestineData.toArabicDigits(n.toString())

@Composable
fun AthkarPanel(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<AthkarItem>>(emptyList()) }
    LaunchedEffect(Unit) { items = withContext(Dispatchers.IO) { loadMorningAthkar(context) } }

    var index by remember { mutableIntStateOf(0) }
    var done by remember { mutableIntStateOf(0) }
    val enterDownAt = remember { mutableStateOf(0L) }
    val rootFocus = remember { FocusRequester() }

    // تهيئة العداد عند تغيّر الذكر: يبدأ فارغاً (0) ويمتلئ مع كل ضغطة OK
    LaunchedEffect(index, items) {
        done = 0
    }

    LaunchedEffect(Unit) { runCatching { rootFocus.requestFocus() } }

    fun go(step: Int) {
        if (items.isEmpty()) return
        index = ((index + step) % items.size + items.size) % items.size
    }

    val current = items.getOrNull(index)

    Surface(modifier = modifier.fillMaxSize(), color = svBg) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(rootFocus)
                .focusable()
                .onPreviewKeyEvent { event ->
                    when (event.key) {
                        Key.DirectionLeft -> { if (event.type == KeyEventType.KeyDown) go(-1); true }
                        Key.DirectionRight -> { if (event.type == KeyEventType.KeyDown) go(1); true }
                        Key.Enter, Key.DirectionCenter -> {
                            when (event.type) {
                                KeyEventType.KeyDown -> { enterDownAt.value = System.currentTimeMillis(); true }
                                KeyEventType.KeyUp -> {
                                    val elapsed = System.currentTimeMillis() - enterDownAt.value
                                    if (elapsed >= 700L) { go(1) } else {
                                        val max = current?.count ?: 0
                                        if (done < max) done += 1
                                    }
                                    true
                                }
                                else -> false
                            }
                        }
                        else -> false
                    }
                }
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 26.dp)) {
                // ===== الرأس: العنوان يميناً والعداد يساراً =====
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("أذكار الصباح", color = svAccent, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(
                        arDigits(index + 1) + " من " + arDigits(items.size.coerceAtLeast(1)),
                        color = svMuted,
                        fontSize = 18.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = svBorder)
                Spacer(Modifier.height(10.dp))

                // ===== المنتصف: نص الذكر =====
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (current == null) {
                        Text("جارٍ تحميل الأذكار...", color = svMuted, fontSize = 18.sp)
                    } else {
                        Text(
                            current.text,
                            color = svText,
                            fontSize = 30.sp,
                            lineHeight = 52.sp,
                            fontFamily = AppFontCache.notoNaskh,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                        )
                    }
                }

                // ===== الأسفل: نقاط التكرار + الرقم + الفضل =====
                if (current != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(current.count) { i ->
                            val filled = i < done
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(if (filled) 12.dp else 9.dp)
                                    .background(
                                        if (filled) svGold else svBorder,
                                        CircleShape
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        arDigits(done) + " من " + arDigits(current.count),
                        color = if (done >= current.count && current.count > 0) svGood else svGold,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    if (current.virtue.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            current.virtue,
                            color = svMuted,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                // ===== الشريط السفلي: خط فاصل + إرشادات الريموت =====
                HorizontalDivider(color = svBorder)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("موافق: عدّ • مطوّل: إنهاء الذكر", color = svMuted, fontSize = 14.sp)
                    Text("يمين ويسار: السابق والتالي", color = svMuted, fontSize = 14.sp)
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