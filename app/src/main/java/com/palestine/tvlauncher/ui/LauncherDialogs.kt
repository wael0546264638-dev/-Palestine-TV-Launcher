package com.palestine.tvlauncher.ui
import com.palestine.tvlauncher.network.*

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.palestine.tvlauncher.data.GeoRepository
import com.palestine.tvlauncher.data.AdhanManager
import com.palestine.tvlauncher.data.FamilyReminder
import com.palestine.tvlauncher.data.LauncherConfig
import com.palestine.tvlauncher.data.LauncherPreferences
import com.palestine.tvlauncher.data.AutoSaveLauncherPreferences
import com.palestine.tvlauncher.data.dataStore
import com.palestine.tvlauncher.data.topBarToolKeys
import com.palestine.tvlauncher.data.customNewsFromRaw
import com.palestine.tvlauncher.data.PalestinianCity
import com.palestine.tvlauncher.data.TabItem
import com.palestine.tvlauncher.data.cardTabs
import com.palestine.tvlauncher.data.CustomEvent
import com.palestine.tvlauncher.data.Birthday
import com.palestine.tvlauncher.network.LiveFeedState
import com.palestine.tvlauncher.network.LiveRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import androidx.datastore.preferences.core.Preferences
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import java.util.*
import java.util.UUID

private val settingsMainBg = Color(0xF0090D16)
private val settingsCardBg = Color(0xFF131B2E)
private val settingsGlassBorder = Color(0x3394A3B8)
// إطار ناعم خفيف (أبيض/سماوي شبه شفاف) بدل الأصفر العريض، مع توهّج خلفي خفيف
internal val focusBorderSoft = Color(0x7A9CC7E8)
private val focusSurfaceSoft = Color(0xFF17263F)
val focusBorderGold = Color(0xFFFACC15)
private val activeOptionFill = Color(0xFF0284C7)
private val softAccentText = Color(0xFFE2E8F0)

