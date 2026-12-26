package com.music.bitchord.data.innertube

import com.music.bitchord.data.Http
import com.music.bitchord.data.TrackLog
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * The fast way to a track's streams, taken from Prism (github.com/Yigder/Prism,
 * GPL-3.0-or-later): one player request as YouTube's visionOS app. Its links are
 * plain (nothing to decipher, no token to mint), so playback starts in a fraction
 * of a second. Anything it cannot answer goes the older, slower ways.
 */
object PrismDirect {

    private const val TAG = "PrismDirect"
    private const val VERSION = "1.02"
    private const val PROFILE = "VISIONOS"
    const val PROFILE_ID = "prism-visionos"
    private const val TTL_MS = 20 * 60 * 1000L
    private const val BOT_BACKOFF_MS = 10 * 60 * 1000L

    private val userAgent
        get() = "com.google.visionos.youtube/$VERSION(RealityDevice14,1; U; CPU visionOS 25_6_0 like Mac OS X; ${Innertube.currentRegion})"

    private val client by lazy { Http.client.newBuilder().callTimeout(4, TimeUnit.SECONDS).build() }

    @Volatile private var visitor: String? = null
    @Volatile private var offUntil = 0L
    private val answers = ConcurrentHashMap<String, Pair<JsonObject, Long>>()
    /** Videos whose direct link was turned away: they go the other ways. */
    private val refused = ConcurrentHashMap.newKeySet<String>()
    private val issued = ConcurrentHashMap<String, String>()

    class Audio(val url: String, val kbps: Int, val mimeType: String, val loudnessDb: Double?)

    class Video(val url: String, val width: Int, val height: Int, val mimeType: String, val heights: List<Int>)

    fun headers(): Map<String, String> = mapOf("User-Agent" to userAgent)

    fun isOurs(url: String): Boolean = "c=$PROFILE" in url

    fun onRefused(url: String) {
        val videoId = issued.remove(url) ?: return
        refused += videoId
        answers.remove(videoId)
    }

    /** The sound, at most [maxKbps] where such a rendition exists. Blocking. */
    fun audio(videoId: String, maxKbps: Int): Audio? {
        val res = player(videoId) ?: return null
        val all = formats(res).filter { it.text("mimeType")?.startsWith("audio/") == true && !it.flag("isDrc") }
        // A dubbed track is never taken over the original.
        val original = all.filter { it.obj("audioTrack")?.text("displayName")?.contains("original", true) == true }
            .ifEmpty { all.filter { it.obj("audioTrack") == null || it.obj("audioTrack")?.flag("audioIsDefault") == true } }
            .ifEmpty { all }
        val rated = original.map { it to ((it.number("averageBitrate") ?: it.number("bitrate") ?: 0L) / 1000).toInt() }
        val best = rated.filter { it.second <= maxKbps }.maxByOrNull { it.second }
            ?: rated.minByOrNull { it.second } ?: return null
        val url = best.first.text("url") ?: return null
        issued[url] = videoId
        val loudness = res.obj("playerConfig")?.obj("audioConfig")?.text("loudnessDb")?.toDoubleOrNull()
        return Audio(url, best.second, best.first.text("mimeType").orEmpty(), loudness)
    }

    /** The picture alone, H.264 up to [maxHeight], which every phone decodes. Blocking. */
    fun video(videoId: String, maxHeight: Int): Video? {
        val res = player(videoId) ?: return null
        val all = formats(res).filter {
            val mime = it.text("mimeType").orEmpty()
            mime.startsWith("video/mp4") && "avc1" in mime && it.number("height") != null
        }
        val sorted = all.sortedByDescending { it.number("height") }
        val best = sorted.firstOrNull { (it.number("height") ?: 0L) <= maxHeight } ?: sorted.lastOrNull() ?: return null
        val url = best.text("url") ?: return null
        issued[url] = videoId
        return Video(
            url, (best.number("width") ?: 0L).toInt(), (best.number("height") ?: 0L).toInt(),
            best.text("mimeType").orEmpty(), all.mapNotNull { it.number("height")?.toInt() }.distinct().sortedDescending(),
        )
    }

    private fun player(videoId: String): JsonObject? {
        val now = System.currentTimeMillis()
        if (videoId in refused || now < offUntil) return null
        answers[videoId]?.let { (res, at) -> if (now - at < TTL_MS) return res }
        return try {
            var res = ask(videoId)
            if (isBotCheck(res)) {
                visitor = null
                res = ask(videoId)
                if (isBotCheck(res)) offUntil = now + BOT_BACKOFF_MS
            }
            val live = res.obj("videoDetails")?.flag("isLive") == true
            val usable = res.obj("playabilityStatus")?.text("status") == "OK" && !live &&
                formats(res).let { list -> list.isNotEmpty() && list.none { it.text("url") == null } }
            if (!usable) return null
            if (answers.size > 120) answers.clear()
            if (issued.size > 800) issued.clear()
            answers[videoId] = res to now
            res
        } catch (e: Exception) {
            TrackLog.w(TAG, "direct lookup of $videoId failed: ${e.message}")
            null
        }
    }

    private fun isBotCheck(res: JsonObject): Boolean {
        val status = res.obj("playabilityStatus")
        return status?.text("status") == "LOGIN_REQUIRED" && status.text("reason")?.contains("bot", true) == true
    }

    private fun ask(videoId: String): JsonObject {
        val id = visitor ?: post("visitor_id", buildJsonObject {}, null)
            .obj("responseContext")?.text("visitorData").also { visitor = it }
        return post(
            "player",
            buildJsonObject {
                put("videoId", videoId)
                put("contentCheckOk", true)
                put("racyCheckOk", true)
            },
            id,
        )
    }

    private fun post(endpoint: String, body: JsonObject, visitorData: String?): JsonObject {
        val payload = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", PROFILE)
                    put("clientVersion", VERSION)
                    put("clientScreen", "WATCH")
                    put("platform", "MOBILE")
                    put("deviceMake", "Apple")
                    put("deviceModel", "RealityDevice14,1")
                    put("osName", "visionOS")
                    put("osVersion", "25.6.0.23O471")
                    put("hl", Innertube.currentLanguage)
                    put("gl", Innertube.currentRegion)
                    put("utcOffsetMinutes", 0)
                    if (visitorData != null) put("visitorData", visitorData)
                }
            }
            body.forEach { (k, v) -> put(k, v) }
        }
        val request = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/$endpoint?prettyPrint=false")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("User-Agent", userAgent)
            .header("X-Goog-Api-Format-Version", "2")
            .header("X-YouTube-Client-Name", "101")
            .header("X-YouTube-Client-Version", VERSION)
            .apply { if (visitorData != null) header("X-Goog-Visitor-Id", visitorData) }
            .build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            return Json.parseToJsonElement(response.body!!.string()) as JsonObject
        }
    }

    private fun formats(res: JsonObject): List<JsonObject> =
        (res.obj("streamingData")?.get("adaptiveFormats") as? JsonArray).orEmpty().filterIsInstance<JsonObject>()

    private fun JsonObject.obj(key: String): JsonObject? = get(key) as? JsonObject
    private fun JsonObject.text(key: String): String? = (get(key) as? JsonElement as? JsonPrimitive)?.content
    private fun JsonObject.number(key: String): Long? = text(key)?.toLongOrNull()
    private fun JsonObject.flag(key: String): Boolean = text(key) == "true"
}
