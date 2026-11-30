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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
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
import com.palestine.tvlauncher.network.sslContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection

private val quranFocusBorder = Color(0xFFFACC15)
private val quranBgColor = Color(0xFF090D16)
private val quranTextPrimary = Color(0xFFF8FAFC)
private val quranTextGold = Color(0xFFFBBF24)
private val quranTextMuted = Color(0xFF94A3B8)
private val quranCardFocusedBg = Color(0xFFFBBF24).copy(alpha = 0.15f)
private val quranCardPlayingBg = Color(0xFFFBBF24).copy(alpha = 0.15f)
private val quranSurfaceBg = Color(0xFF0D1320)
private val quranSurfaceBorder = Color(0xFFFBBF24).copy(alpha = 0.3f)
private val quranSurahListBg = Color(0xFF0A0F1A)
private val quranTafsirTextColor = Color(0xFF7DD3FC)

private val uthmaniCache = mutableMapOf<Int, List<Verse>>()
private val tafsirCache = mutableMapOf<Int, Map<Int, String>>()

private suspend fun fetchSurahUthmaniFromAlQuranCloud(surahNumber: Int): List<Verse>? = withContext(Dispatchers.IO) {
    uthmaniCache[surahNumber]?.let { return@withContext it }

    fun httpGet(urlStr: String): String? = try {
        val conn = (URL(urlStr).openConnection() as HttpsURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            instanceFollowRedirects = true
            sslSocketFactory = sslContext.socketFactory
            hostnameVerifier = HostnameVerifier { _, _ -> true }
            setRequestProperty("User-Agent", "Mozilla/5.0")
            setRequestProperty("Accept", "application/json")
        }
        if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
    } catch (_: Exception) {
        null
    }

    val raw = httpGet("https://api.alquran.cloud/v1/surah/$surahNumber/quran-uthmani") ?: return@withContext null
    val json = try { JSONObject(raw) } catch (_: Exception) { return@withContext null }
    val data = json.getJSONObject("data")
    val ayahs = data.getJSONArray("ayahs")
    val surahName = data.optString("name", "")

    val surah3 = "%03d".format(surahNumber)
    val verses = mutableListOf<Verse>()
    for (i in 0 until ayahs.length()) {
        val a = ayahs.getJSONObject(i)
        val num = a.optInt("numberInSurah", i + 1)
        var txt = a.optString("text")
        if (i == 0 && surahNumber != 1 && txt.startsWith("بِسْمِ ٱللَّهِ ٱالرَّحْمَٰنِ ٱالرَّحِيمِ")) {
            txt = txt.removePrefix("بِسْمِ ٱللَّهِ ٱالرَّحْمَٰنِ ٱالرَّحِيمِ").trim()
        }
        val ayah3 = "%03d".format(num)
        val audioUrl = "https://everyayah.com/data/Al_Afasy_128kbps/$surah3$ayah3.mp3"
        verses.add(Verse(num, txt, audioUrl, ""))
    }
    uthmaniCache[surahNumber] = verses
    verses
}

