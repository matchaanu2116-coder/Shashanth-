package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Message
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollDispatcher
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.analytics.AnalyticsWebInterface
import com.example.analytics.StudioAnalyticsTracker
import com.example.notifications.GenerationNotificationManager
import com.example.notifications.MarsBotMessagingBridge
import com.example.util.DownloadedFileInfo
import com.example.util.PixelAiJsBridge
import com.example.util.UrlAction
import com.example.util.UrlPolicy
import com.example.util.WebDownloadHelper
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val DESKTOP_USER_AGENT =
  "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

const val CUSTOM_USER_AGENT_TOKEN = "MarsBot-Android-App"

fun buildStudioUserAgent(baseUserAgent: String, isDesktopMode: Boolean): String {
  val base = if (isDesktopMode) DESKTOP_USER_AGENT else baseUserAgent
  return if (base.contains(CUSTOM_USER_AGENT_TOKEN)) base else "$base $CUSTOM_USER_AGENT_TOKEN"
}

private const val LIGHT_PREFERENCE_SCRIPT =
  """
  (function() {
    try {
      if (document.documentElement) {
        document.documentElement.style.colorScheme = 'light';
        document.documentElement.classList.remove('dark');
      }
      if (document.body) {
        document.body.classList.remove('dark');
      }
      if (window.localStorage && !window.localStorage.getItem('theme')) {
        window.localStorage.setItem('theme', 'light');
      }
    } catch (e) {}
  })();
  """

private const val FORCE_WHITE_PAGE_SCRIPT =
  """
  (function() {
    try {
      if (document.documentElement) {
        document.documentElement.style.colorScheme = 'light';
        document.documentElement.classList.remove('dark');
      }
      if (document.body) {
        document.body.classList.remove('dark');
      }
    } catch (e) {}
    var styleId = '__pixel_ai_white_override';
    var existing = document.getElementById(styleId);
    if (!existing) {
      var style = document.createElement('style');
      style.id = styleId;
      style.textContent =
        'html, body, main, header, nav, footer, section, #root, #__next, [data-theme="dark"], .dark { ' +
        'background-color: #ffffff !important; background-image: none !important; color: #0f172a !important; }';
      (document.head || document.documentElement).appendChild(style);
    }
  })();
  """

