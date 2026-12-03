package com.palestine.tvlauncher.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.PowerManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.palestine.tvlauncher.data.LauncherPreferences
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.network.LiveRepository
import com.palestine.tvlauncher.network.QuranRadio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ===================== لوحة ألوان SaudiTV (مستخرجة من :root في saudi-tv.html) =====================
// نسخة مستقلة خاصة بالمصحف حتى لا نلمس ملف الأحاديث/الأذكار.
private val qBg = Color(0xF50B101B)          // خلفية زجاجية داكنة هادئة تغطي كامل الشاشة
private val qText = Color(0xFFE6ECF7)        // --pt  النص الأساسي
private val qMuted = Color(0xFF98A3B8)       // --ps  النص الثانوي
private val qAccent = Color(0xFF9DB8F2)      // --pa  العناوين والمصدر
private val qBorder = Color(0xFF2E374A)      // --pd  الفواصل والحدود
private val qPanel = Color(0xA8161C2A)       // rgba(22,28,42,.66) خلفية البطاقات الزجاجية
private val qPanelSolid = Color(0xFF161C2A)  // --pn
private val qGold = Color(0xFFFACC15)        // إطار التحديد الذهبي الساطع

// ===================== بيانات السور: الاسم + عدد الآيات + النوع =====================
private data class SurahMeta(val num: Int, val name: String, val ayahCount: Int, val type: String)

