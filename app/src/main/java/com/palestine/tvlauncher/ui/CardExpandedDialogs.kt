package com.palestine.tvlauncher.ui
import com.palestine.tvlauncher.data.quranRadioStations
import com.palestine.tvlauncher.network.QuranRadio
import com.palestine.tvlauncher.network.*

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.data.AdhanManager
import com.palestine.tvlauncher.data.liveWallpapers
import com.palestine.tvlauncher.data.FamilyReminder
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.data.LauncherPreferences
import com.palestine.tvlauncher.data.PalestinianCity
import com.palestine.tvlauncher.data.TabItem
import com.palestine.tvlauncher.data.cardTabs
import com.palestine.tvlauncher.data.CustomEvent
import com.palestine.tvlauncher.data.Birthday
import com.palestine.tvlauncher.network.LiveFeedState
import com.palestine.tvlauncher.network.LiveRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.*
import java.util.UUID

@Composable
fun LiveLayoutEditorOverlay(
    config: LauncherConfig,
    onSave: (Float, Float, Float, Float, Float, Float, Float, Float, Float) -> Unit,
    onCancel: () -> Unit
) {
    var target by remember { mutableIntStateOf(0) }
    var cx by remember { mutableFloatStateOf(config.clockOffsetX) }
    var cy by remember { mutableFloatStateOf(config.clockOffsetY) }
    var cs by remember { mutableFloatStateOf(config.clockScale) }
    var kx by remember { mutableFloatStateOf(config.cardOffsetX) }
    var ky by remember { mutableFloatStateOf(config.cardOffsetY) }
    var ks by remember { mutableFloatStateOf(config.cardScale) }
    var ko by remember { mutableFloatStateOf(config.cardBgOpacity) }
    var dx by remember { mutableFloatStateOf(config.dockOffsetX) }
    var dy by remember { mutableFloatStateOf(config.dockOffsetY) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionLeft -> { when (target) { 0 -> cx -= 12f; 1 -> kx -= 12f; 2 -> dx -= 12f }; true }
                        Key.DirectionRight -> { when (target) { 0 -> cx += 12f; 1 -> kx += 12f; 2 -> dx += 12f }; true }
                        Key.DirectionUp -> { when (target) { 0 -> cy -= 12f; 1 -> ky -= 12f; 2 -> dy -= 12f }; true }
                        Key.DirectionDown -> { when (target) { 0 -> cy += 12f; 1 -> ky += 12f; 2 -> dy += 12f }; true }
                        Key.DirectionCenter, Key.Enter -> { target = (target + 1) % 3; true }
                        Key.Back -> { onSave(cx, cy, cs, kx, ky, ks, ko, dx, dy); true }
                        else -> false
                    }
                } else false
            },
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier.padding(top = 18.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0F172A).copy(alpha = 0.92f),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8))
        ) {
            val names = listOf("الساعة والتاريخ", "البطاقة التفاعلية", "شريط التطبيقات")
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("العنصر المحدد: ${names[target]}", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                Text("الأسهم: تحريك  |  OK: تبديل العنصر  |  رجوع: حفظ", color = Color.White, fontSize = 13.sp)
                TextButton(onClick = { onSave(cx, cy, cs, kx, ky, ks, ko, dx, dy) }) { Text("حفظ", color = Color(0xFF34D399)) }
                TextButton(onClick = onCancel) { Text("إلغاء", color = Color(0xFFF87171)) }
            }
        }
    }
}

@Composable
fun ScreensaverView(
    timeZoneId: String,
    hijri: String,
    gregorian: String,
    prayerInfo: PalestineData.PrayerDisplay,
    config: LauncherConfig,
    isEditMode: Boolean,
    onSaveOffsets: (Float, Float, Float) -> Unit,
    onExit: () -> Unit
) {
    var ox by remember { mutableFloatStateOf(config.ssClockOffsetX) }
    var oy by remember { mutableFloatStateOf(config.ssClockOffsetY) }
    var sc by remember { mutableFloatStateOf(config.ssClockScale) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    if (isEditMode) {
                        when (event.key) {
                            Key.DirectionLeft -> { ox -= 15f; true }
                            Key.DirectionRight -> { ox += 15f; true }
                            Key.DirectionUp -> { oy -= 15f; true }
                            Key.DirectionDown -> { oy += 15f; true }
                            Key.DirectionCenter, Key.Enter, Key.Back -> { onSaveOffsets(ox, oy, sc); true }
                            else -> false
                        }
                    } else { onExit(); true }
                } else false
            },
        contentAlignment = Alignment.Center
    ) {
        Column(modifier = Modifier.offset(x = ox.dp, y = oy.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ArabicClockDisplay(timeZoneId = timeZoneId, clockStyle = 0)
            Spacer(modifier = Modifier.height(8.dp))
            Text("$hijri  |  $gregorian", color = Color(0xFFCBD5E1), fontSize = 20.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(prayerInfo.remainingText, color = Color(0xFF38BDF8), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(20.dp))
            if (isEditMode) {
                Text("الأسهم: تحريك  |  OK/رجوع: حفظ", color = Color(0xFF94A3B8), fontSize = 13.sp)
            }
        }
    }
}