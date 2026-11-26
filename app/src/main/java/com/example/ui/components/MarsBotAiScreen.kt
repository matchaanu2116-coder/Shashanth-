package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.View
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ai.ChatTurn
import com.example.ai.WriterMode
import com.example.ui.theme.PixelAiTheme
import com.example.ui.theme.PixelAmber
import com.example.ui.theme.PixelCyan
import com.example.ui.theme.PixelCyanContainerLight
import com.example.ui.theme.PixelEmerald
import com.example.ui.theme.PixelIndigo
import com.example.ui.theme.PixelIndigoContainerLight
import com.example.ui.theme.PixelMagenta
import com.example.ui.theme.PixelMagentaContainerLight
import com.example.ui.theme.StudioBorderLight
import com.example.util.HapticFeedbackHelper
import com.example.viewmodel.AiToolCategory
import com.example.viewmodel.GenerationResultState
import com.example.viewmodel.ImageResultState
import com.example.viewmodel.MarsBotAiUiState

@Composable
fun MarsBotAiScreen(
  uiState: MarsBotAiUiState,
  onSelectTool: (AiToolCategory) -> Unit,
  onChatPromptChange: (String) -> Unit,
  onSendChat: (String?) -> Unit,
  onClearChat: () -> Unit,
  onImagePromptChange: (String) -> Unit,
  onSetImageReference: (Bitmap?) -> Unit,
  onGenerateImage: (String?) -> Unit,
  onSaveGeneratedImage: (Bitmap, String) -> Unit,
  onShareGeneratedImage: (Bitmap, String) -> Unit = { _, _ -> },
  onShareText: (String) -> Unit,
  onSetVisionBitmap: (Bitmap?) -> Unit,
  onVisionPromptChange: (String) -> Unit,
  onAnalyzeVision: () -> Unit,
  onSelectWriterMode: (WriterMode) -> Unit,
  onWriterInputChange: (String) -> Unit,
  onRunWriter: () -> Unit,
  onDismissNotificationBanner: () -> Unit,
  onOpenPushSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val view = LocalView.current

  val imageEditPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        onSetImageReference(decodeScaledBitmap(context, uri))
      }
    }

  val visionPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        onSetVisionBitmap(decodeScaledBitmap(context, uri))
      }
    }

  Column(
    modifier = modifier.fillMaxSize().background(Color.White),
  ) {
    // Pure white tool selector strip
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .background(Color.White)
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AiToolCategory.entries.forEach { category ->
        val selected = uiState.selectedTool == category
        val accent = toolAccentColor(category)
        FilterChip(
          selected = selected,
          onClick = {
            HapticFeedbackHelper.performTick(view)
            onSelectTool(category)
          },
          label = {
            Text(
              text = category.label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = toolIcon(category),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          },
          colors =
            FilterChipDefaults.filterChipColors(
              containerColor = Color.White,
              labelColor = MaterialTheme.colorScheme.onSurface,
              iconColor = accent,
              selectedContainerColor = accent.copy(alpha = 0.12f),
              selectedLabelColor = accent,
              selectedLeadingIconColor = accent,
            ),
          border =
            FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selected,
              borderColor = StudioBorderLight,
              selectedBorderColor = accent,
            ),
          modifier = Modifier.testTag("ai_tool_chip_${category.name.lowercase()}"),
        )
      }
    }

    if (!uiState.lastNotificationBanner.isNullOrBlank()) {
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickableBorderCard(),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, PixelEmerald.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Default.NotificationsActive,
            contentDescription = null,
            tint = PixelEmerald,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = uiState.lastNotificationBanner,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )
          OutlinedButton(
            onClick = onOpenPushSettings,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            modifier = Modifier.heightIn(min = 36.dp),
          ) {
            Text("FCM", style = MaterialTheme.typography.labelSmall, color = PixelIndigo)
          }
          IconButton(
            onClick = onDismissNotificationBanner,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Dismiss notification banner")
          }
        }
      }
    }

    Box(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .background(Color.White)
    ) {
      when (uiState.selectedTool) {
        AiToolCategory.CHAT ->
          AiChatPane(
            history = uiState.chatHistory,
            prompt = uiState.chatPrompt,
            chatState = uiState.chatState,
            onPromptChange = onChatPromptChange,
            onSend = onSendChat,
            onClearChat = onClearChat,
            onCopyText = { text -> copyToClipboard(context, view, text) },
          )
        AiToolCategory.IMAGE ->
          ImageStudioPane(
            prompt = uiState.imagePrompt,
            referenceBitmap = uiState.imageReferenceBitmap,
            imageState = uiState.imageState,
            onPromptChange = onImagePromptChange,
            onPickReference = {
              imageEditPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            onClearReference = { onSetImageReference(null) },
            onGenerate = onGenerateImage,
            onSaveBitmap = onSaveGeneratedImage,
            onShareBitmap = onShareGeneratedImage,
          )
        AiToolCategory.VISION ->
          VisionQaPane(
            bitmap = uiState.visionBitmap,
            prompt = uiState.visionPrompt,
            visionState = uiState.visionState,
            onPickImage = {
              visionPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            onPromptChange = onVisionPromptChange,
            onAnalyze = onAnalyzeVision,
            onCopyText = { text -> copyToClipboard(context, view, text) },
          )
        AiToolCategory.WRITER ->
          WriterStudioPane(
            mode = uiState.writerMode,
            input = uiState.writerInput,
            writerState = uiState.writerState,
            onSelectMode = onSelectWriterMode,
            onInputChange = onWriterInputChange,
            onRun = onRunWriter,
            onCopyText = { text -> copyToClipboard(context, view, text) },
            onShareText = onShareText,
          )
      }
    }
  }
}