private val quranSurahMeta: List<SurahMeta> = listOf(
    SurahMeta(1, "الفاتحة", 7, "مكية"),
    SurahMeta(2, "البقرة", 286, "مدنية"),
    SurahMeta(3, "آل عمران", 200, "مدنية"),
    SurahMeta(4, "النساء", 176, "مدنية"),
    SurahMeta(5, "المائدة", 120, "مدنية"),
    SurahMeta(6, "الأنعام", 165, "مكية"),
    SurahMeta(7, "الأعراف", 206, "مكية"),
    SurahMeta(8, "الأنفال", 75, "مدنية"),
    SurahMeta(9, "التوبة", 129, "مدنية"),
    SurahMeta(10, "يونس", 109, "مكية"),
    SurahMeta(11, "هود", 123, "مكية"),
    SurahMeta(12, "يوسف", 111, "مكية"),
    SurahMeta(13, "الرعد", 43, "مدنية"),
    SurahMeta(14, "إبراهيم", 52, "مكية"),
    SurahMeta(15, "الحجر", 99, "مكية"),
    SurahMeta(16, "النحل", 128, "مكية"),
    SurahMeta(17, "الإسراء", 111, "مكية"),
    SurahMeta(18, "الكهف", 110, "مكية"),
    SurahMeta(19, "مريم", 98, "مكية"),
    SurahMeta(20, "طه", 135, "مكية"),
    SurahMeta(21, "الأنبياء", 112, "مكية"),
    SurahMeta(22, "الحج", 78, "مدنية"),
    SurahMeta(23, "المؤمنون", 118, "مكية"),
    SurahMeta(24, "النور", 64, "مدنية"),
    SurahMeta(25, "الفرقان", 77, "مكية"),
    SurahMeta(26, "الشعراء", 227, "مكية"),
    SurahMeta(27, "النمل", 93, "مكية"),
    SurahMeta(28, "القصص", 88, "مكية"),
    SurahMeta(29, "العنكبوت", 69, "مكية"),
    SurahMeta(30, "الروم", 60, "مكية"),
    SurahMeta(31, "لقمان", 34, "مكية"),
    SurahMeta(32, "السجدة", 30, "مكية"),
    SurahMeta(33, "الأحزاب", 73, "مدنية"),
    SurahMeta(34, "سبأ", 54, "مكية"),
    SurahMeta(35, "فاطر", 45, "مكية"),
    SurahMeta(36, "يس", 83, "مكية"),
    SurahMeta(37, "الصافات", 182, "مكية"),
    SurahMeta(38, "ص", 88, "مكية"),
    SurahMeta(39, "الزمر", 75, "مكية"),
    SurahMeta(40, "غافر", 85, "مكية"),
    SurahMeta(41, "فصلت", 54, "مكية"),
    SurahMeta(42, "الشورى", 53, "مكية"),
    SurahMeta(43, "الزخرف", 89, "مكية"),
    SurahMeta(44, "الدخان", 59, "مكية"),
    SurahMeta(45, "الجاثية", 37, "مكية"),
    SurahMeta(46, "الأحقاف", 35, "مكية"),
    SurahMeta(47, "محمد", 38, "مدنية"),
    SurahMeta(48, "الفتح", 29, "مدنية"),
    SurahMeta(49, "الحجرات", 18, "مدنية"),
    SurahMeta(50, "ق", 45, "مكية"),
    SurahMeta(51, "الذاريات", 60, "مكية"),
    SurahMeta(52, "الطور", 49, "مكية"),
    SurahMeta(53, "النجم", 62, "مكية"),
    SurahMeta(54, "القمر", 55, "مكية"),
    SurahMeta(55, "الرحمن", 78, "مدنية"),
    SurahMeta(56, "الواقعة", 96, "مكية"),
    SurahMeta(57, "الحديد", 29, "مدنية"),
    SurahMeta(58, "المجادلة", 22, "مدنية"),
    SurahMeta(59, "الحشر", 24, "مدنية"),
    SurahMeta(60, "الممتحنة", 13, "مدنية"),
    SurahMeta(61, "الصف", 14, "مدنية"),
    SurahMeta(62, "الجمعة", 11, "مدنية"),
    SurahMeta(63, "المنافقون", 11, "مدنية"),
    SurahMeta(64, "التغابن", 18, "مدنية"),
    SurahMeta(65, "الطلاق", 12, "مدنية"),
    SurahMeta(66, "التحريم", 12, "مدنية"),
    SurahMeta(67, "الملك", 30, "مكية"),
    SurahMeta(68, "القلم", 52, "مكية"),
    SurahMeta(69, "الحاقة", 52, "مكية"),
    SurahMeta(70, "المعارج", 44, "مكية"),
    SurahMeta(71, "نوح", 28, "مكية"),
    SurahMeta(72, "الجن", 28, "مكية"),
    SurahMeta(73, "المزمل", 20, "مكية"),
    SurahMeta(74, "المدثر", 56, "مكية"),
    SurahMeta(75, "القيامة", 40, "مكية"),
    SurahMeta(76, "الإنسان", 31, "مدنية"),
    SurahMeta(77, "المرسلات", 50, "مكية"),
    SurahMeta(78, "النبأ", 40, "مكية"),
    SurahMeta(79, "النازعات", 46, "مكية"),
    SurahMeta(80, "عبس", 42, "مكية"),
    SurahMeta(81, "التكوير", 29, "مكية"),
    SurahMeta(82, "الانفطار", 19, "مكية"),
    SurahMeta(83, "المطففين", 36, "مكية"),
    SurahMeta(84, "الانشقاق", 25, "مكية"),
    SurahMeta(85, "البروج", 22, "مكية"),
    SurahMeta(86, "الطارق", 17, "مكية"),
    SurahMeta(87, "الأعلى", 19, "مكية"),
    SurahMeta(88, "الغاشية", 26, "مكية"),
    SurahMeta(89, "الفجر", 30, "مكية"),
    SurahMeta(90, "البلد", 20, "مكية"),
    SurahMeta(91, "الشمس", 15, "مكية"),
    SurahMeta(92, "الليل", 21, "مكية"),
    SurahMeta(93, "الضحى", 11, "مكية"),
    SurahMeta(94, "الشرح", 8, "مكية"),
    SurahMeta(95, "التين", 8, "مكية"),
    SurahMeta(96, "العلق", 19, "مكية"),
    SurahMeta(97, "القدر", 5, "مكية"),
    SurahMeta(98, "البينة", 8, "مدنية"),
    SurahMeta(99, "الزلزلة", 8, "مدنية"),
    SurahMeta(100, "العاديات", 11, "مكية"),
    SurahMeta(101, "القارعة", 11, "مكية"),
    SurahMeta(102, "التكاثر", 8, "مكية"),
    SurahMeta(103, "العصر", 3, "مكية"),
    SurahMeta(104, "الهمزة", 9, "مكية"),
    SurahMeta(105, "الفيل", 5, "مكية"),
    SurahMeta(106, "قريش", 4, "مكية"),
    SurahMeta(107, "الماعون", 7, "مكية"),
    SurahMeta(108, "الكوثر", 3, "مكية"),
    SurahMeta(109, "الكافرون", 6, "مكية"),
    SurahMeta(110, "النصر", 3, "مدنية"),
    SurahMeta(111, "المسد", 5, "مكية"),
    SurahMeta(112, "الإخلاص", 4, "مكية"),
    SurahMeta(113, "الفلق", 5, "مكية"),
    SurahMeta(114, "الناس", 6, "مكية")
)

