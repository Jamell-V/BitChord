package com.music.bitchord.download

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.music.bitchord.R
import com.music.bitchord.data.Podcasts
import com.music.bitchord.ui.CustomizeStore
import com.music.bitchord.ui.podcasts.Bells
import java.util.concurrent.TimeUnit

/** Audiomix: looks a few times a day for new episodes of the shows whose bell is on. */
class EpisodeAlerts(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        for (show in Bells.shows) {
            val newest = runCatching { Podcasts.feed(show) }.getOrNull()?.episodes?.firstOrNull() ?: continue
            val key = "bell_last_${show.id}"
            val before = CustomizeStore.readText?.invoke(key)
            CustomizeStore.saveText?.invoke(key, newest.audio)
            if (before != null && before != newest.audio) tell(show.id.toInt(), show.title, newest.title)
        }
        return Result.success()
    }

    private fun tell(id: Int, show: String, episode: String) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(NotificationChannelCompat.Builder("episodes", NotificationManagerCompat.IMPORTANCE_DEFAULT).setName("New episodes").build())
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
        manager.notify(
            id,
            NotificationCompat.Builder(context, "episodes").setSmallIcon(R.drawable.ic_notification_logo)
                .setContentTitle(show).setContentText(episode).setAutoCancel(true)
                .setContentIntent(open?.let { PendingIntent.getActivity(context, id, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) })
                .build(),
        )
    }

    companion object {
        fun schedule(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "episode_alerts", ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<EpisodeAlerts>(3, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build(),
            )
        }
    }
}