@Composable
private fun AiChatPane(
  history: List<ChatTurn>,
  prompt: String,
  chatState: GenerationResultState,
  onPromptChange: (String) -> Unit,
  onSend: (String?) -> Unit,
  onClearChat: () -> Unit,
  onCopyText: (String) -> Unit,
) {
  val view = LocalView.current
  val listState = rememberLazyListState()
  val isGenerating = chatState is GenerationResultState.Loading || chatState is GenerationResultState.Streaming

  LaunchedEffect(history.size, chatState) {
    if (history.isNotEmpty()) {
      listState.animateScrollToItem(history.lastIndex)
    }
  }

  Column(
    modifier = Modifier.fillMaxSize().background(Color.White).imePadding(),
  ) {
    LazyColumn(
      state = listState,
      modifier = Modifier.weight(1f).fillMaxWidth(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (history.isEmpty() && chatState is GenerationResultState.Idle) {
        item {
          PureWhiteWelcomeCard(
            title = "MarsBot AI Assistant",
            subtitle =
              "Ask anything, brainstorm, write emails, debug code, or generate ideas with Gemini on a crisp white workspace.",
            accent = PixelIndigo,
            icon = Icons.Default.AutoAwesome,
          )
          Spacer(modifier = Modifier.height(12.dp))
          val starters =
            listOf(
              "Build a launch checklist for marsbot.com",
              "Write clean Kotlin coroutine retry logic",
              "Explain AI image diffusion simply",
              "Draft a product update email",
            )
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            starters.forEach { suggestion ->
              AssistChip(
                onClick = {
                  HapticFeedbackHelper.performAction(view)
                  onSend(suggestion)
                },
                label = { Text(suggestion, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = {
                  Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = PixelIndigo,
                    modifier = Modifier.size(16.dp),
                  )
                },
                colors = AssistChipDefaults.assistChipColors(containerColor = Color.White),
                border = BorderStroke(1.dp, StudioBorderLight),
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }

      items(history) { turn ->
        ChatBubbleCard(turn = turn, onCopyText = onCopyText)
      }

      when (chatState) {
        is GenerationResultState.Loading -> {
          item {
            StreamingBubbleCard(text = "MarsBot is thinking…", isStreaming = true)
          }
        }
        is GenerationResultState.Streaming -> {
          item {
            StreamingBubbleCard(text = chatState.text, isStreaming = true)
          }
        }
        is GenerationResultState.Error -> {
          item {
            ErrorBannerCard(message = chatState.message)
          }
        }
        else -> Unit
      }
    }

    Surface(
      color = Color.White,
      shadowElevation = 4.dp,
      border = BorderStroke(1.dp, StudioBorderLight),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (history.isNotEmpty()) {
          IconButton(
            onClick = {
              HapticFeedbackHelper.performTick(view)
              onClearChat()
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_chat_button"),
          ) {
            Icon(
              imageVector = Icons.Default.DeleteOutline,
              contentDescription = "Clear conversation",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        OutlinedTextField(
          value = prompt,
          onValueChange = onPromptChange,
          placeholder = { Text("Ask MarsBot anything…") },
          maxLines = 4,
          colors = pureWhiteTextFieldColors(PixelIndigo),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.weight(1f).testTag("chat_prompt_input"),
        )

        Button(
          onClick = {
            HapticFeedbackHelper.performAction(view)
            onSend(null)
          },
          enabled = prompt.isNotBlank() && !isGenerating,
          shape = CircleShape,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = PixelIndigo,
              contentColor = Color.White,
            ),
          contentPadding = PaddingValues(0.dp),
          modifier = Modifier.size(48.dp).testTag("chat_send_button"),
        ) {
          if (isGenerating) {
            CircularProgressIndicator(
              color = Color.White,
              strokeWidth = 2.dp,
              modifier = Modifier.size(20.dp),
            )
          } else {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = "Send prompt",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ChatBubbleCard(
  turn: ChatTurn,
  onCopyText: (String) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = if (turn.isUser) Arrangement.End else Arrangement.Start,
  ) {
    Surface(
      shape =
        RoundedCornerShape(
          topStart = 18.dp,
          topEnd = 18.dp,
          bottomStart = if (turn.isUser) 18.dp else 4.dp,
          bottomEnd = if (turn.isUser) 4.dp else 18.dp,
        ),
      color = if (turn.isUser) PixelIndigo else Color.White,
      border = if (turn.isUser) null else BorderStroke(1.dp, StudioBorderLight),
      shadowElevation = if (turn.isUser) 0.dp else 1.dp,
      modifier = Modifier.widthIn(max = 330.dp),
    ) {
      Column(modifier = Modifier.padding(14.dp)) {
        Text(
          text = turn.text,
          style = MaterialTheme.typography.bodyMedium,
          color = if (turn.isUser) Color.White else MaterialTheme.colorScheme.onSurface,
        )
        if (!turn.isUser) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.End,
          ) {
            IconButton(
              onClick = { onCopyText(turn.text) },
              modifier = Modifier.size(32.dp),
            ) {
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy response",
                tint = PixelIndigo,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StreamingBubbleCard(text: String, isStreaming: Boolean) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = Color.White,
    border = BorderStroke(1.dp, PixelIndigo.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (isStreaming) {
        CircularProgressIndicator(
          color = PixelIndigo,
          strokeWidth = 2.dp,
          modifier = Modifier.size(18.dp).padding(top = 2.dp),
        )
      }
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun ImageStudioPane(
  prompt: String,
  referenceBitmap: Bitmap?,
  imageState: ImageResultState,
  onPromptChange: (String) -> Unit,
  onPickReference: () -> Unit,
  onClearReference: () -> Unit,
  onGenerate: (String?) -> Unit,
  onSaveBitmap: (Bitmap, String) -> Unit,
  onShareBitmap: (Bitmap, String) -> Unit,
) {
  val view = LocalView.current
  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.White)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    PureWhiteWelcomeCard(
      title = "AI Image & Sprite Studio",
      subtitle =
        "Generate artwork from text or pick a photo to remix and edit with Nano Banana 2.1.",
      accent = PixelMagenta,
      icon = Icons.Default.Brush,
    )

    OutlinedTextField(
      value = prompt,
      onValueChange = onPromptChange,
      label = { Text("Image prompt") },
      placeholder = { Text("e.g., Isometric pastel pixel art mars rover on clean white background") },
      minLines = 2,
      maxLines = 4,
      colors = pureWhiteTextFieldColors(PixelMagenta),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth().testTag("image_prompt_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(
        "Minimalist geometric MarsBot logo on white",
        "Cute 3D robot mascot holding glowing crystal",
        "Pixel art space station icon set",
      ).forEach { preset ->
        AssistChip(
          onClick = {
            HapticFeedbackHelper.performTick(view)
            onPromptChange(preset)
          },
          label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
          colors = AssistChipDefaults.assistChipColors(containerColor = Color.White),
          border = BorderStroke(1.dp, StudioBorderLight),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onPickReference,
        modifier = Modifier.weight(1f).height(48.dp).testTag("pick_reference_image_button"),
      ) {
        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = PixelCyan)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (referenceBitmap != null) "Change Photo" else "Edit Photo",
          color = PixelCyan,
        )
      }

      Button(
        onClick = {
          HapticFeedbackHelper.performAction(view)
          onGenerate(null)
        },
        enabled = prompt.isNotBlank() && imageState !is ImageResultState.Loading,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = PixelMagenta,
            contentColor = Color.White,
          ),
        modifier = Modifier.weight(1f).height(48.dp).testTag("generate_image_button"),
      ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (referenceBitmap != null) "Remix Image" else "Generate")
      }
    }

    if (referenceBitmap != null) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, StudioBorderLight),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Image(
            bitmap = referenceBitmap.asImageBitmap(),
            contentDescription = "Reference image for editing",
            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
            contentScale = ContentScale.Crop,
          )
          Spacer(modifier = Modifier.width(12.dp))
          Text(
            text = "Reference photo attached for AI editing",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = onClearReference) {
            Icon(Icons.Default.Close, contentDescription = "Remove reference image")
          }
        }
      }
    }

    when (imageState) {
      is ImageResultState.Idle -> {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color.White,
          border = BorderStroke(1.dp, StudioBorderLight),
          modifier = Modifier.fillMaxWidth().height(200.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Default.Brush,
              contentDescription = null,
              tint = PixelMagenta.copy(alpha = 0.6f),
              modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Your generated artwork appears here",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      is ImageResultState.Loading -> {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color.White,
          border = BorderStroke(1.dp, PixelMagenta.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth().height(240.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            CircularProgressIndicator(color = PixelMagenta)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
              text = "Generating image (may take 30–60s)…",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "You will get a completion alert when ready.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      is ImageResultState.Success -> {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = Color.White),
          border = BorderStroke(1.dp, StudioBorderLight),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Image(
              bitmap = imageState.bitmap.asImageBitmap(),
              contentDescription = "AI generated artwork: ${imageState.prompt}",
              modifier =
                Modifier.fillMaxWidth()
                  .heightIn(min = 220.dp, max = 380.dp)
                  .clip(RoundedCornerShape(14.dp)),
              contentScale = ContentScale.Fit,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = {
                  HapticFeedbackHelper.performConfirm(view)
                  onSaveBitmap(imageState.bitmap, imageState.prompt)
                },
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = PixelEmerald,
                    contentColor = Color.White,
                  ),
                modifier = Modifier.weight(1f).height(48.dp).testTag("save_generated_image_button"),
              ) {
                Icon(Icons.Default.Download, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save")
              }
              OutlinedButton(
                onClick = {
                  HapticFeedbackHelper.performAction(view)
                  onShareBitmap(imageState.bitmap, imageState.prompt)
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("share_generated_image_button"),
              ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = PixelIndigo)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share", color = PixelIndigo)
              }
            }
          }
        }
      }
      is ImageResultState.Error -> {
        ErrorBannerCard(message = imageState.message)
      }
    }
  }
}

@Composable
private fun VisionQaPane(
  bitmap: Bitmap?,
  prompt: String,
  visionState: GenerationResultState,
  onPickImage: () -> Unit,
  onPromptChange: (String) -> Unit,
  onAnalyze: () -> Unit,
  onCopyText: (String) -> Unit,
) {
  val view = LocalView.current
  val isAnalyzing =
    visionState is GenerationResultState.Loading || visionState is GenerationResultState.Streaming

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.White)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    PureWhiteWelcomeCard(
      title = "Vision & Photo Q&A",
      subtitle = "Select any photo, screenshot, or document to extract text, analyze details, or ask questions.",
      accent = PixelCyan,
      icon = Icons.Default.ImageSearch,
    )

    OutlinedButton(
      onClick = onPickImage,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_vision_photo_button"),
    ) {
      Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = PixelCyan)
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = if (bitmap == null) "Choose Photo with Photo Picker" else "Choose Another Photo",
        color = PixelCyan,
      )
    }

    if (bitmap != null) {
      Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "Selected photo for vision analysis",
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(max = 220.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, StudioBorderLight, RoundedCornerShape(16.dp)),
        contentScale = ContentScale.Fit,
      )
    }

    OutlinedTextField(
      value = prompt,
      onValueChange = onPromptChange,
      label = { Text("Question about the photo") },
      colors = pureWhiteTextFieldColors(PixelCyan),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth().testTag("vision_prompt_input"),
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(
        "Extract all visible text accurately",
        "Explain what is happening in this image",
        "Check UI design and suggest improvements",
      ).forEach { preset ->
        AssistChip(
          onClick = {
            HapticFeedbackHelper.performTick(view)
            onPromptChange(preset)
          },
          label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
          colors = AssistChipDefaults.assistChipColors(containerColor = Color.White),
          border = BorderStroke(1.dp, StudioBorderLight),
        )
      }
    }

    Button(
      onClick = {
        HapticFeedbackHelper.performAction(view)
        onAnalyze()
      },
      enabled = bitmap != null && prompt.isNotBlank() && !isAnalyzing,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = PixelCyan,
          contentColor = Color.White,
        ),
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("analyze_vision_button"),
    ) {
      if (isAnalyzing) {
        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(if (isAnalyzing) "Analyzing…" else "Analyze Photo")
    }

    when (visionState) {
      is GenerationResultState.Streaming -> StreamingBubbleCard(visionState.text, isStreaming = true)
      is GenerationResultState.Success ->
        ResultOutputCard(title = "Vision Analysis", text = visionState.text, accent = PixelCyan, onCopyText = onCopyText)
      is GenerationResultState.Error -> ErrorBannerCard(visionState.message)
      else -> Unit
    }
  }
}

@Composable
private fun WriterStudioPane(
  mode: WriterMode,
  input: String,
  writerState: GenerationResultState,
  onSelectMode: (WriterMode) -> Unit,
  onInputChange: (String) -> Unit,
  onRun: () -> Unit,
  onCopyText: (String) -> Unit,
  onShareText: (String) -> Unit,
) {
  val view = LocalView.current
  val isRunning =
    writerState is GenerationResultState.Loading || writerState is GenerationResultState.Streaming

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.White)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    PureWhiteWelcomeCard(
      title = "Writer, Translator & Code Lab",
      subtitle = "Summarize notes, translate languages, polish copy, brainstorm, or generate code.",
      accent = PixelAmber,
      icon = Icons.Default.Code,
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      WriterMode.entries.forEach { entry ->
        val selected = entry == mode
        FilterChip(
          selected = selected,
          onClick = {
            HapticFeedbackHelper.performTick(view)
            onSelectMode(entry)
          },
          label = { Text(entry.label) },
          colors =
            FilterChipDefaults.filterChipColors(
              containerColor = Color.White,
              selectedContainerColor = PixelIndigoContainerLight,
              selectedLabelColor = PixelIndigo,
            ),
          border =
            FilterChipDefaults.filterChipBorder(
              enabled = true,
              selected = selected,
              borderColor = StudioBorderLight,
              selectedBorderColor = PixelIndigo,
            ),
        )
      }
    }

    OutlinedTextField(
      value = input,
      onValueChange = onInputChange,
      label = { Text("Input text or coding task") },
      placeholder = { Text("Paste text to summarize, translate, rewrite, or describe code…") },
      minLines = 4,
      maxLines = 8,
      colors = pureWhiteTextFieldColors(PixelIndigo),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth().testTag("writer_input_field"),
    )

    Button(
      onClick = {
        HapticFeedbackHelper.performAction(view)
        onRun()
      },
      enabled = input.isNotBlank() && !isRunning,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = PixelIndigo,
          contentColor = Color.White,
        ),
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("writer_run_button"),
    ) {
      if (isRunning) {
        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
      }
      Text(if (isRunning) "Generating…" else "Run ${mode.label}")
    }

    when (writerState) {
      is GenerationResultState.Streaming -> StreamingBubbleCard(writerState.text, isStreaming = true)
      is GenerationResultState.Success -> {
        ResultOutputCard(
          title = mode.label,
          text = writerState.text,
          accent = PixelIndigo,
          onCopyText = onCopyText,
          onShareText = onShareText,
        )
      }
      is GenerationResultState.Error -> ErrorBannerCard(writerState.message)
      else -> Unit
    }
  }
}

@Composable
private fun PureWhiteWelcomeCard(
  title: String,
  subtitle: String,
  accent: Color,
  icon: ImageVector,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = Color.White,
    border = BorderStroke(1.dp, StudioBorderLight),
    shadowElevation = 1.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier =
          Modifier.size(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent)
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun ResultOutputCard(
  title: String,
  text: String,
  accent: Color,
  onCopyText: (String) -> Unit,
  onShareText: ((String) -> Unit)? = null,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = Color.White,
    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
    shadowElevation = 1.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = accent,
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onCopyText(text) }) {
          Icon(Icons.Default.ContentCopy, contentDescription = "Copy result", tint = accent)
        }
        if (onShareText != null) {
          IconButton(onClick = { onShareText(text) }) {
            Icon(Icons.Default.Share, contentDescription = "Share result", tint = accent)
          }
        }
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun ErrorBannerCard(message: String) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.errorContainer,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.error,
      modifier = Modifier.padding(14.dp),
    )
  }
}

