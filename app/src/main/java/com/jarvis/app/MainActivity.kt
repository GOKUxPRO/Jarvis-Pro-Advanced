package com.jarvis.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.jarvis.app.data.Prefs
import com.jarvis.app.service.JarvisService
import com.jarvis.app.ui.JarvisApp
import com.jarvis.app.ui.JarvisTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs.get(this)
        if (prefs.listen && com.jarvis.app.util.Perms.mic(this)) runCatching { JarvisService.start(this) }
        setContent { JarvisTheme { JarvisApp() } }
    }
}
