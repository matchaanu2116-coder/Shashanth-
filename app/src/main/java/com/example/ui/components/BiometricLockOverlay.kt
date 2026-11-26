package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.PixelAiTheme
import com.example.ui.theme.PixelIndigo
import com.example.ui.theme.PixelIndigoContainerLight
import com.example.ui.theme.PixelSpectrumColors
import com.example.ui.theme.StudioBorderLight
import com.example.util.HapticFeedbackHelper

@Composable
fun BiometricLockOverlay(
  errorMessage: String?,
  onUnlockClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  val spectrumBrush = remember { Brush.horizontalGradient(PixelSpectrumColors) }

  Surface(
    modifier = modifier.fillMaxSize().testTag("biometric_lock_overlay"),
    color = Color.White,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.White)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 28.dp, vertical = 32.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 400.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Box(contentAlignment = Alignment.BottomEnd) {
          Box(
            modifier =
              Modifier.size(98.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(spectrumBrush)
                .padding(3.5.dp)
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_pixel_ai_logo_1795698145453),
              contentDescription = stringResource(R.string.cd_app_logo),
              modifier = Modifier.matchParentSize().clip(RoundedCornerShape(22.dp)),
              contentScale = ContentScale.Crop,
            )
          }

          Surface(
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(1.5.dp, StudioBorderLight),
            shadowElevation = 3.dp,
            modifier = Modifier.size(36.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = PixelIndigo,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
          shape = CircleShape,
          color = PixelIndigoContainerLight,
        ) {
          Text(
            text = "PRIVATE WORKSPACE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = PixelIndigo,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = stringResource(R.string.lock_screen_title),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = stringResource(R.string.lock_screen_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )

        if (!errorMessage.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(18.dp))
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = errorMessage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Button(
          onClick = {
            HapticFeedbackHelper.performAction(view)
            onUnlockClick()
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = PixelIndigo,
              contentColor = Color.White,
            ),
          shape = CircleShape,
          modifier =
            Modifier.fillMaxWidth()
              .height(52.dp)
              .testTag("biometric_unlock_button"),
        ) {
          Icon(imageVector = Icons.Default.Fingerprint, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.lock_screen_unlock_button),
            style = MaterialTheme.typography.titleSmall,
          )
        }
      }
    }
  }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun BiometricLockOverlayPreview() {
  PixelAiTheme(darkTheme = false) {
    BiometricLockOverlay(
      errorMessage = null,
      onUnlockClick = {},
    )
  }
}