@Composable
private fun pureWhiteTextFieldColors(accent: Color) =
  OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedBorderColor = accent,
    unfocusedBorderColor = StudioBorderLight,
  )

private fun toolIcon(category: AiToolCategory): ImageVector =
  when (category) {
    AiToolCategory.CHAT -> Icons.Default.ChatBubbleOutline
    AiToolCategory.IMAGE -> Icons.Default.Brush
    AiToolCategory.VISION -> Icons.Default.ImageSearch
    AiToolCategory.WRITER -> Icons.Default.Code
  }

private fun toolAccentColor(category: AiToolCategory): Color =
  when (category) {
    AiToolCategory.CHAT -> PixelIndigo
    AiToolCategory.IMAGE -> PixelMagenta
    AiToolCategory.VISION -> PixelCyan
    AiToolCategory.WRITER -> PixelAmber
  }

private fun Modifier.clickableBorderCard(): Modifier = this

private fun copyToClipboard(context: Context, view: View, text: String) {
  HapticFeedbackHelper.performConfirm(view)
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
  clipboard?.setPrimaryClip(ClipData.newPlainText("MarsBot AI Output", text))
}

@Suppress("DEPRECATION")
private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
  return runCatching {
    val raw =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
          decoder.isMutableRequired = true
        }
      } else {
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
      }
    val maxDim = 1280
    val scale = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height, 1f)
    if (scale < 1f) {
      Bitmap.createScaledBitmap(
        raw,
        (raw.width * scale).toInt().coerceAtLeast(1),
        (raw.height * scale).toInt().coerceAtLeast(1),
        true,
      )
    } else {
      raw
    }
  }.getOrNull()
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun MarsBotAiChatPreview() {
  PixelAiTheme(darkTheme = false) {
    MarsBotAiScreen(
      uiState =
        MarsBotAiUiState(
          selectedTool = AiToolCategory.CHAT,
          chatHistory =
            listOf(
              ChatTurn(isUser = true, text = "Give me a quick overview of MarsBot features."),
              ChatTurn(
                isUser = false,
                text =
                  "MarsBot includes AI Chat, Image Generation, Vision Q&A, Writer & Code tools, marsbot.com web control, and FCM completion notifications.",
              ),
            ),
          lastNotificationBanner = "AI Chat response completed",
        ),
      onSelectTool = {},
      onChatPromptChange = {},
      onSendChat = {},
      onClearChat = {},
      onImagePromptChange = {},
      onSetImageReference = {},
      onGenerateImage = {},
      onSaveGeneratedImage = { _, _ -> },
      onShareText = {},
      onSetVisionBitmap = {},
      onVisionPromptChange = {},
      onAnalyzeVision = {},
      onSelectWriterMode = {},
      onWriterInputChange = {},
      onRunWriter = {},
      onDismissNotificationBanner = {},
      onOpenPushSettings = {},
    )
  }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun MarsBotImageStudioPreview() {
  PixelAiTheme(darkTheme = false) {
    MarsBotAiScreen(
      uiState =
        MarsBotAiUiState(
          selectedTool = AiToolCategory.IMAGE,
          imagePrompt = "Minimalist geometric MarsBot logo on pure white",
        ),
      onSelectTool = {},
      onChatPromptChange = {},
      onSendChat = {},
      onClearChat = {},
      onImagePromptChange = {},
      onSetImageReference = {},
      onGenerateImage = {},
      onSaveGeneratedImage = { _, _ -> },
      onShareText = {},
      onSetVisionBitmap = {},
      onVisionPromptChange = {},
      onAnalyzeVision = {},
      onSelectWriterMode = {},
      onWriterInputChange = {},
      onRunWriter = {},
      onDismissNotificationBanner = {},
      onOpenPushSettings = {},
    )
  }
}
