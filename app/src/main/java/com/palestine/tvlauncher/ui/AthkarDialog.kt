package com.palestine.tvlauncher.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.palestine.tvlauncher.data.PalestineData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ===================== لوحة ألوان SaudiTV (مستخرجة من :root في saudi-tv.html) =====================
// تدرج ليلي عميق + تمييز سماوي. لا يوجد أي لون أصفر.
private val aNightTop = Color(0xFF161C2A)
private val aNightMid = Color(0xFF0F141D)
private val aNightBot = Color(0xFF0A0E14)
private val aBgBrush = Brush.verticalGradient(listOf(aNightTop, aNightMid, aNightBot))
private val aText = Color(0xFFE6ECF7)        // --pt  النص الأساسي
private val aMuted = Color(0xFF98A3B8)       // --ps  النص الثانوي
private val aAccent = Color(0xFF9DB8F2)      // --pa  التمييز السماوي
private val aBorder = Color(0xFF2E374A)      // --pd  الفواصل والحدود
private val aGood = Color(0xFF57D294)        // أخضر الإكمال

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

private fun aDigits(n: Int): String = PalestineData.toArabicDigits(n.toString())

// ===================== نص الذكر بتحجيم تلقائي (12.sp - 40.sp) =====================
@Composable
private fun AthkarPageFit(
    text: String,
    modifier: Modifier = Modifier,
    minSp: Int = 12,
    maxSp: Int = 40,
    color: Color,
    fontFamily: FontFamily
) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val measurer = rememberTextMeasurer()
        val wPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
        val hPx = with(density) { maxHeight.toPx() }.toInt().coerceAtLeast(1)
        var fitted by remember { mutableIntStateOf(maxSp) }
        LaunchedEffect(text, wPx, hPx, minSp, maxSp, fontFamily) {
            var size = maxSp
            var chosen = minSp
            while (size >= minSp) {
                val style = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = size.sp,
                    lineHeight = (size * 1.7f).sp,
                    textAlign = TextAlign.Center
                )
                val result = measurer.measure(
                    text = text,
                    style = style,
                    constraints = Constraints(maxWidth = wPx, maxHeight = hPx)
                )
                chosen = size
                if (!result.hasVisualOverflow) break
                size--
            }
            fitted = chosen
        }
        Text(
            text = text,
            color = color,
            fontFamily = fontFamily,
            fontSize = fitted.sp,
            lineHeight = (fitted * 1.7f).sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxSize()
        )
    }
}

// ===================== لوحة الأذكار (المحتوى الكامل) =====================
@Composable
private fun AthkarPanel(modifier: Modifier = Modifier, onDismiss: () -> Unit = {}) {
    val context = LocalContext.current
    var items by remember { mutableStateOf<List<AthkarItem>>(emptyList()) }
    LaunchedEffect(Unit) { items = withContext(Dispatchers.IO) { loadMorningAthkar(context) } }

    var index by remember { mutableIntStateOf(0) }
    var done by remember { mutableIntStateOf(0) }
    val rootFocus = remember { FocusRequester() }

    val titleFont: FontFamily = AppFontCache.thmanyahBold
    val counterFont: FontFamily = AppFontCache.thmanyah
    val dhikrFont: FontFamily = AppFontCache.amiriQuran

    // تهيئة العداد عند تغيّر الذكر: يبدأ فارغاً (0) ويمتلئ مع كل ضغطة OK
    LaunchedEffect(index, items) { done = 0 }
    LaunchedEffect(Unit) { runCatching { rootFocus.requestFocus() } }

    fun go(step: Int) {
        if (items.isEmpty()) return
        index = ((index + step) % items.size + items.size) % items.size
    }

    val current = items.getOrNull(index)
    val total = current?.count ?: 0
    val completed = total > 0 && done >= total

    Surface(modifier = modifier.fillMaxSize(), color = Color.Transparent) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(aBgBrush)
                .focusRequester(rootFocus)
                .focusable()
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        // اليسار: الذكر التالي
                        Key.DirectionLeft -> { go(1); true }
                        // اليمين: الذكر السابق
                        Key.DirectionRight -> { go(-1); true }
                        // OK: عدّ مع إظهار علامة صح أنيقة عند الإكمال
                        Key.Enter, Key.DirectionCenter -> {
                            if (current != null && done < total) done += 1
                            true
                        }
                        Key.Back -> { onDismiss(); true }
                        else -> false
                    }
                }
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 30.dp)) {
                // ===== الرأس: العنوان يميناً والعداد يساراً =====
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("أذكار الصباح", color = aAccent, fontFamily = titleFont, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(
                        aDigits(index + 1) + " من " + aDigits(items.size.coerceAtLeast(1)),
                        color = aMuted,
                        fontFamily = counterFont,
                        fontSize = 13.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = aBorder)
                Spacer(Modifier.height(10.dp))

                // ===== المنتصف: نص الذكر بخط AmiriQuran بتحجيم تلقائي =====
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (current == null) {
                        Text("جارٍ تحميل الأذكار...", color = aMuted, fontFamily = counterFont, fontSize = 18.sp)
                    } else {
                        AthkarPageFit(
                            text = current.text,
                            modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 28.dp),
                            minSp = 12,
                            maxSp = 40,
                            color = aText,
                            fontFamily = dhikrFont
                        )
                    }
                }

                // ===== الأسفل: نقاط التسبيح + العدد + الفضل =====
                if (current != null) {
                    // نقاط التسبيح: بحد أقصى 10 نقاط، تمتلئ من اليسار بلون السمة مع كل ضغطة OK.
                    // إذا زاد التكرار المطلوب عن 10 تختفي النقاط ويبقى X من Y.
                    if (total in 1..10) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(total) { i ->
                                    val filled = i < done
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .size(if (filled) 14.dp else 11.dp)
                                            .background(if (filled) aAccent else aBorder, CircleShape)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (completed) {
                            Text(
                                "✓",
                                color = aGood,
                                fontFamily = counterFont,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.size(6.dp))
                        }
                        Text(
                            aDigits(done) + " من " + aDigits(total),
                            color = if (completed) aGood else aAccent,
                            fontFamily = counterFont,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (current.virtue.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            current.virtue,
                            color = aMuted,
                            fontFamily = counterFont,
                            fontSize = 13.sp,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))

                // ===== الشريط السفلي: إرشادات الريموت =====
                HorizontalDivider(color = aBorder)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("موافق: عدّ", color = aMuted, fontFamily = counterFont, fontSize = 13.sp)
                    Text("يسار: التالي • يمين: السابق", color = aMuted, fontFamily = counterFont, fontSize = 13.sp)
                }
            }
        }
    }
}

// ===================== الأذكار: الحوار الكامل الشاشة =====================
@Composable
fun AthkarDialog(onDismiss: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
        ) {
            BackHandler(onBack = onDismiss)
            AthkarPanel(modifier = Modifier.fillMaxSize(), onDismiss = onDismiss)
        }
    }
}

@Composable
fun AdhkarExpandedDialog(onDismiss: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BackHandler(onBack = onDismiss)
        AthkarPanel(modifier = Modifier.fillMaxSize(), onDismiss = onDismiss)
    }
}