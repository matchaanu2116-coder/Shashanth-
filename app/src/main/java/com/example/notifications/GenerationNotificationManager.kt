package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.webkit.JavascriptInterface
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.WebViewActivity
import com.google.firebase.messaging.FirebaseMessaging
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object FcmTokenStore {
  private const val PREFS_NAME = "marsbot_fcm_prefs"
  private const val KEY_FCM_TOKEN = "fcm_token"
  private const val KEY_ALERTS_ENABLED = "ai_completion_alerts_enabled"
  private const val KEY_TOPIC_SUBSCRIBED = "topic_ai_updates_subscribed"

  private val _token = MutableStateFlow<String?>(null)
  val token: StateFlow<String?> = _token.asStateFlow()

  private val _isTopicSubscribed = MutableStateFlow(false)
  val isTopicSubscribed: StateFlow<Boolean> = _isTopicSubscribed.asStateFlow()

  fun loadPersistedToken(context: Context): String? {
    val saved =
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_FCM_TOKEN, null)
    if (!saved.isNullOrBlank()) {
      _token.value = saved
    }
    _isTopicSubscribed.value =
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getBoolean(KEY_TOPIC_SUBSCRIBED, false)
    return saved
  }

  fun saveToken(context: Context, newToken: String) {
    context
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_FCM_TOKEN, newToken)
      .apply()
    _token.value = newToken
  }

  fun isCompletionAlertsEnabled(context: Context): Boolean =
    context
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_ALERTS_ENABLED, true)

  fun setCompletionAlertsEnabled(context: Context, enabled: Boolean) {
    context
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_ALERTS_ENABLED, enabled)
      .apply()
  }

  fun setTopicSubscribed(context: Context, subscribed: Boolean) {
    context
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_TOPIC_SUBSCRIBED, subscribed)
      .apply()
    _isTopicSubscribed.value = subscribed
  }
}

class GenerationNotificationManager(context: Context) {
  private val appContext = context.applicationContext

  init {
    ensureNotificationChannel()
    FcmTokenStore.loadPersistedToken(appContext)
  }

  fun ensureNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channelId = appContext.getString(R.string.fcm_channel_id)
      val channelName = appContext.getString(R.string.fcm_channel_name)
      val channelDesc = appContext.getString(R.string.fcm_channel_description)
      val channel =
        NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH).apply {
          description = channelDesc
          enableLights(true)
          enableVibration(true)
        }
      val manager = appContext.getSystemService(NotificationManager::class.java)
      manager?.createNotificationChannel(channel)
    }
  }

  fun syncFcmTokenAndSubscription() {
    runCatching {
      val messaging = FirebaseMessaging.getInstance()
      messaging.token.addOnCompleteListener { task ->
        if (task.isSuccessful) {
          val token = task.result
          if (!token.isNullOrBlank()) {
            FcmTokenStore.saveToken(appContext, token)
            Log.d(TAG, "FCM registration token synced.")
          }
        } else {
          Log.w(TAG, "Unable to fetch FCM token", task.exception)
        }
      }
      messaging.subscribeToTopic(TOPIC_AI_GENERATION_UPDATES).addOnCompleteListener { task ->
        if (task.isSuccessful) {
          FcmTokenStore.setTopicSubscribed(appContext, true)
          Log.d(TAG, "Subscribed to FCM topic: $TOPIC_AI_GENERATION_UPDATES")
        } else {
          Log.w(TAG, "Topic subscription failed", task.exception)
        }
      }
    }.onFailure { err ->
      Log.w(TAG, "FirebaseMessaging initialization skipped", err)
    }
  }

  fun hasNotificationPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun showGenerationNotification(
    title: String,
    body: String,
    featureName: String = "ai_studio",
    openTab: String? = null,
    targetUrl: String? = null,
  ): Boolean {
    if (!hasNotificationPermission()) return false
    if (!FcmTokenStore.isCompletionAlertsEnabled(appContext)) return false

    ensureNotificationChannel()
    val channelId = appContext.getString(R.string.fcm_channel_id)

    val launchIntent =
      Intent(appContext, WebViewActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_NOTIFICATION_FEATURE, featureName)
        if (!openTab.isNullOrBlank()) putExtra(EXTRA_OPEN_TAB, openTab)
        if (!targetUrl.isNullOrBlank()) putExtra(EXTRA_TARGET_URL, targetUrl)
      }

    val notificationId = nextNotificationId.incrementAndGet()
    val pendingIntent =
      PendingIntent.getActivity(
        appContext,
        notificationId,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(appContext, channelId)
        .setSmallIcon(android.R.drawable.stat_notify_chat)
        .setColor(ContextCompat.getColor(appContext, R.color.marsbot_accent))
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    return runCatching {
      NotificationManagerCompat.from(appContext).notify(notificationId, notification)
      true
    }.getOrElse {
      Log.w(TAG, "Failed to post notification", it)
      false
    }
  }

  companion object {
    private const val TAG = "MarsBotFCM"
    const val TOPIC_AI_GENERATION_UPDATES = "ai_generation_updates"
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val EXTRA_TARGET_URL = "extra_target_url"
    const val EXTRA_NOTIFICATION_FEATURE = "extra_notification_feature"
    private val nextNotificationId = AtomicInteger(1000)
  }
}

class MarsBotMessagingBridge(
  private val context: Context,
  private val notificationManager: GenerationNotificationManager,
) {
  @JavascriptInterface
  fun getFcmToken(): String = FcmTokenStore.token.value.orEmpty()

  @JavascriptInterface
  fun areNotificationsEnabled(): Boolean =
    notificationManager.hasNotificationPermission() &&
      FcmTokenStore.isCompletionAlertsEnabled(context)

  @JavascriptInterface
  fun notifyGenerationComplete(featureName: String?, summary: String?): Boolean {
    val cleanFeature = featureName?.takeIf { it.isNotBlank() } ?: "MarsBot AI"
    val cleanBody =
      summary?.takeIf { it.isNotBlank() }
        ?: context.getString(R.string.fcm_default_body)
    return notificationManager.showGenerationNotification(
      title = "$cleanFeature Complete",
      body = cleanBody,
      featureName = cleanFeature,
      openTab = "web",
    )
  }

  companion object {
    const val JS_BRIDGE_NAME = "MarsBotMessaging"
  }
}
