package com.music.bitchord.ui

import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.ShelfLayout
import org.json.JSONArray
import org.json.JSONObject

/**
 * Home's last feed, kept in a small JSON file.
 *
 * A cold start has nothing to show until YouTube answers: a second of skeleton
 * on a good connection, longer on a bad one. The phone already holds the page
 * the listener saw last time, so it is written here and painted again on the
 * next launch while the live feed loads. Nothing in it is trusted — the first
 * live page replaces it whole.
 */
internal object HomeSnapshot {

    /** Bumped when the shape below changes, which discards the old file. */
    private const val VERSION = 1

    fun encode(identity: String?, shelves: List<HomeShelf>): String {
        val root = JSONObject()
        root.put("v", VERSION)
        // Which listener the page was theirs: another account's rows must not
        // be shown to the next one to sign in.
        root.put("listener", identity ?: "")
        val array = JSONArray()
        shelves.forEach { shelf ->
            val items = JSONArray()
            shelf.items.forEach { item ->
                items.put(
                    JSONObject().apply {
                        put("title", item.title)
                        put("subtitle", item.subtitle)
                        putOrNull("thumb", item.thumbnailUrl)
                        putOrNull("video", item.videoId)
                        putOrNull("browse", item.browseId)
                        put("isVideo", item.isVideo)
                    },
                )
            }
            array.put(
                JSONObject().apply {
                    put("title", shelf.title)
                    put("subtitle", shelf.subtitle)
                    putOrNull("moreBrowse", shelf.moreBrowseId)
                    putOrNull("moreParams", shelf.moreParams)
                    put("layout", shelf.layout.name)
                    put("items", items)
                },
            )
        }
        root.put("shelves", array)
        return root.toString()
    }

    /** The shelves [text] holds for [identity], or null when it holds none or another listener's. */
    fun decode(identity: String?, text: String): List<HomeShelf>? {
        return try {
            val root = JSONObject(text)
            if (root.optInt("v", 0) != VERSION) return null
            if (root.optString("listener") != (identity ?: "")) return null
            val array = root.optJSONArray("shelves") ?: return null
            val shelves = ArrayList<HomeShelf>()
            for (index in 0 until array.length()) {
                val shelf = array.optJSONObject(index) ?: continue
                val items = shelf.optJSONArray("items") ?: JSONArray()
                val parsed = ArrayList<ShelfItem>()
                for (itemIndex in 0 until items.length()) {
                    val item = items.optJSONObject(itemIndex) ?: continue
                    parsed.add(
                        ShelfItem(
                            title = item.optString("title"),
                            subtitle = item.optString("subtitle"),
                            thumbnailUrl = item.stringOrNull("thumb"),
                            videoId = item.stringOrNull("video"),
                            browseId = item.stringOrNull("browse"),
                            isVideo = item.optBoolean("isVideo"),
                        ),
                    )
                }
                if (parsed.isEmpty()) continue
                shelves.add(
                    HomeShelf(
                        title = shelf.optString("title"),
                        items = parsed,
                        subtitle = shelf.optString("subtitle"),
                        moreBrowseId = shelf.stringOrNull("moreBrowse"),
                        moreParams = shelf.stringOrNull("moreParams"),
                        layout = layoutOf(shelf.optString("layout")),
                    ),
                )
            }
            shelves
        } catch (e: Exception) {
            null
        }
    }

    private fun layoutOf(name: String): ShelfLayout =
        ShelfLayout.values().firstOrNull { it.name == name } ?: ShelfLayout.CARDS

    private fun JSONObject.putOrNull(key: String, value: String?) {
        if (value == null) put(key, JSONObject.NULL) else put(key, value)
    }

    private fun JSONObject.stringOrNull(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
}
