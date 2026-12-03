package com.palestine.tvlauncher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import com.palestine.tvlauncher.data.PalestineData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// ===================== لوحة ألوان SaudiTV (مستخرجة من :root في saudi-tv.html) =====================
private val svBg = Color(0xF50B101B)          // خلفية هادئة تغطي كامل الشاشة
private val svText = Color(0xFFE6ECF7)        // --pt  النص الأساسي
private val svMuted = Color(0xFF98A3B8)       // --ps  النص الثانوي
private val svAccent = Color(0xFF9DB8F2)      // --pa  العناوين والمصدر
private val svBorder = Color(0xFF2E374A)      // --pd  الفواصل والحدود
private val svGold = Color(0xFFFACC15)        // إطار التركيز الذهبي الساطع
private val svGood = Color(0xFF57D294)        // --green-lt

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
                        // يسار: الذكر التالي (تناسب التصميم العربي للصفحة)
                        Key.DirectionLeft -> { if (event.type == KeyEventType.KeyDown) go(1); true }
                        // يمين: الذكر السابق
                        Key.DirectionRight -> { if (event.type == KeyEventType.KeyDown) go(-1); true }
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
                    Text("يسار: التالي • يمين: السابق", color = svMuted, fontSize = 14.sp)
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