@Composable
fun SettingsCategoryBox(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = settingsCardBg,
        border = BorderStroke(1.dp, settingsGlassBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
fun SettingOptionPill(
        text: String,
        selected: Boolean,
        onClick: () -> Unit
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        val isFocused by interactionSource.collectIsFocusedAsState()
        Surface(
            modifier = Modifier
                .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
                .graphicsLayer {
                    val s = if (isFocused) 1.04f else 1f
                    scaleX = s
                    scaleY = s
                },
            shape = RoundedCornerShape(12.dp),
            color = when {
                isFocused -> focusSurfaceSoft
                selected -> activeOptionFill
                else -> settingsCardBg
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (isFocused) focusBorderSoft else settingsGlassBorder
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (selected && !isFocused) {
                    Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }

@Composable
fun StepButton(symbol: String, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    Surface(
        modifier = Modifier
            .size(36.dp)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .graphicsLayer {
                val s = if (isFocused) 1.12f else 1f
                scaleX = s
                scaleY = s
            },
        shape = CircleShape,
        color = if (isFocused) activeOptionFill else settingsCardBg,
        border = BorderStroke(
            width = if (isFocused) 3.dp else 1.dp,
            color = if (isFocused) focusBorderGold else settingsGlassBorder
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StepAdjustRow(
    title: String,
    valueLabel: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 14.sp)
            Text(valueLabel, color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StepButton("−", onClick = onDecrease)
            StepButton("+", onClick = onIncrease)
        }
    }
}

@Composable
fun SettingsModalDrawer(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    onPickDeviceImage: () -> Unit,
    onOpenLiveEditor: () -> Unit,
    onOpenScreensaverEditor: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PalestinianCity>>(emptyList()) }
    var locationStatus by remember { mutableStateOf("الموقع الحالي: ${config.cityName}") }
    val firstSectionFocus = remember { FocusRequester() }
    var selectedSection by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        delay(100)
        runCatching { firstSectionFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        BackHandler(onBack = { if (selectedSection != null) selectedSection = null else onDismiss() })
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopEnd
        ) {
            Surface(
                modifier = Modifier
                    .padding(top = 64.dp, end = 24.dp, bottom = 24.dp)
                    .widthIn(min = 480.dp, max = 520.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(24.dp),
                color = settingsMainBg,
                border = BorderStroke(1.5.dp, settingsGlassBorder)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("إعدادات اللانشر", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        SettingOptionPill("إغلاق", false, onClick = onDismiss)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (selectedSection == null) {
                        // القائمة الرئيسية: تنقّل خفيف فقط، بلا قراءة/كتابة DataStore
                        MainSectionsView(onSectionClick = { name -> selectedSection = name }, modifier = Modifier.weight(1f), firstSectionFocus = firstSectionFocus)
                    } else {
                        val section = selectedSection
                        SectionHost(
                            sectionName = section ?: "",
                            onBackClick = { selectedSection = null },
                            baseConfig = config,
                            prefs = prefs,
                            scope = scope,
                            context = context,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            searchResults = searchResults,
                            onSearchResultsChange = { searchResults = it },
                            locationStatus = locationStatus,
                            onLocationStatusChange = { locationStatus = it },
                            onPickDeviceImage = onPickDeviceImage,
                            onOpenLiveEditor = onOpenLiveEditor,
                            onOpenScreensaverEditor = onOpenScreensaverEditor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * مضيف قسم فرعي: يملك حالة التعديل (snapshot) معزولة، ويحفظ تلقائياً في DataStore
 * بعد 400ms، فتستجيب التغييرات فوراً وتصل config.imageSources للواجهة مباشرةً.
 */
@Composable
private fun SectionHost(
    sectionName: String,
    onBackClick: () -> Unit,
    baseConfig: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchResults: List<PalestinianCity>,
    onSearchResultsChange: (List<PalestinianCity>) -> Unit,
    locationStatus: String,
    onLocationStatusChange: (String) -> Unit,
    onPickDeviceImage: () -> Unit,
    onOpenLiveEditor: () -> Unit,
    onOpenScreensaverEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    var liveSnapshot by remember { mutableStateOf<Preferences?>(null) }
    val autoPrefs = remember {
        AutoSaveLauncherPreferences(context, 400L) { snap -> liveSnapshot = snap }
    }
    val liveConfig = remember(liveSnapshot) {
        liveSnapshot?.let { autoPrefs.buildConfig(it) } ?: baseConfig
    }
    LaunchedEffect(Unit) {
        autoPrefs.seed(context.dataStore.data.first())
    }

    SectionContentView(
        sectionName = sectionName,
        onBackClick = onBackClick,
        config = liveConfig,
        prefs = autoPrefs,
        scope = scope,
        context = context,
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        searchResults = searchResults,
        onSearchResultsChange = onSearchResultsChange,
        locationStatus = locationStatus,
        onLocationStatusChange = onLocationStatusChange,
        onPickDeviceImage = onPickDeviceImage,
        onOpenLiveEditor = onOpenLiveEditor,
        onOpenScreensaverEditor = onOpenScreensaverEditor,
        modifier = modifier
    )
}

@Composable
fun MainSectionsView(onSectionClick: (String) -> Unit, modifier: Modifier = Modifier, firstSectionFocus: FocusRequester? = null) {
    val sections = listOf(
        "عام والموقع" to Icons.Default.Settings,
        "المظهر والخلفيات" to Icons.Default.Palette,
        "البطاقة والتوسعة" to Icons.Default.DashboardCustomize,
        "شريط التطبيقات" to Icons.Default.Apps,
        "الأذان والعبادات" to Icons.Default.MusicNote,
        "مصادر الأخبار والرياضة" to Icons.Default.Newspaper,
        "الشريط السفلي" to Icons.Default.FormatListBulleted,
        "حالة الجهاز" to Icons.Default.Memory,
        "حول التطبيق والتراخيص" to Icons.Default.Info
    )
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("اختر قسم الإعدادات", color = softAccentText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(20.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(sections) { (title, icon) ->
                val interactionSource = remember { MutableInteractionSource() }
                val isSectionFocused by interactionSource.collectIsFocusedAsState()
                val scale = if (isSectionFocused) 1.04f else 1f
                val itemFocusRequester = remember(title) { FocusRequester() }
                val focusRequester = if (title == sections.first().first) (firstSectionFocus ?: itemFocusRequester) else itemFocusRequester
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .focusRequester(focusRequester)
                        .clickable(interactionSource = interactionSource, indication = null, onClick = { onSectionClick(title) })
                        .graphicsLayer { scaleX = scale; scaleY = scale },
                    shape = RoundedCornerShape(16.dp),
                    color = settingsCardBg,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSectionFocused) focusBorderSoft else settingsGlassBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, contentDescription = null, tint = if (isSectionFocused) focusBorderSoft else softAccentText, modifier = Modifier.size(28.dp))
                            Text(title, color = Color.White, fontSize = 18.sp, fontWeight = if (isSectionFocused) FontWeight.Bold else FontWeight.Medium)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SectionContentView(
    sectionName: String,
    onBackClick: () -> Unit,
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchResults: List<PalestinianCity>,
    onSearchResultsChange: (List<PalestinianCity>) -> Unit,
    locationStatus: String,
    onLocationStatusChange: (String) -> Unit,
    onPickDeviceImage: () -> Unit,
    onOpenLiveEditor: () -> Unit,
    onOpenScreensaverEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = settingsCardBg,
            border = BorderStroke(1.dp, settingsGlassBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(sectionName, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                SettingOptionPill("◀ رجوع للأقسام الرئيسية", false, onClick = onBackClick)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (sectionName) {
                "عام والموقع" -> item { GeneralLocationSection(
                    config = config, prefs = prefs, scope = scope, context = context,
                    searchQuery = searchQuery, onSearchQueryChange = onSearchQueryChange,
                    searchResults = searchResults, onSearchResultsChange = onSearchResultsChange,
                    locationStatus = locationStatus, onLocationStatusChange = onLocationStatusChange
                ) }
                "المظهر والخلفيات" -> {
                    item { ImageSourcesSection(config = config, prefs = prefs, scope = scope, context = context, onPickDeviceImage = onPickDeviceImage) }
                }
                "البطاقة والتوسعة" -> {
                    item { ClockStylesSection(config = config, prefs = prefs, scope = scope) }
                    item { CardTransparencySection(config = config, prefs = prefs, scope = scope) }
                    item { CardFlipSection(config = config, prefs = prefs, scope = scope) }
                    item { ExpandedFlipSection(config = config, prefs = prefs, scope = scope) }
                    item { CardTabsSection(config = config, prefs = prefs, scope = scope) }
                    item { ExpansionTabsSection(config = config, prefs = prefs, scope = scope) }
                }
                "شريط التطبيقات" -> item { AppBarSection(config = config, prefs = prefs, scope = scope, onOpenLiveEditor = onOpenLiveEditor, onOpenScreensaverEditor = onOpenScreensaverEditor) }
                "الأذان والعبادات" -> {
                    item { AdhanSection(config = config, prefs = prefs, scope = scope, context = context) }
                }
                "مصادر الأخبار والرياضة" -> {
                    item { NewsSourcesSection(config = config, prefs = prefs, scope = scope) }
                    item { FavoriteTeamSection(config = config, prefs = prefs, scope = scope) }
                }
                "الشريط السفلي" -> {
                    item { BottomBarSection(config = config, prefs = prefs, scope = scope) }
                    item { ForexPairsSection(config = config, prefs = prefs, scope = scope) }
                    item { QuranRadiosSection(config = config, prefs = prefs, scope = scope, context = context) }
                }
                "حالة الجهاز" -> item { DeviceStatusSection(config = config, prefs = prefs, scope = scope, context = context) }
                "حول التطبيق والتراخيص" -> item { AboutLicensesSection() }
            }
        }
    }
}

@Composable
fun GeneralLocationSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    searchResults: List<PalestinianCity>,
    onSearchResultsChange: (List<PalestinianCity>) -> Unit,
    locationStatus: String,
    onLocationStatusChange: (String) -> Unit
) {
    SettingsCategoryBox("تعيين اللانشر والموقع") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingOptionPill("تعيين كلانشر افتراضي للتلفاز", false) {
                try { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
                catch (_: Exception) { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
            SettingOptionPill("تعرف تلقائي على موقعي", false) {
                onLocationStatusChange("جاري تحديد الموقع...")
                scope.launch {
                    val detected = LiveRepository.fetchAutoLocation()
                    if (detected != null) {
                        prefs.setLocation(detected)
                        onLocationStatusChange("تم الضبط: ${detected.name}")
                    } else onLocationStatusChange("تعذر التحديد التلقائي")
                }
            }
        }
        Text(locationStatus, color = Color(0xFFFBBF24), fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            var searchFieldFocused by remember { mutableStateOf(false) }
            var isEditing by remember { mutableStateOf(false) }
            val searchFocusRequester = remember { FocusRequester() }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .focusable()
                    .onFocusChanged { searchFieldFocused = it.isFocused }
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("ابحث عن مدينة أو قرية...", color = Color.Gray) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester)
                        .onFocusChanged { searchFieldFocused = it.isFocused }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                    Key.DirectionCenter, Key.Enter -> {
                                        if (searchFieldFocused && !isEditing) {
                                            isEditing = true
                                            true
                                        } else if (!searchFieldFocused) {
                                            searchFocusRequester.requestFocus()
                                            searchFieldFocused = true
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    Key.Back -> {
                                        if (isEditing) {
                                            isEditing = false
                                            true
                                        } else if (searchFieldFocused) {
                                            searchFieldFocused = false
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    else -> false
                                }
                            } else false
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = if (isEditing) ImeAction.Search else ImeAction.None,
                        keyboardType = KeyboardType.Text
                    ),
                    visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) },
                    enabled = isEditing,
                    readOnly = !isEditing
                )
            }
            SettingOptionPill("بحث", false) {
                if (searchQuery.isNotBlank()) {
                    onLocationStatusChange("جاري البحث...")
                    scope.launch {
                        val results = withContext(Dispatchers.IO) { GeoRepository.search(context, searchQuery) }
                        onSearchResultsChange(results)
                        onLocationStatusChange(
                            if (results.isEmpty()) "لا توجد نتائج مطابقة" else "تم العثور على ${results.size} نتيجة"
                        )
                    }
                }
            }
        }
        if (searchResults.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(searchResults) { res ->
                    SettingOptionPill("${res.name} (${res.country})", false) {
                        scope.launch {
                            prefs.setLocation(res)
                            onLocationStatusChange("تم اختيار: ${res.name}")
                            onSearchResultsChange(emptyList())
                        }
                    }
                }
            }
        }
        Text("مدن وقرى فلسطين:", color = Color(0xFFCBD5E1), fontSize = 13.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PalestineData.palestineCities) { city ->
                SettingOptionPill(city.name, config.cityName == city.name) {
                    scope.launch { prefs.setLocation(city); onLocationStatusChange("الموقع: ${city.name}") }
                }
            }
        }
        Text("البلدان والعواصم العالمية:", color = Color(0xFFCBD5E1), fontSize = 13.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PalestineData.worldCapitals) { city ->
                SettingOptionPill("${city.name} (${city.country})", config.cityName == city.name) {
                    scope.launch { prefs.setLocation(city); onLocationStatusChange("الموقع: ${city.name}") }
                }
            }
        }
    }
}

@Composable
fun ImageSourcesSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context,
    onPickDeviceImage: () -> Unit
) {
    SettingsCategoryBox("مصادر الصور (بدون اختيار = الافتراضية)") {
        Text(
            "اختر مصادر الصور التي تنطبق على الشاشة الرئيسية وشاشة التوقف. بدون اختيار تُستخدم الافتراضية (صورنا المرفقة).",
            color = Color(0xFFCBD5E1),
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        LiveRepository.IMAGE_SOURCES.forEach { src ->
            val selected = config.imageSources.contains(src.id)
            SettingOptionPill(src.title, selected) {
                scope.launch {
                    val current = config.imageSources
                    val next = if (current.contains(src.id)) current - src.id else current + src.id
                    prefs.updateConfig { it[LauncherPreferences.IMAGE_SOURCES] = next }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingOptionPill("اختر صورة من الجهاز (صوري)", config.customWallpaperUri.isNotEmpty(), onClick = onPickDeviceImage)
            if (config.customWallpaperUri.isNotEmpty()) {
                SettingOptionPill("إلغاء صورة الجهاز", false) {
                    scope.launch { prefs.updateConfig { it[LauncherPreferences.CUSTOM_WALLPAPER_URI] = "" } }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("مؤقت تغيير الخلفية تلقائياً:", color = Color(0xFFCBD5E1), fontSize = 13.sp)
        val intervals = listOf(0 to "إيقاف", 1 to "كل ١ دقيقة", 5 to "كل ٥ دقائق", 15 to "كل ١٥ دقيقة", 30 to "كل ٣٠ دقيقة")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(intervals) { (mins, label) ->
                SettingOptionPill(label, config.wallpaperIntervalMinutes == mins) {
                    scope.launch { prefs.updateConfig { it[LauncherPreferences.WALLPAPER_INTERVAL] = mins } }
                }
            }
        }
    }
}

@Composable
fun ClockStylesSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    SettingsCategoryBox("أشكال الساعة والتاريخ") {
        val styles = listOf("رقمي عصري", "بطاقة زجاجية", "عقارب دائرية", "عمودي كبير")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(styles.size) { idx ->
                SettingOptionPill(styles[idx], config.clockStyle == idx) {
                    scope.launch { prefs.updateConfig { it[LauncherPreferences.CLOCK_STYLE] = idx } }
                }
            }
        }
        val dateModes = listOf("هجري وميلادي", "هجري فقط", "ميلادي فقط", "إخفاء التاريخ")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(dateModes.size) { idx ->
                SettingOptionPill(dateModes[idx], config.dateDisplayMode == idx) {
                    scope.launch { prefs.updateConfig { it[LauncherPreferences.DATE_MODE] = idx } }
                }
            }
        }
    }
}

@Composable
fun CardTransparencySection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    SettingsCategoryBox("الشفافية والأحجام") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SettingOptionPill("إظهار / إخفاء البطاقة الرئيسية", config.showMainCard) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.SHOW_MAIN_CARD] = !config.showMainCard } }
            }
            Text(
                if (config.showMainCard) "البطاقة ظاهرة على الشاشة الرئيسية" else "البطاقة مخفية — التنقل بين الرأس والأذكار والتطبيقات",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SettingOptionPill("تبديل موضع الساعة والبطاقة", config.swapClockCard) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.SWAP_CLOCK_CARD] = !config.swapClockCard } }
            }
            Text(
                if (config.swapClockCard) "الساعة يميناً والبطاقة يساراً" else "الساعة يساراً والبطاقة يميناً",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp
            )
        }
        StepAdjustRow(
            title = "شفافية البطاقة",
            valueLabel = PalestineData.toArabicDigits("${(config.cardBgOpacity * 100).toInt()}%"),
            onDecrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.CARD_OPACITY] = (config.cardBgOpacity - 0.1f).coerceIn(0.1f, 1f) } } },
            onIncrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.CARD_OPACITY] = (config.cardBgOpacity + 0.1f).coerceIn(0.1f, 1f) } } }
        )
        StepAdjustRow(
            title = "حجم أيقونات التطبيقات",
            valueLabel = PalestineData.toArabicDigits("${(config.appBaseScale * 100).toInt()}%"),
            onDecrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_SCALE] = (config.appBaseScale - 0.05f).coerceIn(0.75f, 1.3f) } } },
            onIncrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_SCALE] = (config.appBaseScale + 0.05f).coerceIn(0.75f, 1.3f) } } }
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item { SettingOptionPill("الشبكة", config.showTopWifi) { scope.launch { prefs.updateConfig { it[LauncherPreferences.SHOW_WIFI] = !config.showTopWifi } } } }
            item { SettingOptionPill("إذاعة القرآن", config.showTopQuranRadio) { scope.launch { prefs.updateConfig { it[LauncherPreferences.SHOW_QURAN] = !config.showTopQuranRadio } } } }
            item { SettingOptionPill("المصحف", config.showTopQuranBook) { scope.launch { prefs.updateConfig { it[LauncherPreferences.SHOW_BOOK] = !config.showTopQuranBook } } } }
            item { SettingOptionPill("شاشة التوقف", config.showTopScreensaver) { scope.launch { prefs.updateConfig { it[LauncherPreferences.SHOW_SS] = !config.showTopScreensaver } } } }
            item { SettingOptionPill("الحديث الشريف", config.showTopHadith) { scope.launch { prefs.updateConfig { it[LauncherPreferences.SHOW_HADITH] = !config.showTopHadith } } } }
            item { SettingOptionPill("إعدادات الجهاز", config.showTopDeviceSettings) { scope.launch { prefs.updateConfig { it[LauncherPreferences.SHOW_TOP_DEVICE_SETTINGS] = !config.showTopDeviceSettings } } } }
            item { SettingOptionPill("VPN", config.showTopVpn) { scope.launch { prefs.updateConfig { it[LauncherPreferences.SHOW_VPN] = !config.showTopVpn } } } }
        }
        Spacer(modifier = Modifier.height(12.dp))
        // التحكم بحجم الأزرار العلوية بأزرار + و - تستجيب فوراً، والحد الأقصى هو الافتراضي لمنع التداخل
        StepAdjustRow(
            title = "حجم الأزرار العلوية",
            valueLabel = PalestineData.toArabicDigits("${(config.topBarButtonScale.coerceIn(0.70f, 1.00f) * 100).toInt()}%"),
            onDecrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.TOP_BAR_BUTTON_SCALE] = (config.topBarButtonScale - 0.05f).coerceIn(0.70f, 1.00f) } } },
            onIncrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.TOP_BAR_BUTTON_SCALE] = (config.topBarButtonScale + 0.05f).coerceIn(0.70f, 1.00f) } } }
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text("شكل الأزرار العلوية:", color = Color.White, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingOptionPill("بيضاوي", config.topBarButtonShape == 0) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.TOP_BAR_BUTTON_SHAPE] = 0 } }
            }
            SettingOptionPill("دائري يتمدد عند التركيز", config.topBarButtonShape == 1) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.TOP_BAR_BUTTON_SHAPE] = 1 } }
            }
        }
    }
    TopBarOrderEditor(config = config, prefs = prefs, scope = scope)
}

