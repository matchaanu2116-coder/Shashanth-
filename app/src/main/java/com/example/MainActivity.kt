package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.WebView
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.analytics.StudioAnalyticsTracker
import com.example.notifications.GenerationNotificationManager
import com.example.security.BiometricAvailability
import com.example.security.BiometricLockManager
import com.example.ui.components.BiometricLockOverlay
import com.example.ui.components.ImmersiveFloatingControls
import com.example.ui.components.InitialLoadingOverlay
import com.example.ui.components.MarsBotAiScreen
import com.example.ui.components.OfflineErrorOverlay
import com.example.ui.components.PixelAiTopBar
import com.example.ui.components.PixelAiWebView
import com.example.ui.components.ServerAndPushConfigDialog
import com.example.ui.components.ShareContentDialog
import com.example.ui.theme.PixelAiTheme
import com.example.ui.theme.PixelIndigo
import com.example.ui.theme.StudioBorderLight
import com.example.ui.theme.StudioInk
import com.example.util.DownloadedFileInfo
import com.example.util.HapticFeedbackHelper
import com.example.util.ShareHelper
import com.example.util.UrlPolicy
import com.example.util.WebDownloadHelper
import com.example.viewmodel.MarsBotAiViewModel
import com.example.viewmodel.PixelAiViewModel
import com.example.viewmodel.WorkspaceTab
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
  companion object {
    const val PIXEL_STUDIO_URL = UrlPolicy.STUDIO_HOME_URL
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Configure Firebase App Check before UI, ViewModels, or Firebase calls
    configureAppCheck(this, intent)

    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
      navigationBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
    )
    setContent {
      PixelAiTheme(darkTheme = false) {
        PixelAiAppScreen(
          createWebView = ::initializeStudioWebView,
        )
      }
    }
  }

  @SuppressLint("SetJavaScriptEnabled")
  private fun initializeStudioWebView(context: Context): WebView {
    return WebView(context).apply {
      setBackgroundColor(AndroidColor.WHITE)
      setLayerType(View.LAYER_TYPE_HARDWARE, null)
      settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PixelAiAppScreen(
  viewModel: PixelAiViewModel = viewModel(),
  aiViewModel: MarsBotAiViewModel = viewModel(),
  requestedTab: WorkspaceTab? = null,
  requestedUrl: String? = null,
  offlineAlertTrigger: Int = 0,
  isConnectivityOnline: Boolean = true,
  createWebView: (Context) -> WebView = { WebView(it) },
  handleBackLocally: Boolean = true,
  onWebViewInstance: (WebView) -> Unit = {},
  analyticsTracker: StudioAnalyticsTracker? = null,
  notificationManager: GenerationNotificationManager? = null,
  onActiveTabChanged: (WorkspaceTab) -> Unit = {},
  onLockStateChanged: (Boolean) -> Unit = {},
  onShareUrlAction: ((url: String, title: String?) -> Unit)? = null,
  onShareWebSnapshotAction: ((webView: WebView?, url: String?, title: String?, onResult: (Result<Unit>) -> Unit) -> Unit)? = null,
  onShareImageBitmapAction: ((bitmap: Bitmap, caption: String?, onResult: (Result<Unit>) -> Unit) -> Unit)? = null,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val aiUiState by aiViewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val view = LocalView.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val pullToRefreshState = rememberPullToRefreshState()
  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var showServerPushDialog by remember { mutableStateOf(false) }
  var showShareChooserDialog by remember { mutableStateOf(false) }
  var promptInFlight by remember { mutableStateOf(false) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      viewModel.refreshNotificationPermissionState()
      if (granted) {
        scope.launch {
          snackbarHostState.showSnackbar(context.getString(R.string.snackbar_notifications_enabled))
        }
      }
    }

  val launchUnlockPrompt: () -> Unit = {
    val activity = BiometricLockManager.findFragmentActivity(context)
    if (activity != null && !promptInFlight) {
      promptInFlight = true
      BiometricLockManager.showPrompt(
        activity = activity,
        title = context.getString(R.string.lock_screen_prompt_title),
        subtitle = context.getString(R.string.lock_screen_prompt_subtitle),
        cancelButtonText = context.getString(R.string.action_cancel),
        onSuccess = {
          promptInFlight = false
          HapticFeedbackHelper.performConfirm(view)
          analyticsTracker?.logStudioAction("biometric_unlock_success")
          viewModel.onBiometricUnlockSucceeded()
        },
        onError = { errorCode, message ->
          promptInFlight = false
          analyticsTracker?.logStudioAction("biometric_unlock_error", errorCode.toString())
          val friendly =
            when (errorCode) {
              BiometricPrompt.ERROR_USER_CANCELED,
              BiometricPrompt.ERROR_NEGATIVE_BUTTON,
              BiometricPrompt.ERROR_CANCELED -> null
              else -> message.takeIf { it.isNotBlank() }
            }
          viewModel.onBiometricUnlockFailed(friendly)
        },
        onFailedAttempt = {
          HapticFeedbackHelper.performReject(view)
          viewModel.onBiometricUnlockFailed("Biometric not recognized. Please try again.")
        },
      )
    }
  }

  val toggleAppLockSetting: (Boolean) -> Unit = { desiredEnabled ->
    viewModel.refreshBiometricAvailability()
    val availability = BiometricLockManager.checkAvailability(context)
    val activity = BiometricLockManager.findFragmentActivity(context)
    if (desiredEnabled && availability != BiometricAvailability.AVAILABLE) {
      scope.launch {
        snackbarHostState.showSnackbar(context.getString(R.string.lock_unavailable_message))
      }
    } else if (activity != null && !promptInFlight) {
      promptInFlight = true
      BiometricLockManager.showPrompt(
        activity = activity,
        title =
          context.getString(
            if (desiredEnabled) R.string.lock_enable_prompt_title
            else R.string.lock_disable_prompt_title
          ),
        subtitle =
          context.getString(
            if (desiredEnabled) R.string.lock_enable_prompt_subtitle
            else R.string.lock_disable_prompt_subtitle
          ),
        cancelButtonText = context.getString(R.string.action_cancel),
        onSuccess = {
          promptInFlight = false
          HapticFeedbackHelper.performConfirm(view)
          viewModel.setAppLockEnabled(desiredEnabled)
          analyticsTracker?.logStudioAction(
            "biometric_lock_toggled",
            if (desiredEnabled) "enabled" else "disabled",
          )
          scope.launch {
            snackbarHostState.showSnackbar(
              context.getString(
                if (desiredEnabled) R.string.snackbar_lock_enabled
                else R.string.snackbar_lock_disabled
              )
            )
          }
        },
        onError = { _, message ->
          promptInFlight = false
          if (message.isNotBlank()) {
            scope.launch { snackbarHostState.showSnackbar(message) }
          }
        },
        onFailedAttempt = {
          HapticFeedbackHelper.performReject(view)
        },
      )
    }
  }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      val activity = BiometricLockManager.findFragmentActivity(context)
      when (event) {
        Lifecycle.Event.ON_START -> viewModel.refreshBiometricAvailability()
        Lifecycle.Event.ON_STOP -> {
          if (activity?.isChangingConfigurations != true) {
            viewModel.onAppBackgrounded()
          }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
      permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  LaunchedEffect(uiState.isAppLocked) {
    onLockStateChanged(uiState.isAppLocked)
    if (uiState.isAppLocked) {
      launchUnlockPrompt()
    }
  }

  LaunchedEffect(requestedTab, requestedUrl) {
    if (requestedTab != null) {
      viewModel.selectTab(requestedTab)
    }
    if (!requestedUrl.isNullOrBlank()) {
      viewModel.updateServerUrl(requestedUrl)
      viewModel.selectTab(WorkspaceTab.WEB_PORTAL)
      webViewRef?.loadUrl(UrlPolicy.normalizeServerUrl(requestedUrl))
    }
  }

  LaunchedEffect(offlineAlertTrigger, uiState.isAppLocked) {
    if (offlineAlertTrigger > 0 && !uiState.isAppLocked) {
      snackbarHostState.showSnackbar(
        message = context.getString(R.string.snackbar_offline_mode),
        duration = SnackbarDuration.Short,
      )
    }
  }

  LaunchedEffect(isConnectivityOnline) {
    if (isConnectivityOnline) {
      val current = snackbarHostState.currentSnackbarData
      if (current?.visuals?.message == context.getString(R.string.snackbar_offline_mode)) {
        current.dismiss()
      }
    }
  }

  LaunchedEffect(uiState.activeTab) {
    onActiveTabChanged(uiState.activeTab)
  }

  BackHandler(
    enabled =
      handleBackLocally &&
        !uiState.isAppLocked &&
        uiState.activeTab == WorkspaceTab.WEB_PORTAL &&
        uiState.canGoBack
  ) {
    webViewRef?.goBack()
  }

  val openExternal: (String) -> Unit = { url ->
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(intent) }.onFailure {
      scope.launch {
        snackbarHostState.showSnackbar(context.getString(R.string.snackbar_no_browser))
      }
    }
  }

  val shareText: (String) -> Unit = { text ->
    ShareHelper.shareUrl(context, text, uiState.pageTitle)
  }

  val handleShareUrl: () -> Unit = {
    val targetUrl = uiState.currentUrl
    if (onShareUrlAction != null) {
      onShareUrlAction(targetUrl, uiState.pageTitle)
    } else {
      analyticsTracker?.logStudioAction("share_url", targetUrl)
      ShareHelper.shareUrl(context, targetUrl, uiState.pageTitle)
    }
  }

  val handleShareSnapshot: () -> Unit = {
    val onFailureNotify: (Result<Unit>) -> Unit = { result ->
      result.onFailure { err ->
        scope.launch {
          snackbarHostState.showSnackbar(
            context.getString(R.string.snackbar_share_failed, err.message ?: "Capture failed")
          )
        }
      }
    }
    if (onShareWebSnapshotAction != null) {
      onShareWebSnapshotAction(webViewRef, uiState.currentUrl, uiState.pageTitle, onFailureNotify)
    } else {
      analyticsTracker?.logAiFeatureUsed("share_capture", "webview_snapshot")
      ShareHelper.shareWebViewSnapshot(
        context = context,
        webView = webViewRef,
        pageUrl = uiState.currentUrl,
        pageTitle = uiState.pageTitle,
        onComplete = onFailureNotify,
      )
    }
  }

  val handleShareBitmap: (Bitmap, String) -> Unit = { bitmap, prompt ->
    val onFailureNotify: (Result<Unit>) -> Unit = { result ->
      result.onFailure { err ->
        scope.launch {
          snackbarHostState.showSnackbar(
            context.getString(R.string.snackbar_share_failed, err.message ?: "Share failed")
          )
        }
      }
    }
    if (onShareImageBitmapAction != null) {
      onShareImageBitmapAction(bitmap, prompt, onFailureNotify)
    } else {
      analyticsTracker?.logAiFeatureUsed("share_image", "ai_studio")
      onFailureNotify(ShareHelper.shareBitmap(context, bitmap, caption = prompt, labelHint = prompt))
    }
  }

  val shareExportedFile: (DownloadedFileInfo) -> Unit = { info ->
    val shareIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = info.mimeType
        putExtra(Intent.EXTRA_STREAM, info.shareUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(
      Intent.createChooser(shareIntent, context.getString(R.string.share_file_chooser_title))
    )
  }

  LaunchedEffect(uiState.lastDownloadedFile) {
    val fileInfo = uiState.lastDownloadedFile ?: return@LaunchedEffect
    val result =
      snackbarHostState.showSnackbar(
        message = context.getString(R.string.snackbar_file_saved, fileInfo.fileName),
        actionLabel = context.getString(R.string.action_share),
        duration = SnackbarDuration.Long,
      )
    if (result == SnackbarResult.ActionPerformed) {
      shareExportedFile(fileInfo)
    }
    viewModel.dismissDownloadedFile()
  }

  val showErrorOverlay = uiState.activeTab == WorkspaceTab.WEB_PORTAL && uiState.errorState != null
  val alertsReady = uiState.alertsEnabled && uiState.hasNotificationPermission

  Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
    Scaffold(
      modifier = Modifier.fillMaxSize().background(Color.White),
      containerColor = Color.White,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier =
            Modifier.windowInsetsPadding(WindowInsets.navigationBars)
              .testTag("app_snackbar_host"),
        ) { snackbarData ->
          Snackbar(
            snackbarData = snackbarData,
            containerColor = Color.White,
            contentColor = StudioInk,
            actionColor = PixelIndigo,
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                .border(BorderStroke(1.dp, StudioBorderLight), RoundedCornerShape(14.dp)),
          )
        }
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier.fillMaxSize().background(Color.White).padding(innerPadding)
      ) {
        val hideTopBar = uiState.activeTab == WorkspaceTab.WEB_PORTAL && uiState.isImmersiveMode
        AnimatedVisibility(
          visible = !hideTopBar,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically(),
        ) {
          PixelAiTopBar(
            activeTab = uiState.activeTab,
            title = uiState.pageTitle,
            currentUrl = uiState.currentUrl,
            serverHomeUrl = uiState.serverHomeUrl,
            progress = uiState.progress,
            canGoBack = uiState.canGoBack,
            canGoForward = uiState.canGoForward,
            isOnline = uiState.isOnline,
            isDesktopMode = uiState.isDesktopMode,
            isForceWhitePage = uiState.isForceWhitePage,
            alertsReady = alertsReady,
            isAppLockEnabled = uiState.isAppLockEnabled,
            onSelectTab = { tab ->
              analyticsTracker?.logStudioAction("switch_tab", tab.name.lowercase())
              viewModel.selectTab(tab)
            },
            onOpenServerConfig = { showServerPushDialog = true },
            onToggleAppLock = { toggleAppLockSetting(!uiState.isAppLockEnabled) },
            onLockNow = {
              analyticsTracker?.logStudioAction("biometric_lock_manual")
              viewModel.lockAppNow()
            },
            onBack = { webViewRef?.goBack() },
            onForward = { webViewRef?.goForward() },
            onReload = {
              analyticsTracker?.logStudioAction("reload")
              viewModel.clearError()
              webViewRef?.reload()
            },
            onHome = {
              analyticsTracker?.logStudioAction("home")
              viewModel.clearError()
              viewModel.selectTab(WorkspaceTab.WEB_PORTAL)
              webViewRef?.loadUrl(uiState.serverHomeUrl)
            },
            onToggleFullscreen = {
              val nextMode = if (!uiState.isImmersiveMode) "immersive" else "standard"
              analyticsTracker?.setUserProperty("app_interface_mode", nextMode)
              analyticsTracker?.logStudioAction("toggle_immersive", nextMode)
              viewModel.toggleImmersiveMode()
            },
            onOpenShareSheet = { showShareChooserDialog = true },
            onShareUrl = handleShareUrl,
            onShareSnapshot = handleShareSnapshot,
            onOpenInBrowser = {
              analyticsTracker?.logStudioAction("open_browser", uiState.currentUrl)
              openExternal(uiState.currentUrl)
            },
            onToggleDesktopMode = {
              analyticsTracker?.logStudioAction("toggle_desktop_mode", (!uiState.isDesktopMode).toString())
              viewModel.toggleDesktopMode()
            },
            onToggleForceWhitePage = {
              analyticsTracker?.logStudioAction("toggle_white_page", (!uiState.isForceWhitePage).toString())
              viewModel.toggleForceWhitePage()
            },
            onClearCache = {
              analyticsTracker?.logStudioAction("clear_cache")
              webViewRef?.clearCache(true)
              scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.snackbar_cache_cleared))
              }
              webViewRef?.reload()
            },
          )
        }

        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxWidth()
              .background(Color.White)
              .then(
                if (hideTopBar) Modifier.windowInsetsPadding(WindowInsets.statusBars)
                else Modifier
              )
              .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
          when (uiState.activeTab) {
            WorkspaceTab.AI_STUDIO -> {
              MarsBotAiScreen(
                uiState = aiUiState,
                onSelectTool = aiViewModel::selectTool,
                onChatPromptChange = aiViewModel::updateChatPrompt,
                onSendChat = aiViewModel::sendChatPrompt,
                onClearChat = aiViewModel::clearChat,
                onImagePromptChange = aiViewModel::updateImagePrompt,
                onSetImageReference = aiViewModel::setImageReferenceBitmap,
                onGenerateImage = aiViewModel::generateImage,
                onSaveGeneratedImage = { bitmap, prompt ->
                  WebDownloadHelper.saveBitmapPng(context, bitmap, prompt)
                    .onSuccess { info ->
                      analyticsTracker?.logAiFeatureUsed("export_artwork", "native_save")
                      viewModel.onFileDownloaded(info)
                    }
                    .onFailure { err ->
                      scope.launch {
                        snackbarHostState.showSnackbar(
                          context.getString(
                            R.string.snackbar_file_failed,
                            err.message ?: "Unknown error",
                          )
                        )
                      }
                    }
                },
                onShareGeneratedImage = handleShareBitmap,
                onShareText = shareText,
                onSetVisionBitmap = aiViewModel::setVisionBitmap,
                onVisionPromptChange = aiViewModel::updateVisionPrompt,
                onAnalyzeVision = aiViewModel::analyzeVisionImage,
                onSelectWriterMode = aiViewModel::selectWriterMode,
                onWriterInputChange = aiViewModel::updateWriterInput,
                onRunWriter = aiViewModel::runWriterStudio,
                onDismissNotificationBanner = aiViewModel::dismissNotificationBanner,
                onOpenPushSettings = { showServerPushDialog = true },
              )
            }

            WorkspaceTab.WEB_PORTAL -> {
              PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = {
                  analyticsTracker?.logStudioAction("swipe_refresh")
                  viewModel.onRefreshStarted()
                  webViewRef?.reload()
                },
                state = pullToRefreshState,
                indicator = {
                  PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = uiState.isRefreshing,
                    containerColor = Color.White,
                    color = PixelIndigo,
                    modifier = Modifier.align(Alignment.TopCenter),
                  )
                },
                modifier = Modifier.fillMaxSize().testTag("swipe_refresh_layout"),
              ) {
                PixelAiWebView(
                  initialUrl = uiState.serverHomeUrl,
                  isDesktopMode = uiState.isDesktopMode,
                  isForceWhitePage = uiState.isForceWhitePage,
                  analyticsTracker = analyticsTracker,
                  notificationManager = notificationManager,
                  webViewFactory = createWebView,
                  onWebViewReady = { webView ->
                    webViewRef = webView
                    onWebViewInstance(webView)
                  },
                  onPageStarted = viewModel::onPageStarted,
                  onProgressChanged = viewModel::onProgressChanged,
                  onPageFinished = { url, canBack, canForward ->
                    viewModel.onPageFinished(url, canBack, canForward)
                    if (!url.isNullOrBlank()) {
                      analyticsTracker?.logPageLoaded(url, uiState.pageTitle)
                    }
                  },
                  onReceivedTitle = viewModel::onReceivedTitle,
                  onNavigationHistoryUpdated = viewModel::onNavigationHistoryUpdated,
                  onWebError = viewModel::onWebError,
                  onOpenExternalUrl = openExternal,
                  onHttpDownload = { fileName ->
                    analyticsTracker?.logAiFeatureUsed("export_artwork", "http_download")
                    scope.launch {
                      snackbarHostState.showSnackbar(
                        context.getString(R.string.snackbar_download_started, fileName)
                      )
                    }
                  },
                  onExportedFile = { result ->
                    result
                      .onSuccess { info ->
                        analyticsTracker?.logAiFeatureUsed("export_artwork", "blob_export")
                        viewModel.onFileDownloaded(info)
                      }
                      .onFailure { err ->
                        scope.launch {
                          snackbarHostState.showSnackbar(
                            context.getString(
                              R.string.snackbar_file_failed,
                              err.message ?: "Unknown error",
                            )
                          )
                        }
                      }
                  },
                  modifier = Modifier.fillMaxSize(),
                )
              }

              if (showErrorOverlay) {
                OfflineErrorOverlay(
                  isOnline = uiState.isOnline,
                  serverUrl = uiState.serverHomeUrl,
                  errorState = uiState.errorState,
                  onRetry = {
                    viewModel.clearError()
                    val target = uiState.errorState?.failingUrl?.takeIf { it.isNotBlank() }
                    if (target != null && webViewRef?.url == null) {
                      webViewRef?.loadUrl(target)
                    } else {
                      webViewRef?.reload()
                    }
                  },
                  onOpenAiStudio = {
                    viewModel.clearError()
                    viewModel.selectTab(WorkspaceTab.AI_STUDIO)
                  },
                  onOpenInBrowser = { openExternal(uiState.currentUrl) },
                )
              }

              InitialLoadingOverlay(
                visible = !uiState.isInitialLoadComplete && !showErrorOverlay,
                progress = uiState.progress,
              )

              if (uiState.isImmersiveMode && uiState.progress in 1..99 && !showErrorOverlay) {
                val immersiveProgress by
                  animateFloatAsState(
                    targetValue = (uiState.progress.coerceIn(0, 100)) / 100f,
                    animationSpec = tween(durationMillis = 180),
                    label = "immersive_loading_progress",
                  )
                LinearProgressIndicator(
                  progress = { immersiveProgress },
                  modifier =
                    Modifier.align(Alignment.TopCenter)
                      .fillMaxWidth()
                      .height(3.5.dp)
                      .testTag("webview_progress_indicator"),
                  color = PixelIndigo,
                  trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
              }

              if (uiState.isImmersiveMode && !showErrorOverlay) {
                ImmersiveFloatingControls(
                  canGoBack = uiState.canGoBack,
                  onBack = { webViewRef?.goBack() },
                  onReload = {
                    viewModel.clearError()
                    webViewRef?.reload()
                  },
                  onShare = { showShareChooserDialog = true },
                  onExitImmersive = { viewModel.toggleImmersiveMode() },
                  modifier = Modifier.align(Alignment.TopEnd),
                )
              }
            }
          }
        }
      }
    }

    if (uiState.isAppLocked) {
      BiometricLockOverlay(
        errorMessage = uiState.lockErrorMessage,
        onUnlockClick = launchUnlockPrompt,
      )
    }
  }

  if (showServerPushDialog && !uiState.isAppLocked) {
    ServerAndPushConfigDialog(
      currentServerUrl = uiState.serverHomeUrl,
      fcmToken = uiState.fcmToken,
      isTopicSubscribed = uiState.isTopicSubscribed,
      alertsEnabled = uiState.alertsEnabled,
      hasNotificationPermission = uiState.hasNotificationPermission,
      isAppLockEnabled = uiState.isAppLockEnabled,
      biometricAvailability = uiState.biometricAvailability,
      onToggleAppLock = toggleAppLockSetting,
      onSaveServerUrl = { newUrl ->
        val normalized = viewModel.updateServerUrl(newUrl)
        viewModel.selectTab(WorkspaceTab.WEB_PORTAL)
        webViewRef?.loadUrl(normalized)
        showServerPushDialog = false
        scope.launch {
          snackbarHostState.showSnackbar(
            context.getString(R.string.snackbar_server_updated, normalized)
          )
        }
      },
      onToggleAlerts = viewModel::setAlertsEnabled,
      onRequestNotificationPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
      },
      onCopyToken = { token ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("MarsBot FCM Token", token))
        scope.launch {
          snackbarHostState.showSnackbar(context.getString(R.string.snackbar_token_copied))
        }
      },
      onSendTestAlert = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.hasNotificationPermission) {
          permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
          viewModel.sendTestCompletionAlert()
        }
      },
      onDismiss = { showServerPushDialog = false },
    )
  }

  if (showShareChooserDialog && !uiState.isAppLocked) {
    ShareContentDialog(
      currentUrl = uiState.currentUrl,
      canShareCapturedImage = uiState.activeTab == WorkspaceTab.WEB_PORTAL && webViewRef != null,
      onShareUrl = {
        showShareChooserDialog = false
        handleShareUrl()
      },
      onShareCapturedImage = {
        showShareChooserDialog = false
        handleShareSnapshot()
      },
      onDismiss = { showShareChooserDialog = false },
    )
  }
}