private fun qDigits(n: Int): String = PalestineData.toArabicDigits(n.toString())

// ===================== بيانات القرآن المحلية =====================
private data class Ayah(val numberInSurah: Int, val text: String, val juz: Int, val page: Int)

private data class QuranLocalData(
    val ayahsBySurah: Map<Int, List<Ayah>>,
    val tafsirBySurah: Map<Int, List<String>>
)

// تحميل السور الـ 114 والآيات العثمانية والتفسير الميسر وأرقام الصفحات/الأجزاء من الأصول المحلية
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

// ===================== زر مخصّص: إطار ذهبي فوري عند المرور بالأسهم =====================
@Composable
private fun QButton(
    label: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = when {
            focused -> qGold.copy(alpha = 0.18f)
            active -> qAccent.copy(alpha = 0.20f)
            else -> qPanel
        },
        border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) qGold else qBorder)
    ) {
        Text(
            label,
            color = if (focused) qGold else qText,
            fontFamily = AppFontCache.thmanyah,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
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
    // القسم النشط حالياً: "surah" = عمود السور الأيمن، "ayah" = صفحة الآيات اليسرى
    var activeSection by remember { mutableStateOf("surah") }
    // زيادة هذا العداد تطلب التمرير إلى الآية المحددة (زر «متابعة»)
    var scrollTrigger by remember { mutableIntStateOf(0) }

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

    // خط المصحف العثماني (AmiriQuran) وخط العناوين (Thmanyah) من الذاكرة المؤقتة
    val quranFontFamily: FontFamily = AppFontCache.amiriQuran
    val titleFontFamily: FontFamily = AppFontCache.thmanyah

    LaunchedEffect(selectedSurah, selectedAyah) {
        prefs.edit().putInt("last_surah", selectedSurah).putInt("last_ayah", selectedAyah).apply()
        runCatching { launcherPrefs.saveLastQuranPosition(selectedSurah, selectedAyah) }
    }

    // عند تغيير السورة: أعد صفحة الآيات إلى الأعلى
    LaunchedEffect(selectedSurah) {
        ayahListState.scrollToItem(0)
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
    val surahMeta = quranSurahMeta.firstOrNull { it.num == selectedSurah }
    val surahName = surahMeta?.name ?: ""
    val filteredSurahs = remember(searchQuery) {
        if (searchQuery.isBlank()) quranSurahMeta
        else quranSurahMeta.filter {
            it.name.contains(searchQuery, ignoreCase = true) || it.num.toString() == searchQuery.trim()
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
                    .background(qBg)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Back) {
                            handleBack()
                            true
                        } else false
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 18.dp)) {
                    // ===== الرأس العلوي: العنوان يميناً وكبسولة المتابعة + أزرار التحكم يساراً =====
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "القرآن الكريم",
                                color = qAccent,
                                fontFamily = titleFontFamily,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = qPanel,
                                border = BorderStroke(1.dp, qGold.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    "تابع: $surahName - ${qDigits(selectedAyah)}",
                                    color = qText,
                                    fontFamily = titleFontFamily,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QButton("بحث", showSearch) { showSearch = !showSearch; if (!showSearch) searchQuery = "" }
                            QButton(if (showTafsir) "إخفاء التفسير" else "إظهار التفسير", showTafsir) { showTafsir = !showTafsir }
                            QButton(if (fullPage) "إلغاء ملء الصفحة" else "ملء الصفحة", fullPage) { fullPage = !fullPage }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = qBorder)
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
                            quranFont = quranFontFamily,
                            titleFont = titleFontFamily,
                            active = true,
                            scrollTrigger = scrollTrigger,
                            onActivate = { activeSection = "ayah" },
                            onAyahClick = { selectedAyah = it.numberInSurah }
                        )
                    } else {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            // العمود الأيمن: قائمة السور (الاسم + عدد الآيات + النوع) أو التفسير الميسر
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(qPanel)
                                    .onFocusChanged { if (it.hasFocus) activeSection = "surah" }
                                    .then(if (activeSection == "surah") Modifier.border(1.5.dp, qAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)) else Modifier)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (showTafsir) {
                                    TafsirPanel(tafsirLines = tafsirLines, titleFont = titleFontFamily)
                                } else {
                                    if (showSearch) {
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            placeholder = { Text("ابحث عن سورة...", color = qMuted) },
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
                                        items(filteredSurahs) { meta ->
                                            SurahRow(
                                                meta = meta,
                                                selected = selectedSurah == meta.num,
                                                titleFont = titleFontFamily,
                                                onClick = { selectedSurah = meta.num; selectedAyah = 1 }
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            // الوسط واليسار: صفحة الآيات بالرسم العثماني كصفحة مصحف متصلة
                            AyahPage(
                                modifier = Modifier.weight(2f).fillMaxHeight(),
                                surahName = surahName,
                                ayahs = ayahs,
                                selectedAyah = selectedAyah,
                                listState = ayahListState,
                                loading = loading,
                                quranFont = quranFontFamily,
                                titleFont = titleFontFamily,
                                active = activeSection == "ayah",
                                scrollTrigger = scrollTrigger,
                                onActivate = { activeSection = "ayah" },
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
                            QButton("السابق") {
                                if (radios.isNotEmpty()) {
                                    reciterIndex = (reciterIndex - 1 + radios.size) % radios.size
                                    if (isPlaying) playReciter(reciterIndex)
                                }
                            }
                            QButton(if (isPlaying) "إيقاف" else "تشغيل", isPlaying) { togglePlay() }
                            QButton("التالي") {
                                if (radios.isNotEmpty()) {
                                    reciterIndex = (reciterIndex + 1) % radios.size
                                    if (isPlaying) playReciter(reciterIndex)
                                }
                            }
                            QButton("متابعة") { scrollTrigger++ }
                        }
                        QButton("اختر القارئ", showReciterPicker) { showReciterPicker = !showReciterPicker }
                    }
                }

                if (showReciterPicker) {
                    ReciterPickerOverlay(
                        radios = radios,
                        selectedIndex = reciterIndex,
                        titleFont = titleFontFamily,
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

// ===================== صف السورة في العمود الأيمن: الاسم + عدد الآيات والنوع =====================
@Composable
private fun SurahRow(
    meta: SurahMeta,
    selected: Boolean,
    titleFont: FontFamily,
    onClick: () -> Unit
) {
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
            focused -> qGold.copy(alpha = 0.16f)
            selected -> qAccent.copy(alpha = 0.16f)
            else -> Color.Transparent
        },
        border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) qGold else qBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    meta.name,
                    color = if (focused) qGold else qText,
                    fontFamily = titleFont,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${qDigits(meta.ayahCount)} آية • ${meta.type}",
                    color = if (focused) qGold.copy(alpha = 0.85f) else qMuted,
                    fontFamily = titleFont,
                    fontSize = 12.sp
                )
            }
            Text(
                qDigits(meta.num),
                color = if (focused) qGold else qAccent,
                fontFamily = titleFont,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ===================== صفحة الآيات: إطار واحد + عنوان مزخرف + آيات متصلة كصفحة مصحف =====================
@Composable
private fun AyahPage(
    modifier: Modifier,
    surahName: String,
    ayahs: List<Ayah>,
    selectedAyah: Int,
    listState: LazyListState,
    loading: Boolean,
    quranFont: FontFamily,
    titleFont: FontFamily,
    active: Boolean = false,
    scrollTrigger: Int = 0,
    onActivate: () -> Unit = {},
    onAyahClick: (Ayah) -> Unit
) {
    Surface(
        modifier = modifier
            .focusable()
            .onFocusChanged { if (it.hasFocus) onActivate() },
        shape = RoundedCornerShape(14.dp),
        color = qPanel,
        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) qAccent.copy(alpha = 0.55f) else qBorder)
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            // عنوان السورة المزخرف في الأعلى داخل إطار واحد
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = qPanelSolid,
                border = BorderStroke(1.dp, qGold.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp, horizontal = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val juz = ayahs.firstOrNull()?.juz ?: 0
                    val page = ayahs.firstOrNull()?.page ?: 0
                    Text(
                        "الجزء ${qDigits(juz)}  •  الصفحة ${qDigits(page)}",
                        color = qMuted,
                        fontFamily = titleFont,
                        fontSize = 13.sp
                    )
                    Text(
                        "﴿ سورة $surahName ﴾",
                        color = qAccent,
                        fontFamily = titleFont,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (loading && ayahs.isEmpty()) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text("جاري تحميل السورة...", color = qMuted, fontFamily = titleFont, fontSize = 15.sp)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    item {
                        FlowingMushafText(
                            ayahs = ayahs,
                            selectedAyah = selectedAyah,
                            quranFont = quranFont,
                            titleFont = titleFont,
                            listState = listState,
                            scrollTrigger = scrollTrigger,
                            onAyahClick = onAyahClick
                        )
                    }
                }
            }
        }
    }
}