// محرّر ترتيب أزرار القائمة العلوية (تحريك للأمام/للخلف) — يُحفظ في الإعدادات
@Composable
fun TopBarOrderEditor(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val labels = mapOf(
        "wifi" to "الشبكة",
        "book" to "المصحف الشريف",
        "quran" to "إذاعة القرآن",
        "screensaver" to "شاشة التوقف",
        "deviceSettings" to "إعدادات الجهاز",
        "hadith" to "الحديث الشريف"
    )
    SettingsCategoryBox("ترتيب أزرار القائمة العلوية") {
        var currentOrder by remember { mutableStateOf(config.topBarOrder.ifEmpty { topBarToolKeys }) }
        LaunchedEffect(config.topBarOrder) {
            currentOrder = config.topBarOrder.ifEmpty { topBarToolKeys }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            currentOrder.forEachIndexed { i, key ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${i + 1}. ${labels[key] ?: key}", color = Color.White, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (i > 0) {
                            SettingOptionPill("▲", false) {
                                val n = currentOrder.toMutableList()
                                val t = n.removeAt(i)
                                n.add(i - 1, t)
                                currentOrder = n
                            }
                        }
                        if (i < currentOrder.size - 1) {
                            SettingOptionPill("▼", false) {
                                val n = currentOrder.toMutableList()
                                val t = n.removeAt(i)
                                n.add(i + 1, t)
                                currentOrder = n
                            }
                        }
                    }
                }
            }
            SettingOptionPill("حفظ الترتيب", false) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.TOP_BAR_ORDER] = currentOrder.joinToString("::") } }
            }
        }
    }
}

@Composable
fun CardFlipSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    SettingsCategoryBox("تقليب البطاقة التفاعلية") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingOptionPill("التلقائي فقط", config.cardFlipMode == 3) { scope.launch { prefs.updateConfig { it[LauncherPreferences.CARD_FLIP_MODE] = 3 } } }
            SettingOptionPill("تلقائي", config.cardFlipMode == 0) { scope.launch { prefs.updateConfig { it[LauncherPreferences.CARD_FLIP_MODE] = 0 } } }
            SettingOptionPill("يدوي", config.cardFlipMode == 1) { scope.launch { prefs.updateConfig { it[LauncherPreferences.CARD_FLIP_MODE] = 1 } } }
            SettingOptionPill("تلقائي (يتوقف عند الدخول)", config.cardFlipMode == 2) { scope.launch { prefs.updateConfig { it[LauncherPreferences.CARD_FLIP_MODE] = 2 } } }
        }
        if (config.cardFlipMode != 1) {
            Text("فاصل التقليب التلقائي (بالدقائق):", color = Color(0xFFCBD5E1), fontSize = 13.sp)
            val rotateIntervals = listOf(1 to "دقيقة واحدة", 2 to "دقيقتان", 5 to "٥ دقائق", 10 to "١٠ دقائق", 15 to "١٥ دقيقة", 30 to "٣٠ دقيقة")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(rotateIntervals) { (mins, label) ->
                    SettingOptionPill(label, config.tabAutoRotateIntervalMinutes == mins) {
                        scope.launch { prefs.updateConfig { it[LauncherPreferences.TAB_ROTATE_INTERVAL_MINUTES] = mins } }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpandedFlipSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    SettingsCategoryBox("تقليب نوافذ التوسعة") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingOptionPill("يدوي وتلقائي", config.expansionFlipMode == 0) { scope.launch { prefs.updateConfig { it[LauncherPreferences.EXPANSION_FLIP_MODE] = 0 } } }
            SettingOptionPill("يدوي فقط", config.expansionFlipMode == 1) { scope.launch { prefs.updateConfig { it[LauncherPreferences.EXPANSION_FLIP_MODE] = 1 } } }
        }
        if (config.expansionFlipMode != 1) {
            Text("فاصل التقليب التلقائي (بالدقائق):", color = Color(0xFFCBD5E1), fontSize = 13.sp)
            val rotateIntervals = listOf(1 to "دقيقة واحدة", 2 to "دقيقتان", 5 to "٥ دقائق", 10 to "١٠ دقائق", 15 to "١٥ دقيقة", 30 to "٣٠ دقيقة")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(rotateIntervals) { (mins, label) ->
                    SettingOptionPill(label, config.tabAutoRotateIntervalMinutes == mins) {
                        scope.launch { prefs.updateConfig { it[LauncherPreferences.TAB_ROTATE_INTERVAL_MINUTES] = mins } }
                    }
                }
            }
        }
    }
}

