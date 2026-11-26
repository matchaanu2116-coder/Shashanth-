package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ChatTurn
import com.example.ai.MarsBotAiRepository
import com.example.ai.WriterMode
import com.example.analytics.StudioAnalyticsTracker
import com.example.notifications.GenerationNotificationManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "MarsBotAiViewModel"
private const val AI_TIMEOUT_MS = 60_000L

enum class AiToolCategory(val label: String) {
  CHAT("AI Chat"),
  IMAGE("Image Studio"),
  VISION("Vision Q&A"),
  WRITER("Writer & Code"),
}

sealed interface GenerationResultState {
  data object Idle : GenerationResultState
  data object Loading : GenerationResultState
  data class Streaming(val text: String) : GenerationResultState
  data class Success(val text: String) : GenerationResultState
  data class Error(val message: String) : GenerationResultState
}

sealed interface ImageResultState {
  data object Idle : ImageResultState
  data object Loading : ImageResultState
  data class Success(val bitmap: Bitmap, val prompt: String) : ImageResultState
  data class Error(val message: String) : ImageResultState
}

data class MarsBotAiUiState(
  val selectedTool: AiToolCategory = AiToolCategory.CHAT,
  val chatHistory: List<ChatTurn> = emptyList(),
  val chatPrompt: String = "",
  val chatState: GenerationResultState = GenerationResultState.Idle,
  val imagePrompt: String = "",
  val imageReferenceBitmap: Bitmap? = null,
  val imageState: ImageResultState = ImageResultState.Idle,
  val visionPrompt: String = "Describe this image in detail and highlight key insights.",
  val visionBitmap: Bitmap? = null,
  val visionState: GenerationResultState = GenerationResultState.Idle,
  val writerMode: WriterMode = WriterMode.SUMMARIZE,
  val writerInput: String = "",
  val writerState: GenerationResultState = GenerationResultState.Idle,
  val lastNotificationBanner: String? = null,
)

class MarsBotAiViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = MarsBotAiRepository()
  private val analyticsTracker = StudioAnalyticsTracker(application)
  private val notificationManager = GenerationNotificationManager(application)

  private val _uiState = MutableStateFlow(MarsBotAiUiState())
  val uiState: StateFlow<MarsBotAiUiState> = _uiState.asStateFlow()

  fun selectTool(tool: AiToolCategory) {
    analyticsTracker.logAiFeatureUsed("select_${tool.name.lowercase()}", "native_ai_tab")
    _uiState.update { it.copy(selectedTool = tool) }
  }

  fun updateChatPrompt(text: String) {
    _uiState.update { it.copy(chatPrompt = text) }
  }

  fun clearChat() {
    _uiState.update {
      it.copy(chatHistory = emptyList(), chatState = GenerationResultState.Idle)
    }
  }

  fun sendChatPrompt(overridePrompt: String? = null) {
    val prompt = (overridePrompt ?: _uiState.value.chatPrompt).trim()
    if (prompt.isEmpty() || _uiState.value.chatState is GenerationResultState.Loading) return

    val priorHistory = _uiState.value.chatHistory
    val updatedHistory = priorHistory + ChatTurn(isUser = true, text = prompt)
    _uiState.update {
      it.copy(
        chatHistory = updatedHistory,
        chatPrompt = if (overridePrompt == null) "" else it.chatPrompt,
        chatState = GenerationResultState.Loading,
      )
    }

    analyticsTracker.logAiFeatureUsed("ai_chat", "native_chat_submit")

    viewModelScope.launch {
      try {
        var latestReply = ""
        withTimeout(AI_TIMEOUT_MS) {
          repository.streamChatReply(priorHistory, prompt).collect { partial ->
            latestReply = partial
            _uiState.update { it.copy(chatState = GenerationResultState.Streaming(partial)) }
          }
        }
        if (latestReply.isNotBlank()) {
          _uiState.update {
            it.copy(
              chatHistory = updatedHistory + ChatTurn(isUser = false, text = latestReply),
              chatState = GenerationResultState.Success(latestReply),
              lastNotificationBanner = "AI Chat response completed",
            )
          }
          notifyCompletion(
            featureName = "AI Chat",
            summary = latestReply.take(120),
          )
        } else {
          _uiState.update {
            it.copy(chatState = GenerationResultState.Error("Model returned an empty response."))
          }
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Chat generation timed out", e)
        _uiState.update {
          it.copy(
            chatState =
              GenerationResultState.Error("Chat generation timed out after 60 seconds.")
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Chat generation failed", e)
        _uiState.update {
          it.copy(
            chatState =
              GenerationResultState.Error(e.localizedMessage ?: "Failed to generate reply.")
          )
        }
      }
    }
  }

  fun updateImagePrompt(text: String) {
    _uiState.update { it.copy(imagePrompt = text) }
  }

  fun setImageReferenceBitmap(bitmap: Bitmap?) {
    _uiState.update { it.copy(imageReferenceBitmap = bitmap) }
  }

  fun generateImage(overridePrompt: String? = null) {
    val prompt = (overridePrompt ?: _uiState.value.imagePrompt).trim()
    if (prompt.isEmpty() || _uiState.value.imageState is ImageResultState.Loading) return
    val refBitmap = _uiState.value.imageReferenceBitmap

    _uiState.update {
      it.copy(
        imagePrompt = prompt,
        imageState = ImageResultState.Loading,
      )
    }

    analyticsTracker.logAiFeatureUsed(
      if (refBitmap != null) "image_editing" else "image_generation",
      "native_image_studio",
    )

    viewModelScope.launch {
      try {
        val generated =
          withTimeout(AI_TIMEOUT_MS) {
            repository.generateOrEditImage(prompt, refBitmap)
          }
        if (generated != null) {
          _uiState.update {
            it.copy(
              imageState = ImageResultState.Success(generated, prompt),
              lastNotificationBanner = "Image generation complete",
            )
          }
          notifyCompletion(
            featureName = "Image Studio",
            summary = "Artwork ready for \"$prompt\"",
          )
        } else {
          _uiState.update {
            it.copy(imageState = ImageResultState.Error("No image was returned by the model."))
          }
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Image generation timed out", e)
        _uiState.update {
          it.copy(
            imageState = ImageResultState.Error("Image generation timed out after 60 seconds.")
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Image generation failed", e)
        _uiState.update {
          it.copy(
            imageState = ImageResultState.Error(e.localizedMessage ?: "Image generation failed.")
          )
        }
      }
    }
  }

  fun setVisionBitmap(bitmap: Bitmap?) {
    _uiState.update { it.copy(visionBitmap = bitmap, visionState = GenerationResultState.Idle) }
  }

  fun updateVisionPrompt(text: String) {
    _uiState.update { it.copy(visionPrompt = text) }
  }

  fun analyzeVisionImage() {
    val bitmap = _uiState.value.visionBitmap
    val prompt = _uiState.value.visionPrompt.trim()
    if (bitmap == null || prompt.isEmpty() || _uiState.value.visionState is GenerationResultState.Loading) {
      return
    }

    _uiState.update { it.copy(visionState = GenerationResultState.Loading) }
    analyticsTracker.logAiFeatureUsed("vision_qa", "native_vision_studio")

    viewModelScope.launch {
      try {
        var latestText = ""
        withTimeout(AI_TIMEOUT_MS) {
          repository.streamVisionAnalysis(bitmap, prompt).collect { partial ->
            latestText = partial
            _uiState.update { it.copy(visionState = GenerationResultState.Streaming(partial)) }
          }
        }
        if (latestText.isNotBlank()) {
          _uiState.update {
            it.copy(
              visionState = GenerationResultState.Success(latestText),
              lastNotificationBanner = "Vision analysis complete",
            )
          }
          notifyCompletion(
            featureName = "Vision Q&A",
            summary = latestText.take(120),
          )
        } else {
          _uiState.update {
            it.copy(visionState = GenerationResultState.Error("Model returned an empty analysis."))
          }
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Vision analysis timed out", e)
        _uiState.update {
          it.copy(
            visionState = GenerationResultState.Error("Vision analysis timed out after 60 seconds.")
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Vision analysis failed", e)
        _uiState.update {
          it.copy(
            visionState =
              GenerationResultState.Error(e.localizedMessage ?: "Vision analysis failed.")
          )
        }
      }
    }
  }

  fun selectWriterMode(mode: WriterMode) {
    _uiState.update { it.copy(writerMode = mode) }
  }

  fun updateWriterInput(text: String) {
    _uiState.update { it.copy(writerInput = text) }
  }

  fun runWriterStudio() {
    val input = _uiState.value.writerInput.trim()
    val mode = _uiState.value.writerMode
    if (input.isEmpty() || _uiState.value.writerState is GenerationResultState.Loading) return

    _uiState.update { it.copy(writerState = GenerationResultState.Loading) }
    analyticsTracker.logAiFeatureUsed("writer_${mode.name.lowercase()}", "native_writer_studio")

    viewModelScope.launch {
      try {
        var latestText = ""
        withTimeout(AI_TIMEOUT_MS) {
          repository.streamWriterStudio(mode, input).collect { partial ->
            latestText = partial
            _uiState.update { it.copy(writerState = GenerationResultState.Streaming(partial)) }
          }
        }
        if (latestText.isNotBlank()) {
          _uiState.update {
            it.copy(
              writerState = GenerationResultState.Success(latestText),
              lastNotificationBanner = "${mode.label} complete",
            )
          }
          notifyCompletion(
            featureName = mode.label,
            summary = latestText.take(120),
          )
        } else {
          _uiState.update {
            it.copy(writerState = GenerationResultState.Error("Model returned an empty response."))
          }
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Writer studio timed out", e)
        _uiState.update {
          it.copy(
            writerState = GenerationResultState.Error("Generation timed out after 60 seconds.")
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Writer studio failed", e)
        _uiState.update {
          it.copy(
            writerState =
              GenerationResultState.Error(e.localizedMessage ?: "Writer generation failed.")
          )
        }
      }
    }
  }

  fun dismissNotificationBanner() {
    _uiState.update { it.copy(lastNotificationBanner = null) }
  }

  private fun notifyCompletion(featureName: String, summary: String) {
    notificationManager.showGenerationNotification(
      title = "MarsBot $featureName Ready",
      body = summary,
      featureName = featureName,
      openTab = "ai",
    )
  }
}
