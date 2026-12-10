package com.music.bitchord.ui

import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import org.json.JSONArray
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
private fun post(url: String, body: String): String? = runCatching {
    val c = URL(url).openConnection() as HttpURLConnection
    c.requestMethod = "POST"
    c.connectTimeout = 10000
    c.readTimeout = 30000
    c.doOutput = true
    c.setRequestProperty("Content-Type", "application/json")
    c.outputStream.use { it.write(body.toByteArray()) }
    c.inputStream.bufferedReader().use { it.readText() }
}.getOrNull()

/** Asks Gemini for surprising facts about what the listener plays. Empty without a key or a network. */
private fun geminiFacts(key: String, artists: List<String>, songs: List<Pair<String, String>>, today: Long): List<String> {
    if (key.isBlank()) return emptyList()
    val a = artists.size
    val pick = if (a == 0) emptyList() else (0 until minOf(5, a)).map { artists[((today % a).toInt() + it) % a] }
    val subject = pick.joinToString(", ").ifBlank { "country music" }
    val tracks = songs.take(6).joinToString("; ") { "\u201C${it.first}\u201D by ${it.second}" }
    val prompt = "You write the \u201CDid you know?\u201D card of a music app. Give 10 surprising, little-known, TRUE facts. " +
        "Cover these artists: $subject. Also cover some of these songs: $tracks. " +
        "Mix: a story behind a song, a chart record or Billboard milestone, a quirky detail about the artist's life, a collaboration or a songwriting story. " +
        "Never write a biography or a summary of who they are, never repeat the obvious (birthplace, genre). Each fact must be a complete sentence, under 230 characters, name the artist or song, " +
        "and be something a fan would be delighted not to have known. Only include facts you are sure are accurate. Date seed: $today. " +
        "Answer ONLY with a JSON array of 10 strings."
    val body = JSONObject()
        .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
        .put("generationConfig", JSONObject().put("responseMimeType", "application/json").put("temperature", 0.9))
        .toString()
    for (model in listOf("gemini-flash-latest", "gemini-2.5-flash", "gemini-2.0-flash")) {
        val r = post("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$key", body) ?: continue
        val text = runCatching {
            JSONObject(r).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
        }.getOrNull() ?: continue
        val arr = runCatching { JSONArray(text.trim().removePrefix("```json").removeSuffix("```").trim()) }.getOrNull() ?: continue
        val out = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.length in 30..320 } }
        if (out.isNotEmpty()) return out
    }
    return emptyList()
}

@OptIn(DelicateCoroutinesApi::class)
fun fetchOnlineFacts(artists: List<String>, songs: List<Pair<String, String>>) {
    val today = java.time.LocalDate.now().toEpochDay()
    if (OnlineFacts.day == today) return
    OnlineFacts.day = today
    GlobalScope.launch(Dispatchers.IO) {
        val out = ArrayList<String>()
        runCatching { out.addAll(billboardLeaders()) }
        runCatching { out.addAll(geminiFacts(com.music.bitchord.data.settings.AppSettings.geminiApiKey.value, artists, songs, today)) }
        if (out.isNotEmpty()) OnlineFacts.facts.value = out
        else OnlineFacts.day = -1L
    }
}
