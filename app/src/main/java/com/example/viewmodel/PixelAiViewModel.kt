package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.notifications.FcmTokenStore
import com.example.notifications.GenerationNotificationManager
import com.example.security.BiometricAvailability
import com.example.security.BiometricLockManager
import com.example.util.DownloadedFileInfo
import com.example.util.NetworkMonitor
import com.example.util.UrlPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class WorkspaceTab {
  AI_STUDIO,
  WEB_PORTAL,
}

data class WebErrorState(
  val errorCode: Int,
  val description: String,
  val failingUrl: String,
)

data class PixelAiUiState(
  val activeTab: WorkspaceTab = WorkspaceTab.AI_STUDIO,
  val serverHomeUrl: String = UrlPolicy.STUDIO_HOME_URL,
  val currentUrl: String = UrlPolicy.STUDIO_HOME_URL,
  val pageTitle: String = "MarsBot",
  val progress: Int = 0,
  val isInitialLoadComplete: Boolean = false,
  val canGoBack: Boolean = false,
  val canGoForward: Boolean = false,
  val isOnline: Boolean = true,
  val errorState: WebErrorState? = null,
  val isImmersiveMode: Boolean = false,
  val isDesktopMode: Boolean = false,
  val isForceWhitePage: Boolean = true,
  val isRefreshing: Boolean = false,
  val lastDownloadedFile: DownloadedFileInfo? = null,
  val fcmToken: String? = null,
  val isTopicSubscribed: Boolean = false,
  val alertsEnabled: Boolean = true,
  val hasNotificationPermission: Boolean = false,
  val isAppLockEnabled: Boolean = false,
  val isAppLocked: Boolean = false,
  val lockErrorMessage: String? = null,
  val biometricAvailability: BiometricAvailability = BiometricAvailability.AVAILABLE,
)

class PixelAiViewModel(application: Application) : AndroidViewModel(application) {
  private val prefs =
    application.getSharedPreferences("pixel_ai_prefs", Context.MODE_PRIVATE)
  private val networkMonitor = NetworkMonitor(application)
  private val notificationManager = GenerationNotificationManager(application)

  private val savedServerUrl =
    prefs.getString(KEY_SERVER_URL, UrlPolicy.STUDIO_HOME_URL)?.takeIf { it.isNotBlank() }
      ?: UrlPolicy.STUDIO_HOME_URL

