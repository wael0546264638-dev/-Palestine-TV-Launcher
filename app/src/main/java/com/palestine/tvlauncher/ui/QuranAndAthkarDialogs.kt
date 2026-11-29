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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalDensity
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.network.SurahHeader
import com.palestine.tvlauncher.network.Verse
import com.palestine.tvlauncher.network.staticSurahList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val quranFocusBorder = Color(0xFFFACC15)

private suspend fun fetchSurahUthmaniImmediate(surahNumber: Int): List<Verse>? = withContext(Dispatchers.IO) {
    fun httpGet(urlStr: String): String? = try {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
    } catch (_: Exception) {
        null
    }

    val raw = httpGet("https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions/ar/quran-uthmani/$surahNumber.json") ?: return@withContext null

    val json = try { JSONObject(raw) } catch (_: Exception) { return@withContext null }
    val ayahs = json.optJSONArray("verses") ?: return@withContext null

    val surah3 = "%03d".format(surahNumber)
    val verses = mutableListOf<Verse>()
    for (i in 0 until ayahs.length()) {
        val a = ayahs.getJSONObject(i)
        val num = a.optInt("id", i + 1)
        var txt = a.optString("text")
        if (i == 0 && surahNumber != 1 && txt.startsWith("بِسْمِ ٱللَّهِ ٱالرَّحْمَٰنِ ٱالرَّحِيمِ")) {
            txt = txt.removePrefix("بِسْمِ ٱللَّهِ ٱالرَّحْمَٰنِ ٱالرَّحِيمِ").trim()
        }
        val ayah3 = "%03d".format(num)
        val audioUrl = "https://everyayah.com/data/Al_Afasy_128kbps/$surah3$ayah3.mp3"
        verses.add(Verse(num, txt, audioUrl, ""))
    }
    verses
}

private suspend fun fetchSurahTafsir(surahNumber: Int): Map<Int, String> = withContext(Dispatchers.IO) {
    fun httpGet(urlStr: String): String? = try {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
    } catch (_: Exception) {
        null
    }

    val raw = httpGet("https://api.alquran.cloud/v1/surah/$surahNumber/ar.muyassar") ?: return@withContext emptyMap()
    val json = try { JSONObject(raw) } catch (_: Exception) { return@withContext emptyMap() }
    val ayahs = json.optJSONObject("data")?.optJSONArray("ayahs") ?: return@withContext emptyMap()
    val map = mutableMapOf<Int, String>()
    for (i in 0 until ayahs.length()) {
        val a = ayahs.getJSONObject(i)
        val num = a.optInt("numberInSurah", i + 1)
        map[num] = a.optString("text")
    }
    map
}

