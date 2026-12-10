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
/** Returns (http code, body); code -1 when the network failed. */
private fun post(url: String, body: String): Pair<Int, String> = runCatching {
    val c = URL(url).openConnection() as HttpURLConnection
    c.requestMethod = "POST"
    c.connectTimeout = 15000
    c.readTimeout = 120000
    c.doOutput = true
    c.setRequestProperty("Content-Type", "application/json")
    c.outputStream.use { it.write(body.toByteArray()) }
    val code = c.responseCode
    val stream = if (code in 200..299) c.inputStream else c.errorStream
    code to (stream?.bufferedReader()?.use { it.readText() } ?: "")
}.getOrElse { -1 to (it.message ?: "network error") }

@Volatile private var lastError = ""

private val Themes = listOf(
    "the stories behind specific songs: who wrote them, how and where they were recorded, what inspired them",
    "chart records and Billboard milestones: number ones, streaks, firsts, record-breaking weeks, awards and wins",
    "the artist's life before fame: odd jobs, family, early bands, how they got their break",
    "songwriting and collaborations: who co-wrote, duets, songs written for other artists, surprising covers",
    "quirky personal details: habits, hobbies, nicknames, superstitions, famous friendships and rivalries",
    "recording studio and gear: instruments, producers, studios, unusual recording tricks, session musicians",
    "live performance moments: famous concerts, TV appearances, awards-show moments, tours and stage stories",
    "the history of the genre and the era these artists belong to, and how they influenced other artists",
    "little-known trivia about their albums: titles, covers, track listings, hidden meanings, rejected songs",
    "surprising connections: movies, TV, sports, politics or other artists that tie into their songs or careers",
)

private fun askGemini(key: String, prompt: String): List<String> {
    fun body(thinking: Boolean): String {
        val gen = JSONObject().put("responseMimeType", "application/json").put("temperature", 1.0).put("maxOutputTokens", 8192)
        // Thinking would use up the answer's room and time; switch it off where the model allows.
        if (!thinking) gen.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
        return JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", gen)
            .toString()
    }
    for (model in listOf("gemini-2.5-flash", "gemini-flash-latest", "gemini-2.0-flash", "gemini-2.5-flash-lite")) {
        for (thinking in listOf(false, true)) {
            val (code, r) = post("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${key.trim()}", body(thinking))
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(r).getJSONObject("error").getString("message") }.getOrNull() ?: r.take(120)
                lastError = if (code == -1) "No connection to Gemini ($msg)" else "Gemini said ($code): ${msg.take(140)}"
                if (code == 400 && !thinking) continue // maybe the thinking setting; try without it
                if (code == 400 || code == 401 || code == 403) return emptyList() // bad key: no other model will help
                break // 404, 429, 5xx: try the next model
            }
            val text = runCatching {
                val parts = JSONObject(r).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                (0 until parts.length()).joinToString("") { parts.getJSONObject(it).optString("text") }
            }.getOrNull()
            if (text.isNullOrBlank()) { lastError = "Gemini sent an empty answer"; break }
            val clean = text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            // A cut-off answer is still useful: take every complete quoted fact in it.
            val list = runCatching { JSONArray(clean).let { a -> (0 until a.length()).map { a.optString(it) } } }.getOrNull()
                ?: Regex("\"((?:[^\"\\\\]|\\\\.)+)\"").findAll(clean).map { runCatching { JSONArray("[" + it.value + "]").getString(0) }.getOrDefault("") }.toList()
            val out = list.map { it.trim() }.filter { it.length in 30..320 }
            if (out.isNotEmpty()) { lastError = ""; return out }
            lastError = "Gemini's answer had no facts in it"
            break
        }
    }
    return emptyList()
}

/**
 * Asks Gemini for several hundred surprising facts about what the listener
 * plays: ten requests, each on a different theme and a different slice of the
 * top artists and songs, so the facts do not repeat. Empty without a key or a network.
 */
