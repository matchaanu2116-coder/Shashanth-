package com.example.analytics

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.webkit.JavascriptInterface
import com.google.firebase.analytics.FirebaseAnalytics
import org.json.JSONObject

class StudioAnalyticsTracker(context: Context) {
  private val firebaseAnalytics: FirebaseAnalytics? =
    runCatching { FirebaseAnalytics.getInstance(context.applicationContext) }
      .onFailure { Log.w(TAG, "FirebaseAnalytics initialization skipped", it) }
      .getOrNull()

  fun logScreenView(screenName: String, screenClass: String) {
    val bundle =
      Bundle().apply {
        putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName.take(100))
        putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass.take(100))
      }
    logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
  }

  fun logPageLoaded(url: String, title: String) {
    val bundle =
      Bundle().apply {
        putString("page_url", url.take(100))
        putString("page_title", title.take(100))
      }
    logEvent("web_page_loaded", bundle)
  }

  fun logAiFeatureUsed(
    featureName: String,
    triggerSource: String,
    pagePath: String = "/",
  ) {
    val normalizedFeature = sanitizeIdentifier(featureName, fallback = "general_ai")
    val bundle =
      Bundle().apply {
        putString("feature_name", normalizedFeature)
        putString("trigger_source", triggerSource.take(100))
        putString("page_path", pagePath.take(100))
      }
    logEvent("ai_feature_used", bundle)
  }

  fun logStudioAction(actionName: String, detail: String? = null) {
    val bundle =
      Bundle().apply {
        putString("action_name", sanitizeIdentifier(actionName, fallback = "action"))
        if (!detail.isNullOrBlank()) {
          putString("action_detail", detail.take(100))
        }
      }
    logEvent("studio_action", bundle)
  }

  fun setUserProperty(name: String, value: String?) {
    val cleanName = sanitizeIdentifier(name, fallback = "prop").take(24)
    runCatching { firebaseAnalytics?.setUserProperty(cleanName, value?.take(36)) }
      .onFailure { Log.w(TAG, "Failed to set user property $cleanName", it) }
  }

  fun logRawEvent(name: String, jsonParams: String?) {
    val cleanEvent = sanitizeIdentifier(name, fallback = "web_event")
    val bundle = Bundle()
    if (!jsonParams.isNullOrBlank()) {
      runCatching {
        val json = JSONObject(jsonParams)
        val keys = json.keys()
        while (keys.hasNext()) {
          val rawKey = keys.next()
          val cleanKey = sanitizeIdentifier(rawKey, fallback = "param")
          when (val value = json.opt(rawKey)) {
            is Number -> bundle.putDouble(cleanKey, value.toDouble())
            is Boolean -> bundle.putString(cleanKey, value.toString())
            is String -> bundle.putString(cleanKey, value.take(100))
            else -> if (value != null) bundle.putString(cleanKey, value.toString().take(100))
          }
        }
      }
    }
    logEvent(cleanEvent, bundle)
  }

  private fun logEvent(name: String, params: Bundle) {
    runCatching { firebaseAnalytics?.logEvent(name, params) }
      .onFailure { Log.w(TAG, "Failed to log analytics event $name", it) }
  }

  companion object {
    private const val TAG = "StudioAnalytics"
    const val JS_BRIDGE_NAME = "AnalyticsWebInterface"

    fun sanitizeIdentifier(raw: String, fallback: String): String {
      val cleaned =
        raw
          .trim()
          .lowercase()
          .replace(Regex("[^a-z0-9_]+"), "_")
          .trim('_')
          .take(40)
      return when {
        cleaned.isEmpty() -> fallback
        cleaned.first().isDigit() -> "f_$cleaned".take(40)
        else -> cleaned
      }
    }

    /**
     * Tracks WebView AI feature interactions (prompts, generation clicks, canvas exports,
     * and SPA route transitions) and forwards them natively to Firebase Analytics.
     */
    val ANALYTICS_OBSERVER_SCRIPT =
      """
      (function() {
        if (window.__marsBotAnalyticsHooked) return;
        window.__marsBotAnalyticsHooked = true;

        function reportFeature(feature, source) {
          try {
            if (!window.$JS_BRIDGE_NAME) return;
            window.$JS_BRIDGE_NAME.logAiFeature(
              String(feature || 'general_ai'),
              String(source || 'ui_click'),
              String(window.location ? window.location.pathname : '/')
            );
          } catch (e) {}
        }

        function inferAiFeature(text) {
          var t = (text || '').toLowerCase();
          if (t.indexOf('pixel') !== -1 || t.indexOf('sprite') !== -1) return 'pixel_art_generation';
          if (t.indexOf('image') !== -1 || t.indexOf('photo') !== -1 || t.indexOf('draw') !== -1) return 'image_generation';
          if (t.indexOf('edit') !== -1 || t.indexOf('erase') !== -1 || t.indexOf('palette') !== -1) return 'image_editing';
          if (t.indexOf('upscale') !== -1 || t.indexOf('enhance') !== -1) return 'image_upscale';
          if (t.indexOf('animate') !== -1 || t.indexOf('video') !== -1) return 'animation_video';
          if (t.indexOf('chat') !== -1 || t.indexOf('ask') !== -1 || t.indexOf('assistant') !== -1) return 'ai_chat';
          if (t.indexOf('generate') !== -1 || t.indexOf('create') !== -1 || t.indexOf('prompt') !== -1) return 'ai_prompt_generate';
          if (t.indexOf('export') !== -1 || t.indexOf('download') !== -1 || t.indexOf('save') !== -1) return 'export_artwork';
          return null;
        }

        document.addEventListener('click', function(e) {
          var el = e.target;
          for (var depth = 0; el && depth < 4; depth++) {
            var label = (el.getAttribute && (el.getAttribute('aria-label') || el.getAttribute('data-feature'))) || el.innerText || '';
            var feature = inferAiFeature(label);
            if (feature) {
              reportFeature(feature, 'button_click');
              break;
            }
            el = el.parentElement;
          }
        }, true);

        document.addEventListener('submit', function() {
          reportFeature('ai_prompt_submit', 'form_submit');
        }, true);

        if (window.fetch) {
          var origFetch = window.fetch;
          window.fetch = function(input) {
            try {
              var url = typeof input === 'string' ? input : (input && input.url) || '';
              if (url.indexOf('/api/') !== -1) {
                var feature = inferAiFeature(url) || 'api_ai_request';
                reportFeature(feature, 'api_call');
              }
            } catch (e) {}
            return origFetch.apply(this, arguments);
          };
        }
      })();
      """
        .trimIndent()
  }
}

class AnalyticsWebInterface(private val tracker: StudioAnalyticsTracker) {
  @JavascriptInterface
  fun logEvent(name: String, jsonParams: String?) {
    tracker.logRawEvent(name, jsonParams)
  }

  @JavascriptInterface
  fun setUserProperty(name: String, value: String?) {
    tracker.setUserProperty(name, value)
  }

  @JavascriptInterface
  fun logAiFeature(featureName: String, triggerSource: String, pagePath: String) {
    tracker.logAiFeatureUsed(featureName, triggerSource, pagePath)
  }
}