// نطاق مقاطع النص داخل صفحة المصحف (لاستخراج رقم الآية من موضع اللمس)
private data class MushafRange(val start: Int, val end: Int, val ayah: Ayah)

private data class MushafData(
    val annotated: AnnotatedString,
    val ranges: List<MushafRange>
) {
    fun ayahAt(offset: Int): Ayah? = ranges.firstOrNull { offset in it.start until it.end }?.ayah
    fun startIndexFor(ayahNumber: Int): Int? = ranges.firstOrNull { it.ayah.numberInSurah == ayahNumber }?.start
}

// بناء نص السورة كصفحة مصحف متصلة مع زخرفة رقم الآية ﴿١﴾ وسط السطر
private fun buildMushaf(ayahs: List<Ayah>, selectedAyah: Int, titleFont: FontFamily): MushafData {
    val builder = AnnotatedString.Builder()
    val ranges = ArrayList<MushafRange>(ayahs.size)
    ayahs.forEachIndexed { index, ayah ->
        val start = builder.length
        val isSelected = ayah.numberInSurah == selectedAyah
        val highlight = if (isSelected) qAccent.copy(alpha = 0.14f) else Color.Transparent
        val fg = if (isSelected) qGold else qText
        builder.withStyle(SpanStyle(color = fg, background = highlight)) { append(ayah.text) }
        builder.append(" ")
        builder.withStyle(SpanStyle(color = qAccent, fontFamily = titleFont, fontWeight = FontWeight.Bold, background = highlight)) {
            append("﴿${qDigits(ayah.numberInSurah)}﴾")
        }
        val end = builder.length
        ranges.add(MushafRange(start, end, ayah))
        if (index < ayahs.size - 1) builder.append("  ")
    }
    return MushafData(builder.toAnnotatedString(), ranges)
}

