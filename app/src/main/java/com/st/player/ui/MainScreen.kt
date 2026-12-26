    val canGoBackFromLogin = api != null || prefs.getM3uUrl().isNotBlank() || prefs.getM3uCache().isNotEmpty()

    BackHandler(enabled = showLogin && canGoBackFromLogin) {
        showLogin = false
        statusMessage = null
    }

    if (showLogin || (api == null && activeTab != SectionTab.M3U)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0F1A))
                .statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(500.dp)
                    .background(Color(0xFF121B2B), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(10.dp))
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ST PLAYER • HESAP & M3U",
                        color = Color(0xFF00E5FF),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (canGoBackFromLogin) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFF162236), RoundedCornerShape(6.dp))
                                .border(1.dp, Color(0xFF263248), RoundedCornerShape(6.dp))
                                .clickable {
                                    if (api == null && activeTab == SectionTab.M3U && m3uEntries.isEmpty()) {
                                        val cached = prefs.getM3uCache()
                                        if (cached.isNotEmpty()) {
                                            m3uEntries = cached
                                            selectedM3uEntry = cached.firstOrNull()
                                        }
                                    }
                                    showLogin = false
                                    statusMessage = null
                                }
                                .focusable()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "← Geri",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                // ... mevcut hesap alanları ve butonlar aynı kalır ...
