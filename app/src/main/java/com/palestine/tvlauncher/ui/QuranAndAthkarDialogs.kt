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
import android.content.Context
import androidx.compose.ui.platform.LocalDensity
import com.palestine.tvlauncher.data.PalestineData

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
