package com.music.bitchord.playback

import com.music.bitchord.playback.audio.AudioBlock
import com.music.bitchord.playback.audio.FloatAudioProcessor
import com.music.bitchord.ui.Customize

/**
 * Sing mode: takes the lead vocal out of the song and leaves the backing.
 *
 * A lead vocal is recorded in the middle of the stereo picture — the same
 * signal in the left and right channels — while the band is spread out to
 * either side. Subtracting the middle from each side therefore cancels the
 * voice and keeps the instrumental, which is what a karaoke track is.
 *
 * The amount glides over a few milliseconds when the setting changes, so
 * turning Sing on or off never clicks. Mono songs have no middle to cancel
 * and pass through untouched.
 */
class VocalRemover : FloatAudioProcessor {

    private var channelCount = 0
    private var amount = 0f

    override fun configure(sampleRate: Int, channelCount: Int) {
        this.channelCount = channelCount
        amount = 0f
    }

    override fun process(block: AudioBlock) {
        if (block.frameCount == 0) return
        val target = if (channelCount == 2 && Customize.karaoke.value == 1) FULL else 0f
        if (target == 0f && amount <= 0.0005f) {
            amount = 0f
            return
        }
        val samples = block.samples
        var index = 0
        repeat(block.frameCount) {
            amount += (target - amount) * GLIDE
            if (amount > 0.0005f) {
                val left = samples[index]
                val right = samples[index + 1]
                val middle = (left + right) * 0.5f
                samples[index] = left - middle * amount
                samples[index + 1] = right - middle * amount
            }
            index += 2
        }
        if (amount <= 0.0005f) amount = 0f
    }

    override fun flush() {
        amount = 0f
    }

    override fun reset() {
        channelCount = 0
        amount = 0f
    }

    private companion object {
        /** A hair under full cancel, so a little of the voice stays as a guide. */
        const val FULL = 0.94f

        /** Per-frame step towards the setting: about 20 ms to settle. */
        const val GLIDE = 0.004f
    }
}
