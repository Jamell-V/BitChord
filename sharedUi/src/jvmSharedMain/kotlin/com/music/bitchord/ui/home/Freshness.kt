package com.music.bitchord.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.music.bitchord.ui.CustomizeStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * What Home has already shown, kept between runs, so a refresh (or the next
 * opening) brings things not seen before. Only when nothing new is left does the
 * one seen longest ago come back.
 */
object Freshness {
    private const val KEEP = 6000

    /** Changes on every refresh, so whatever read it is dealt again. */
    var round by mutableIntStateOf(0)
        private set

    /** Shown before this deal, oldest first. */
    private val gone = LinkedHashSet<String>()
    /** On the page now: still allowed, or the page would change under the finger. */
    private val showing = LinkedHashSet<String>()
    private var loaded = false
    /** How long ago each was seen; worked out once a deal. */
    private var ages: HashMap<String, Int>? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var saving: Job? = null

    private fun load() {
        if (loaded) return
        val read = CustomizeStore.readText ?: return
        loaded = true
        read("home_seen")?.split('\n')?.filter { it.isNotBlank() }?.let { gone.addAll(it) }
        // What was on the page last time stays allowed, so reopening the app shows the same page.
        read("home_showing")?.split('\n')?.filter { it.isNotBlank() }?.let { showing.addAll(it) }
    }

    fun seen(key: String): Boolean {
        load()
        return key in gone && key !in showing
    }

    fun mark(key: String) {
        load()
        if (showing.add(key)) save()
    }

    /**
     * Up to [count] of [items] not shown before. With fewer than [least] new
     * ones, those seen longest ago make up the number.
     */
    fun <T> pick(items: List<T>, count: Int, least: Int = 3, key: (T) -> String): List<T> {
        load()
        var chosen = items.filterNot { seen(key(it)) }.take(count)
        val need = minOf(least, count) - chosen.size
        if (need > 0) {
            val age = ages ?: HashMap<String, Int>().also { map -> gone.forEachIndexed { i, k -> map[k] = i }; ages = map }
            chosen = chosen + items.filter { seen(key(it)) }.sortedBy { age[key(it)] }.take(need)
        }
        chosen.forEach { mark(key(it)) }
        return chosen
    }

    fun refresh() {
        load()
        gone.removeAll(showing)
        gone.addAll(showing)
        showing.clear()
        ages = null
        round++
        save()
    }

    private fun save() {
        saving?.cancel()
        saving = scope.launch {
            delay(1500)
            CustomizeStore.saveText?.invoke("home_seen", (gone - showing + showing).toList().takeLast(KEEP).joinToString("\n"))
            CustomizeStore.saveText?.invoke("home_showing", showing.toList().takeLast(KEEP).joinToString("\n"))
        }
    }
}
