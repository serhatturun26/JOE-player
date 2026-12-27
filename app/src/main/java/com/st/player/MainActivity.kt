package com.st.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import com.st.player.data.PrefsStorage
import com.st.player.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val prefs = remember { PrefsStorage(applicationContext) }
            val initialCredentials = remember { prefs.loadCredentials() }
            MainScreen(
                prefs = prefs,
                initialCredentials = initialCredentials
            )
        }
    }
}
