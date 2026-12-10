package com.music.bitchord.ui

import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private fun get(url: String): String? = runCatching {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = 8000
    c.readTimeout = 8000
    c.setRequestProperty("User-Agent", "Audiomix/1.0 (personal music app)")
    c.inputStream.bufferedReader().use { it.readText() }
}.getOrNull()

private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

/** The opening sentences of Wikipedia's summary for the best match of [query], or null. */
private fun wikiSummary(query: String, sentences: Int): Pair<String, String>? {
    val search = get("https://en.wikipedia.org/w/api.php?action=query&list=search&srlimit=1&format=json&srsearch=${enc(query)}") ?: return null
    val title = runCatching {
        JSONObject(search).getJSONObject("query").getJSONArray("search").getJSONObject(0).getString("title")
    }.getOrNull() ?: return null
    val sum = get("https://en.wikipedia.org/api/rest_v1/page/summary/${enc(title.replace(' ', '_'))}") ?: return null
    val text = runCatching { JSONObject(sum).getString("extract") }.getOrNull() ?: return null
    val parts = text.replace(Regex("\\s*\\([^)]*\\)"), "").split(Regex("(?<=[.!?])\\s+(?=[A-Z])")).filter { it.length > 25 }
    if (parts.isEmpty()) return null
    return title to parts.take(sentences).joinToString(" ")
}

/** Billboard's Hot 100 leader, best effort from the chart page. */
private fun billboardLeaders(): List<String> {
    val html = get("https://www.billboard.com/charts/hot-100/") ?: return emptyList()
    val titles = Regex("<h3[^>]*id=\"title-of-a-story\"[^>]*>\\s*([^<]+?)\\s*</h3>").findAll(html).map { it.groupValues[1] }.toList()
    val artists = Regex("<span class=\"c-label[^>]*a-no-trucate[^>]*>\\s*([^<]+?)\\s*</span>").findAll(html).map { it.groupValues[1] }.toList()
    if (titles.size < 2 || artists.isEmpty()) return emptyList()
    return listOf("Right now Billboard's Hot 100 has \u201C${titles[0]}\u201D by ${artists[0]} at number 1.")
}

/**
 * Fills [OnlineFacts] once a day with things worth knowing about the artists and
 * songs you play, from Wikipedia, and the chart leader from Billboard. Each day
 * it picks different artists and songs from your top ten, so the card has
 * something new. Quiet if the network is not there.
 */
@OptIn(DelicateCoroutinesApi::class)
fun fetchOnlineFacts(artists: List<String>, songs: List<Pair<String, String>>) {
    val today = java.time.LocalDate.now().toEpochDay()
    if (OnlineFacts.day == today) return
    OnlineFacts.day = today
    GlobalScope.launch(Dispatchers.IO) {
        val out = ArrayList<String>()
        runCatching { out.addAll(billboardLeaders()) }
        val a = artists.size
        if (a > 0) for (k in 0 until minOf(3, a)) {
            val name = artists[((today % a).toInt() + k) % a]
            wikiSummary("$name singer musician", 2)?.let { (t, x) -> out.add("About $name: $x") }
        }
        val s = songs.size
        if (s > 0) for (k in 0 until minOf(2, s)) {
            val (t, ar) = songs[((today % s).toInt() + k) % s]
            wikiSummary("$t $ar song", 2)?.let { (_, x) -> out.add("About \u201C$t\u201D: $x") }
        }
        if (out.isNotEmpty()) OnlineFacts.facts.value = out
        else OnlineFacts.day = -1L
    }
}