@Composable
private fun QuranControlPill(text: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (focused) Color(0xFF2563EB) else Color.Transparent,
        border = BorderStroke(if (focused) 2.5.dp else 0.dp, quranFocusBorder)
    ) {
        Text(
            text = text,
            color = if (focused) Color(0xFF0F172A) else Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun FullQuranDialog(onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var surahs by remember { mutableStateOf<List<SurahHeader>>(staticSurahList) }
    var selectedSurahNum by remember { mutableIntStateOf(1) }
    var verses by remember { mutableStateOf<List<Verse>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var fontSizeSp by remember { mutableFloatStateOf(24f) }
    var showTafsir by remember { mutableStateOf(false) }
    val surahListFocus = remember { FocusRequester() }
    val versesFocus = remember { FocusRequester() }
    var focusedVerseIndex by remember { mutableIntStateOf(-1) }
    var lastPlayedVerseIndex by remember { mutableIntStateOf(-1) }

    val mediaPlayer = remember {
        android.media.MediaPlayer().apply {
            setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .build()
            )
        }
    }

    fun playVerseAudio(audioUrl: String, verseIndex: Int) {
        if (lastPlayedVerseIndex == verseIndex && mediaPlayer.isPlaying) {
            return
        }
        scope.launch {
            try {
                mediaPlayer.reset()
                mediaPlayer.setDataSource(audioUrl)
                mediaPlayer.setOnPreparedListener {
                    it.start()
                    lastPlayedVerseIndex = verseIndex
                }
                mediaPlayer.setOnErrorListener { _, _, _ ->
                    lastPlayedVerseIndex = -1
                    true
                }
                mediaPlayer.setOnCompletionListener {
                    if (lastPlayedVerseIndex == verseIndex) {
                        lastPlayedVerseIndex = -1
                    }
                }
                mediaPlayer.prepareAsync()
            } catch (_: Exception) {
                lastPlayedVerseIndex = -1
            }
        }
    }

    fun stopAudio() {
        try {
            if (mediaPlayer.isPlaying) mediaPlayer.stop()
            mediaPlayer.reset()
        } catch (_: Exception) {}
        lastPlayedVerseIndex = -1
    }

    suspend fun loadSurah(num: Int) {
        isLoading = true
        focusedVerseIndex = -1
        stopAudio()
        val result = fetchSurahUthmaniImmediate(num)
        verses = result ?: emptyList()
        isLoading = false
        if (!result.isNullOrEmpty()) {
            scope.launch {
                delay(300)
                try {
                    versesFocus.requestFocus()
                } catch (_: Exception) {
                }
            }
            scope.launch {
                val tafsirMap = fetchSurahTafsir(num)
                if (tafsirMap.isNotEmpty() && selectedSurahNum == num) {
                    verses = verses.map { v -> v.copy(tafsir = tafsirMap[v.number] ?: v.tafsir) }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        surahListFocus.requestFocus()
    }

    LaunchedEffect(selectedSurahNum) {
        loadSurah(selectedSurahNum)
    }

    Dialog(
        onDismissRequest = {
            stopAudio()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(0.92f),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0B1120),
            border = BorderStroke(width = 1.5.dp, color = Color(0xFFFBBF24).copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(28.dp))
                        Text(
                            text = surahs.firstOrNull { it.number == selectedSurahNum }?.let { "${it.name}  •  ${it.ayahCount} آية" } ?: "المصحف الشريف الكامل (١١٤ سورة)",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuranControlPill("تصغير الخط -") { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(18f) }
                        QuranControlPill("تكبير الخط +") { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(36f) }
                        QuranControlPill(if (showTafsir) "إخفاء التفسير" else "إظهار التفسير") { showTafsir = !showTafsir }
                        QuranControlPill("إغلاق") { stopAudio(); onDismiss() }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(8.dp)
                            .focusRequester(surahListFocus),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(surahs, key = { it.number }) { s ->
                            val isSelected = s.number == selectedSurahNum
                            val interaction = remember { MutableInteractionSource() }
                            val focused by interaction.collectIsFocusedAsState()
                            var surahItemFocused by remember { mutableStateOf(false) }
                            val surahIsFocused = focused || surahItemFocused
                            val density = LocalDensity.current
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusable()
                                    .onFocusChanged { surahItemFocused = it.isFocused }
                                    .clip(RoundedCornerShape(12.dp))
                                            .graphicsLayer {
                                                if (surahIsFocused) {
                                                    shadowElevation = with(density) { 6.dp.toPx() }
                                                    spotShadowColor = quranFocusBorder.copy(alpha = 0.4f)
                                                }
                                            }
                                    .clickable(interactionSource = interaction, indication = null) { selectedSurahNum = s.number },
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    surahIsFocused -> Color.White
                                    isSelected -> Color(0xFFFBBF24).copy(alpha = 0.25f)
                                    else -> Color.Transparent
                                },
                                border = BorderStroke(
                                    width = if (surahIsFocused) 2.5.dp else 0.dp,
                                    color = if (surahIsFocused) quranFocusBorder else Color.Transparent
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = PalestineData.toArabicDigits("${s.number}. ${s.name}"),
                                        color = if (focused) Color(0xFF0F172A) else if (isSelected) Color(0xFFFBBF24) else Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected || focused) FontWeight.Bold else FontWeight.Normal
                                    )
                                     Text(
                                         text = PalestineData.toArabicDigits("${s.ayahCount} آية"),
                                         color = if (focused) Color(0xFF334155) else Color(0xFF94A3B8),
                                         fontSize = 11.sp
                                     )
                                 }
                             }
                         }
                         item {
                             Spacer(modifier = Modifier.height(32.dp))
                         }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF111C33),
                        border = BorderStroke(width = 1.dp, color = Color.White.copy(alpha = 0.1f))
                    ) {
                        if (isLoading) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("جاري تحميل السورة بالرسم العثماني...", color = Color(0xFFFBBF24), fontSize = 18.sp)
                            }
                        } else if (verses.isNotEmpty()) {
                            val scrollState = rememberScrollState()
                            LaunchedEffect(selectedSurahNum) {
                                try {
                                    scrollState.scrollTo(0)
                                } catch (e: Exception) {
                                }
                            }
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                                    .verticalScroll(scrollState)
                                    .focusRequester(versesFocus),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(verses, key = { it.number }) { verse ->
                                    val verseIndex = verse.number - 1
                                    val isFocused = focusedVerseIndex == verseIndex
                                    val isPlaying = lastPlayedVerseIndex == verseIndex
                                    val interaction = remember { MutableInteractionSource() }
                                    val focused by interaction.collectIsFocusedAsState()
                                    val density = LocalDensity.current

                                    LaunchedEffect(focused) {
                                        if (focused) {
                                            focusedVerseIndex = verseIndex
                                            verse.audioUrl?.let { url ->
                                                playVerseAudio(url, verseIndex)
                                            }
                                        }
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .focusable()
                                            .clickable(interactionSource = interaction, indication = null) {
                                                verse.audioUrl?.let { url ->
                                                    playVerseAudio(url, verseIndex)
                                                }
                                            }
                                            .graphicsLayer {
                                                if (isFocused || isPlaying) {
                                                    shadowElevation = with(density) { 8.dp.toPx() }
                                                    spotShadowColor = Color(0xFFFBBF24).copy(alpha = 0.4f)
                                                }
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = when {
                                            isFocused || isPlaying -> Color(0xFFFBBF24).copy(alpha = 0.15f)
                                            focused -> Color.White.copy(alpha = 0.1f)
                                            else -> Color.Transparent
                                        },
                                        border = BorderStroke(
                                            width = if (isFocused || isPlaying) 3.dp else if (focused) 2.dp else 1.dp,
                                            color = when {
                                                isFocused || isPlaying -> Color(0xFFFBBF24)
                                                focused -> Color.White.copy(alpha = 0.5f)
                                                else -> Color.White.copy(alpha = 0.1f)
                                            }
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = PalestineData.toArabicDigits("﴿${verse.number}﴾"),
                                                    color = if (isFocused || isPlaying) Color(0xFFFBBF24) else Color(0xFF94A3B8),
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (isPlaying) {
                                                    Icon(
                                                        imageVector = Icons.Default.VolumeUp,
                                                        contentDescription = "جاري التشغيل",
                                                        tint = Color(0xFFFBBF24),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                              Text(
                                                  text = verse.text,
                                                  color = Color(0xFFF8FAFC),
                                                  fontSize = fontSizeSp.sp,
                                                  lineHeight = (fontSizeSp * 1.9f).sp,
                                                  textAlign = TextAlign.Center,
                                                  fontWeight = FontWeight.Normal
                                              )
                                              if (showTafsir && verse.tafsir.isNotBlank()) {
                                                  Spacer(modifier = Modifier.height(10.dp))
                                                  Text(
                                                      text = "التفسير الميسر: ${verse.tafsir}",
                                                      color = Color(0xFF94A3B8),
                                                      fontSize = (fontSizeSp - 4f).coerceAtLeast(14f).sp,
                                                      textAlign = TextAlign.Center
                                                  )
                                              }
                                         }
                                     }
                                 }
                                 item {
                                     Spacer(modifier = Modifier.height(32.dp))
                                 }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selectedSurahNum > 1) {
                                    SettingOptionPill("السورة السابقة", false) { selectedSurahNum -= 1 }
                                }
                                if (selectedSurahNum < 114) {
                                    SettingOptionPill("السورة التالية", false) { selectedSurahNum += 1 }
                                }
                            }
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("تعذر جلب السورة، تأكد من اتصال الإنترنت", color = Color(0xFFF87171), fontSize = 16.sp)
                                    SettingOptionPill("إعادة المحاولة", false) {
                                        scope.launch {
                                            loadSurah(selectedSurahNum)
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

@Composable
fun AthkarDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            var athkarCloseFocused by remember { mutableStateOf(false) }
            Surface(
                modifier = Modifier.focusable().onFocusChanged { athkarCloseFocused = it.isFocused },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(if (athkarCloseFocused) 2.5.dp else 0.dp, quranFocusBorder),
                color = Color.Transparent
            ) {
                TextButton(onClick = onDismiss) { Text("إغلاق") }
            }
        },
        title = { Text("أذكار الصباح والمساء", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PalestineData.adhkarList) { dhikr -> Text("• $dhikr", fontSize = 15.sp) }
            }
        }
    )
}