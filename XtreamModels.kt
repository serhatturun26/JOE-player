package com.example.tvxtream

data class XtreamAccount(
    val serverUrl: String,
    val username: String,
    val password: String
) {
    val cleanBaseUrl: String
        get() = serverUrl.trim().removeSuffix("/")
}

data class XtreamCategory(
    val category_id: String = "",
    val category_name: String = ""
)

data class LiveStream(
    val stream_id: Int = 0,
    val name: String = "",
    val stream_icon: String? = null,
    val category_id: String = "",
    val epg_channel_id: String? = null
) {
    fun buildStreamUrl(account: XtreamAccount, ext: String = "ts"): String {
        return "${account.cleanBaseUrl}/live/${account.username}/${account.password}/$stream_id.$ext"
    }
}
