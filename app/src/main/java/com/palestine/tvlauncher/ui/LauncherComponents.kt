package com.palestine.tvlauncher.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.data.LauncherPreferences
import com.palestine.tvlauncher.data.TabItem
import com.palestine.tvlauncher.data.cardTabs
import com.palestine.tvlauncher.data.PalestineData
import com.palestine.tvlauncher.data.TvAppInfo
import com.palestine.tvlauncher.data.CustomEvent
import com.palestine.tvlauncher.data.Birthday
import com.palestine.tvlauncher.network.GitHubUpdateInfo
import com.palestine.tvlauncher.network.LiveFeedState
import android.content.Intent
import android.net.Uri
import java.util.*
import android.icu.util.IslamicCalendar
import kotlinx.coroutines.launch

@Composable
fun AppDockRow(
    apps: List<TvAppInfo>,
    config: LauncherConfig,
    modifier: Modifier = Modifier,
    onLaunchApp: (TvAppInfo) -> Unit,
    onLongPress: ((TvAppInfo) -> Unit)? = null
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // الظل والتدرّج محسوبان مسبقاً على مستوى الصف لتقليل تكلفة التنقل بين الأيقونات
    val density = LocalDensity.current
    val tileShadowPx = remember(density) { with(density) { 14.dp.toPx() } }
    val tileBgBrushes = remember(apps, config.appIconOpacity) {
        apps.associate { app ->
            app.packageName to Brush.linearGradient(
                listOf(app.dominantColor.copy(alpha = 0.45f * config.appIconOpacity), Color(0xFF0F172A))
            )
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.Black.copy(alpha = config.dockBgOpacity),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
                TvAppTile(
                    app = app,
                    config = config,
                    displayName = config.appCustomNames[app.packageName] ?: app.label,
                    tileShadowPx = tileShadowPx,
                    tileBgBrush = tileBgBrushes[app.packageName]!!,
                    onClick = { try { onLaunchApp(app) } catch (_: Exception) {} },
                    onLongClick = { onLongPress?.invoke(app) },
                    onFocused = {
                        scope.launch { runCatching { listState.scrollToItem(index) } }
                    }
                )
            }
        }
    }
}

@Composable
private fun TvAppTile(
    app: TvAppInfo,
    config: LauncherConfig,
    displayName: String,
    tileShadowPx: Float,
    tileBgBrush: Brush,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onFocused: (() -> Unit)? = null,
    onUp: (() -> Boolean)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focusScale by animateFloatAsState(
        targetValue = if (isFocused) config.appFocusScale.coerceIn(1.0f, 1.25f) else 1.0f,
        animationSpec = tween(120),
        label = "app_tile_scale"
    )
    val (baseW, baseH) = when (config.appIconSize) {
        0 -> 96f to 60f
        2 -> 140f to 90f
        else -> 116f to 74f
    }
    val tileW = (baseW * config.appBaseScale).dp
    val tileH = (baseH * config.appBaseScale).dp
    val shape = when (config.appIconShape) {
        1 -> CircleShape
        2 -> RectangleShape
        else -> RoundedCornerShape(config.appCornerRadiusPercent.dp)
    }
    val glowAlpha = config.appGlowIntensity.coerceIn(0f, 1f)
    val dynamicGlowColor = app.dominantColor.copy(alpha = glowAlpha)
    val configGlowColor = Color(config.appFocusGlowColor).copy(alpha = glowAlpha)
    val effectiveGlowColor = if (config.appDynamicColor) dynamicGlowColor else configGlowColor

    // إطار مضيء ناعم خفيف يحافظ على اللون الديناميكي لكل تطبيق دون ظلال ثقيلة
    val density = LocalDensity.current
    val glowRingWidth = remember(tileShadowPx) { with(density) { (tileShadowPx * 0.28f).toDp() } }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(tileW)
            .graphicsLayer {
                scaleX = focusScale
                scaleY = focusScale
            }
            .focusable(interactionSource = interactionSource)
            .onFocusChanged { if (it.isFocused) onFocused?.invoke() }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick?.invoke() }
                )
            }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionCenter, Key.Enter -> {
                            onClick()
                            true
                        }
                        Key.DirectionUp -> onUp?.invoke() ?: false
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        Box(
            modifier = Modifier
                .size(tileW, tileH)
                .then(
                    if (isFocused && glowAlpha > 0f) Modifier
                        .border(glowRingWidth, effectiveGlowColor.copy(alpha = 0.30f * glowAlpha), shape)
                    else Modifier
                )
                .clip(shape)
                .background(tileBgBrush)
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) effectiveGlowColor else Color.White.copy(alpha = 0.2f),
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            app.iconBitmap?.let { bmp ->
                Image(
                    bitmap = bmp,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = config.appIconOpacity }
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = displayName,
            color = if (isFocused) Color.White else Color(0xFFCBD5E1),
            fontSize = 12.sp,
            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DeviceAppsGrid(
    apps: List<TvAppInfo>,
    config: LauncherConfig,
    onLaunchApp: (TvAppInfo) -> Unit,
    onLongPress: (TvAppInfo) -> Unit,
    columns: Int = 5,
    focusRequester: FocusRequester? = null,
    onBack: (() -> Unit)? = null
) {
    val density = LocalDensity.current
    val tileShadowPx = remember(density) { with(density) { 14.dp.toPx() } }
    val tileBgBrushes = remember(apps, config.appIconOpacity) {
        apps.associate { app ->
            app.packageName to Brush.linearGradient(
                listOf(app.dominantColor.copy(alpha = 0.45f * config.appIconOpacity), Color(0xFF0F172A))
            )
        }
    }
    var focusedIndex by remember { mutableIntStateOf(-1) }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester ?: remember { FocusRequester() })
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp && focusedIndex < columns) {
                    onBack?.invoke()
                    true
                } else {
                    false
                }
            },
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        gridItemsIndexed(apps, key = { _, app -> app.packageName }) { index, app ->
            TvAppTile(
                app = app,
                config = config,
                displayName = config.appCustomNames[app.packageName] ?: app.label,
                tileShadowPx = tileShadowPx,
                tileBgBrush = tileBgBrushes[app.packageName]!!,
                onClick = { try { onLaunchApp(app) } catch (_: Exception) {} },
                onLongClick = { onLongPress(app) },
                onFocused = { focusedIndex = index },
                onUp = {
                    if (index < columns) {
                        onBack?.invoke()
                        true
                    } else {
                        false
                    }
                }
            )
        }
    }
}

