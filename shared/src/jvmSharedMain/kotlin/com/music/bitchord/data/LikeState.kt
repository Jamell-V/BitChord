package com.music.bitchord.data

import com.music.bitchord.data.model.LikeStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Ratings changed during this app session, shared by the UI and playback service.
 *
 * The library remains the source for ratings that were already known at load time;
 * these overrides win over it so a notification tap and a player-screen tap paint
 * the same result immediately.
 */
object LikeState {
    private val _overrides = MutableStateFlow<Map<String, LikeStatus>>(emptyMap())
    val overrides: StateFlow<Map<String, LikeStatus>> = _overrides.asStateFlow()

    /** Ratings read back from disk that nothing has confirmed since. */
    private val restored = mutableSetOf<String>()
    private var save: ((Map<String, LikeStatus>) -> Unit)? = null

    /**
     * Brings back the ratings saved by an earlier run, and hands every later
     * change to [persist], so a heart stays filled after the app is closed.
     */
    @Synchronized
    fun attach(saved: Map<String, LikeStatus>, persist: (Map<String, LikeStatus>) -> Unit) {
        save = persist
        restored += saved.keys.filterNot { it in _overrides.value }
        _overrides.value = saved + _overrides.value
    }

    @Synchronized
    fun set(videoId: String, status: LikeStatus) {
        restored -= videoId
        publish(_overrides.value + (videoId to status))
    }

    private fun publish(next: Map<String, LikeStatus>) {
        if (next == _overrides.value) return
        _overrides.value = next
        save?.invoke(next)
    }

    /**
     * Records a rating read off a track's own menu, but only when the menu
     * actually states one. A missing like button or an absent rating (null)
     * must never overwrite what this session already knows — kept null
     * rather than INDIFFERENT so the two stay distinct — and an explicit
     * override already made this session always wins.
     */
    fun rememberStated(videoId: String, stated: LikeStatus?) {
        if (stated != null && stated != LikeStatus.INDIFFERENT && videoId !in _overrides.value) {
            set(videoId, stated)
        }
    }

    /** Seeds only ratings not already changed explicitly during this session. */
    @Synchronized
    fun seedLiked(videoIds: Set<String>) {
        if (videoIds.isEmpty()) return
        val next = _overrides.value.toMutableMap()
        videoIds.forEach {
            // What YouTube says now beats what was saved last time.
            if (restored.remove(it)) next[it] = LikeStatus.LIKE else next.putIfAbsent(it, LikeStatus.LIKE)
        }
        publish(next)
    }

    /**
     * Call once the whole Liked Music list has been read: a saved like that is
     * no longer on it was removed somewhere else.
     */
    @Synchronized
    fun dropUnconfirmedLikes() {
        val gone = restored.filter { _overrides.value[it] == LikeStatus.LIKE }.toSet()
        restored -= gone
        publish(_overrides.value - gone)
    }

    @Synchronized
    fun clear() {
        restored.clear()
        publish(emptyMap())
    }
}