private suspend fun fetchSurahTafsirMuyassar(surahNumber: Int): Map<Int, String> = withContext(Dispatchers.IO) {
    tafsirCache[surahNumber]?.let { return@withContext it }

    fun httpGet(urlStr: String): String? = try {
        val conn = (URL(urlStr).openConnection() as HttpsURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            sslSocketFactory = sslContext.socketFactory
            hostnameVerifier = HostnameVerifier { _, _ -> true }
            setRequestProperty("User-Agent", "Mozilla/5.0")
            setRequestProperty("Accept", "application/json")
        }
        if (conn.responseCode in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
    } catch (_: Exception) {
        null
    }

    val raw = httpGet("https://api.alquran.cloud/v1/surah/$surahNumber/ar.muyassar") ?: return@withContext emptyMap()
    val json = try { JSONObject(raw) } catch (_: Exception) { return@withContext emptyMap() }
    val data = json.getJSONObject("data")
    val ayahs = data.getJSONArray("ayahs")
    val map = mutableMapOf<Int, String>()
    for (i in 0 until ayahs.length()) {
        val a = ayahs.getJSONObject(i)
        val num = a.optInt("numberInSurah", i + 1)
        map[num] = a.optString("text")
    }
    tafsirCache[surahNumber] = map
    map
}

@Composable
private fun QuranControlPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (focused) quranFocusBorder else quranSurfaceBg.copy(alpha = 0.8f),
        border = BorderStroke(if (focused) 3.dp else 1.5.dp, if (focused) quranFocusBorder else quranSurfaceBorder)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon?.let {
                Icon(imageVector = it, contentDescription = null, tint = if (focused) quranBgColor else quranTextGold, modifier = Modifier.size(18.dp))
            }
            Text(
                text = text,
                color = if (focused) quranBgColor else quranTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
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
    var showAthkar by remember { mutableStateOf(false) }
    val headerFocus = remember { FocusRequester() }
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
        val result = fetchSurahUthmaniFromAlQuranCloud(num)
        verses = result ?: emptyList()
        isLoading = false
        if (!result.isNullOrEmpty()) {
            scope.launch {
                delay(300)
                runCatching { versesFocus.requestFocus() }
            }
            if (showTafsir) {
                scope.launch {
                    val tafsirMap = fetchSurahTafsirMuyassar(num)
                    if (tafsirMap.isNotEmpty() && selectedSurahNum == num) {
                        verses = verses.map { v -> v.copy(tafsir = tafsirMap[v.number] ?: v.tafsir) }
                    }
                }
            }
        }
    }

    suspend fun loadTafsirForCurrentSurah() {
        if (showTafsir) {
            val tafsirMap = fetchSurahTafsirMuyassar(selectedSurahNum)
            if (tafsirMap.isNotEmpty()) {
                verses = verses.map { v -> v.copy(tafsir = tafsirMap[v.number] ?: v.tafsir) }
            }
        } else {
            verses = verses.map { v -> v.copy(tafsir = "") }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { headerFocus.requestFocus() }
    }

    LaunchedEffect(selectedSurahNum) {
        loadSurah(selectedSurahNum)
    }

    LaunchedEffect(showTafsir) {
        loadTafsirForCurrentSurah()
    }

    val headerFocusIndex = remember { mutableIntStateOf(0) }
    val headerButtons = listOf(
        "التفسير الميسّر" to { showTafsir = !showTafsir },
        "تكبير الخط +" to { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(36f) },
        "تصغير الخط -" to { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(18f) },
        "الأذكار" to { showAthkar = true },
        "إغلاق" to { stopAudio(); onDismiss() }
    )

    Dialog(
        onDismissRequest = {
            stopAudio()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(0.96f),
            shape = RoundedCornerShape(24.dp),
            color = quranBgColor,
            border = BorderStroke(width = 2.dp, color = quranFocusBorder.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .focusRequester(headerFocus)
                        .focusable()
                        .onFocusChanged { }
                        .onKeyEvent {
                            when (it.key) {
                                Key.DirectionRight -> {
                                    headerFocusIndex.value = (headerFocusIndex.value + 1).coerceAtMost(headerButtons.lastIndex)
                                    true
                                }
                                Key.DirectionLeft -> {
                                    headerFocusIndex.value = (headerFocusIndex.value - 1).coerceAtLeast(0)
                                    true
                                }
                                Key.DirectionDown -> {
                                    runCatching { surahListFocus.requestFocus() }
                                    true
                                }
                                else -> false
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        headerButtons.forEachIndexed { index, (text, action) ->
                            val isFocused = headerFocusIndex.value == index
                            Surface(
                                modifier = Modifier
                                    .focusable()
                                    .onFocusChanged { headerFocusIndex.value = index }
                                    .fillMaxHeight()
                                    .padding(horizontal = 4.dp)
                                    .clickable { action() }
                                    .onKeyEvent {
                                        when (it.key) {
                                            Key.DirectionRight -> {
                                                headerFocusIndex.value = (index + 1).coerceAtMost(headerButtons.lastIndex)
                                                true
                                            }
                                            Key.DirectionLeft -> {
                                                headerFocusIndex.value = (index - 1).coerceAtLeast(0)
                                                true
                                            }
                                            Key.DirectionDown -> {
                                                runCatching { surahListFocus.requestFocus() }
                                                true
                                            }
                                            else -> false
                                        }
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isFocused) quranFocusBorder else quranSurfaceBg.copy(alpha = 0.8f),
                                border = BorderStroke(
                                    if (isFocused) 3.dp else 1.5.dp,
                                    if (isFocused) quranFocusBorder else quranSurfaceBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = text,
                                        color = if (isFocused) quranBgColor else quranTextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .width(250.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        color = quranSurahListBg,
                        border = BorderStroke(width = 1.dp, color = quranSurfaceBorder)
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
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
                                        .clickable(interactionSource = interaction, indication = null) { selectedSurahNum = s.number }
                                        .onKeyEvent {
                                            when (it.key) {
                                                Key.DirectionLeft -> {
                                                    runCatching { headerFocus.requestFocus() }
                                                    true
                                                }
                                                Key.DirectionRight -> {
                                                    runCatching { versesFocus.requestFocus() }
                                                    true
                                                }
                                                else -> false
                                            }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        surahIsFocused -> quranCardFocusedBg
                                        isSelected -> quranTextGold.copy(alpha = 0.2f)
                                        else -> Color.Transparent
                                    },
                                    border = BorderStroke(
                                        width = if (surahIsFocused) 3.dp else if (isSelected) 2.dp else 0.dp,
                                        color = if (surahIsFocused) quranFocusBorder else if (isSelected) quranTextGold.copy(alpha = 0.6f) else Color.Transparent
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = PalestineData.toArabicDigits("${s.number}. ${s.name}"),
                                            color = if (surahIsFocused) quranBgColor else if (isSelected) quranTextGold else quranTextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected || surahIsFocused) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = PalestineData.toArabicDigits("${s.ayahCount} آية"),
                                            color = if (surahIsFocused) quranBgColor.copy(alpha = 0.7f) else quranTextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(32.dp))
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        color = quranSurfaceBg,
                        border = BorderStroke(width = 1.dp, color = quranSurfaceBorder)
                    ) {
                        if (isLoading) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("جاري تحميل السورة بالرسم العثماني...", color = quranTextGold, fontSize = 18.sp)
                                    androidx.compose.material3.CircularProgressIndicator(color = quranTextGold, modifier = Modifier.size(40.dp))
                                }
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
                                    .focusRequester(versesFocus)
                                    .focusable()
                                    .onFocusChanged { }
                                    .onKeyEvent {
                                        when (it.key) {
                                            Key.DirectionLeft -> {
                                                runCatching { surahListFocus.requestFocus() }
                                                true
                                            }
                                            else -> false
                                        }
                                    },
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
                                            .onFocusChanged { focusedVerseIndex = verseIndex }
                                            .clickable(interactionSource = interaction, indication = null) {
                                                verse.audioUrl?.let { url ->
                                                    playVerseAudio(url, verseIndex)
                                                }
                                            }
                                            .onKeyEvent {
                                                when (it.key) {
                                                    Key.DirectionLeft -> {
                                                        runCatching { surahListFocus.requestFocus() }
                                                        true
                                                    }
                                                    else -> false
                                                }
                                            }
                                            .graphicsLayer {
                                                if (isFocused || isPlaying) {
                                                    shadowElevation = with(density) { 8.dp.toPx() }
                                                    spotShadowColor = quranFocusBorder.copy(alpha = 0.4f)
                                                }
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = when {
                                            isFocused || isPlaying -> quranCardFocusedBg
                                            focused -> Color.White.copy(alpha = 0.08f)
                                            else -> Color.Transparent
                                        },
                                        border = BorderStroke(
                                            width = if (isFocused || isPlaying) 3.dp else if (focused) 2.5.dp else 1.dp,
                                            color = when {
                                                isFocused || isPlaying -> quranFocusBorder
                                                focused -> Color.White.copy(alpha = 0.4f)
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
                                                    color = if (isFocused || isPlaying) quranTextGold else quranTextMuted,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (isPlaying) {
                                                    Icon(
                                                        imageVector = Icons.Default.VolumeUp,
                                                        contentDescription = "جاري التشغيل",
                                                        tint = quranTextGold,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = verse.text,
                                                color = quranTextPrimary,
                                                fontSize = fontSizeSp.sp,
                                                lineHeight = (fontSizeSp * 1.9f).sp,
                                                textAlign = TextAlign.Center,
                                                fontWeight = FontWeight.Normal
                                            )
                                            if (showTafsir && verse.tafsir.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 8.dp),
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = quranBgColor.copy(alpha = 0.6f),
                                                    border = BorderStroke(width = 1.dp, color = quranTafsirTextColor.copy(alpha = 0.3f))
                                                ) {
                                                    Text(
                                                        text = "التفسير الميسر: ${verse.tafsir}",
                                                        color = quranTafsirTextColor,
                                                        fontSize = (fontSizeSp - 4f).coerceAtLeast(14f).sp,
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.padding(12.dp)
                                                    )
                                                }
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
                modifier = Modifier
                    .focusable()
                    .onFocusChanged { athkarCloseFocused = it.isFocused }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                color = if (athkarCloseFocused) quranFocusBorder else quranSurfaceBg.copy(alpha = 0.8f),
                border = BorderStroke(if (athkarCloseFocused) 3.dp else 1.5.dp, if (athkarCloseFocused) quranFocusBorder else quranSurfaceBorder)
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        "إغلاق",
                        color = if (athkarCloseFocused) quranBgColor else quranTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        title = { 
            Text("أذكار الصباح والمساء", fontWeight = FontWeight.Bold, color = quranTextPrimary, fontSize = 20.sp) 
        },
        text = {
            Surface(
                modifier = Modifier.padding(vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                color = quranSurfaceBg,
                border = BorderStroke(width = 1.dp, color = quranSurfaceBorder)
            ) {
                LazyColumn(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(PalestineData.adhkarList, key = { it }) { dhikr ->
                        val interaction = remember { MutableInteractionSource() }
                        val focused by interaction.collectIsFocusedAsState()
                        var itemFocused by remember { mutableStateOf(false) }
                        val isFocused = focused || itemFocused
                        val density = LocalDensity.current
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusable()
                                .onFocusChanged { itemFocused = it.isFocused }
                                .clip(RoundedCornerShape(12.dp))
                                .graphicsLayer {
                                    if (isFocused) {
                                        shadowElevation = with(density) { 6.dp.toPx() }
                                        spotShadowColor = quranFocusBorder.copy(alpha = 0.4f)
                                    }
                                }
                                .clickable(interactionSource = interaction, indication = null) { }
                                .onKeyEvent {
                                    when (it.key) {
                                        Key.DirectionUp, Key.DirectionDown -> false
                                        else -> false
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isFocused) quranCardFocusedBg else Color.Transparent,
                            border = BorderStroke(
                                width = if (isFocused) 3.dp else 1.dp,
                                color = if (isFocused) quranFocusBorder else Color.White.copy(alpha = 0.1f)
                            )
                        ) {
                            Text(
                                text = dhikr,
                                color = if (isFocused) quranBgColor else quranTextPrimary,
                                fontSize = 16.sp,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        containerColor = quranBgColor
    )
}