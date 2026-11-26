package com.example

import android.os.Build
import android.view.HapticFeedbackConstants
import com.example.analytics.StudioAnalyticsTracker
import com.example.ui.components.CUSTOM_USER_AGENT_TOKEN
import com.example.ui.components.buildStudioUserAgent
import com.example.util.HapticFeedbackHelper
import com.example.util.ShareHelper
import com.example.util.UrlAction
import com.example.util.UrlPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun classifyUrl_routesMarsBotStudioAndAuthInWebView_andOthersExternally() {
    assertEquals(
      UrlAction.LOAD_IN_WEBVIEW,
      UrlPolicy.classifyUrl("https://marsbot.com/"),
    )
    assertEquals(
      UrlAction.LOAD_IN_WEBVIEW,
      UrlPolicy.classifyUrl("https://studio.marsbot.com/generate"),
    )
    assertEquals(
      UrlAction.LOAD_IN_WEBVIEW,
      UrlPolicy.classifyUrl("https://create-pixel-ai-app.vercel.app/"),
    )
    assertEquals(
      UrlAction.LOAD_IN_WEBVIEW,
      UrlPolicy.classifyUrl("https://custom.myserver.dev/app", "https://custom.myserver.dev/"),
    )
    assertEquals(
      UrlAction.LOAD_IN_WEBVIEW,
      UrlPolicy.classifyUrl("https://accounts.google.com/o/oauth2/v2/auth"),
    )
    assertEquals(
      UrlAction.LOAD_IN_WEBVIEW,
      UrlPolicy.classifyUrl("blob:https://marsbot.com/1234-5678"),
    )
    assertEquals(
      UrlAction.OPEN_EXTERNAL,
      UrlPolicy.classifyUrl("https://example.org/docs"),
    )
    assertEquals(
      UrlAction.OPEN_EXTERNAL,
      UrlPolicy.classifyUrl("mailto:support@marsbot.com"),
    )
  }

  @Test
  fun sanitizeDisplayHost_andNormalizeServerUrl_behaveAsExpected() {
    assertEquals(
      "marsbot.com",
      UrlPolicy.sanitizeDisplayHost("https://marsbot.com/chat"),
    )
    assertEquals(
      "marsbot.com",
      UrlPolicy.sanitizeDisplayHost(null),
    )
    assertEquals(
      "https://marsbot.com/",
      UrlPolicy.normalizeServerUrl("marsbot.com"),
    )
    assertEquals(
      "https://marsbot.com/",
      UrlPolicy.normalizeServerUrl("   "),
    )
  }

  @Test
  fun buildStudioUserAgent_appendsCustomAppTokenWithoutDuplication() {
    val mobileUa = buildStudioUserAgent("Mozilla/5.0 Android", isDesktopMode = false)
    assertTrue(mobileUa.contains(CUSTOM_USER_AGENT_TOKEN))
    assertEquals(mobileUa, buildStudioUserAgent(mobileUa, isDesktopMode = false))

    val desktopUa = buildStudioUserAgent("Mozilla/5.0 Android", isDesktopMode = true)
    assertTrue(desktopUa.contains(CUSTOM_USER_AGENT_TOKEN))
    assertTrue(desktopUa.contains("X11; Linux x86_64"))
  }

  @Test
  fun sanitizeIdentifier_normalizesEventAndFeatureNames() {
    assertEquals(
      "pixel_art_gen_2d",
      StudioAnalyticsTracker.sanitizeIdentifier("  Pixel Art Gen (2D)! ", "fallback"),
    )
    assertEquals(
      "f_3d_mode",
      StudioAnalyticsTracker.sanitizeIdentifier("3D Mode", "fallback"),
    )
    assertEquals(
      "fallback",
      StudioAnalyticsTracker.sanitizeIdentifier("   ", "fallback"),
    )
  }

  @Test
  fun resolveHapticConstants_selectsConfirmAndRejectOnApi30PlusAndFallbacksBelow() {
    assertEquals(
      HapticFeedbackConstants.CONTEXT_CLICK,
      HapticFeedbackHelper.resolveConfirmConstant(sdkInt = Build.VERSION_CODES.Q),
    )
    assertEquals(
      HapticFeedbackConstants.CONFIRM,
      HapticFeedbackHelper.resolveConfirmConstant(sdkInt = Build.VERSION_CODES.R),
    )
    assertEquals(
      HapticFeedbackConstants.LONG_PRESS,
      HapticFeedbackHelper.resolveRejectConstant(sdkInt = Build.VERSION_CODES.Q),
    )
    assertEquals(
      HapticFeedbackConstants.REJECT,
      HapticFeedbackHelper.resolveRejectConstant(sdkInt = Build.VERSION_CODES.R),
    )
  }

  @Test
  fun shareHelper_sanitizesPrefixAndFormatsShareCaption() {
    assertEquals(
      "marsbot_rover_shot",
      ShareHelper.sanitizeSharePrefix("  MarsBot Rover Shot! "),
    )
    assertEquals(
      "marsbot_capture",
      ShareHelper.sanitizeSharePrefix("   "),
    )
    assertEquals(
      "MarsBot Studio\nhttps://marsbot.com/",
      ShareHelper.buildShareCaption(" MarsBot Studio ", " https://marsbot.com/ "),
    )
    assertEquals(
      "https://marsbot.com/",
      ShareHelper.buildShareCaption("   ", "https://marsbot.com/"),
    )
    assertEquals(
      null,
      ShareHelper.buildShareCaption(" ", null),
    )
  }
}
