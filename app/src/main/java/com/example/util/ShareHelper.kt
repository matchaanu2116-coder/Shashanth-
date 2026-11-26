package com.example.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import android.view.Window
import android.webkit.WebView
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.io.FileOutputStream

object ShareHelper {
  fun createShareUrlIntent(
    url: String,
    title: String? = null,
    chooserTitle: String = "Share MarsBot",
  ): Intent {
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, url)
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanTitle != null) {
          putExtra(Intent.EXTRA_SUBJECT, cleanTitle)
        }
      }
    return Intent.createChooser(sendIntent, chooserTitle)
  }

  fun createShareImageIntent(
    imageUri: Uri,
    caption: String? = null,
    mimeType: String = "image/png",
    chooserTitle: String = "Share image",
  ): Intent {
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, imageUri)
        clipData = ClipData.newRawUri("MarsBot Image", imageUri)
        val cleanCaption = caption?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanCaption != null) {
          putExtra(Intent.EXTRA_TEXT, cleanCaption)
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    return Intent.createChooser(sendIntent, chooserTitle).apply {
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  }

  fun sanitizeSharePrefix(fileNamePrefix: String?): String =
    fileNamePrefix
      ?.trim()
      ?.lowercase()
      ?.replace(Regex("[^a-z0-9]+"), "_")
      ?.trim('_')
      ?.take(28)
      ?.takeIf { it.isNotBlank() }
      ?: "marsbot_capture"

  fun buildShareCaption(pageTitle: String?, pageUrl: String?): String? =
    listOfNotNull(
      pageTitle?.trim()?.takeIf { it.isNotEmpty() },
      pageUrl?.trim()?.takeIf { it.isNotEmpty() },
    ).joinToString("\n").ifBlank { null }

  fun saveBitmapToShareCache(
    context: Context,
    bitmap: Bitmap,
    fileNamePrefix: String = "marsbot_capture",
  ): Result<Uri> = runCatching {
    val safePrefix = sanitizeSharePrefix(fileNamePrefix)
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val shareFile = File(exportDir, "${safePrefix}_${System.currentTimeMillis()}.png")
    FileOutputStream(shareFile).use { out ->
      if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
        error("Failed to compress image for sharing")
      }
    }
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)
  }

  fun shareUrl(
    context: Context,
    url: String,
    title: String? = null,
  ): Result<Unit> = runCatching {
    val normalized = url.trim()
    require(normalized.isNotEmpty()) { "URL is empty" }
    val chooser =
      createShareUrlIntent(
        url = normalized,
        title = title,
        chooserTitle = context.getString(R.string.share_chooser_title),
      )
    context.startActivity(chooser)
  }

  fun shareBitmap(
    context: Context,
    bitmap: Bitmap,
    caption: String? = null,
    labelHint: String = "marsbot_capture",
  ): Result<Unit> = runCatching {
    val uri = saveBitmapToShareCache(context, bitmap, labelHint).getOrThrow()
    val chooser =
      createShareImageIntent(
        imageUri = uri,
        caption = caption,
        chooserTitle = context.getString(R.string.share_image_chooser_title),
      )
    context.startActivity(chooser)
  }

  fun captureWebViewBitmap(
    webView: WebView,
    onCaptured: (Bitmap?) -> Unit,
  ) {
    val width = webView.width
    val height = webView.height
    if (width <= 0 || height <= 0) {
      onCaptured(null)
      return
    }

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val window = findWindow(webView)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && window != null) {
      val location = IntArray(2)
      webView.getLocationInWindow(location)
      val rect =
        Rect(
          location[0],
          location[1],
          location[0] + width,
          location[1] + height,
        )
      val copied =
        runCatching {
          PixelCopy.request(
            window,
            rect,
            bitmap,
            { result ->
              if (result == PixelCopy.SUCCESS) {
                onCaptured(bitmap)
              } else {
                drawWebViewToBitmap(webView, bitmap)
                onCaptured(bitmap)
              }
            },
            Handler(Looper.getMainLooper()),
          )
          true
        }.getOrDefault(false)

      if (copied) return
    }

    drawWebViewToBitmap(webView, bitmap)
    onCaptured(bitmap)
  }

  fun shareWebViewSnapshot(
    context: Context,
    webView: WebView?,
    pageUrl: String? = null,
    pageTitle: String? = null,
    onComplete: (Result<Unit>) -> Unit,
  ) {
    if (webView == null) {
      onComplete(Result.failure(IllegalStateException("Web page is not ready to capture")))
      return
    }
    captureWebViewBitmap(webView) { bitmap ->
      if (bitmap == null) {
        onComplete(Result.failure(IllegalStateException("Unable to capture WebView image")))
        return@captureWebViewBitmap
      }
      val caption = buildShareCaption(pageTitle = pageTitle, pageUrl = pageUrl)
      val result = shareBitmap(context, bitmap, caption, "marsbot_page")
      onComplete(result)
    }
  }

  private fun drawWebViewToBitmap(webView: WebView, bitmap: Bitmap) {
    val canvas = Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    webView.draw(canvas)
  }

  private fun findWindow(view: View): Window? {
    var ctx = view.context
    while (ctx is android.content.ContextWrapper) {
      if (ctx is android.app.Activity) {
        return ctx.window
      }
      ctx = ctx.baseContext
    }
    return null
  }
}