@Composable
fun AppLongPressMenu(
    app: TvAppInfo,
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    favoriteApps: Set<String>,
    currentOrder: List<String>,
    onDismiss: () -> Unit,
    onOrderChanged: (List<String>) -> Unit
) {
    val context = LocalContext.current
    val isFavorite = app.packageName in favoriteApps
    val currentName = config.appCustomNames[app.packageName] ?: app.label
    var editName by remember { mutableStateOf(currentName) }
    var renameFocus by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(renameFocus) {
        if (renameFocus) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.72f).height(460.dp).padding(20.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0B1324),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(app.label, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(app.packageName, color = Color(0xFF94A3B8), fontSize = 13.sp, modifier = Modifier.padding(bottom = 16.dp))
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        SettingOptionPill(
                            text = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                            selected = isFavorite,
                            onClick = { scope.launch { prefs.toggleFavoriteApp(app.packageName, !isFavorite) }; onDismiss() }
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SettingOptionPill("تقديم", false) {
                                onOrderChanged(moveItem(currentOrder, app.packageName, -1)); onDismiss()
                            }
                            SettingOptionPill("تأخير", false) {
                                onOrderChanged(moveItem(currentOrder, app.packageName, 1)); onDismiss()
                            }
                        }
                    }
                    item {
                        SettingOptionPill("تعديل الاسم", false) {
                            editName = currentName
                            renameFocus = true
                        }
                    }
                    if (renameFocus) {
                        item {
                            Column {
                                OutlinedTextField(
                                    value = editName,
                                    onValueChange = { editName = it },
                                    label = { Text("الاسم المخصص") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester ?: remember { FocusRequester() })
                                        .onFocusChanged { focusState -> renameFocus = focusState.isFocused },
                                    singleLine = true
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SettingOptionPill("حفظ", false) {
                                        val names = config.appCustomNames.toMutableMap()
                                        if (editName.isBlank() || editName == app.label) names.remove(app.packageName) else names[app.packageName] = editName
                                        scope.launch { prefs.saveAppCustomNames(names) }
                                        renameFocus = false
                                        onDismiss()
                                    }
                                    SettingOptionPill("إلغاء", false) { renameFocus = false }
                                }
                            }
                        }
                    }
                    item {
                        SettingOptionPill(
                            text = "حذف التطبيق (إلغاء التثبيت)",
                            selected = false,
                            onClick = {
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DELETE)
                                            .setData(Uri.parse("package:${app.packageName}"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                } catch (_: Exception) {}
                                onDismiss()
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                SettingOptionPill("إغلاق", false, onClick = onDismiss)
            }
        }
    }
}

private fun moveItem(order: List<String>, packageName: String, delta: Int): List<String> {
    val index = order.indexOf(packageName)
    if (index < 0) return order
    val target = (index + delta).coerceIn(0, order.lastIndex)
    if (target == index) return order
    val result = order.toMutableList()
    result.removeAt(index)
    result.add(target, packageName)
    return result
}
