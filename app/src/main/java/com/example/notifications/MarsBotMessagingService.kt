package com.example.notifications

import android.util.Log
import com.example.R
import com.example.analytics.StudioAnalyticsTracker
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class MarsBotMessagingService : FirebaseMessagingService() {
  override fun onNewToken(token: String) {
    super.onNewToken(token)
    Log.d(TAG, "Refreshed FCM registration token")
    FcmTokenStore.saveToken(applicationContext, token)
    GenerationNotificationManager(applicationContext).syncFcmTokenAndSubscription()
  }

  override fun onMessageReceived(remoteMessage: RemoteMessage) {
    super.onMessageReceived(remoteMessage)
    val data = remoteMessage.data
    val feature = data["feature"] ?: data["ai_feature"] ?: "MarsBot AI"
    val title =
      remoteMessage.notification?.title
        ?: data["title"]
        ?: getString(R.string.fcm_default_title)
    val body =
      remoteMessage.notification?.body
        ?: data["body"]
        ?: data["message"]
        ?: getString(R.string.fcm_default_body)
    val targetUrl = data["target_url"] ?: data["url"]
    val openTab = data["tab"] ?: if (!targetUrl.isNullOrBlank()) "web" else "ai"

    StudioAnalyticsTracker(applicationContext).logRawEvent(
      name = "fcm_notification_received",
      jsonParams =
        """{"feature":"${feature.replace("\"", "")}","has_url":${!targetUrl.isNullOrBlank()}}""",
    )

    GenerationNotificationManager(applicationContext).showGenerationNotification(
      title = title,
      body = body,
      featureName = feature,
      openTab = openTab,
      targetUrl = targetUrl,
    )
  }

  companion object {
    private const val TAG = "MarsBotFcmService"
  }
}
