package com.st.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.st.player.model.LiveCategory
import com.st.player.model.LiveStream
import com.st.player.network.XtreamApi
import kotlinx.coroutines.launch

@Composable
fun MainScreen(api: XtreamApi) {
    val scope = rememberCoroutineScope()

    var categories by remember { mutableStateOf<List<LiveCategory>>(emptyList()) }
    var streams by remember { mutableStateOf<List<LiveStream>>(emptyList()) }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var selectedStream by remember { mutableStateOf<LiveStream?>(null) }
    var isFullScreen by remember { mutableStateOf(false) }

    val categoryListState = rememberLazyListState()
    val streamListState = rememberLazyListState()

    LaunchedEffect(Unit) {
        try {
            categories = api.getLiveCategories()
            if (categories.isNotEmpty()) {
                val firstId = categories.first().categoryId
                selectedCategoryId = firstId
                streams = api.getLiveStreams(firstId)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    val currentStreamUrl = selectedStream?.let { api.buildLiveStreamUrl(it.streamId) } ?: ""

    if (isFullScreen && selectedStream != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable { isFullScreen = false }
        ) {
            VideoPlayer(streamUrl = currentStreamUrl)
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0F1A)) // Hiremco koyu arka plan
        ) {
            // Üst Bar: ST Player Başlığı
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(Color(0xFF101828))
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ST PLAYER",
                    color = Color(0xFF00E5FF),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = selectedStream?.name ?: "Canlı Yayın Seçin",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 16.sp
                )
            }

            // Ana 3 Sütunlu Alan
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Sütun: Kategoriler
                LazyColumn(
                    state = categoryListState,
                    modifier = Modifier
                        .weight(0.24f)
                        .fillMaxHeight()
                        .background(Color(0xFF121B2B), RoundedCornerShape(8.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(categories, key = { it.categoryId }) { cat ->
                        var isFocused by remember { mutableStateOf(false) }
                        val isSelected = cat.categoryId == selectedCategoryId

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isFocused = it.isFocused }
                                .border(
                                    width = if (isFocused) 2.dp else 0.dp,
                                    color = if (isFocused) Color(0xFF00E5FF) else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .background(
                                    color = when {
                                        isFocused -> Color(0xFF1E3A5F)
                                        isSelected -> Color(0xFF1A2942)
                                        else -> Color.Transparent
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    selectedCategoryId = cat.categoryId
                                    scope.launch {
                                        try {
                                            streams = api.getLiveStreams(cat.categoryId)
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    }
                                }
                                .focusable()
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = cat.categoryName,
                                color = if (isFocused || isSelected) Color.White else Color(0xFFB0BEC5),
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 2. Sütun: Kanallar
                LazyColumn(
                    state = streamListState,
                    modifier = Modifier
                        .weight(0.32f)
                        .fillMaxHeight()
                        .background(Color(0xFF121B2B), RoundedCornerShape(8.dp))
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(streams, key = { it.streamId }) { stream ->
                        var isFocused by remember { mutableStateOf(false) }
                        val isPlaying = stream.streamId == selectedStream?.streamId

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isFocused = it.isFocused }
                                .border(
                                    width = if (isFocused) 2.dp else 0.dp,
                                    color = if (isFocused) Color(0xFF00E5FF) else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .background(
                                    color = when {
                                        isFocused -> Color(0xFF1E3A5F)
                                        isPlaying -> Color(0xFF1A2942)
                                        else -> Color.Transparent
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    if (isPlaying) {
                                        isFullScreen = true // Zaten çalıyorsa tam ekrana geç
                                    } else {
                                        selectedStream = stream // Önce sağdaki önizlemede başlat
                                    }
                                }
                                .focusable()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${stream.num}",
                                color = Color(0xFF00E5FF),
                                fontSize = 13.sp,
                                modifier = Modifier.width(34.dp)
                            )
                            AsyncImage(
                                model = stream.streamIcon,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(32.dp)
                                    .padding(end = 8.dp)
                            )
                            Text(
                                text = stream.name,
                                color = Color.White,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 3. Sütun: Canlı Önizleme Ekranı
                Box(
                    modifier = Modifier
                        .weight(0.44f)
                        .fillMaxHeight()
                        .background(Color.Black, RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFF263248), RoundedCornerShape(8.dp))
                        .clickable {
                            if (selectedStream != null) isFullScreen = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (currentStreamUrl.isNotEmpty()) {
                        VideoPlayer(streamUrl = currentStreamUrl)
                    } else {
                        Text(
                            text = "Önizleme için kanal seçin\n(Tekrar OK'a basınca tam ekran olur)",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
