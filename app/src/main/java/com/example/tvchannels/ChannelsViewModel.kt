package com.example.tvchannels

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** مصادر جاهزة: قوائم عامة ومجانية من مشروع iptv-org (بثوث متاحة للعموم). */
data class Source(val title: String, val url: String)

val PRESET_SOURCES = listOf(
    Source("قنوات عربية", "https://iptv-org.github.io/iptv/languages/ara.m3u"),
    Source("أخبار", "https://iptv-org.github.io/iptv/categories/news.m3u"),
    Source("رياضة", "https://iptv-org.github.io/iptv/categories/sports.m3u"),
    Source("أطفال", "https://iptv-org.github.io/iptv/categories/kids.m3u"),
    Source("وثائقي", "https://iptv-org.github.io/iptv/categories/documentary.m3u"),
    Source("إنجليزي", "https://iptv-org.github.io/iptv/languages/eng.m3u")
)

class ChannelsViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("tv_prefs", Context.MODE_PRIVATE)
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    var channels by mutableStateOf<List<Channel>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set

    var sourceUrl by mutableStateOf(prefs.getString("source", PRESET_SOURCES.first().url)!!); private set
    var query by mutableStateOf("")
    var selectedGroup by mutableStateOf<String?>(null)
    var favorites by mutableStateOf(prefs.getStringSet("favs", emptySet())!!.toSet()); private set
    var onlyFavorites by mutableStateOf(false)
    var playing by mutableStateOf<Channel?>(null)

    init { load() }

    fun setSource(url: String) {
        sourceUrl = url.trim()
        prefs.edit().putString("source", sourceUrl).apply()
        selectedGroup = null
        load()
    }

    fun load() {
        loading = true
        error = null
        viewModelScope.launch {
            try {
                val list = withContext(Dispatchers.IO) {
                    val req = Request.Builder().url(sourceUrl).build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
                        M3uParser.parse(resp.body?.string().orEmpty())
                    }
                }
                channels = list
                if (list.isEmpty()) error = "لم يتم العثور على قنوات في هذه القائمة"
            } catch (e: Exception) {
                error = "تعذّر تحميل القنوات، تحقق من الاتصال بالإنترنت أو من الرابط"
            } finally {
                loading = false
            }
        }
    }

    val groups: List<String>
        get() = channels.map { it.group }.distinct().sorted()

    val filtered: List<Channel>
        get() = channels.filter { ch ->
            (selectedGroup == null || ch.group == selectedGroup) &&
                (!onlyFavorites || ch.url in favorites) &&
                (query.isBlank() || ch.name.contains(query.trim(), ignoreCase = true))
        }

    fun toggleFavorite(ch: Channel) {
        favorites = if (ch.url in favorites) favorites - ch.url else favorites + ch.url
        prefs.edit().putStringSet("favs", favorites).apply()
    }

    /** الانتقال للقناة التالية/السابقة داخل القائمة المعروضة حالياً. */
    fun step(delta: Int) {
        val list = filtered
        val cur = playing ?: return
        val i = list.indexOfFirst { it.url == cur.url }
        if (i < 0 || list.isEmpty()) return
        playing = list[(i + delta + list.size) % list.size]
    }
}
