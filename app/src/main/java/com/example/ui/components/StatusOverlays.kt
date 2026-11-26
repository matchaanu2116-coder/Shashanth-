package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.PixelCyan
import com.example.ui.theme.PixelCyanContainerLight
import com.example.ui.theme.PixelEmerald
import com.example.ui.theme.PixelIndigo
import com.example.ui.theme.PixelIndigoContainerLight
import com.example.ui.theme.PixelMagenta
import com.example.ui.theme.PixelMagentaContainerLight
import com.example.ui.theme.PixelSpectrumColors
import com.example.util.HapticFeedbackHelper
import com.example.util.UrlPolicy
import com.example.viewmodel.WebErrorState

@Composable
fun InitialLoadingOverlay(
  visible: Boolean,
  progress: Int,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(150)),
    exit = fadeOut(tween(300)),
    modifier = modifier,
  ) {
    val infiniteTransition = rememberInfiniteTransition(label = "splash_pulse")
    val pulseScale by
      infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec =
          infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
          ),
        label = "pulse_scale",
      )
    val spectrumBrush = remember { Brush.horizontalGradient(PixelSpectrumColors) }

    Box(
      modifier = Modifier.fillMaxSize().background(Color.White),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 360.dp).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier =
            Modifier.size(106.dp)
              .scale(pulseScale)
              .clip(RoundedCornerShape(28.dp))
              .background(spectrumBrush)
              .padding(4.dp)
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_pixel_ai_logo_1795698145453),
            contentDescription = stringResource(R.string.cd_app_logo),
            modifier = Modifier.matchParentSize().clip(RoundedCornerShape(24.dp)),
            contentScale = ContentScale.Crop,
          )
        }

        Spacer(modifier = Modifier.height(26.dp))

        Text(
          text = stringResource(R.string.loading_studio_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
          text = stringResource(R.string.loading_studio_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(8.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth(fraction = (progress.coerceAtLeast(14)) / 100f)
                .height(8.dp)
                .clip(CircleShape)
                .background(spectrumBrush)
          )
        }
      }
    }
  }
}

@Composable
fun OfflineErrorOverlay(
  isOnline: Boolean,
  serverUrl: String,
  errorState: WebErrorState?,
  onRetry: () -> Unit,
  onOpenAiStudio: () -> Unit,
  onOpenInBrowser: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val spectrumBrush = remember { Brush.horizontalGradient(PixelSpectrumColors) }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Color.White)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 460.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_offline_colorful_1795698653055),
        contentDescription = stringResource(R.string.cd_offline_illustration),
        modifier =
          Modifier.fillMaxWidth()
            .height(220.dp)
            .clip(MaterialTheme.shapes.large),
        contentScale = ContentScale.Fit,
      )

      Spacer(modifier = Modifier.height(20.dp))

      Surface(
        shape = CircleShape,
        color =
          if (isOnline) PixelEmerald.copy(alpha = 0.14f)
          else MaterialTheme.colorScheme.errorContainer,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = if (isOnline) Icons.Default.Wifi else Icons.Default.WifiOff,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = if (isOnline) PixelEmerald else MaterialTheme.colorScheme.error,
          )
          Text(
            text =
              if (isOnline) stringResource(R.string.status_online)
              else stringResource(R.string.status_offline),
            style = MaterialTheme.typography.labelMedium,
            color =
              if (isOnline) PixelEmerald
              else MaterialTheme.colorScheme.error,
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text =
          if (!isOnline) stringResource(R.string.error_offline_title)
          else stringResource(R.string.error_load_failed_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text =
          if (!isOnline) stringResource(R.string.error_offline_message)
          else stringResource(R.string.error_load_failed_message, UrlPolicy.sanitizeDisplayHost(serverUrl)),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      if (errorState != null && errorState.description.isNotBlank()) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = stringResource(R.string.error_code_label, errorState.description),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
          textAlign = TextAlign.Center,
        )
      }

      Spacer(modifier = Modifier.height(24.dp))

      Button(
        onClick = onOpenAiStudio,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = PixelIndigo,
            contentColor = Color.White,
          ),
        modifier =
          Modifier.fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .testTag("error_open_ai_studio_button"),
      ) {
        Icon(Icons.Default.AutoAwesome, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.action_open_ai_studio))
      }

      Spacer(modifier = Modifier.height(12.dp))

      Button(
        onClick = onRetry,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
          ),
        modifier =
          Modifier.fillMaxWidth()
            .height(50.dp)
            .clip(CircleShape)
            .background(spectrumBrush)
            .testTag("retry_button"),
      ) {
        Icon(Icons.Default.Refresh, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.action_retry))
      }

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedButton(
        onClick = onOpenInBrowser,
        modifier =
          Modifier.fillMaxWidth()
            .height(50.dp)
            .testTag("open_browser_button"),
      ) {
        Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = PixelIndigo)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.action_open_browser), color = PixelIndigo)
      }
    }
  }
}

@Composable
fun ImmersiveFloatingControls(
  canGoBack: Boolean,
  onBack: () -> Unit,
  onReload: () -> Unit,
  onShare: () -> Unit = {},
  onExitImmersive: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val spectrumBrush = remember { Brush.horizontalGradient(PixelSpectrumColors) }

  Surface(
    modifier =
      modifier
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(12.dp)
        .border(width = 1.5.dp, brush = spectrumBrush, shape = CircleShape),
    shape = CircleShape,
    color = Color.White.copy(alpha = 0.96f),
    shadowElevation = 6.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      if (canGoBack) {
        IconButton(
          onClick = onBack,
          colors =
            IconButtonDefaults.iconButtonColors(
              containerColor = PixelIndigoContainerLight,
              contentColor = PixelIndigo,
            ),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("immersive_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
          )
        }
      }
      IconButton(
        onClick = {
          HapticFeedbackHelper.performTick(view)
          onReload()
        },
        colors =
          IconButtonDefaults.iconButtonColors(
            containerColor = PixelCyanContainerLight,
            contentColor = PixelCyan,
          ),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("immersive_reload_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Refresh,
          contentDescription = stringResource(R.string.cd_reload),
        )
      }
      IconButton(
        onClick = {
          HapticFeedbackHelper.performTick(view)
          onShare()
        },
        colors =
          IconButtonDefaults.iconButtonColors(
            containerColor = PixelIndigoContainerLight,
            contentColor = PixelIndigo,
          ),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("immersive_share_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Share,
          contentDescription = stringResource(R.string.cd_share),
        )
      }
      IconButton(
        onClick = onExitImmersive,
        colors =
          IconButtonDefaults.iconButtonColors(
            containerColor = PixelMagentaContainerLight,
            contentColor = PixelMagenta,
          ),
        modifier =
          Modifier.minimumInteractiveComponentSize().testTag("exit_fullscreen_button"),
      ) {
        Icon(
          imageVector = Icons.Default.FullscreenExit,
          contentDescription = stringResource(R.string.cd_exit_fullscreen),
        )
      }
    }
  }
}