@Composable
fun TabOrderEditor(
    tabs: List<TabItem>,
    order: List<String>,
    visible: MutableSet<String>,
    onVisibilityToggle: (String, Boolean) -> Unit,
    onOrderChange: (List<String>) -> Unit
) {
    val labels = tabs.associate { it.key to it.title }
    var currentOrder by remember { mutableStateOf(order.toMutableList()) }
    var currentVisible by remember { mutableStateOf(visible.toMutableSet()) }
    LaunchedEffect(order, visible) {
        currentOrder = order.toMutableList()
        currentVisible = visible.toMutableSet()
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        currentOrder.forEachIndexed { i, _ ->
            val key = currentOrder[i]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SettingOptionPill("${i + 1}. ${labels[key] ?: key}", currentVisible.contains(key)) {
                        val next = if (currentVisible.contains(key)) currentVisible - key else currentVisible + key
                        currentVisible = next.toMutableSet()
                        onVisibilityToggle(key, next.contains(key))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (i > 0) {
                        SettingOptionPill("▲", false) {
                            val n = currentOrder.toMutableList()
                            val t = n.removeAt(i)
                            n.add(i - 1, t)
                            currentOrder = n
                        }
                    }
                    if (i < currentOrder.size - 1) {
                        SettingOptionPill("▼", false) {
                            val n = currentOrder.toMutableList()
                            val t = n.removeAt(i)
                            n.add(i + 1, t)
                            currentOrder = n
                        }
                    }
                }
            }
        }
        SettingOptionPill("حفظ الترتيب", false) { onOrderChange(currentOrder) }
    }
}

@Composable
fun CardTabsSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    SettingsCategoryBox("إظهار وإخفاء وترتيب التبويبات — البطاقة الرئيسية") {
        TabOrderEditor(
            tabs = cardTabs,
            order = config.cardTabOrder,
            visible = config.cardTabVisible.toMutableSet(),
            onVisibilityToggle = { key, enabled ->
                scope.launch {
                    val set = if (enabled) config.cardTabVisible + key else config.cardTabVisible - key
                    prefs.updateConfig { it[LauncherPreferences.CARD_TAB_VISIBLE] = set }
                }
            },
            onOrderChange = { order ->
                scope.launch { prefs.updateConfig { it[LauncherPreferences.CARD_TAB_ORDER] = order.joinToString("::") } }
            }
        )
    }
}

@Composable
fun ExpansionTabsSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    SettingsCategoryBox("إظهار وإخفاء وترتيب التبويبات — نافذة التوسعة") {
        TabOrderEditor(
            tabs = cardTabs,
            order = config.expansionTabOrder,
            visible = config.expansionTabVisible.toMutableSet(),
            onVisibilityToggle = { key, enabled ->
                scope.launch {
                    val set = if (enabled) config.expansionTabVisible + key else config.expansionTabVisible - key
                    prefs.updateConfig { it[LauncherPreferences.EXPANSION_TAB_VISIBLE] = set }
                }
            },
            onOrderChange = { order ->
                scope.launch { prefs.updateConfig { it[LauncherPreferences.EXPANSION_TAB_ORDER] = order.joinToString("::") } }
            }
        )
    }
}

@Composable
fun AppBarSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    onOpenLiveEditor: () -> Unit,
    onOpenScreensaverEditor: () -> Unit
) {
    SettingsCategoryBox("شفافية الشريط والأيقونات") {
        StepAdjustRow(
            title = "شفافية خلفية شريط التطبيقات",
            valueLabel = PalestineData.toArabicDigits("${(config.dockBgOpacity * 100).toInt()}%"),
            onDecrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.DOCK_OPACITY] = (config.dockBgOpacity - 0.1f).coerceIn(0.1f, 1f) } } },
            onIncrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.DOCK_OPACITY] = (config.dockBgOpacity + 0.1f).coerceIn(0.1f, 1f) } } }
        )
        StepAdjustRow(
            title = "شفافية أيقونات التطبيقات",
            valueLabel = PalestineData.toArabicDigits("${(config.appIconOpacity * 100).toInt()}%"),
            onDecrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_ICON_OPACITY] = (config.appIconOpacity - 0.1f).coerceIn(0.1f, 1f) } } },
            onIncrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_ICON_OPACITY] = (config.appIconOpacity + 0.1f).coerceIn(0.1f, 1f) } } }
        )
    }
    SettingsCategoryBox("حجم وشكل الأيقونات") {
        Text("حجم الأيقونات:", color = Color(0xFFCBD5E1), fontSize = 13.sp)
        val sizes = listOf(0 to "صغير", 1 to "متوسط", 2 to "كبير")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(sizes) { (size, label) ->
                SettingOptionPill(label, config.appIconSize == size) {
                    scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_ICON_SIZE] = size } }
                }
            }
        }
        Text("شكل الأيقونات:", color = Color(0xFFCBD5E1), fontSize = 13.sp)
        val shapes = listOf(0 to "مستدير الحواف", 1 to "دائري", 2 to "مربع")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(shapes) { (shape, label) ->
                SettingOptionPill(label, config.appIconShape == shape) {
                    scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_ICON_SHAPE] = shape } }
                }
            }
        }
    }
    SettingsCategoryBox("الوهج والتكبير عند التركيز") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SettingOptionPill("لون ديناميكي بلون التطبيق", config.appDynamicColor) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_DYNAMIC_COLOR] = !config.appDynamicColor } }
            }
            Text(
                if (config.appDynamicColor) "الإطار والوهج بلون أيقونة التطبيق" else "الإطار والوهج بلون ثابت",
                color = Color(0xFF94A3B8),
                fontSize = 12.sp
            )
        }
        StepAdjustRow(
            title = "شدة وهج التحديد",
            valueLabel = PalestineData.toArabicDigits("${(config.appGlowIntensity * 100).toInt()}%"),
            onDecrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_GLOW_INTENSITY] = (config.appGlowIntensity - 0.1f).coerceIn(0f, 1f) } } },
            onIncrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_GLOW_INTENSITY] = (config.appGlowIntensity + 0.1f).coerceIn(0f, 1f) } } }
        )
        Text("لون وهج التحديد:", color = Color(0xFFCBD5E1), fontSize = 13.sp)
        val glowColors = listOf(
            "أزرق" to 0xFF38BDF8,
            "أحمر" to 0xFFEF4444,
            "أخضر" to 0xFF34D399,
            "برتقالي" to 0xFFF59E0B,
            "أرجواني" to 0xFFA855F7,
            "أبيض" to 0xFFFFFFFF
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(glowColors) { (label, color) ->
                SettingOptionPill(label, config.appFocusGlowColor == color.toInt()) {
                    scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_FOCUS_GLOW_COLOR] = color.toInt() } }
                }
            }
        }
        StepAdjustRow(
            title = "نسبة التكبير عند الوقوف",
            valueLabel = PalestineData.toArabicDigits("${(config.appFocusScale * 100).toInt()}%"),
            onDecrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_FOCUS_SCALE] = (config.appFocusScale - 0.05f).coerceIn(1.0f, 1.25f) } } },
            onIncrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.APP_FOCUS_SCALE] = (config.appFocusScale + 0.05f).coerceIn(1.0f, 1.25f) } } }
        )
    }
    SettingsCategoryBox("شبكة تطبيقات الجهاز") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingOptionPill("إظهار الشبكة السفلية", config.showDeviceGrid) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.SHOW_DEVICE_GRID] = !config.showDeviceGrid } }
            }
        }
    }
}

