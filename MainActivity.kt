package com.st.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.st.player.model.XtreamCredentials
import com.st.player.network.XtreamApi
import com.st.player.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Test için kendi Xtream bilgilerini buraya gir
        val creds = XtreamCredentials(
            serverUrl = "http://sunucu-adresi.com:8080",
            username = "kullanici_adi",
            password = "sifre"
        )
        val api = XtreamApi(creds)

        setContent {
            MainScreen(api = api)
        }
    }
}
