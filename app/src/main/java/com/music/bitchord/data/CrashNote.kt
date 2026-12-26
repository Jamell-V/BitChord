package com.music.bitchord.data

import android.content.Context
import android.os.Build
import com.music.bitchord.BuildConfig
import java.io.File

/**
 * Audiomix: if the app ever closes on its own, the reason is written down on the phone, so the next
 * opening can offer it to be sent. Nothing leaves the phone unless it is shared by hand.
 */
object CrashNote {
    private fun file(context: Context) = File(context.filesDir, "last_crash.txt")

    fun install(context: Context) {
        val app = context.applicationContext
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                file(app).writeText(
                    "Audiomix ${BuildConfig.VERSION_NAME}, Android ${Build.VERSION.RELEASE}, ${Build.MANUFACTURER} ${Build.MODEL}\n" +
                        "Thread: ${thread.name}\n" + error.stackTraceToString().take(12_000),
                )
            }
            before?.uncaughtException(thread, error)
        }
    }

    /** The note from the last crash, read once. */
    fun take(context: Context): String? = runCatching {
        val note = file(context)
        if (!note.exists()) return null
        note.readText().also { note.delete() }
    }.getOrNull()
}