@Composable
fun AdhanSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context
) {
    SettingsCategoryBox("إعدادات الأذان") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingOptionPill("تشغيل الأذان", config.adhanEnabled) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.ADHAN_ENABLED] = !config.adhanEnabled } }
            }
            SettingOptionPill("الفجر فقط", config.adhanPlayFajrOnly) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.ADHAN_FAJR_ONLY] = !config.adhanPlayFajrOnly } }
            }
        }
        Text("المؤذن:", color = Color(0xFFCBD5E1), fontSize = 13.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AdhanManager.muadhinList) { (id, label) ->
                SettingOptionPill(label, config.adhanMuadhinId == id) {
                    scope.launch { prefs.updateConfig { it[LauncherPreferences.ADHAN_MUADHIN_ID] = id } }
                }
            }
        }
        StepAdjustRow(
            title = "مستوى صوت الأذان",
            valueLabel = PalestineData.toArabicDigits("${config.adhanVolume}%"),
            onDecrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.ADHAN_VOLUME] = (config.adhanVolume - 10).coerceIn(10, 100) } } },
            onIncrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.ADHAN_VOLUME] = (config.adhanVolume + 10).coerceIn(10, 100) } } }
        )
        Text("مدة الأذان:", color = Color(0xFFCBD5E1), fontSize = 13.sp)
        val lengthModes = listOf(0 to "كامل", 1 to "مختصر (١٥ ثانية)")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(lengthModes) { (mode, label) ->
                SettingOptionPill(label, config.adhanLengthMode == mode) {
                    scope.launch { prefs.updateConfig { it[LauncherPreferences.ADHAN_LENGTH_MODE] = mode } }
                }
            }
        }
        Text("التذكير قبل الأذان:", color = Color(0xFFCBD5E1), fontSize = 13.sp)
        val reminderMins = listOf(0 to "إيقاف", 5 to "٥ دقائق", 10 to "١٠ دقائق", 15 to "١٥ دقيقة", 20 to "٢٠ دقيقة")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(reminderMins) { (mins, label) ->
                SettingOptionPill(label, config.adhanReminderMinutes == mins) {
                    scope.launch { prefs.updateConfig { it[LauncherPreferences.ADHAN_REMINDER_MINUTES] = mins } }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SettingOptionPill("تجربة الأذان", false) {
                scope.launch {
                    val next = AdhanManager.getNextPrayer()
                    val pname = next?.name ?: "الفجر"
                    AdhanManager.playAdhan(context, pname, config.adhanMuadhinId, config.adhanLengthMode, config.adhanVolume)
                }
            }
            if (AdhanManager.isPlaying) {
                SettingOptionPill("إيقاف", false) { AdhanManager.stop() }
            }
        }
    }
}

@Composable
fun TickerElementsSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    SettingsCategoryBox("عناصر الشريط المتحرك") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SettingOptionPill("الصلاة القادمة", config.tickerShowNextPrayer) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.TICKER_SHOW_NEXT_PRAYER] = !config.tickerShowNextPrayer } }
            }
            SettingOptionPill("رمضان", config.tickerShowRamadan) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.TICKER_SHOW_RAMADAN] = !config.tickerShowRamadan } }
            }
            SettingOptionPill("أعياد الميلاد", config.tickerShowBirthday) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.TICKER_SHOW_BIRTHDAY] = !config.tickerShowBirthday } }
            }
        }
        Text("ترتيب العناصر:", color = Color(0xFFCBD5E1), fontSize = 13.sp)
        val orderLabels = mapOf(
            "prayer" to "الصلاة القادمة",
            "ramadan" to "رمضان",
            "birthday" to "أعياد الميلاد"
        )
        var order by remember { mutableStateOf(listOf("prayer", "ramadan", "birthday")) }
        LaunchedEffect(Unit) {
            order = listOf("prayer", "ramadan", "birthday")
        }
        val move = { i: Int, j: Int ->
            val n = order.toMutableList()
            val t = n[i]
            n[i] = n[j]
            n[j] = t
            order = n
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            order.forEachIndexed { i, _ ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${i + 1}. ${orderLabels[order[i]] ?: order[i]}", color = Color.White, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (i > 0) {
                            SettingOptionPill("↑", false) { move(i, i - 1) }
                        }
                        if (i < order.size - 1) {
                            SettingOptionPill("↓", false) { move(i, i + 1) }
                        }
                    }
                }
            }
        }
        SettingOptionPill("حفظ الترتيب", false) { }
    }
}