// نص السورة المتدفق: الآيات بجانب بعضها مع رقم الآية، وإطار تحديد خفيف للآية المختارة
@Composable
private fun FlowingMushafText(
    ayahs: List<Ayah>,
    selectedAyah: Int,
    quranFont: FontFamily,
    titleFont: FontFamily,
    listState: LazyListState,
    scrollTrigger: Int,
    onAyahClick: (Ayah) -> Unit
) {
    val data = remember(ayahs, selectedAyah) { buildMushaf(ayahs, selectedAyah, titleFont) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        text = data.annotated,
        fontFamily = quranFont,
        fontSize = 24.sp,
        lineHeight = 40.sp,
        color = qText,
        textAlign = TextAlign.Justify,
        onTextLayout = { layout = it },
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures { off ->
                    val lr = layout ?: return@detectTapGestures
                    val idx = lr.getOffsetForPosition(off)
                    data.ayahAt(idx)?.let { onAyahClick(it) }
                }
            }
    )

    LaunchedEffect(scrollTrigger) {
        if (scrollTrigger <= 0) return@LaunchedEffect
        val lr = layout ?: return@LaunchedEffect
        val start = data.startIndexFor(selectedAyah) ?: return@LaunchedEffect
        val line = lr.getLineForOffset(start.coerceIn(0, data.annotated.length - 1))
        listState.scrollBy(lr.getLineBottom(line))
    }
}

