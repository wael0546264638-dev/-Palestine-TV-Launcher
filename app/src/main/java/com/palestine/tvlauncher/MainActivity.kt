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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.palestine.tvlauncher.ui.AppFontCache
import com.palestine.tvlauncher.ui.LauncherScreen
import com.palestine.tvlauncher.ui.buildAppTypography
import kotlin.system.exitProcess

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

        val crashLog = getSharedPreferences("crash_prefs", Context.MODE_PRIVATE)
            .getString("last_crash_log", null)

        // تهيئة ذاكرة الخطوط مرة واحدة عند بدء التشغيل (تجنّب التقطيع أثناء إعادة الرسم)
        AppFontCache.init(this)

        setContent {
            MaterialTheme(typography = buildAppTypography()) {
                if (crashLog != null) {
                    CrashScreen(crashLog)
                } else {
                    LauncherScreen()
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