@Composable
fun BottomBarSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    SettingsCategoryBox("وضع عرض الشريط السفلي") {
        val modes = listOf(
            0 to "الفوركس وأزواج العملات (الافتراضي)",
            1 to "الأخبار",
            2 to "الأحاديث",
            3 to "الآيات",
            4 to "الأذكار",
            5 to "مخفي"
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(modes) { (mode, label) ->
                SettingOptionPill(label, config.bottomBarMode == mode) {
                    scope.launch { prefs.updateConfig { it[LauncherPreferences.BOTTOM_BAR_MODE] = mode } }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        StepAdjustRow(
            title = "حجم خط الشريط السفلي",
            valueLabel = PalestineData.toArabicDigits("${config.tickerBarFontSize} sp"),
            onDecrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.TICKER_BAR_FONT_SIZE] = (config.tickerBarFontSize - 2).coerceAtLeast(10) } } },
            onIncrease = { scope.launch { prefs.updateConfig { it[LauncherPreferences.TICKER_BAR_FONT_SIZE] = (config.tickerBarFontSize + 2).coerceAtMost(22) } } }
        )
    }
    SettingsCategoryBox("إظهار وإخفاء وتبديل الشريط") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SettingOptionPill("إظهار الشريط السفلي", config.showBottomTicker) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.SHOW_BOTTOM_TICKER] = !config.showBottomTicker } }
            }
            SettingOptionPill("إخفاء الشريط", !config.showBottomTicker) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.SHOW_BOTTOM_TICKER] = false } }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SettingOptionPill("التبديل في المكان مع الشريط العلوي", config.swapTopBottomBars) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.SWAP_TOP_BOTTOM_BARS] = !config.swapTopBottomBars } }
            }
            Text(
                text = if (config.swapTopBottomBars) "الشريط السفلي في الأعلى والشريط العلوي في الأسفل" else "الشريط العلوي في الأعلى والسفلي في الأسفل",
                color = softAccentText,
                fontSize = 13.sp
            )
        }
    }

    // تخصيص أعمدة شريط المعلومات: إظهار/إخفاء، محتوى، وإعادة ترتيب
    SettingsCategoryBox("تخصيص أعمدة شريط المعلومات (إظهار/إخفاء وترتيب)") {
        val elementLabels = mapOf(
            "prayer" to "الصلاة القادمة",
            "religious" to "المناسبات الدينية الهجرية",
            "national" to "المناسبات الوطنية (الدولة المختارة)",
            "global" to "المناسبات العالمية",
            "birthday" to "أعياد الميلاد",
            "tasks" to "المهام والتذكيرات"
        )
        val isVisible: (String) -> Boolean = { key ->
            when (key) {
                "prayer" -> config.bottomBarShowNextPrayer
                "religious" -> config.bottomBarShowReligiousEvents
                "national" -> config.bottomBarShowNationalEvents
                "global" -> config.bottomBarShowGlobalEvents
                "birthday" -> config.bottomBarShowBirthdayCounter
                "tasks" -> config.bottomBarShowTasks
                else -> true
            }
        }
        val toggleVisibility: (String) -> Unit = { key ->
            val target = !isVisible(key)
            scope.launch {
                prefs.updateConfig { p ->
                    when (key) {
                        "prayer" -> p[LauncherPreferences.BOTTOM_BAR_SHOW_NEXT_PRAYER] = target
                        "religious" -> p[LauncherPreferences.BOTTOM_BAR_SHOW_RELIGIOUS_EVENTS] = target
                        "national" -> p[LauncherPreferences.BOTTOM_BAR_SHOW_NATIONAL_EVENTS] = target
                        "global" -> p[LauncherPreferences.BOTTOM_BAR_SHOW_GLOBAL_EVENTS] = target
                        "birthday" -> p[LauncherPreferences.BOTTOM_BAR_SHOW_BIRTHDAY_COUNTER] = target
                        "tasks" -> p[LauncherPreferences.BOTTOM_BAR_SHOW_TASKS] = target
                    }
                }
            }
        }
        val order = config.bottomBarElementOrder
        order.forEachIndexed { i, key ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingOptionPill(if (isVisible(key)) "إخفاء" else "إظهار", !isVisible(key)) {
                        toggleVisibility(key)
                    }
                    Text("${i + 1}. ${elementLabels[key] ?: key}", color = Color.White, fontSize = 14.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (i > 0) {
                        SettingOptionPill("↑", false) {
                            scope.launch {
                                prefs.updateConfig { p ->
                                    val n = order.toMutableList()
                                    val t = n[i]; n[i] = n[i - 1]; n[i - 1] = t
                                    p[LauncherPreferences.BOTTOM_BAR_ELEMENT_ORDER] = n.joinToString("::")
                                }
                            }
                        }
                    }
                    if (i < order.size - 1) {
                        SettingOptionPill("↓", false) {
                            scope.launch {
                                prefs.updateConfig { p ->
                                    val n = order.toMutableList()
                                    val t = n[i]; n[i] = n[i + 1]; n[i + 1] = t
                                    p[LauncherPreferences.BOTTOM_BAR_ELEMENT_ORDER] = n.joinToString("::")
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(
            "يمكنك إظهار/إخفاء أي عمود وإعادة ترتيبه؛ الأعمدة المخفية تُعتبر فارغة ولا تُعرض.",
            color = Color(0xFF94A3B8),
            fontSize = 12.sp
        )
    }

    // Custom Events Management
    SettingsCategoryBox("المناسبات المخصصة (التاريخ الهجري)") {
        var eventName by remember { mutableStateOf("") }
        var eventMonth by remember { mutableStateOf("") }
        var eventDay by remember { mutableStateOf("") }
        var editingEventId by remember { mutableStateOf<String?>(null) }
        val hijriMonths = listOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")
        val eventMonthName = eventMonth.toIntOrNull()?.let { hijriMonths.getOrElse(it - 1) { "" } } ?: ""

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            var eventNameFocused by remember { mutableStateOf(false) }
            var eventNameEditing by remember { mutableStateOf(false) }
            val eventNameFocusRequester = remember { FocusRequester() }
            Box(
                modifier = Modifier
                    .weight(1.5f)
                    .focusable()
                    .onFocusChanged { eventNameFocused = it.isFocused }
            ) {
                OutlinedTextField(
                    value = eventName,
                    onValueChange = { eventName = it },
                    placeholder = { Text("اسم المناسبة", color = Color.Gray) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(eventNameFocusRequester)
                        .onFocusChanged { eventNameFocused = it.isFocused }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                    Key.DirectionCenter, Key.Enter -> { if (eventNameFocused && !eventNameEditing) { eventNameEditing = true; true } else false }
                                    Key.Back -> { if (eventNameEditing) { eventNameEditing = false; true } else false }
                                    else -> false
                                }
                            } else false
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = if (eventNameEditing) ImeAction.Next else ImeAction.None, keyboardType = KeyboardType.Text),
                    visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) },
                    enabled = eventNameEditing,
                    readOnly = !eventNameEditing
                )
            }
            var eventMonthFocused by remember { mutableStateOf(false) }
            var eventMonthEditing by remember { mutableStateOf(false) }
            val eventMonthFocusRequester = remember { FocusRequester() }
            Box(
                modifier = Modifier
                    .width(80.dp)
                    .focusable()
                    .onFocusChanged { eventMonthFocused = it.isFocused }
            ) {
                OutlinedTextField(
                    value = eventMonth,
                    onValueChange = { eventMonth = it.filter { it.isDigit() } },
                    placeholder = { Text("الشهر (1-12)", color = Color.Gray) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(eventMonthFocusRequester)
                        .onFocusChanged { eventMonthFocused = it.isFocused }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                    Key.DirectionCenter, Key.Enter -> { if (eventMonthFocused && !eventMonthEditing) { eventMonthEditing = true; true } else false }
                                    Key.Back -> { if (eventMonthEditing) { eventMonthEditing = false; true } else false }
                                    else -> false
                                }
                            } else false
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = if (eventMonthEditing) ImeAction.Next else ImeAction.None, keyboardType = KeyboardType.Number),
                    visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) },
                    enabled = eventMonthEditing,
                    readOnly = !eventMonthEditing
                )
            }
            var eventDayFocused by remember { mutableStateOf(false) }
            var eventDayEditing by remember { mutableStateOf(false) }
            val eventDayFocusRequester = remember { FocusRequester() }
            Box(
                modifier = Modifier
                    .width(80.dp)
                    .focusable()
                    .onFocusChanged { eventDayFocused = it.isFocused }
            ) {
                OutlinedTextField(
                    value = eventDay,
                    onValueChange = { eventDay = it.filter { it.isDigit() } },
                    placeholder = { Text("اليوم (1-30)", color = Color.Gray) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(eventDayFocusRequester)
                        .onFocusChanged { eventDayFocused = it.isFocused }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                    Key.DirectionCenter, Key.Enter -> { if (eventDayFocused && !eventDayEditing) { eventDayEditing = true; true } else false }
                                    Key.Back -> { if (eventDayEditing) { eventDayEditing = false; true } else false }
                                    else -> false
                                }
                            } else false
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = if (eventDayEditing) ImeAction.Done else ImeAction.None, keyboardType = KeyboardType.Number),
                    visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) },
                    enabled = eventDayEditing,
                    readOnly = !eventDayEditing
                )
            }
            if (editingEventId != null) {
                SettingOptionPill("تعديل", true) {
                    val month = eventMonth.toIntOrNull()
                    val day = eventDay.toIntOrNull()
                    if (eventName.isNotBlank() && month != null && day != null && month in 1..12 && day in 1..30) {
                        val updated = config.customEvents.map { if (it.id == editingEventId) it.copy(name = eventName.trim(), hijriMonth = month, hijriDay = day) else it }
                        scope.launch { prefs.saveCustomEvents(updated) }
                        eventName = ""; eventMonth = ""; eventDay = ""; editingEventId = null
                    }
                }
                SettingOptionPill("إلغاء", false) { eventName = ""; eventMonth = ""; eventDay = ""; editingEventId = null }
            } else {
                SettingOptionPill("إضافة", false) {
                    val month = eventMonth.toIntOrNull()
                    val day = eventDay.toIntOrNull()
                    if (eventName.isNotBlank() && month != null && day != null && month in 1..12 && day in 1..30) {
                        val newEvent = CustomEvent(UUID.randomUUID().toString(), eventName.trim(), month, day, true)
                        scope.launch { prefs.saveCustomEvents(config.customEvents + newEvent) }
                        eventName = ""; eventMonth = ""; eventDay = ""
                    }
                }
            }
        }
        if (eventMonthName.isNotBlank()) {
            Text("الشهر المحدد: $eventMonthName", color = softAccentText, fontSize = 12.sp)
        }

        if (config.customEvents.isNotEmpty()) {
            Text("قائمة المناسبات المضافة:", color = Color(0xFFCBD5E1), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                config.customEvents.forEachIndexed { idx, event ->
                    val monthName = hijriMonths.getOrElse(event.hijriMonth - 1) { "" }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${idx + 1}. ${event.name}  (${event.hijriDay} $monthName)", color = Color.White, fontSize = 14.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (idx > 0) {
                                SettingOptionPill("▲", false) {
                                    val n = config.customEvents.toMutableList()
                                    val t = n.removeAt(idx)
                                    n.add(idx - 1, t)
                                    scope.launch { prefs.saveCustomEvents(n) }
                                }
                            }
                            if (idx < config.customEvents.size - 1) {
                                SettingOptionPill("▼", false) {
                                    val n = config.customEvents.toMutableList()
                                    val t = n.removeAt(idx)
                                    n.add(idx + 1, t)
                                    scope.launch { prefs.saveCustomEvents(n) }
                                }
                            }
                            SettingOptionPill("✎", false) {
                                eventName = event.name
                                eventMonth = event.hijriMonth.toString()
                                eventDay = event.hijriDay.toString()
                                editingEventId = event.id
                            }
                            SettingOptionPill("🗑", false) {
                                val n = config.customEvents.filter { it.id != event.id }
                                scope.launch { prefs.saveCustomEvents(n) }
                            }
                        }
                    }
                }
            }
        } else {
            Text("لا توجد مناسبات مخصصة مضافة", color = Color(0xFF94A3B8), fontSize = 13.sp)
        }
    }

    // Birthdays Management
    SettingsCategoryBox("أعياد الميلاد (التاريخ الميلادي)") {
        var birthName by remember { mutableStateOf("") }
        var birthMonth by remember { mutableStateOf("") }
        var birthDay by remember { mutableStateOf("") }
        var editingBirthId by remember { mutableStateOf<String?>(null) }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            var birthNameFocused by remember { mutableStateOf(false) }
            var birthNameEditing by remember { mutableStateOf(false) }
            val birthNameFocusRequester = remember { FocusRequester() }
            Box(
                modifier = Modifier
                    .weight(1.5f)
                    .focusable()
                    .onFocusChanged { birthNameFocused = it.isFocused }
            ) {
                OutlinedTextField(
                    value = birthName,
                    onValueChange = { birthName = it },
                    placeholder = { Text("الاسم", color = Color.Gray) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(birthNameFocusRequester)
                        .onFocusChanged { birthNameFocused = it.isFocused }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                    Key.DirectionCenter, Key.Enter -> { if (birthNameFocused && !birthNameEditing) { birthNameEditing = true; true } else false }
                                    Key.Back -> { if (birthNameEditing) { birthNameEditing = false; true } else false }
                                    else -> false
                                }
                            } else false
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = if (birthNameEditing) ImeAction.Next else ImeAction.None, keyboardType = KeyboardType.Text),
                    visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) },
                    enabled = birthNameEditing,
                    readOnly = !birthNameEditing
                )
            }
            var birthMonthFocused by remember { mutableStateOf(false) }
            var birthMonthEditing by remember { mutableStateOf(false) }
            val birthMonthFocusRequester = remember { FocusRequester() }
            Box(
                modifier = Modifier
                    .width(80.dp)
                    .focusable()
                    .onFocusChanged { birthMonthFocused = it.isFocused }
            ) {
                OutlinedTextField(
                    value = birthMonth,
                    onValueChange = { birthMonth = it.filter { it.isDigit() } },
                    placeholder = { Text("الشهر (1-12)", color = Color.Gray) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(birthMonthFocusRequester)
                        .onFocusChanged { birthMonthFocused = it.isFocused }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                    Key.DirectionCenter, Key.Enter -> { if (birthMonthFocused && !birthMonthEditing) { birthMonthEditing = true; true } else false }
                                    Key.Back -> { if (birthMonthEditing) { birthMonthEditing = false; true } else false }
                                    else -> false
                                }
                            } else false
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = if (birthMonthEditing) ImeAction.Next else ImeAction.None, keyboardType = KeyboardType.Number),
                    visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) },
                    enabled = birthMonthEditing,
                    readOnly = !birthMonthEditing
                )
            }
            var birthDayFocused by remember { mutableStateOf(false) }
            var birthDayEditing by remember { mutableStateOf(false) }
            val birthDayFocusRequester = remember { FocusRequester() }
            Box(
                modifier = Modifier
                    .width(80.dp)
                    .focusable()
                    .onFocusChanged { birthDayFocused = it.isFocused }
            ) {
                OutlinedTextField(
                    value = birthDay,
                    onValueChange = { birthDay = it.filter { it.isDigit() } },
                    placeholder = { Text("اليوم (1-31)", color = Color.Gray) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(birthDayFocusRequester)
                        .onFocusChanged { birthDayFocused = it.isFocused }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                    Key.DirectionCenter, Key.Enter -> { if (birthDayFocused && !birthDayEditing) { birthDayEditing = true; true } else false }
                                Key.Back -> { if (birthDayEditing) { birthDayEditing = false; true } else false }
                                else -> false
                            }
                        } else false
                    },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = if (birthDayEditing) ImeAction.Done else ImeAction.None, keyboardType = KeyboardType.Number),
                visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) },
                enabled = birthDayEditing,
                readOnly = !birthDayEditing
            )
            if (editingBirthId != null) {
                SettingOptionPill("تعديل", true) {
                    val month = birthMonth.toIntOrNull()
                    val day = birthDay.toIntOrNull()
                    if (birthName.isNotBlank() && month != null && day != null && month in 1..12 && day in 1..31) {
                        val updated = config.birthdays.map { if (it.id == editingBirthId) it.copy(name = birthName.trim(), month = month, day = day) else it }
                        scope.launch { prefs.saveBirthdays(updated) }
                        birthName = ""; birthMonth = ""; birthDay = ""; editingBirthId = null
                    }
                }
                SettingOptionPill("إلغاء", false) { birthName = ""; birthMonth = ""; birthDay = ""; editingBirthId = null }
            } else {
                SettingOptionPill("إضافة", false) {
                    val month = birthMonth.toIntOrNull()
                    val day = birthDay.toIntOrNull()
                    if (birthName.isNotBlank() && month != null && day != null && month in 1..12 && day in 1..31) {
                        val newBirth = Birthday(UUID.randomUUID().toString(), birthName.trim(), month, day)
                        scope.launch { prefs.saveBirthdays(config.birthdays + newBirth) }
                        birthName = ""; birthMonth = ""; birthDay = ""
                    }
                }
            }
        }

        if (config.birthdays.isNotEmpty()) {
            Text("قائمة أعياد الميلاد:", color = Color(0xFFCBD5E1), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                config.birthdays.forEachIndexed { idx, b ->
                    val daysLeft = calculateDaysUntilDate(b.month, b.day)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${idx + 1}. ${b.name}  (${b.day}/${b.month})  -  متبقي ${PalestineData.toArabicDigits("$daysLeft")} يوم", color = Color.White, fontSize = 14.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (idx > 0) {
                                SettingOptionPill("▲", false) {
                                    val n = config.birthdays.toMutableList()
                                    val t = n.removeAt(idx)
                                    n.add(idx - 1, t)
                                    scope.launch { prefs.saveBirthdays(n) }
                                }
                            }
                            if (idx < config.birthdays.size - 1) {
                                SettingOptionPill("▼", false) {
                                    val n = config.birthdays.toMutableList()
                                    val t = n.removeAt(idx)
                                    n.add(idx + 1, t)
                                    scope.launch { prefs.saveBirthdays(n) }
                                }
                            }
                            SettingOptionPill("✎", false) {
                                birthName = b.name
                                birthMonth = b.month.toString()
                                birthDay = b.day.toString()
                                editingBirthId = b.id
                            }
                            SettingOptionPill("🗑", false) {
                                val n = config.birthdays.filter { it.id != b.id }
                                scope.launch { prefs.saveBirthdays(n) }
                            }
                        }
                    }
                }
            }
        } else {
            Text("لا توجد أعياد ميلاد مضافة", color = Color(0xFF94A3B8), fontSize = 13.sp)
        }
        }
    }
}