private const val REMOVE_FORCE_WHITE_SCRIPT =
  """
  (function() {
    var existing = document.getElementById('__pixel_ai_white_override');
    if (existing) existing.remove();
  })();
  """

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PixelAiWebView(
  initialUrl: String,
  isDesktopMode: Boolean,
  isForceWhitePage: Boolean = true,
  analyticsTracker: StudioAnalyticsTracker? = null,
  notificationManager: GenerationNotificationManager? = null,
  webViewFactory: (android.content.Context) -> WebView = { WebView(it) },
  onWebViewReady: (WebView) -> Unit,
  onPageStarted: (url: String?, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
  onProgressChanged: (Int) -> Unit,
  onPageFinished: (url: String?, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
  onReceivedTitle: (String?) -> Unit,
  onNavigationHistoryUpdated: (canGoBack: Boolean, canGoForward: Boolean) -> Unit,
  onWebError: (errorCode: Int, description: String, failingUrl: String) -> Unit,
  onOpenExternalUrl: (String) -> Unit,
  onHttpDownload: (fileName: String) -> Unit,
  onExportedFile: (Result<DownloadedFileInfo>) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val coroutineScope = rememberCoroutineScope()
  val nestedScrollDispatcher = remember { NestedScrollDispatcher() }
  val noopNestedScrollConnection = remember { object : NestedScrollConnection {} }

  val currentInitialUrl by rememberUpdatedState(initialUrl)
  val currentOnPageStarted by rememberUpdatedState(onPageStarted)
  val currentOnProgressChanged by rememberUpdatedState(onProgressChanged)
  val currentOnPageFinished by rememberUpdatedState(onPageFinished)
  val currentOnReceivedTitle by rememberUpdatedState(onReceivedTitle)
  val currentOnHistoryUpdated by rememberUpdatedState(onNavigationHistoryUpdated)
  val currentOnWebError by rememberUpdatedState(onWebError)
  val currentOnOpenExternal by rememberUpdatedState(onOpenExternalUrl)
  val currentOnHttpDownload by rememberUpdatedState(onHttpDownload)
  val currentOnExportedFile by rememberUpdatedState(onExportedFile)

  var pendingFileCallback by remember {
    mutableStateOf<android.webkit.ValueCallback<Array<Uri>>?>(null)
  }

  val filePickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      val callback = pendingFileCallback
      pendingFileCallback = null
      if (callback != null) {
        if (uris.isNotEmpty()) {
          callback.onReceiveValue(uris.toTypedArray())
        } else {
          callback.onReceiveValue(null)
        }
      }
    }

  val defaultUserAgent = remember(context) { WebSettings.getDefaultUserAgent(context) }

  val webView =
    remember(context) {
      webViewFactory(context).apply {
        setLayerType(View.LAYER_TYPE_HARDWARE, null)
        layoutParams =
          ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )

        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

        settings.apply {
          javaScriptEnabled = true
          domStorageEnabled = true
          databaseEnabled = true
          cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
          allowFileAccess = true
          allowContentAccess = true
          useWideViewPort = true
          loadWithOverviewMode = true
          setSupportZoom(true)
          builtInZoomControls = true
          displayZoomControls = false
          setSupportMultipleWindows(true)
          javaScriptCanOpenWindowsAutomatically = true
          mediaPlaybackRequiresUserGesture = false
          mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            isAlgorithmicDarkeningAllowed = false
          }
          userAgentString = buildStudioUserAgent(defaultUserAgent, isDesktopMode)
        }

        addJavascriptInterface(
          PixelAiJsBridge(context) { result -> currentOnExportedFile(result) },
          WebDownloadHelper.JS_BRIDGE_NAME,
        )

        if (analyticsTracker != null) {
          addJavascriptInterface(
            AnalyticsWebInterface(analyticsTracker),
            StudioAnalyticsTracker.JS_BRIDGE_NAME,
          )
        }

        if (notificationManager != null) {
          addJavascriptInterface(
            MarsBotMessagingBridge(context, notificationManager),
            MarsBotMessagingBridge.JS_BRIDGE_NAME,
          )
        }

        setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
          if (url.startsWith("data:") || url.startsWith("blob:")) {
            evaluateJavascript(WebDownloadHelper.BLOB_INTERCEPT_SCRIPT, null)
          } else {
            runCatching {
              val fileName =
                WebDownloadHelper.enqueueHttpDownload(
                  context = context,
                  url = url,
                  userAgent = userAgent,
                  contentDisposition = contentDisposition,
                  mimeType = mimetype,
                )
              currentOnHttpDownload(fileName)
            }
          }
        }

        webViewClient =
          object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
              view: WebView?,
              request: WebResourceRequest?,
            ): Boolean {
              val targetUrl = request?.url?.toString() ?: return false
              return when (UrlPolicy.classifyUrl(targetUrl, currentInitialUrl)) {
                UrlAction.LOAD_IN_WEBVIEW -> false
                UrlAction.OPEN_EXTERNAL -> {
                  currentOnOpenExternal(targetUrl)
                  true
                }
              }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
              super.onPageStarted(view, url, favicon)
              currentOnPageStarted(
                url,
                view?.canGoBack() ?: false,
                view?.canGoForward() ?: false,
              )
            }

            override fun onPageFinished(view: WebView?, url: String?) {
              super.onPageFinished(view, url)
              view?.evaluateJavascript(WebDownloadHelper.BLOB_INTERCEPT_SCRIPT, null)
              view?.evaluateJavascript(LIGHT_PREFERENCE_SCRIPT, null)
              if (analyticsTracker != null) {
                view?.evaluateJavascript(StudioAnalyticsTracker.ANALYTICS_OBSERVER_SCRIPT, null)
              }
              if (isForceWhitePage) {
                view?.evaluateJavascript(FORCE_WHITE_PAGE_SCRIPT, null)
              }
              currentOnPageFinished(
                url,
                view?.canGoBack() ?: false,
                view?.canGoForward() ?: false,
              )
            }

            override fun doUpdateVisitedHistory(
              view: WebView?,
              url: String?,
              isReload: Boolean,
            ) {
              super.doUpdateVisitedHistory(view, url, isReload)
              currentOnHistoryUpdated(
                view?.canGoBack() ?: false,
                view?.canGoForward() ?: false,
              )
            }

            override fun onReceivedError(
              view: WebView?,
              request: WebResourceRequest?,
              error: WebResourceError?,
            ) {
              super.onReceivedError(view, request, error)
              if (request?.isForMainFrame == true) {
                currentOnWebError(
                  error?.errorCode ?: -1,
                  error?.description?.toString().orEmpty(),
                  request.url?.toString().orEmpty(),
                )
              }
            }
          }

        webChromeClient =
          object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
              super.onProgressChanged(view, newProgress)
              currentOnProgressChanged(newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
              super.onReceivedTitle(view, title)
              currentOnReceivedTitle(title)
            }

            override fun onShowFileChooser(
              webView: WebView?,
              filePathCallback: android.webkit.ValueCallback<Array<Uri>>?,
              fileChooserParams: FileChooserParams?,
            ): Boolean {
              pendingFileCallback?.onReceiveValue(null)
              pendingFileCallback = filePathCallback
              val acceptTypes =
                fileChooserParams
                  ?.acceptTypes
                  ?.mapNotNull { type -> type.trim().takeIf { it.isNotEmpty() } }
                  ?.toTypedArray()
                  ?.takeIf { it.isNotEmpty() }
                  ?: arrayOf("*/*")
              return runCatching {
                filePickerLauncher.launch(acceptTypes)
                true
              }.getOrElse {
                pendingFileCallback = null
                filePathCallback?.onReceiveValue(null)
                false
              }
            }

            override fun onCreateWindow(
              view: WebView?,
              isDialog: Boolean,
              isUserGesture: Boolean,
              resultMsg: Message?,
            ): Boolean {
              val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
              val tempWebView =
                WebView(context).apply {
                  webViewClient =
                    object : WebViewClient() {
                      override fun shouldOverrideUrlLoading(
                        popupView: WebView?,
                        request: WebResourceRequest?,
                      ): Boolean {
                        val popupUrl = request?.url?.toString()
                        if (!popupUrl.isNullOrBlank()) {
                          when (UrlPolicy.classifyUrl(popupUrl, currentInitialUrl)) {
                            UrlAction.LOAD_IN_WEBVIEW -> view?.loadUrl(popupUrl)
                            UrlAction.OPEN_EXTERNAL -> currentOnOpenExternal(popupUrl)
                          }
                        }
                        popupView?.destroy()
                        return true
                      }
                    }
                }
              transport.webView = tempWebView
              resultMsg.sendToTarget()
              return true
            }
          }

        loadUrl(initialUrl)
      }
    }

  LaunchedEffect(webView) {
    onWebViewReady(webView)
  }

  var previousLoadedServerUrl by remember { mutableStateOf(initialUrl) }
  LaunchedEffect(initialUrl) {
    if (previousLoadedServerUrl != initialUrl) {
      previousLoadedServerUrl = initialUrl
      webView.loadUrl(initialUrl)
    }
  }

  var previousDesktopMode by remember { mutableStateOf(isDesktopMode) }
  LaunchedEffect(isDesktopMode) {
    if (previousDesktopMode != isDesktopMode) {
      previousDesktopMode = isDesktopMode
      webView.settings.userAgentString = buildStudioUserAgent(defaultUserAgent, isDesktopMode)
      webView.reload()
    }
  }

  LaunchedEffect(isForceWhitePage) {
    webView.evaluateJavascript(
      if (isForceWhitePage) FORCE_WHITE_PAGE_SCRIPT else REMOVE_FORCE_WHITE_SCRIPT,
      null,
    )
  }

  DisposableEffect(lifecycleOwner, webView) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> webView.onResume()
        Lifecycle.Event.ON_PAUSE -> {
          CookieManager.getInstance().flush()
          webView.onPause()
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      pendingFileCallback?.onReceiveValue(null)
      pendingFileCallback = null
      webView.destroy()
    }
  }

  val container =
    remember(context, webView) {
      PullToRefreshWebContainer(
        context = context,
        webView = webView,
        dispatcher = nestedScrollDispatcher,
        scope = coroutineScope,
      )
    }

  AndroidView(
    factory = { container },
    modifier = modifier.nestedScroll(noopNestedScrollConnection, nestedScrollDispatcher),
  )
}

