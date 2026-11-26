package com.example

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.View
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.fragment.app.FragmentActivity
import com.example.ai.configureAppCheck
import com.example.analytics.StudioAnalyticsTracker
import com.example.notifications.GenerationNotificationManager
import com.example.ui.components.PixelAiTopBar
import com.example.ui.components.buildStudioUserAgent
import com.example.ui.theme.PixelAiTheme
import com.example.ui.theme.PixelIndigo
import com.example.ui.theme.PixelMagenta
import com.example.util.ShareHelper
import com.example.util.UrlPolicy
import com.example.viewmodel.WorkspaceTab

class WebViewActivity : FragmentActivity() {
  companion object {
    const val PIXEL_AI_URL = UrlPolicy.STUDIO_HOME_URL
  }

  private var webViewRef: WebView? = null
  private var activeTabState = WorkspaceTab.AI_STUDIO
  private var isAppLockedState = false
  private var showExitDialog by mutableStateOf(false)
  private var deepLinkTab by mutableStateOf<WorkspaceTab?>(null)
  private var deepLinkUrl by mutableStateOf<String?>(null)
  private var isDeviceOnline by mutableStateOf(true)
  private var offlineSnackbarTrigger by mutableIntStateOf(0)
  private var isConnectivityCallbackRegistered = false
  private var lastKnownOnline: Boolean? = null

  private val analyticsTracker by lazy { StudioAnalyticsTracker(applicationContext) }
  private val notificationManager by lazy { GenerationNotificationManager(applicationContext) }
  private val connectivityManager by lazy {
    getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
  }

  private val connectivityCallback =
    object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        updateConnectivityState(hasInternetCapability())
      }

      override fun onLost(network: Network) {
        updateConnectivityState(hasInternetCapability())
      }

      override fun onUnavailable() {
        updateConnectivityState(false)
      }

      override fun onCapabilitiesChanged(
        network: Network,
        networkCapabilities: NetworkCapabilities,
      ) {
        val online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        updateConnectivityState(online)
      }
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Configure Firebase App Check before Compose UI, ViewModels, or Firebase AI calls
    configureAppCheck(this, intent)

    handleNotificationIntent(intent)

    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
      navigationBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
    )

    onBackPressedDispatcher.addCallback(
      this,
      object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
          val webView = webViewRef
          when {
            isAppLockedState -> finish()
            showExitDialog -> showExitDialog = false
            activeTabState == WorkspaceTab.WEB_PORTAL && webView != null && webView.canGoBack() ->
              webView.goBack()
            else -> showExitDialog = true
          }
        }
      },
    )

    setContent {
      PixelAiTheme(darkTheme = false) {
        PixelAiAppScreen(
          requestedTab = deepLinkTab,
          requestedUrl = deepLinkUrl,
          offlineAlertTrigger = offlineSnackbarTrigger,
          isConnectivityOnline = isDeviceOnline,
          createWebView = ::initializePixelAiWebView,
          handleBackLocally = false,
          onWebViewInstance = { webViewRef = it },
          analyticsTracker = analyticsTracker,
          notificationManager = notificationManager,
          onActiveTabChanged = { activeTabState = it },
          onLockStateChanged = { locked ->
            isAppLockedState = locked
            if (locked) showExitDialog = false
          },
          onShareUrlAction = ::shareCurrentUrl,
          onShareWebSnapshotAction = ::shareCapturedWebView,
          onShareImageBitmapAction = ::shareCapturedBitmap,
        )

        if (showExitDialog && !isAppLockedState) {
          ExitConfirmationDialog(
            onConfirmExit = {
              analyticsTracker.logStudioAction("app_exit_confirmed")
              showExitDialog = false
              finish()
            },
            onDismiss = { showExitDialog = false },
          )
        }
      }
    }
  }

  override fun onStart() {
    super.onStart()
    registerConnectivityListener()
  }

  override fun onStop() {
    unregisterConnectivityListener()
    super.onStop()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleNotificationIntent(intent)
  }

  override fun onResume() {
    super.onResume()
    analyticsTracker.logScreenView("WebViewActivity", "WebViewActivity")
  }

  private fun registerConnectivityListener() {
    updateConnectivityState(hasInternetCapability())
    if (!isConnectivityCallbackRegistered) {
      runCatching {
        connectivityManager.registerDefaultNetworkCallback(connectivityCallback)
        isConnectivityCallbackRegistered = true
      }
    }
  }

  private fun unregisterConnectivityListener() {
    if (isConnectivityCallbackRegistered) {
      runCatching { connectivityManager.unregisterNetworkCallback(connectivityCallback) }
      isConnectivityCallbackRegistered = false
    }
  }

  private fun hasInternetCapability(): Boolean {
    val active = connectivityManager.activeNetwork ?: return false
    val caps = connectivityManager.getNetworkCapabilities(active) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }

  private fun updateConnectivityState(online: Boolean) {
    runOnUiThread {
      val previous = lastKnownOnline
      lastKnownOnline = online
      isDeviceOnline = online
      if (!online && (previous == null || previous)) {
        offlineSnackbarTrigger += 1
        analyticsTracker.logStudioAction("connectivity_offline_mode")
      }
    }
  }

  private fun handleNotificationIntent(incoming: Intent?) {
    if (incoming == null) return
    val tabExtra = incoming.getStringExtra(GenerationNotificationManager.EXTRA_OPEN_TAB)
    val targetUrlExtra = incoming.getStringExtra(GenerationNotificationManager.EXTRA_TARGET_URL)
    if (!targetUrlExtra.isNullOrBlank()) {
      deepLinkUrl = targetUrlExtra
      deepLinkTab = WorkspaceTab.WEB_PORTAL
    } else if (tabExtra == "web") {
      deepLinkTab = WorkspaceTab.WEB_PORTAL
    } else if (tabExtra == "ai") {
      deepLinkTab = WorkspaceTab.AI_STUDIO
    }
  }

  @SuppressLint("SetJavaScriptEnabled")
  private fun initializePixelAiWebView(context: Context): WebView {
    return WebView(context).apply {
      setBackgroundColor(AndroidColor.WHITE)
      setLayerType(View.LAYER_TYPE_HARDWARE, null)
      settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
        userAgentString =
          buildStudioUserAgent(
            baseUserAgent = WebSettings.getDefaultUserAgent(context),
            isDesktopMode = false,
          )
      }
    }
  }

  fun shareCurrentUrl(url: String, pageTitle: String? = null) {
    val targetUrl = url.trim().ifBlank { PIXEL_AI_URL }
    analyticsTracker.logStudioAction("share_url", targetUrl)
    val chooser =
      ShareHelper.createShareUrlIntent(
        url = targetUrl,
        title = pageTitle,
        chooserTitle = getString(R.string.share_chooser_title),
      )
    startActivity(chooser)
  }

  fun shareCapturedWebView(
    webView: WebView?,
    pageUrl: String?,
    pageTitle: String?,
    onResult: (Result<Unit>) -> Unit,
  ) {
    if (webView == null) {
      onResult(Result.failure(IllegalStateException("Web page is not ready to capture")))
      return
    }
    ShareHelper.captureWebViewBitmap(webView) { bitmap ->
      if (bitmap == null) {
        onResult(Result.failure(IllegalStateException("Unable to capture WebView content")))
        return@captureWebViewBitmap
      }
      val caption = ShareHelper.buildShareCaption(pageTitle, pageUrl)
      val shareResult =
        ShareHelper.saveBitmapToShareCache(this, bitmap, "marsbot_page").mapCatching { uri ->
          analyticsTracker.logAiFeatureUsed("share_capture", "webview_snapshot")
          val chooser =
            ShareHelper.createShareImageIntent(
              imageUri = uri,
              caption = caption,
              chooserTitle = getString(R.string.share_image_chooser_title),
            )
          startActivity(chooser)
        }
      onResult(shareResult)
    }
  }

  fun shareCapturedBitmap(
    bitmap: Bitmap,
    caption: String?,
    onResult: (Result<Unit>) -> Unit,
  ) {
    val shareResult =
      ShareHelper.saveBitmapToShareCache(this, bitmap, caption ?: "marsbot_art").mapCatching { uri ->
        analyticsTracker.logAiFeatureUsed("share_image", "captured_image")
        val chooser =
          ShareHelper.createShareImageIntent(
            imageUri = uri,
            caption = caption,
            chooserTitle = getString(R.string.share_image_chooser_title),
          )
        startActivity(chooser)
      }
    onResult(shareResult)
  }
}

