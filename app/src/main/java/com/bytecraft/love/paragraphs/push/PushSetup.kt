package com.bytecraft.love.paragraphs.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.bytecraft.love.paragraphs.BuildConfig
import com.bytecraft.love.paragraphs.R
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging

/**
 * FCM setup, called from Application.onCreate. Without app/google-services.json there is no FirebaseApp,
 * so nothing here touches Firebase and the app runs as before. With it: the app's notification channel
 * and the `all` topic.
 */
object PushSetup {
    const val TOPIC_ALL = "all"

    fun init(context: Context) {
        createChannel(context)
        if (!BuildConfig.FIREBASE_CONFIGURED) return
        if (FirebaseApp.getApps(context).isEmpty()) return
        runCatching { FirebaseMessaging.getInstance().subscribeToTopic(TOPIC_ALL) }
    }

    fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            context.getString(R.string.notification_channel_id),
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = context.getString(R.string.notification_channel_description) }
        manager.createNotificationChannel(channel)
    }
}