// ===================== لوحة التفسير الميسر =====================
@Composable
private fun TafsirPanel(tafsirLines: List<String>, titleFont: FontFamily) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "التفسير الميسر",
            color = qAccent,
            fontFamily = titleFont,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        if (tafsirLines.isEmpty()) {
            Text("لا يوجد تفسير متاح", color = qMuted, fontFamily = titleFont, fontSize = 14.sp)
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(tafsirLines) { line ->
                    Text(
                        line,
                        color = qText,
                        fontSize = 15.sp,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        textAlign = TextAlign.Right
                    )
                }
            }
        }
    }
}

// ===================== اختيار القارئ =====================
@Composable
private fun ReciterPickerOverlay(
    radios: List<QuranRadio>,
    selectedIndex: Int,
    titleFont: FontFamily,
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
            color = qPanelSolid,
            border = BorderStroke(1.dp, qBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اختر القارئ", color = qAccent, fontFamily = titleFont, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    QButton("إغلاق") { onDismiss() }
                }
                Spacer(Modifier.height(8.dp))
                if (radios.isEmpty()) {
                    Text("لا توجد قرّاء متاحون", color = qMuted, fontFamily = titleFont, fontSize = 14.sp)
                } else {
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        itemsIndexed(radios) { index, radio ->
                            ReciterRow(
                                index = index,
                                name = radio.name,
                                selected = index == selectedIndex,
                                titleFont = titleFont,
                                onClick = { onSelect(index) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReciterRow(
    index: Int,
    name: String,
    selected: Boolean,
    titleFont: FontFamily,
    onClick: () -> Unit
) {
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
            focused -> qGold.copy(alpha = 0.16f)
            selected -> qAccent.copy(alpha = 0.16f)
            else -> Color.Transparent
        },
        border = BorderStroke(if (focused) 3.dp else 1.dp, if (focused) qGold else qBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                name,
                color = if (focused) qGold else qText,
                fontFamily = titleFont,
                fontSize = 15.sp,
                textAlign = TextAlign.Right
            )
            Text(
                qDigits(index + 1),
                color = if (focused) qGold else qAccent,
                fontFamily = titleFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}