@Composable
fun NewsSourcesSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val countries = listOf(
        "PS" to "فلسطين", "SA" to "السعودية", "JO" to "الأردن", "EG" to "مصر",
        "AE" to "الإمارات", "KW" to "الكويت", "QA" to "قطر", "BH" to "البحرين",
        "OM" to "عُمان", "IQ" to "العراق", "LB" to "لبنان", "SY" to "سوريا",
        "YE" to "اليمن", "SD" to "السودان", "LY" to "ليبيا", "TN" to "تونس",
        "DZ" to "الجزائر", "MA" to "المغرب"
    )
    val categories = listOf(
        "country" to "أخبار الدولة",
        "tech" to "التقنية والذكاء الاصطناعي",
        "world" to "أخبار العالم"
    )
    var newSourceUrl by remember { mutableStateOf("") }

    SettingsCategoryBox("اختيار دولة مصدر الأخبار") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(countries) { (code, label) ->
                SettingOptionPill(label, config.countryCode == code) {
                    scope.launch {
                        prefs.updateConfig { it[LauncherPreferences.COUNTRY_CODE] = code }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("الدولة المختارة: ${countries.firstOrNull { it.first == config.countryCode }?.second ?: config.countryCode}", color = Color(0xFF94A3B8), fontSize = 12.sp)
    }

    SettingsCategoryBox("فئة الأخبار") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { (key, label) ->
                SettingOptionPill(label, config.newsCategory == key) {
                    scope.launch {
                        prefs.updateConfig { it[LauncherPreferences.NEWS_CATEGORY] = key }
                    }
                }
            }
        }
    }

    // تبديل المصادر لكل فئة
    categories.forEach { (catKey, catLabel) ->
        val sources = LiveRepository.newsSourcesFor(config.countryCode, catKey)
        val enabled = config.newsEnabledSources[catKey] ?: sources.map { it.id }.toSet()
        SettingsCategoryBox("مصادر $catLabel") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sources) { src ->
                    SettingOptionPill(src.name, enabled.contains(src.id)) {
                        scope.launch {
                            prefs.updateConfig { p ->
                                val current = config.newsEnabledSources[catKey] ?: sources.map { it.id }.toSet()
                                val next = if (current.contains(src.id)) current - src.id else current + src.id
                                val map = config.newsEnabledSources.toMutableMap().apply { this[catKey] = next }
                                p[LauncherPreferences.NEWS_ENABLED_SOURCES] = encodeNewsEnabled(map)
                            }
                        }
                    }
                }
            }
        }
    }

    // إضافة مصدر RSS مخصص
    SettingsCategoryBox("أضف مصدراً (رابط RSS مخصص)") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newSourceUrl,
                onValueChange = { newSourceUrl = it },
                placeholder = { Text("https://example.com/feed", color = Color.Gray) },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Button(
                onClick = {
                    val url = newSourceUrl.trim()
                    if (url.startsWith("http")) {
                        scope.launch {
                            prefs.updateConfig { p ->
                                val list = customNewsFromRaw(p[LauncherPreferences.CUSTOM_NEWS_SOURCES]).toMutableList()
                                list += url
                                p[LauncherPreferences.CUSTOM_NEWS_SOURCES] = list.joinToString("||")
                            }
                        }
                        newSourceUrl = ""
                    }
                }
            ) {
                Text("أضف")
            }
        }
        if (config.customNewsSources.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            config.customNewsSources.forEachIndexed { index, url ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(url, color = Color(0xFFCBD5E1), fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        scope.launch {
                            prefs.updateConfig { p ->
                                val list = customNewsFromRaw(p[LauncherPreferences.CUSTOM_NEWS_SOURCES]).toMutableList()
                                if (index in list.indices) list.removeAt(index)
                                p[LauncherPreferences.CUSTOM_NEWS_SOURCES] = list.joinToString("||")
                            }
                        }
                    }) { Text("حذف", color = Color(0xFFF87171)) }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text("يتطلب تحديث البطاقة أو إعادة فتح اللانشر لتطبيق التغيير", color = Color(0xFF94A3B8), fontSize = 12.sp)
    }
}

// قراءة المجموعة الحالية لفئة معينة (مع تفعيل الكل عند غيابها)
private fun encodeNewsEnabled(map: Map<String, Set<String>>): String =
    map.entries.filter { it.value.isNotEmpty() }
        .joinToString(";") { "${it.key}:${it.value.joinToString(",")}" }

