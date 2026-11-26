package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.BiometricAvailability
import com.example.ui.theme.PixelCyan
import com.example.ui.theme.PixelEmerald
import com.example.ui.theme.PixelIndigo
import com.example.ui.theme.StudioBorderLight
import com.example.util.HapticFeedbackHelper
import com.example.util.UrlPolicy

@Composable
fun ServerAndPushConfigDialog(
  currentServerUrl: String,
  fcmToken: String?,
  isTopicSubscribed: Boolean,
  alertsEnabled: Boolean,
  hasNotificationPermission: Boolean,
  isAppLockEnabled: Boolean,
  biometricAvailability: BiometricAvailability,
  onToggleAppLock: (Boolean) -> Unit,
  onSaveServerUrl: (String) -> Unit,
  onToggleAlerts: (Boolean) -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onCopyToken: (String) -> Unit,
  onSendTestAlert: () -> Unit,
  onDismiss: () -> Unit,
) {
  val view = LocalView.current
  var urlInput by remember(currentServerUrl) { mutableStateOf(currentServerUrl) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    icon = {
      Icon(
        imageVector = Icons.Default.NotificationsActive,
        contentDescription = null,
        tint = PixelIndigo,
      )
    },
    title = {
      Text(
        text = stringResource(R.string.server_dialog_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = urlInput,
          onValueChange = { urlInput = it },
          label = { Text(stringResource(R.string.server_url_label)) },
          placeholder = { Text(stringResource(R.string.server_url_placeholder)) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("server_url_input"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          AssistChip(
            onClick = { urlInput = UrlPolicy.STUDIO_HOME_URL },
            label = { Text("marsbot.com") },
            colors = AssistChipDefaults.assistChipColors(containerColor = Color.White),
            border = BorderStroke(1.dp, StudioBorderLight),
          )
          AssistChip(
            onClick = { urlInput = "https://create-pixel-ai-app.vercel.app/" },
            label = { Text("Pixel Vercel") },
            colors = AssistChipDefaults.assistChipColors(containerColor = Color.White),
            border = BorderStroke(1.dp, StudioBorderLight),
          )
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color.White,
          border = BorderStroke(1.dp, StudioBorderLight),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.fcm_alerts_title),
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = stringResource(R.string.fcm_alerts_subtitle),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = alertsEnabled,
                onCheckedChange = { enabled ->
                  HapticFeedbackHelper.performTick(view)
                  onToggleAlerts(enabled)
                },
                modifier = Modifier.testTag("fcm_alerts_switch"),
              )
            }

            if (!hasNotificationPermission) {
              Spacer(modifier = Modifier.height(8.dp))
              OutlinedButton(
                onClick = onRequestNotificationPermission,
                modifier = Modifier.fillMaxWidth().testTag("enable_notifications_button"),
              ) {
                Text(stringResource(R.string.action_enable_alerts), color = PixelIndigo)
              }
            }
          }
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color.White,
          border = BorderStroke(1.dp, StudioBorderLight),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.lock_settings_title),
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text =
                  when (biometricAvailability) {
                    BiometricAvailability.AVAILABLE ->
                      stringResource(R.string.lock_settings_subtitle)
                    else -> stringResource(R.string.lock_unavailable_message)
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = isAppLockEnabled,
              onCheckedChange = { enabled ->
                HapticFeedbackHelper.performTick(view)
                onToggleAppLock(enabled)
              },
              modifier = Modifier.testTag("biometric_lock_switch"),
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color.White,
          border = BorderStroke(1.dp, StudioBorderLight),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.CloudDone,
                contentDescription = null,
                tint = if (isTopicSubscribed) PixelEmerald else PixelCyan,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (isTopicSubscribed) "FCM Subscribed (ai_generation_updates)"
                  else stringResource(R.string.fcm_token_label),
                style = MaterialTheme.typography.labelLarge,
              )
            }

            Text(
              text = fcmToken ?: stringResource(R.string.fcm_token_pending),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (!fcmToken.isNullOrBlank()) {
                OutlinedButton(
                  onClick = {
                    HapticFeedbackHelper.performConfirm(view)
                    onCopyToken(fcmToken)
                  },
                  modifier = Modifier.weight(1f).testTag("copy_fcm_token_button"),
                ) {
                  Icon(Icons.Default.ContentCopy, contentDescription = null, tint = PixelIndigo)
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(stringResource(R.string.action_copy_token), color = PixelIndigo)
                }
              }
              OutlinedButton(
                onClick = {
                  HapticFeedbackHelper.performAction(view)
                  onSendTestAlert()
                },
                modifier = Modifier.weight(1f).testTag("send_test_alert_button"),
              ) {
                Text(stringResource(R.string.action_test_alert), color = PixelCyan)
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          HapticFeedbackHelper.performAction(view)
          onSaveServerUrl(urlInput)
        },
        colors =
          ButtonDefaults.buttonColors(
            containerColor = PixelIndigo,
            contentColor = Color.White,
          ),
        modifier = Modifier.testTag("save_server_config_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("cancel_server_config_button"),
      ) {
        Text(stringResource(R.string.action_cancel), color = PixelIndigo)
      }
    },
  )
}

@Composable
fun ShareContentDialog(
  currentUrl: String,
  canShareCapturedImage: Boolean,
  onShareUrl: () -> Unit,
  onShareCapturedImage: () -> Unit,
  onDismiss: () -> Unit,
) {
  val view = LocalView.current

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Color.White,
    icon = {
      Icon(
        imageVector = Icons.Default.Share,
        contentDescription = null,
        tint = PixelIndigo,
      )
    },
    title = {
      Text(
        text = stringResource(R.string.share_dialog_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stringResource(R.string.share_dialog_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
          onClick = {
            HapticFeedbackHelper.performAction(view)
            onShareUrl()
          },
          shape = RoundedCornerShape(14.dp),
          color = Color.White,
          border = BorderStroke(1.dp, StudioBorderLight),
          modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("share_url_option_button"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Default.Link, contentDescription = null, tint = PixelIndigo)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.share_option_url_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = currentUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (canShareCapturedImage) {
          Surface(
            onClick = {
              HapticFeedbackHelper.performAction(view)
              onShareCapturedImage()
            },
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, StudioBorderLight),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("share_image_option_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Default.Image, contentDescription = null, tint = PixelCyan)
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.share_option_image_title),
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.share_option_image_subtitle),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("dismiss_share_dialog_button"),
      ) {
        Text(stringResource(R.string.action_cancel), color = PixelIndigo)
      }
    },
    modifier = Modifier.testTag("share_content_dialog"),
  )
}