  private val savedLockEnabled = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false)

  private val _uiState =
    MutableStateFlow(
      PixelAiUiState(
        serverHomeUrl = savedServerUrl,
        currentUrl = savedServerUrl,
        isOnline = networkMonitor.isOnline.value,
        isImmersiveMode = prefs.getBoolean(KEY_IMMERSIVE_MODE, false),
        isDesktopMode = prefs.getBoolean(KEY_DESKTOP_MODE, false),
        isForceWhitePage = prefs.getBoolean(KEY_FORCE_WHITE_PAGE, true),
        fcmToken = FcmTokenStore.loadPersistedToken(application),
        isTopicSubscribed = FcmTokenStore.isTopicSubscribed.value,
        alertsEnabled = FcmTokenStore.isCompletionAlertsEnabled(application),
        hasNotificationPermission = notificationManager.hasNotificationPermission(),
        isAppLockEnabled = savedLockEnabled,
        isAppLocked = savedLockEnabled,
        biometricAvailability = BiometricLockManager.checkAvailability(application),
      )
    )
  val uiState: StateFlow<PixelAiUiState> = _uiState.asStateFlow()

  init {
    notificationManager.syncFcmTokenAndSubscription()

    viewModelScope.launch {
      networkMonitor.isOnline.collect { online ->
        _uiState.update { state ->
          state.copy(isOnline = online)
        }
      }
    }

    viewModelScope.launch {
      FcmTokenStore.token.collect { token ->
        _uiState.update { it.copy(fcmToken = token) }
      }
    }

    viewModelScope.launch {
      FcmTokenStore.isTopicSubscribed.collect { subscribed ->
        _uiState.update { it.copy(isTopicSubscribed = subscribed) }
      }
    }
  }

  fun refreshBiometricAvailability() {
    val availability = BiometricLockManager.checkAvailability(getApplication())
    _uiState.update { it.copy(biometricAvailability = availability) }
  }

  fun setAppLockEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
    _uiState.update {
      it.copy(
        isAppLockEnabled = enabled,
        isAppLocked = false,
        lockErrorMessage = null,
      )
    }
  }

  fun lockAppNow() {
    if (_uiState.value.isAppLockEnabled) {
      _uiState.update { it.copy(isAppLocked = true, lockErrorMessage = null) }
    }
  }

  fun onAppBackgrounded() {
    if (_uiState.value.isAppLockEnabled) {
      _uiState.update { it.copy(isAppLocked = true, lockErrorMessage = null) }
    }
  }

  fun onBiometricUnlockSucceeded() {
    _uiState.update { it.copy(isAppLocked = false, lockErrorMessage = null) }
  }

  fun onBiometricUnlockFailed(message: String?) {
    _uiState.update { it.copy(lockErrorMessage = message) }
  }

  fun selectTab(tab: WorkspaceTab) {
    _uiState.update { it.copy(activeTab = tab) }
  }

  fun updateServerUrl(rawUrl: String): String {
    val normalized = UrlPolicy.normalizeServerUrl(rawUrl)
    prefs.edit().putString(KEY_SERVER_URL, normalized).apply()
    _uiState.update {
      it.copy(
        serverHomeUrl = normalized,
        currentUrl = normalized,
        errorState = null,
        isInitialLoadComplete = false,
      )
    }
    return normalized
  }

  fun refreshNotificationPermissionState() {
    _uiState.update {
      it.copy(hasNotificationPermission = notificationManager.hasNotificationPermission())
    }
  }

  fun setAlertsEnabled(enabled: Boolean) {
    FcmTokenStore.setCompletionAlertsEnabled(getApplication(), enabled)
    _uiState.update { it.copy(alertsEnabled = enabled) }
  }

  fun sendTestCompletionAlert(): Boolean =
    notificationManager.showGenerationNotification(
      title = "MarsBot AI Generation Complete",
      body = "Your latest generation on marsbot.com is ready to view.",
      featureName = "Test Alert",
      openTab = "ai",
    )

  fun onPageStarted(url: String?, canGoBack: Boolean, canGoForward: Boolean) {
    _uiState.update {
      it.copy(
        currentUrl = url ?: it.currentUrl,
        progress = it.progress.coerceIn(10, 95),
        canGoBack = canGoBack,
        canGoForward = canGoForward,
        errorState = null,
      )
    }
  }

  fun onProgressChanged(newProgress: Int) {
    _uiState.update { state ->
      val clamped = newProgress.coerceIn(0, 100)
      val initialDone = state.isInitialLoadComplete || clamped >= 90
      state.copy(
        progress = clamped,
        isInitialLoadComplete = initialDone,
        isRefreshing = if (clamped >= 100) false else state.isRefreshing,
      )
    }
  }

  fun onPageFinished(url: String?, canGoBack: Boolean, canGoForward: Boolean) {
    _uiState.update {
      it.copy(
        currentUrl = url ?: it.currentUrl,
        progress = 100,
        isInitialLoadComplete = true,
        isRefreshing = false,
        canGoBack = canGoBack,
        canGoForward = canGoForward,
      )
    }
  }

  fun onReceivedTitle(title: String?) {
    val clean = title?.trim()?.takeIf { it.isNotBlank() && !it.startsWith("http") } ?: return
    _uiState.update { it.copy(pageTitle = clean) }
  }

  fun onNavigationHistoryUpdated(canGoBack: Boolean, canGoForward: Boolean) {
    _uiState.update { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
  }

  fun onWebError(errorCode: Int, description: String, failingUrl: String) {
    _uiState.update {
      it.copy(
        isInitialLoadComplete = true,
        isRefreshing = false,
        errorState = WebErrorState(errorCode, description, failingUrl),
      )
    }
  }

  fun onRefreshStarted() {
    _uiState.update { it.copy(isRefreshing = true, errorState = null) }
  }

  fun clearError() {
    _uiState.update { it.copy(errorState = null, progress = 10) }
  }

  fun toggleImmersiveMode() {
    _uiState.update { state ->
      val next = !state.isImmersiveMode
      prefs.edit().putBoolean(KEY_IMMERSIVE_MODE, next).apply()
      state.copy(isImmersiveMode = next)
    }
  }

  fun toggleDesktopMode() {
    _uiState.update { state ->
      val next = !state.isDesktopMode
      prefs.edit().putBoolean(KEY_DESKTOP_MODE, next).apply()
      state.copy(isDesktopMode = next)
    }
  }

  fun toggleForceWhitePage() {
    _uiState.update { state ->
      val next = !state.isForceWhitePage
      prefs.edit().putBoolean(KEY_FORCE_WHITE_PAGE, next).apply()
      state.copy(isForceWhitePage = next)
    }
  }

  fun onFileDownloaded(info: DownloadedFileInfo) {
    _uiState.update { it.copy(lastDownloadedFile = info) }
  }

  fun dismissDownloadedFile() {
    _uiState.update { it.copy(lastDownloadedFile = null) }
  }

  override fun onCleared() {
    super.onCleared()
    networkMonitor.unregister()
  }

  private companion object {
    const val KEY_SERVER_URL = "server_home_url_v1"
    const val KEY_IMMERSIVE_MODE = "immersive_mode"
    const val KEY_DESKTOP_MODE = "desktop_mode"
    const val KEY_FORCE_WHITE_PAGE = "force_white_page_v2"
    const val KEY_APP_LOCK_ENABLED = "biometric_app_lock_enabled"
  }
}
