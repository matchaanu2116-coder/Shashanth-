package com.example.util

import android.app.DownloadManager
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import java.io.File

data class DownloadedFileInfo(
  val fileName: String,
  val shareUri: Uri,
  val mimeType: String,
)

object WebDownloadHelper {
  const val JS_BRIDGE_NAME = "PixelAiBridge"

  /**
   * Hooks <a download> clicks with blob: or data: URLs so exported pixel art or project files
   * save cleanly into Android MediaStore / Downloads without requiring storage permissions.
   */
  val BLOB_INTERCEPT_SCRIPT =
    """
    (function() {
      if (window.__pixelAiBlobHooked) return;
      window.__pixelAiBlobHooked = true;

      function handleUrlExport(url, fileName) {
        if (!url || !window.$JS_BRIDGE_NAME) return false;
        if (url.startsWith('data:')) {
          var header = url.substring(5, url.indexOf(','));
          var mime = header.split(';')[0] || 'application/octet-stream';
          window.$JS_BRIDGE_NAME.saveBase64File(url, fileName || '', mime);
          return true;
        }
        if (url.startsWith('blob:')) {
          fetch(url)
            .then(function(resp) { return resp.blob(); })
            .then(function(blob) {
              var reader = new FileReader();
              reader.onloadend = function() {
                window.$JS_BRIDGE_NAME.saveBase64File(
                  reader.result,
                  fileName || '',
                  blob.type || 'application/octet-stream'
                );
              };
              reader.readAsDataURL(blob);
            })
            .catch(function(err) {
              console.error('PixelAiBridge blob fetch failed', err);
            });
          return true;
        }
        return false;
      }

      document.addEventListener('click', function(e) {
        var target = e.target;
        while (target && target.tagName !== 'A') {
          target = target.parentElement;
        }
        if (target && target.tagName === 'A') {
          var href = target.getAttribute('href') || '';
          var hasDownload = target.hasAttribute('download');
          if (hasDownload && (href.startsWith('blob:') || href.startsWith('data:'))) {
            e.preventDefault();
            handleUrlExport(href, target.getAttribute('download') || '');
          }
        }
      }, true);

      var origClick = HTMLAnchorElement.prototype.click;
      HTMLAnchorElement.prototype.click = function() {
        var href = this.getAttribute('href') || this.href || '';
        if (href.startsWith('blob:') || href.startsWith('data:')) {
          if (handleUrlExport(href, this.getAttribute('download') || '')) {
            return;
          }
        }
        return origClick.apply(this, arguments);
      };
    })();
    """
      .trimIndent()

  fun sanitizeFileName(rawName: String?, mimeType: String): String {
    val extension =
      MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)?.takeIf { it.isNotBlank() }
        ?: when {
          mimeType.contains("png") -> "png"
          mimeType.contains("jpeg") || mimeType.contains("jpg") -> "jpg"
          mimeType.contains("webp") -> "webp"
          mimeType.contains("svg") -> "svg"
          mimeType.contains("json") -> "json"
          else -> "bin"
        }
    val cleaned =
      rawName
        ?.trim()
        ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
        ?.takeIf { it.isNotBlank() }
    return if (cleaned != null) {
      if (cleaned.contains('.')) cleaned else "$cleaned.$extension"
    } else {
      "pixel_ai_${System.currentTimeMillis()}.$extension"
    }
  }

  fun saveBase64Payload(
    context: Context,
    base64DataUrl: String,
    requestedName: String?,
    fallbackMimeType: String?,
  ): Result<DownloadedFileInfo> = runCatching {
    val commaIdx = base64DataUrl.indexOf(',')
    val header = if (commaIdx > 0) base64DataUrl.substring(0, commaIdx) else ""
    val payload = if (commaIdx > 0) base64DataUrl.substring(commaIdx + 1) else base64DataUrl
    val detectedMime =
      header
        .removePrefix("data:")
        .substringBefore(';')
        .takeIf { it.contains('/') }
        ?: fallbackMimeType?.takeIf { it.contains('/') }
        ?: "image/png"

    val bytes = Base64.decode(payload, Base64.DEFAULT)
    val fileName = sanitizeFileName(requestedName, detectedMime)

    // Write a shareable copy into cache/exports for FileProvider sharing
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val shareFile = File(exportDir, fileName)
    shareFile.writeBytes(bytes)
    val shareUri =
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", shareFile)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val resolver = context.contentResolver
      val isImage = detectedMime.startsWith("image/") && !detectedMime.contains("svg")
      val collection =
        if (isImage) {
          MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
          MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
      val relativePath =
        if (isImage) "${Environment.DIRECTORY_PICTURES}/Pixel AI"
        else "${Environment.DIRECTORY_DOWNLOADS}/Pixel AI"

      val values =
        ContentValues().apply {
          put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
          put(MediaStore.MediaColumns.MIME_TYPE, detectedMime)
          put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
          put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
      val itemUri =
        resolver.insert(collection, values)
          ?: error("Failed to create MediaStore record for $fileName")
      resolver.openOutputStream(itemUri)?.use { it.write(bytes) }
        ?: error("Failed to open MediaStore stream for $fileName")
      values.clear()
      values.put(MediaStore.MediaColumns.IS_PENDING, 0)
      resolver.update(itemUri, values, null, null)
    } else {
      val targetDir =
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
      File(targetDir, fileName).writeBytes(bytes)
    }

    DownloadedFileInfo(fileName = fileName, shareUri = shareUri, mimeType = detectedMime)
  }

  fun saveBitmapPng(
    context: Context,
    bitmap: android.graphics.Bitmap,
    labelHint: String? = null,
  ): Result<DownloadedFileInfo> = runCatching {
    val baos = java.io.ByteArrayOutputStream()
    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, baos)
    val base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    val safePrefix =
      labelHint
        ?.trim()
        ?.lowercase()
        ?.replace(Regex("[^a-z0-9]+"), "_")
        ?.trim('_')
        ?.take(24)
        ?.takeIf { it.isNotBlank() }
        ?: "marsbot_art"
    saveBase64Payload(
      context = context,
      base64DataUrl = "data:image/png;base64,$base64",
      requestedName = "${safePrefix}_${System.currentTimeMillis()}.png",
      fallbackMimeType = "image/png",
    ).getOrThrow()
  }

  fun enqueueHttpDownload(
    context: Context,
    url: String,
    userAgent: String,
    contentDisposition: String?,
    mimeType: String?,
  ): String {
    val resolvedMime = mimeType ?: "application/octet-stream"
    val fileName = URLUtil.guessFileName(url, contentDisposition, resolvedMime)
    val request =
      DownloadManager.Request(Uri.parse(url)).apply {
        setMimeType(resolvedMime)
        addRequestHeader("User-Agent", userAgent)
        setTitle(fileName)
        setDescription("Pixel AI download")
        setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
      }
    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    dm.enqueue(request)
    return fileName
  }
}

class PixelAiJsBridge(
  private val context: Context,
  private val onSaved: (Result<DownloadedFileInfo>) -> Unit,
) {
  @JavascriptInterface
  fun saveBase64File(base64Data: String, fileName: String, mimeType: String) {
    val result = WebDownloadHelper.saveBase64Payload(context, base64Data, fileName, mimeType)
    onSaved(result)
  }
}
