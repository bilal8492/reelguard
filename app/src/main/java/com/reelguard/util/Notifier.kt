package com.reelguard.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.reelguard.MainActivity
import com.reelguard.R
import com.reelguard.ui.guide.AccessibilityGuideActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Notifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        init {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(NotificationManager::class.java)
                nm.createNotificationChannel(
                    NotificationChannel(CH_HEALTH, context.getString(R.string.channel_health), NotificationManager.IMPORTANCE_HIGH),
                )
                // The old "warn" channel was IMPORTANCE_DEFAULT and Android never lets an app raise a channel's importance
                // afterwards, so the loud one has a new id and the old one is removed.
                nm.deleteNotificationChannel(CH_WARN_OLD)
                nm.createNotificationChannel(
                    NotificationChannel(CH_WARN, context.getString(R.string.channel_warn), NotificationManager.IMPORTANCE_HIGH).apply {
                        description = context.getString(R.string.channel_warn_desc)
                        enableVibration(true)
                        vibrationPattern = VIBRATION
                        enableLights(true)
                        lightColor = Color.RED
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                        setShowBadge(true)
                        setSound(
                            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build(),
                        )
                    },
                )
            }
        }

        private fun canNotify() =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        private fun open(
            intent: Intent,
            code: Int,
        ) = PendingIntent.getActivity(context, code, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        @Suppress("MissingPermission")
        fun postServiceStopped() {
            if (!canNotify()) return
            val text = context.getString(R.string.notif_stopped_text)
            val n =
                NotificationCompat.Builder(context, CH_HEALTH)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(context.getString(R.string.notif_stopped_title))
                    .setContentText(text)
                    // The text is longer than one line: it also covers the case of switching ReelGuard off to pay with Google Pay.
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                    .setContentIntent(
                        open(Intent(context, AccessibilityGuideActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), 1),
                    )
                    .setAutoCancel(true)
                    .build()
            NotificationManagerCompat.from(context).notify(ID_STOPPED, n)
        }

        fun cancelServiceStopped() = NotificationManagerCompat.from(context).cancel(ID_STOPPED)

        @Suppress("MissingPermission")
        fun postWarn(
            count: Int,
            limit: Int,
            willBlock: Boolean,
            offerPro: Boolean,
        ) {
            if (!canNotify()) return
            val textId =
                when {
                    willBlock -> R.string.notif_warn_text
                    offerPro -> R.string.notif_warn_text_offer
                    else -> R.string.notif_warn_text_free
                }
            val text = context.getString(textId, count, limit, (limit - count).coerceAtLeast(0))
            val n =
                NotificationCompat.Builder(context, CH_WARN)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(context.getString(R.string.notif_warn_title))
                    .setContentText(text)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                    .setColor(Color.parseColor("#D03B3B"))
                    // Pre-Oreo devices use these; on newer ones the channel above decides sound and vibration.
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setDefaults(NotificationCompat.DEFAULT_ALL)
                    .setVibrate(VIBRATION)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setOnlyAlertOnce(false)
                    .setContentIntent(open(Intent(context, MainActivity::class.java), 2))
                    .setAutoCancel(true)
                    .build()
            NotificationManagerCompat.from(context).notify(ID_WARN, n)
        }

        /** For someone without Pro who has just reached the limit. Tapping it opens the plans. */
        @Suppress("MissingPermission")
        fun postLimitReached(
            count: Int,
            limit: Int,
        ) {
            if (!canNotify()) return
            val text = context.getString(R.string.notif_limit_text, count, limit)
            val plans =
                Intent(context, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_OPEN_PRO, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val n =
                NotificationCompat.Builder(context, CH_WARN)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(context.getString(R.string.notif_limit_title))
                    .setContentText(text)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(open(plans, 3))
                    .setAutoCancel(true)
                    .build()
            // Same id as the early warning, which it replaces.
            NotificationManagerCompat.from(context).notify(ID_WARN, n)
        }

        companion object {
            const val CH_HEALTH = "health"
            const val CH_WARN = "warn_loud"
            private const val CH_WARN_OLD = "warn"
            private val VIBRATION = longArrayOf(0, 400, 150, 400, 150, 700)
            const val ID_STOPPED = 100
            const val ID_WARN = 101
        }
    }
