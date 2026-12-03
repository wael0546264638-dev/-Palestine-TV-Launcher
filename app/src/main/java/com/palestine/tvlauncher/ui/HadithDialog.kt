package com.palestine.tvlauncher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.content.Context
import androidx.activity.compose.BackHandler
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.data.PalestineData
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
            focused -> svAccent.copy(alpha = 0.14f)
            active -> svAccent.copy(alpha = 0.10f)
            else -> svPanel
        },
        border = BorderStroke(if (focused) 1.5.dp else 1.dp, if (focused) svAccent else svBorder)
    ) {
        Text(
            label,
            color = if (focused) svAccent else svText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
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
    // منطقة التركيز: false = لوحة القراءة (اليسرى)، true = عمود قائمة الأحاديث (الأيمن)
    var listFocused by remember { mutableStateOf(false) }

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
                            // يمين: الانتقال مباشرةً إلى عمود قائمة الأحاديث الأيمن
                            Key.DirectionRight -> {
                                listFocused = true
                                scope.launch { listState.scrollToItem(selected) }
                                true
                            }
                            // يسار: العودة إلى لوحة القراءة اليسرى للتمرير في الشرح
                            Key.DirectionLeft -> {
                                listFocused = false
                                true
                            }
                            Key.DirectionDown -> {
                                if (listFocused) move(1) else scope.launch { detailState.scroll { scrollBy(140f) } }
                                true
                            }
                            Key.DirectionUp -> {
                                if (listFocused) move(-1) else scope.launch { detailState.scroll { scrollBy(-140f) } }
                                true
                            }
                            Key.Enter, Key.DirectionCenter -> {
                                if (listFocused) { toggleFavorite(); true } else false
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
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(svPanel)
                                .then(if (listFocused) Modifier.border(1.5.dp, svAccent.copy(alpha = 0.55f), RoundedCornerShape(12.dp)) else Modifier)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("الأحاديث", color = svAccent, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SvButton("الموضوع: ${topicLabel(topic)}", topic != 0) {
                                    topic = (topic + 1) % hadithTopics.size
                                    selected = 0
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SvButton("المصدر: ${sourceLabel(source)}", source != 0) {
                                    source = (source + 1) % 4
                                    selected = 0
                                }
                                SvButton("المفضلة", onlyFav) { onlyFav = !onlyFav; selected = 0 }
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
                            modifier = Modifier
                                .weight(2f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(svPanel)
                                .then(if (!listFocused) Modifier.border(1.5.dp, svAccent.copy(alpha = 0.55f), RoundedCornerShape(12.dp)) else Modifier)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SvButton("بحث", showSearch) {
                                        showSearch = !showSearch
                                        if (!showSearch) query = ""
                                    }
                                    SvButton("أضف إلى المفضلة", current?.let { favorites.contains(it.id) } ?: false) {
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
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (selected) svAccent.copy(alpha = 0.14f) else Color.Transparent,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) svAccent else svBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            Text(
                entry.brief.ifBlank { entry.fullText.take(80) },
                color = if (selected) svAccent else svText,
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