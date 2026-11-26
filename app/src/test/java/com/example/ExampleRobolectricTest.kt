package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.UrlAction
import com.example.util.UrlPolicy
import com.example.util.WebDownloadHelper
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Pixel AI", appName)
  }

  @Test
  fun `classifyUrl routes studio and auth urls in webview and others externally`() {
    assertEquals(
      UrlAction.LOAD_IN_WEBVIEW,
      UrlPolicy.classifyUrl("https://create-pixel-ai-app.vercel.app/"),
    )
    assertEquals(
      UrlAction.LOAD_IN_WEBVIEW,
      UrlPolicy.classifyUrl("https://accounts.google.com/o/oauth2/v2/auth"),
    )
    assertEquals(
      UrlAction.LOAD_IN_WEBVIEW,
      UrlPolicy.classifyUrl("blob:https://create-pixel-ai-app.vercel.app/1234-5678"),
    )
    assertEquals(
      UrlAction.OPEN_EXTERNAL,
      UrlPolicy.classifyUrl("https://example.org/docs"),
    )
    assertEquals(
      UrlAction.OPEN_EXTERNAL,
      UrlPolicy.classifyUrl("mailto:support@example.com"),
    )
  }

  @Test
  fun `sanitizeFileName ensures safe name and extension`() {
    assertEquals(
      "sprite.png",
      WebDownloadHelper.sanitizeFileName("sprite", "image/png"),
    )
    assertEquals(
      "my_art_01.png",
      WebDownloadHelper.sanitizeFileName("my art:01.png", "image/png"),
    )
  }
}
