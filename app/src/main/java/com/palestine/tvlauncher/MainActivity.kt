package com.palestine.tvlauncher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.LocalImageLoader
import com.palestine.tvlauncher.ui.AppFontCache
import com.palestine.tvlauncher.ui.LauncherScreen
import com.palestine.tvlauncher.ui.buildAppTypography
import okhttp3.OkHttpClient
import kotlin.system.exitProcess

// ترويسة User-Agent قياسية تُضاف إلى كل طلبات الصور (Coil/OkHttp) لأن خوادم ويكيميديا ترفض الطلبات بدونها
internal const val WALLPAPER_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 11; Android TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36 PalestineTVLauncher/1.0"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            getSharedPreferences("crash_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("last_crash_log", throwable.stackTraceToString().take(1500))
                .commit()
            val intent = Intent(this@MainActivity, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            startActivity(intent)
            exitProcess(0)
        }

        // محمّل صور مخصّص يضيف ترويسة User-Agent قياسية إلى كل طلبات Coil
        // (خوادم ويكيميديا ترفض الطلبات التي تفتقر إليها، ما كان يوقف صور ويكيميديا والصور المرفقة)
        val wallpaperImageLoader = ImageLoader.Builder(this)
            .okHttpClient(
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val request = chain.request().newBuilder()
                            .header("User-Agent", WALLPAPER_USER_AGENT)
                            .build()
                        chain.proceed(request)
                    }
                    .build()
            )
            .build()

        setContent {
            CompositionLocalProvider(LocalImageLoader provides wallpaperImageLoader) {
                MaterialTheme(typography = buildAppTypography()) {
                    // تأجيل قراءة سجل الأعطال وتهيئة الخطوط لما بعد رسم الإطار الأول (windowBackground يتولّى الألوان)
                    var crash by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(Unit) {
                        withFrameNanos { }
                        crash = getSharedPreferences("crash_prefs", Context.MODE_PRIVATE)
                            .getString("last_crash_log", null)
                        AppFontCache.init(this@MainActivity)
                    }
                    val crashText = crash
                    if (crashText != null) {
                        CrashScreen(crashText)
                    } else {
                        LauncherScreen()
                    }
                }
            }
        }
    }
}

@Composable
private fun CrashScreen(crashLog: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111827))
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = crashLog,
            color = Color.White,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(bottom = 24.dp)
        )
        Button(onClick = {
            context.getSharedPreferences("crash_prefs", Context.MODE_PRIVATE)
                .edit()
                .remove("last_crash_log")
                .apply()
            (context as? Activity)?.recreate()
        }) {
            Text("مسح الخطأ والمحاولة مجدداً")
        }
    }
}
