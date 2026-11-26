package com.example.ai

import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class ChatTurn(
  val isUser: Boolean,
  val text: String,
)

enum class WriterMode(val label: String, val instructionPrefix: String) {
  SUMMARIZE(
    label = "Summarize",
    instructionPrefix = "Summarize the following clearly with key takeaways and bullet points:",
  ),
  TRANSLATE(
    label = "Translate",
    instructionPrefix =
      "Translate the following into natural, fluent English (or Spanish if already English, noting the target language):",
  ),
  CODE(
    label = "Code Helper",
    instructionPrefix =
      "Write clean, production-ready code or explain and fix the code for this request:",
  ),
  REWRITE(
    label = "Polish & Rewrite",
    instructionPrefix = "Rewrite and polish the following for clarity, tone, and impact:",
  ),
  IDEAS(
    label = "Brainstorm",
    instructionPrefix = "Generate 6 creative, actionable ideas and next steps for:",
  ),
}

class MarsBotAiRepository {
  private val flashModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      systemInstruction =
        content {
          text(
            "You are MarsBot, a helpful, concise, accurate AI assistant inside a crisp pure-white Android workspace."
          )
        },
    )
  }

  private val imageModel by lazy {
    val config = generationConfig {
      responseModalities = listOf(ResponseModality.IMAGE)
    }
    Firebase.ai.generativeModel(
      modelName = "gemini-nano-banana-2.1",
      generationConfig = config,
    )
  }

  fun streamChatReply(history: List<ChatTurn>, prompt: String): Flow<String> = flow {
    val sdkHistory: List<Content> =
      history.map { turn ->
        content(role = if (turn.isUser) "user" else "model") { text(turn.text) }
      }
    val chat = flashModel.startChat(history = sdkHistory)
    val builder = StringBuilder()
    chat.sendMessageStream(prompt).collect { chunk ->
      val delta = chunk.text.orEmpty()
      if (delta.isNotEmpty()) {
        builder.append(delta)
        emit(builder.toString())
      }
    }
  }

  suspend fun generateOrEditImage(prompt: String, referenceBitmap: Bitmap? = null): Bitmap? {
    val response =
      if (referenceBitmap != null) {
        imageModel.generateContent(
          content {
            image(referenceBitmap)
            text(prompt)
          }
        )
      } else {
        imageModel.generateContent(prompt)
      }

    val imagePart =
      response.candidates.firstOrNull()?.content?.parts?.filterIsInstance<ImagePart>()?.firstOrNull()
    return imagePart?.image
  }

  fun streamVisionAnalysis(bitmap: Bitmap, prompt: String): Flow<String> = flow {
    val builder = StringBuilder()
    flashModel
      .generateContentStream(
        content {
          image(bitmap)
          text(prompt)
        }
      )
      .collect { chunk ->
        val delta = chunk.text.orEmpty()
        if (delta.isNotEmpty()) {
          builder.append(delta)
          emit(builder.toString())
        }
      }
  }

  fun streamWriterStudio(mode: WriterMode, input: String): Flow<String> = flow {
    val fullPrompt = "${mode.instructionPrefix}\n\n$input"
    val builder = StringBuilder()
    flashModel.generateContentStream(fullPrompt).collect { chunk ->
      val delta = chunk.text.orEmpty()
      if (delta.isNotEmpty()) {
        builder.append(delta)
        emit(builder.toString())
      }
    }
  }
}
