package com.example.tvxtream

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val account = XtreamAccount(
            serverUrl = "http://sunucu-adresin.com:8080",
            username = "kullanici_adi",
            password = "sifre"
        )

        setContent {
            var channels by remember { mutableStateOf<List<LiveStream>?>(null) }

            LaunchedEffect(Unit) {
                channels = XtreamApiClient.getLiveStreams(account)
            }

            if (channels == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                XtreamPlayerScreen(account = account, channels = channels.orEmpty())
            }
        }
    }
}
