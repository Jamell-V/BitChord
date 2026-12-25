package com.music.bitchord.playback

import com.music.bitchord.playback.audio.AudioBlock
import com.music.bitchord.playback.audio.FloatAudioProcessor
import com.music.bitchord.ui.Customize

/**
 * Sing mode: takes the lead vocal out of the song and leaves the backing.
 *
 * A lead vocal is recorded in the middle of the stereo picture, so the middle is
 * cancelled from both sides. The bass and kick drum live in the middle too, so
 * what is low is measured first and left in: only the middle above it goes.
 * The low part is read with a linear-phase filter and everything is delayed to
 * match it (3 ms), so what is taken out lines up to the sample.
 *
 * The amount glides when the setting changes, so turning Sing on or off never
 * clicks. Mono songs have no middle to cancel and pass through untouched.
 */
class VocalRemover : FloatAudioProcessor {

    private var channelCount = 0
    private var amount = 0f

    private val lefts = FloatArray(SIZE)
    private val rights = FloatArray(SIZE)
    private val first = FloatArray(SIZE)
    private val second = FloatArray(SIZE)
    private var firstSum = 0.0
    private var secondSum = 0.0
    private var at = 0
    private var window = 128

    override fun configure(sampleRate: Int, channelCount: Int) {
        this.channelCount = channelCount
        window = (sampleRate / 344).coerceIn(32, SIZE / 2)
        amount = 0f
        clear()
    }

    override fun process(block: AudioBlock) {
        if (block.frameCount == 0 || channelCount != 2) return
        val target = if (Customize.karaoke.value == 1) FULL else 0f
        if (target == 0f && amount <= 0.0005f) {
            if (amount != 0f) amount = 0f
            return
        }
        // Just switched on: nothing old is left in the delay.
        if (amount == 0f) clear()
        val samples = block.samples
        var index = 0
        repeat(block.frameCount) {
            amount += (target - amount) * GLIDE
            val left = samples[index]
            val right = samples[index + 1]
            val middle = (left + right) * 0.5f
            firstSum += middle - first[(at - window) and MASK]
            first[at] = middle
            val once = (firstSum / window).toFloat()
            secondSum += once - second[(at - window) and MASK]
            second[at] = once
            val low = (secondSum / window).toFloat()
            lefts[at] = left
            rights[at] = right
            // The filter answers window - 1 frames late; so does the song.
            val then = (at - (window - 1)) and MASK
            val wasLeft = lefts[then]
            val wasRight = rights[then]
            val voice = (wasLeft + wasRight) * 0.5f - low
            samples[index] = left + (wasLeft - voice - left) * amount
            samples[index + 1] = right + (wasRight - voice - right) * amount
            at = (at + 1) and MASK
            index += 2
        }
        if (target == 0f && amount <= 0.0005f) amount = 0f
    }

    private fun clear() {
        lefts.fill(0f)
        rights.fill(0f)
        first.fill(0f)
        second.fill(0f)
        firstSum = 0.0
        secondSum = 0.0
        at = 0
    }

    override fun flush() {
        amount = 0f
        clear()
    }

    override fun reset() {
        channelCount = 0
        flush()
    }

    private companion object {
        /** A hair under full cancel, so a little of the voice stays as a guide. */
        const val FULL = 0.96f

        /** Per-frame step towards the setting: about 20 ms to settle. */
        const val GLIDE = 0.004f

        const val SIZE = 1024
        const val MASK = SIZE - 1
    }
}
