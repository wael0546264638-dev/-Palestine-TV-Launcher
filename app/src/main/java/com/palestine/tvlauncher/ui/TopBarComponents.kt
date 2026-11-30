package com.palestine.tvlauncher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.network.GitHubUpdateInfo
import androidx.compose.ui.platform.LocalContext

@Composable
fun TopControlBar(
    config: LauncherConfig,
    isWifiConnected: Boolean,
    isQuranPlaying: Boolean,
    isQuranBuffering: Boolean,
    updateInfo: GitHubUpdateInfo?,
    onOpenWifi: () -> Unit,
    onToggleQuran: () -> Unit,
    onOpenQuranBook: () -> Unit,
    onOpenScreensaver: () -> Unit,
    onOpenSettings: () -> Unit,
    onTriggerUpdate: () -> Unit,
    onToggleTools: () -> Unit,
    headerOpacity: Float = 0.55f,
    headerFontScale: Float = 1.0f,
    headerFocusRequester: FocusRequester? = null,
    settingsFocusRequester: FocusRequester? = null,
    toolsFocusRequester: FocusRequester? = null,
    wifiFocusRequester: FocusRequester? = null,
    quranFocusRequester: FocusRequester? = null,
    bookFocusRequester: FocusRequester? = null,
    screensaverFocusRequester: FocusRequester? = null
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (headerFocusRequester != null) Modifier.focusRequester(headerFocusRequester) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (updateInfo?.hasUpdate == true) {
                        TopPillButton(
                            icon = Icons.Default.SystemUpdate,
                            label = "تحديث ${updateInfo.latestVersion}",
                            activeColor = Color(0xFFF59E0B),
                            isHighlighted = true,
                            onClick = onTriggerUpdate,
                            headerOpacity = headerOpacity,
                            headerFontScale = headerFontScale
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TopPillButton(
                        icon = Icons.Default.Settings,
                        label = "الإعدادات",
                        activeColor = Color.White,
                        isHighlighted = false,
                        onClick = onOpenSettings,
                        headerOpacity = headerOpacity,
                        headerFontScale = headerFontScale,
                        focusRequester = settingsFocusRequester
                    )
                    TopPillButton(
                        icon = Icons.Default.Apps,
                        label = "التطبيقات",
                        activeColor = Color(0xFF38BDF8),
                        isHighlighted = false,
                        onClick = onToggleTools,
                        headerOpacity = headerOpacity,
                        headerFontScale = headerFontScale,
                        focusRequester = toolsFocusRequester
                    )
                    ToolsMenuButton(
                        icon = Icons.Default.Build,
                        label = "الأدوات",
                        activeColor = Color(0xFF38BDF8),
                        isFocusedOverride = false,
                        onClick = { },
                        headerOpacity = headerOpacity,
                        headerFontScale = headerFontScale,
                        focusRequester = toolsFocusRequester
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (config.showTopWifi) {
                        ToolsMenuButton(
                            icon = if (isWifiConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                            label = if (isWifiConnected) "متصل" else "غير متصل",
                            activeColor = Color(0xFF34D399),
                            isFocusedOverride = false,
                            onClick = { onOpenWifi() },
                            headerOpacity = headerOpacity,
                            headerFontScale = headerFontScale,
                            focusRequester = wifiFocusRequester
                        )
                    }
                    if (config.showTopQuranBook) {
                        ToolsMenuButton(
                            icon = Icons.Default.MenuBook,
                            label = "المصحف الشريف",
                            activeColor = Color(0xFF8B5CF6),
                            isFocusedOverride = false,
                            onClick = { onOpenQuranBook() },
                            headerOpacity = headerOpacity,
                            headerFontScale = headerFontScale,
                            focusRequester = bookFocusRequester
                        )
                    }
                    if (config.showTopQuranRadio) {
                        ToolsMenuButton(
                            icon = if (isQuranPlaying) Icons.Default.GraphicEq else Icons.Default.Radio,
                            label = when { isQuranBuffering -> "جاري الاتصال..."; isQuranPlaying -> "إذاعة القرآن"; else -> "إذاعة القرآن" },
                            activeColor = Color(0xFF38BDF8),
                            isFocusedOverride = false,
                            onClick = { onToggleQuran() },
                            headerOpacity = headerOpacity,
                            headerFontScale = headerFontScale,
                            focusRequester = quranFocusRequester
                        )
                    }
                    if (config.showTopScreensaver) {
                        ToolsMenuButton(
                            icon = Icons.Default.Bedtime,
                            label = "شاشة التوقف",
                            activeColor = Color(0xFFF59E0B),
                            isFocusedOverride = false,
                            onClick = { onOpenScreensaver() },
                            headerOpacity = headerOpacity,
                            headerFontScale = headerFontScale,
                            focusRequester = screensaverFocusRequester
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ToolsMenuButton(
    icon: ImageVector,
    label: String,
    activeColor: Color,
    isFocusedOverride: Boolean = false,
    onClick: () -> Unit,
    headerOpacity: Float = 0.55f,
    headerFontScale: Float = 1.0f,
    focusRequester: FocusRequester? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused || isFocusedOverride) 1.04f else 1f,
        animationSpec = tween(70),
        label = "tool_menu_scale"
    )

    Surface(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .focusRequester(focusRequester ?: remember { FocusRequester() })
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = CircleShape,
        color = if (isFocused || isFocusedOverride) activeColor else Color.Black.copy(alpha = headerOpacity),
        border = BorderStroke(
            width = if (isFocused || isFocusedOverride) 3.dp else 1.dp,
            color = if (isFocused || isFocusedOverride) Color(0xFFFACC15) else activeColor.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused || isFocusedOverride) Color.Black else activeColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = if (isFocused || isFocusedOverride) Color.Black else Color.White,
                fontSize = (13.sp * headerFontScale),
                fontWeight = if (isFocused || isFocusedOverride) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun ToolsDropdownMenu(
    isWifiConnected: Boolean,
    isQuranPlaying: Boolean,
    isQuranBuffering: Boolean,
    config: LauncherConfig,
    onOpenWifi: () -> Unit,
    onOpenQuranBook: () -> Unit,
    onToggleQuran: () -> Unit,
    onOpenScreensaver: () -> Unit,
    headerOpacity: Float = 0.55f,
    headerFontScale: Float = 1.0f,
    wifiFocusRequester: FocusRequester? = null,
    bookFocusRequester: FocusRequester? = null,
    quranFocusRequester: FocusRequester? = null,
    screensaverFocusRequester: FocusRequester? = null,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 26.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (config.showTopWifi) {
            ToolsMenuButton(
                icon = if (isWifiConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                label = if (isWifiConnected) "متصل" else "غير متصل",
                activeColor = Color(0xFF34D399),
                isFocusedOverride = false,
                onClick = { onOpenWifi(); onDismiss() },
                headerOpacity = headerOpacity,
                headerFontScale = headerFontScale,
                focusRequester = wifiFocusRequester
            )
        }
        if (config.showTopQuranBook) {
            ToolsMenuButton(
                icon = Icons.Default.MenuBook,
                label = "المصحف الشريف",
                activeColor = Color(0xFF8B5CF6),
                isFocusedOverride = false,
                onClick = { onOpenQuranBook(); onDismiss() },
                headerOpacity = headerOpacity,
                headerFontScale = headerFontScale,
                focusRequester = bookFocusRequester
            )
        }
        if (config.showTopQuranRadio) {
            ToolsMenuButton(
                icon = if (isQuranPlaying) Icons.Default.GraphicEq else Icons.Default.Radio,
                label = when { isQuranBuffering -> "جاري الاتصال..."; isQuranPlaying -> "إذاعة القرآن"; else -> "إذاعة القرآن" },
                activeColor = Color(0xFF38BDF8),
                isFocusedOverride = false,
                onClick = { onToggleQuran(); onDismiss() },
                headerOpacity = headerOpacity,
                headerFontScale = headerFontScale,
                focusRequester = quranFocusRequester
            )
        }
        if (config.showTopScreensaver) {
            ToolsMenuButton(
                icon = Icons.Default.Bedtime,
                label = "شاشة التوقف",
                activeColor = Color(0xFFF59E0B),
                isFocusedOverride = false,
                onClick = { onOpenScreensaver(); onDismiss() },
                headerOpacity = headerOpacity,
                headerFontScale = headerFontScale,
                focusRequester = screensaverFocusRequester
            )
        }
    }
}

@Composable
fun TopPillButton(
    icon: ImageVector,
    label: String,
    activeColor: Color,
    isHighlighted: Boolean = false,
    onClick: () -> Unit,
    headerOpacity: Float = 0.55f,
    headerFontScale: Float = 1.0f,
    focusRequester: FocusRequester? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1f,
        animationSpec = tween(70),
        label = "pill_scale"
    )

    val bgColor = when {
        isFocused -> Color.White
        isHighlighted -> activeColor.copy(alpha = 0.28f)
        else -> Color.Black.copy(alpha = headerOpacity)
    }
    val borderColor = when {
        isFocused -> Color(0xFFFACC15)
        isHighlighted -> activeColor
        else -> Color.White.copy(alpha = 0.22f)
    }

    Surface(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .focusRequester(focusRequester ?: remember { FocusRequester() })
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(
            width = if (isFocused) 3.dp else if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isFocused) Color(0xFFFACC15) else borderColor
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) Color(0xFF0F172A) else activeColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = if (isFocused) Color(0xFF0F172A) else Color.White,
                fontSize = (13.sp * headerFontScale),
                fontWeight = if (isFocused || isHighlighted) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun PillActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    headerOpacity: Float = 0.55f,
    headerFontScale: Float = 1.0f,
    focusRequester: FocusRequester? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1f,
        animationSpec = tween(70),
        label = "action_scale"
    )

    Surface(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .focusRequester(focusRequester ?: remember { FocusRequester() })
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = CircleShape,
        color = if (isFocused) Color.White else Color.Black.copy(alpha = headerOpacity),
        border = BorderStroke(
            width = if (isFocused) 3.dp else 1.dp,
            color = if (isFocused) Color(0xFFFACC15) else Color.White.copy(alpha = 0.22f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) Color(0xFF0F172A) else Color(0xFFFBBF24),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = if (isFocused) Color(0xFF0F172A) else Color.White,
                fontSize = (14.sp * headerFontScale),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