@Composable
private fun ExitConfirmationDialog(
  onConfirmExit: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    icon = {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
        contentDescription = null,
        tint = PixelMagenta,
      )
    },
    title = {
      Text(
        text = stringResource(R.string.exit_dialog_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    text = {
      Text(
        text = stringResource(R.string.exit_dialog_message),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirmExit,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = PixelMagenta,
            contentColor = Color.White,
          ),
        modifier = Modifier.testTag("confirm_exit_button"),
      ) {
        Text(text = stringResource(R.string.exit_dialog_confirm))
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("cancel_exit_button"),
      ) {
        Text(text = stringResource(R.string.exit_dialog_cancel), color = PixelIndigo)
      }
    },
  )
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun WebViewActivityPreview() {
  PixelAiTheme(darkTheme = false) {
    PixelAiTopBar(
      activeTab = WorkspaceTab.WEB_PORTAL,
      title = "MarsBot",
      currentUrl = WebViewActivity.PIXEL_AI_URL,
      serverHomeUrl = WebViewActivity.PIXEL_AI_URL,
      progress = 58,
      canGoBack = true,
      canGoForward = false,
      isOnline = true,
      isDesktopMode = false,
      isForceWhitePage = true,
      alertsReady = true,
      isAppLockEnabled = true,
      onSelectTab = {},
      onOpenServerConfig = {},
      onToggleAppLock = {},
      onLockNow = {},
      onBack = {},
      onForward = {},
      onReload = {},
      onHome = {},
      onToggleFullscreen = {},
      onOpenShareSheet = {},
      onShareUrl = {},
      onShareSnapshot = {},
      onOpenInBrowser = {},
      onToggleDesktopMode = {},
      onToggleForceWhitePage = {},
      onClearCache = {},
    )
  }
}