private fun geminiFacts(key: String, artists: List<String>, songs: List<Pair<String, String>>, today: Long, onBatch: (List<String>) -> Unit) {
    if (key.isBlank()) return
    val a = artists.size
    var misses = 0
    // No fixed count: go round every artist and every theme until Gemini stops answering
    // (its daily or per-minute limit), keeping every fact that arrives along the way.
    outer@ for (round in 0 until 3) {
        for ((i, theme) in Themes.withIndex()) {
            val pick = if (a == 0) emptyList() else listOf(artists[(i + round * 3 + (today % a).toInt()) % a], artists[(i * 2 + 1 + round + (today % a).toInt()) % a])
            val subject = pick.distinct().joinToString(", ").ifBlank { "country music" }
            val s = songs.size
            val tracks = if (s == 0) "" else (0 until minOf(3, s)).map { songs[(i * 2 + it + round) % s] }.distinct().joinToString("; ") { "\u201C${it.first}\u201D by ${it.second}" }
            val prompt = "You write the \u201CDid you know?\u201D card of a music app. Write 30 different, surprising, little-known and TRUE facts about: $subject. " +
                (if (tracks.isNotBlank()) "You may also use these songs: $tracks. " else "") +
                "Focus of this batch: $theme. " +
                "Never write a biography or a summary of who they are, never state the obvious (birthplace, genre, that they are famous). Every fact must be a complete sentence under 230 characters, " +
                "name the artist or song, and be something a fan would be delighted not to have known. Every fact must be different from the others. Only include facts you are sure are accurate; fewer is better than wrong. " +
                "Variation seed: $today-$round-$i. Answer ONLY with a JSON array of strings."
            val got = askGemini(key, prompt)
            if (got.isNotEmpty()) { onBatch(got); misses = 0 } else {
                if (lastError.contains("(400)") || lastError.contains("(401)") || lastError.contains("(403)")) break@outer
                if (++misses >= 3) break@outer
            }
            Thread.sleep(4500)
        }
    }
}

@OptIn(DelicateCoroutinesApi::class)
@Volatile private var lastArgs: Pair<List<String>, List<Pair<String, String>>>? = null

/** Starts again with the last artists and songs, e.g. right after a new key is saved. */
fun refetchOnlineFacts() {
    OnlineFacts.day = -1L
    runCatching { java.io.File(System.getProperty("java.io.tmpdir") ?: ".", "audiomix_facts.json").delete() }
    val (a, s) = lastArgs ?: return
    fetchOnlineFacts(a, s)
}

fun fetchOnlineFacts(artists: List<String>, songs: List<Pair<String, String>>) {
    lastArgs = artists to songs
    val today = java.time.LocalDate.now().toEpochDay()
    if (OnlineFacts.day == today) return
    OnlineFacts.day = today
    GlobalScope.launch(Dispatchers.IO) {
        val file = java.io.File(System.getProperty("java.io.tmpdir") ?: ".", "audiomix_facts.json")
        // Today's facts, if they were already made, are kept so the app does not ask again on every launch.
        val saved = runCatching {
            val o = JSONObject(file.readText())
            if (o.getLong("day") == today) o.getJSONArray("facts").let { arr -> (0 until arr.length()).map { arr.getString(it) } } else emptyList()
        }.getOrDefault(emptyList())
        if (saved.size >= 100 && runCatching { JSONObject(file.readText()).optBoolean("done") }.getOrDefault(false)) {
            OnlineFacts.facts.value = saved
            return@launch
        }
        val out = ArrayList<String>(saved)
        val seen = HashSet<String>(out.map { it.lowercase().take(60) })
        fun add(list: List<String>) {
            list.forEach { if (seen.add(it.lowercase().take(60))) out.add(it) }
            if (out.isNotEmpty()) OnlineFacts.facts.value = out.toList()
        }
        val key = com.music.bitchord.data.settings.AppSettings.geminiApiKey.value
        if (key.isBlank()) OnlineFacts.status.value = "" else {
            OnlineFacts.status.value = "Asking Gemini for facts\u2026"
            runCatching {
                geminiFacts(key, artists, songs, today) { got ->
                    add(got)
                    OnlineFacts.status.value = "Working. ${out.size} facts from Gemini today, more coming\u2026"
                }
            }.onFailure { lastError = it.message ?: "error" }
            val n = out.size
            OnlineFacts.status.value = when {
                n > 0 && lastError.isBlank() -> "Working. $n facts from Gemini today."
                n > 0 -> "Working. $n facts from Gemini today (stopped: ${lastError.take(90)})"
                else -> "Not working: ${lastError.ifBlank { "no facts came back" }}"
            }
        }
        runCatching {
            file.writeText(JSONObject().put("day", today).put("done", out.size >= 100).put("facts", JSONArray(out)).toString())
        }
        if (out.isEmpty()) OnlineFacts.day = -1L
    }
}