@Composable
fun FavoriteTeamSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    SettingsCategoryBox("اختيار الفريق المفضل للمباريات") {
        val teams = listOf(
            "Arsenal" to "أرسنال",
            "Liverpool" to "ليفربول",
            "Manchester City" to "مانشستر سيتي",
            "Manchester United" to "مانشستر يونايتد",
            "Chelsea" to "تشيلسي",
            "Tottenham" to "توتنهام",
            "Real Madrid" to "ريال مدريد",
            "Barcelona" to "برشلونة",
            "Bayern Munich" to "بايرن ميونخ",
            "Paris Saint-Germain" to "باريس سان جيرمان",
            "Juventus" to "يوفنتوس",
            "Inter Milan" to "إنتر ميلان",
            "AC Milan" to "ميلان",
            "Borussia Dortmund" to "بوروسيا دورتموند",
            "Atletico Madrid" to "أتلتيكو مدريد"
        )
        var searchQuery by remember { mutableStateOf("") }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var searchFocused by remember { mutableStateOf(false) }
            var searchEditing by remember { mutableStateOf(false) }
            val searchFocusRequester = remember { FocusRequester() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusable()
                    .onFocusChanged { searchFocused = it.isFocused }
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث عن فريق...", color = Color.Gray) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(searchFocusRequester)
                        .onFocusChanged { searchFocused = it.isFocused }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown) {
                                when (event.key) {
                                    Key.DirectionCenter, Key.Enter -> { if (searchFocused && !searchEditing) { searchEditing = true; true } else false }
                                    Key.Back -> { if (searchEditing) { searchEditing = false; true } else false }
                                    else -> false
                                }
                            } else false
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = if (searchEditing) ImeAction.Search else ImeAction.None, keyboardType = KeyboardType.Text),
                    visualTransformation = VisualTransformation { TransformedText(it, OffsetMapping.Identity) },
                    enabled = searchEditing,
                    readOnly = !searchEditing
                )
            }
            teams.filter { it.second.contains(searchQuery, ignoreCase = true) || it.first.contains(searchQuery, ignoreCase = true) }.forEach { (id, label) ->
                SettingOptionPill(label, config.favoriteTeam == id) {
                    scope.launch {
                        prefs.updateConfig { it[LauncherPreferences.FAVORITE_TEAM] = id }
                    }
                }
            }
        }
    }
}

@Composable
fun ForexPairsSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope
) {
    SettingsCategoryBox("إدارة أزواج العملات والأسواق (إضافة/إزالة من الشريط)") {
        val categories = linkedMapOf(
            "أزواج الشيكل (ILS) — الافتراضية" to listOf(
                "USD/ILS", "JOD/ILS", "EUR/ILS", "GBP/ILS", "SAR/ILS", "AED/ILS", "EGP/ILS", "KWD/ILS", "TRY/ILS"
            ),
            "العملات العالمية" to listOf(
                "EUR/USD", "GBP/USD", "USD/JPY", "USD/CHF", "AUD/USD", "USD/CAD", "NZD/USD",
                "USD/SAR", "USD/AED", "USD/JOD", "USD/QAR", "USD/BHD", "USD/OMR"
            ),
            "المعادن والطاقة" to listOf("GOLD", "SILVER", "BRENT"),
            "المؤشرات" to listOf("SPX", "NASDAQ", "DJI", "TASI"),
            "العملات الرقمية" to listOf("BTC", "ETH", "XRP", "SOL")
        )
        val allPairs = categories.values.flatten()
        val selected: (String) -> Boolean = { key ->
            config.forexPairs.isEmpty() || config.forexPairs.contains(key)
        }

        categories.forEach { (category, pairs) ->
            Text(category, color = Color(0xFFCBD5E1), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(pairs) { pair ->
                    SettingOptionPill(tickerArabicName(pair), selected(pair)) {
                        scope.launch {
                            val current = if (config.forexPairs.isEmpty()) allPairs.toSet() else config.forexPairs
                            val next = if (current.contains(pair)) current - pair else current + pair
                            prefs.updateConfig { it[LauncherPreferences.FOREX_PAIRS] = next }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SettingOptionPill("تحديد الكل", config.forexPairs.isEmpty()) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.FOREX_PAIRS] = emptySet() } }
            }
        }
        Text("ملاحظة: تُحفظ اختياراتك وتُطبّق على الشريط المتحرك ونافذة الأسواق", color = Color(0xFF94A3B8), fontSize = 12.sp)
    }
}

@Composable
fun QuranRadiosSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context
) {
    SettingsCategoryBox("إذاعات القرآن الكريم المباشرة") {
        var radios by remember { mutableStateOf<List<QuranRadio>>(emptyList()) }
        var loading by remember { mutableStateOf(true) }
        var selectedRadioUrl by remember { mutableStateOf(config.quranStreamUrl) }

        LaunchedEffect(Unit) {
            loading = true
            scope.launch {
                val list = LiveRepository.fetchQuranRadios(context)
                radios = list
                loading = false
            }
        }

        if (loading) {
            Text("جاري تحميل الإذاعات...", color = Color(0xFF38BDF8), fontSize = 14.sp)
        } else if (radios.isEmpty()) {
            Text("لا توجد إذاعات متاحة", color = Color(0xFF94A3B8), fontSize = 14.sp)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                radios.forEach { radio ->
                    SettingOptionPill(radio.name, config.quranStreamUrl == radio.url) {
                        scope.launch {
                            selectedRadioUrl = radio.url
                            prefs.updateConfig { it[LauncherPreferences.QURAN_URL] = radio.url }
                        }
                    }
                }
            }
        }
    }
}


@Composable
fun DeviceStatusSection(
    config: LauncherConfig,
    prefs: LauncherPreferences,
    scope: kotlinx.coroutines.CoroutineScope,
    context: Context
) {
    SettingsCategoryBox("حالة الجهاز") {
        var avail by remember { mutableStateOf(0L) }
        var total by remember { mutableStateOf(0L) }
        var gb by remember { mutableStateOf(0L) }
        LaunchedEffect(Unit) {
            try {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val mi = ActivityManager.MemoryInfo()
                am.getMemoryInfo(mi)
                avail = mi.availMem / (1024 * 1024)
                total = mi.totalMem / (1024 * 1024)
            } catch (e: Exception) {}
            try {
                val stat = StatFs(Environment.getDataDirectory().path)
                gb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024 * 1024 * 1024)
            } catch (e: Exception) {}
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("حالة جهاز TV Box:", color = softAccentText)
            Text(PalestineData.toArabicDigits("الذاكرة المتاحة: $avail MB / $total MB"), color = Color.White)
            Text(PalestineData.toArabicDigits("المساحة المتبقية: $gb GB"), color = Color.White)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text("البطاقة المخصصة الشاملة", color = Color(0xFFCBD5E1), fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SettingOptionPill("تفعيل البطاقة الشاملة لجميع التبويبات", config.customCardAllTabs) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.CUSTOM_CARD_ALL_TABS] = !config.customCardAllTabs } }
            }
            SettingOptionPill("إيقاف", !config.customCardAllTabs) {
                scope.launch { prefs.updateConfig { it[LauncherPreferences.CUSTOM_CARD_ALL_TABS] = false } }
            }
        }
        Text("عند التفعيل، يعرض التبويب الأخير (الكل) جميع المحتويات في بطاقة واحدة قابلة للتمرير.", color = Color(0xFF94A3B8), fontSize = 12.sp)
    }
}

@Composable
private fun LicenseRow(license: String, detail: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = settingsCardBg,
        border = BorderStroke(1.dp, settingsGlassBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(license, color = focusBorderGold, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = AppFontCache.thmanyah)
            Spacer(Modifier.height(4.dp))
            Text(detail, color = Color(0xFFE2E8F0), fontSize = 13.sp, fontFamily = AppFontCache.notoNaskh)
        }
    }
}

@Composable
fun AboutLicensesSection() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsCategoryBox("حول التطبيق") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "هذا التطبيق قائم بذاته ولا يتبع أي جهة رسمية.",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontFamily = AppFontCache.notoNaskh
                )
                Text(
                    "يجمع بين تصميم زجاجي موحّد وإضافات خاصة بنا (المهام والتذكيرات والعدّ التنازلي للعائلة ورمضان).",
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp,
                    fontFamily = AppFontCache.notoNaskh
                )
            }
        }
        SettingsCategoryBox("إشعارات الرخص المفتوحة") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LicenseRow("CC BY 3.0", "نص القرآن الكريم من مجمع الملك فهد ومشروع تنزيل للقرآن الكريم.")
                LicenseRow("MIT License", "قاعدة بيانات الأذكار.")
                LicenseRow("الخطوط العربية المفتوحة", "خطوط (Thmanyah و NotoNaskh و AmiriQuran).")
            }
        }
    }
}