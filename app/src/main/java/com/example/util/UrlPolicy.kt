package com.example.util

import java.net.URI

enum class UrlAction {
  LOAD_IN_WEBVIEW,
  OPEN_EXTERNAL,
}

object UrlPolicy {
  const val STUDIO_HOME_URL = "https://marsbot.com/"
  const val STUDIO_HOST = "marsbot.com"

  private val primaryAppHosts =
    setOf(
      "marsbot.com",
      "www.marsbot.com",
      "create-pixel-ai-app.vercel.app",
    )

  private val inAppAuthHosts =
    setOf(
      "accounts.google.com",
      "accounts.youtube.com",
      "appleid.apple.com",
      "github.com",
      "api.github.com",
      "login.microsoftonline.com",
    )

  private val inAppAuthHostSuffixes =
    listOf(
      ".marsbot.com",
      ".vercel.app",
      ".firebaseapp.com",
      ".web.app",
      ".auth0.com",
      ".clerk.accounts.dev",
      ".clerk.com",
      ".supabase.co",
    )

  fun classifyUrl(rawUrl: String?, activeServerUrl: String? = null): UrlAction {
    if (rawUrl.isNullOrBlank()) return UrlAction.OPEN_EXTERNAL
    val uri = runCatching { URI.create(rawUrl.trim()) }.getOrNull() ?: return UrlAction.OPEN_EXTERNAL
    val scheme = uri.scheme?.lowercase() ?: return UrlAction.OPEN_EXTERNAL

    if (scheme == "about" || scheme == "data" || scheme == "blob") {
      return UrlAction.LOAD_IN_WEBVIEW
    }

    if (scheme != "http" && scheme != "https") {
      return UrlAction.OPEN_EXTERNAL
    }

    val host = uri.host?.lowercase() ?: return UrlAction.OPEN_EXTERNAL
    val configuredHost =
      activeServerUrl
        ?.let { runCatching { URI.create(it.trim()).host?.lowercase() }.getOrNull() }
    if (
      host == STUDIO_HOST ||
        host == configuredHost ||
        host in primaryAppHosts ||
        host in inAppAuthHosts
    ) {
      return UrlAction.LOAD_IN_WEBVIEW
    }
    if (inAppAuthHostSuffixes.any { suffix -> host.endsWith(suffix) }) {
      return UrlAction.LOAD_IN_WEBVIEW
    }
    return UrlAction.OPEN_EXTERNAL
  }

  fun sanitizeDisplayHost(rawUrl: String?): String {
    if (rawUrl.isNullOrBlank()) return STUDIO_HOST
    val host = runCatching { URI.create(rawUrl.trim()).host }.getOrNull()
    return host?.takeIf { it.isNotBlank() } ?: STUDIO_HOST
  }

  fun normalizeServerUrl(rawInput: String): String {
    val trimmed = rawInput.trim()
    if (trimmed.isBlank()) return STUDIO_HOME_URL
    val withScheme =
      if (trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true)
      ) {
        trimmed
      } else {
        "https://$trimmed"
      }
    val parsed = runCatching { URI.create(withScheme) }.getOrNull() ?: return STUDIO_HOME_URL
    if (parsed.host.isNullOrBlank()) return STUDIO_HOME_URL
    return if (parsed.path.isNullOrEmpty()) "$withScheme/" else withScheme
  }
}
