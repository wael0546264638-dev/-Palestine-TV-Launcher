package com.palestine.tvlauncher.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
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
    headerOpacity: Float = 0.55f,
    headerFontScale: Float = 1.0f
) {
    val context = LocalContext.current
    var toolsExpanded by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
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
                        icon = Icons.Default.Apps,
                        label = "الأدوات",
                        activeColor = Color(0xFF38BDF8),
                        isHighlighted = false,
                        onClick = { toolsExpanded = !toolsExpanded },
                        headerOpacity = headerOpacity,
                        headerFontScale = headerFontScale
                    )
                    TopPillButton(
                        icon = Icons.Default.Settings,
                        label = "الإعدادات",
                        activeColor = Color.White,
                        isHighlighted = false,
                        onClick = onOpenSettings,
                        headerOpacity = headerOpacity,
                        headerFontScale = headerFontScale
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = toolsExpanded,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (config.showTopWifi) {
                    ToolsMenuButton(
                        icon = if (isWifiConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                        label = if (isWifiConnected) "متصل" else "غير متصل",
                        activeColor = Color(0xFF34D399),
                        onClick = { toolsExpanded = false; onOpenWifi() },
                        headerOpacity = headerOpacity,
                        headerFontScale = headerFontScale
                    )
                }
                if (config.showTopQuranRadio) {
                    ToolsMenuButton(
                        icon = if (isQuranPlaying) Icons.Default.GraphicEq else Icons.Default.Radio,
                        label = when { isQuranBuffering -> "جاري الاتصال..."; isQuranPlaying -> "إذاعة القرآن"; else -> "إذاعة القرآن" },
                        activeColor = Color(0xFF38BDF8),
                        onClick = { toolsExpanded = false; onToggleQuran() },
                        headerOpacity = headerOpacity,
                        headerFontScale = headerFontScale
                    )
                }
                if (config.showTopQuranBook) {
                    ToolsMenuButton(
                        icon = Icons.Default.MenuBook,
                        label = "المصحف الشريف",
                        activeColor = Color(0xFF8B5CF6),
                        onClick = { toolsExpanded = false; onOpenQuranBook() },
                        headerOpacity = headerOpacity,
                        headerFontScale = headerFontScale
                    )
                }
                if (config.showTopScreensaver) {
                    ToolsMenuButton(
                        icon = Icons.Default.Bedtime,
                        label = "شاشة التوقف",
                        activeColor = Color(0xFFF59E0B),
                        onClick = { toolsExpanded = false; onOpenScreensaver() },
                        headerOpacity = headerOpacity,
                        headerFontScale = headerFontScale
                    )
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
    onClick: () -> Unit,
    headerOpacity: Float = 0.55f,
    headerFontScale: Float = 1.0f
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1f,
        animationSpec = tween(70),
        label = "tool_menu_scale"
    )

    Surface(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .onFocusChanged {},
        shape = CircleShape,
        color = if (isFocused) activeColor else Color.Black.copy(alpha = headerOpacity),
        border = BorderStroke(
            width = if (isFocused) 3.dp else 1.dp,
            color = if (isFocused) Color(0xFFFACC15) else activeColor.copy(alpha = 0.5f)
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
                tint = if (isFocused) Color.Black else activeColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = if (isFocused) Color.Black else Color.White,
                fontSize = (13.sp * headerFontScale),
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium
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
    headerFontScale: Float = 1.0f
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
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .then(if (isFocused) Modifier.border(3.dp, Color(0xFFFACC15), CircleShape) else Modifier),
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(if (isHighlighted || isFocused) 1.5.dp else 1.dp, borderColor)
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
    headerFontScale: Float = 1.0f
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
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .then(if (isFocused) Modifier.border(3.dp, Color(0xFFFACC15), CircleShape) else Modifier),
        shape = CircleShape,
        color = if (isFocused) Color.White else Color.Black.copy(alpha = headerOpacity),
        border = BorderStroke(1.dp, if (isFocused) Color.White else Color.White.copy(alpha = 0.22f))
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