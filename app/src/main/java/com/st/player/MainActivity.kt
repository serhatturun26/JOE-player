package com.st.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.st.player.data.PrefsStorage
import com.st.player.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = PrefsStorage(this)
        val savedCreds = prefs.loadCredentials()

        setContent {
            MainScreen(
                prefs = prefs,
                initialCredentials = savedCreds
            )
        }
    }
}