private class PullToRefreshWebContainer(
  context: android.content.Context,
  private val webView: WebView,
  private val dispatcher: NestedScrollDispatcher,
  private val scope: CoroutineScope,
) : FrameLayout(context) {
  private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
  private var startX = 0f
  private var startY = 0f
  private var lastY = 0f
  private var isPulling = false

  init {
    addView(
      webView,
      LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
    )
  }

  override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
    when (ev.actionMasked) {
      MotionEvent.ACTION_DOWN -> {
        startX = ev.x
        startY = ev.y
        lastY = ev.y
        isPulling = false
      }
      MotionEvent.ACTION_MOVE -> {
        val totalDx = ev.x - startX
        val totalDy = ev.y - startY
        val dy = ev.y - lastY
        lastY = ev.y
        if (
          !isPulling &&
            totalDy > touchSlop &&
            dy > 0f &&
            abs(totalDy) > abs(totalDx) &&
            !webView.canScrollVertically(-1)
        ) {
          isPulling = true
          return true
        }
      }
      MotionEvent.ACTION_UP,
      MotionEvent.ACTION_CANCEL -> {
        isPulling = false
      }
    }
    return super.onInterceptTouchEvent(ev)
  }

  @SuppressLint("ClickableViewAccessibility")
  override fun onTouchEvent(event: MotionEvent): Boolean {
    when (event.actionMasked) {
      MotionEvent.ACTION_MOVE -> {
        val dy = event.y - lastY
        lastY = event.y
        if (isPulling) {
          dispatcher.dispatchPostScroll(
            consumed = Offset.Zero,
            available = Offset(0f, dy),
            source = NestedScrollSource.UserInput,
          )
          return true
        }
      }
      MotionEvent.ACTION_UP,
      MotionEvent.ACTION_CANCEL -> {
        if (isPulling) {
          isPulling = false
          scope.launch {
            dispatcher.dispatchPostFling(Velocity.Zero, Velocity.Zero)
          }
          return true
        }
      }
    }
    return super.onTouchEvent(event)
  }
}
