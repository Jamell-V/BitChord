package com.music.bitchord.playback

import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.Player

/**
 * Audiomix: music pauses while something is using the microphone and carries on
 * when the microphone is let go. Android reports other apps' recordings without
 * naming them, and needs no permission for it.
 */
class MicPause(private val audioManager: AudioManager, private val player: () -> Player?) {
    private var busy = false
    private var held = false
    private var lostFocusAt = 0L

    private val callback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) {
            changed(!configs.isNullOrEmpty())
        }
    }

    fun start() = audioManager.registerAudioRecordingCallback(callback, Handler(Looper.getMainLooper()))

    fun stop() = audioManager.unregisterAudioRecordingCallback(callback)

    /** From the service's player listener: a recorder that takes audio focus pauses first. */
    fun playWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS) {
            lostFocusAt = SystemClock.elapsedRealtime()
            if (busy) held = true
        }
        // Started again by hand while the mic is on: nothing left to resume.
        if (playWhenReady) held = false
    }

    private fun changed(inUse: Boolean) {
        if (inUse == busy) return
        busy = inUse
        val p = player() ?: return
        if (inUse) {
            if (p.playWhenReady && p.mediaItemCount > 0) {
                held = true
                p.pause()
            } else if (SystemClock.elapsedRealtime() - lostFocusAt < 3_000) {
                held = true
            }
        } else if (held) {
            held = false
            p.play()
        }
    }
}
