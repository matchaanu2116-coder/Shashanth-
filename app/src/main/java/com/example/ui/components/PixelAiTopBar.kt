package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.PixelAiTheme
import com.example.ui.theme.PixelAmber
import com.example.ui.theme.PixelCyan
import com.example.ui.theme.PixelCyanContainerLight
import com.example.ui.theme.PixelEmerald
import com.example.ui.theme.PixelIndigo
import com.example.ui.theme.PixelIndigoContainerLight
import com.example.ui.theme.PixelMagenta
import com.example.ui.theme.PixelMagentaContainerLight
import com.example.ui.theme.PixelSpectrumColors
import com.example.ui.theme.StudioBorderLight
import com.example.util.HapticFeedbackHelper
import com.example.util.UrlPolicy
import com.example.viewmodel.WorkspaceTab

@Composable
fun PixelAiTopBar(
  activeTab: WorkspaceTab,
  title: String,
  currentUrl: String,
  serverHomeUrl: String,
  progress: Int,
  canGoBack: Boolean,
  canGoForward: Boolean,
  isOnline: Boolean,
  isDesktopMode: Boolean,
  isForceWhitePage: Boolean,
  alertsReady: Boolean,
  isAppLockEnabled: Boolean,
  onSelectTab: (WorkspaceTab) -> Unit,
  onOpenServerConfig: () -> Unit,
  onToggleAppLock: () -> Unit,
  onLockNow: () -> Unit,
  onBack: () -> Unit,
  onForward: () -> Unit,
  onReload: () -> Unit,
  onHome: () -> Unit,
  onToggleFullscreen: () -> Unit,
  onOpenShareSheet: () -> Unit,
  onShareUrl: () -> Unit,
  onShareSnapshot: () -> Unit,
  onOpenInBrowser: () -> Unit,
  onToggleDesktopMode: () -> Unit,
  onToggleForceWhitePage: () -> Unit,
  onClearCache: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val view = LocalView.current
  var menuExpanded by remember { mutableStateOf(false) }
  val spectrumBrush = remember { Brush.horizontalGradient(PixelSpectrumColors) }
  val displayHost =
    UrlPolicy.sanitizeDisplayHost(
      if (activeTab == WorkspaceTab.WEB_PORTAL) currentUrl else serverHomeUrl
    )

  Surface(
    modifier = modifier.fillMaxWidth(),
    color = Color.White,
    tonalElevation = 0.dp,
    shadowElevation = 2.dp,
  ) {
    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(38.dp)
              .clip(RoundedCornerShape(11.dp))
              .background(spectrumBrush)
              .padding(2.dp)
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_pixel_ai_logo_1795698145453),
            contentDescription = stringResource(R.string.cd_app_logo),
            modifier = Modifier.matchParentSize().clip(RoundedCornerShape(9.dp)),
            contentScale = ContentScale.Crop,
          )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (activeTab == WorkspaceTab.AI_STUDIO) stringResource(R.string.app_name) else title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Box(
              modifier =
                Modifier.clip(CircleShape)
                  .background(
                    if (isOnline) PixelEmerald.copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.errorContainer
                  )
                  .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector = if (isOnline) Icons.Default.Lock else Icons.Default.WifiOff,
                  contentDescription =
                    if (isOnline) stringResource(R.string.cd_secure_connection)
                    else stringResource(R.string.status_offline),
                  tint = if (isOnline) PixelEmerald else MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(10.dp),
                )
                Text(
                  text = displayHost,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          IconButton(
            onClick = {
              HapticFeedbackHelper.performTick(view)
              if (isAppLockEnabled) onLockNow() else onToggleAppLock()
            },
            colors =
              IconButtonDefaults.iconButtonColors(
                containerColor =
                  if (isAppLockEnabled) PixelIndigoContainerLight else Color.Transparent,
                contentColor =
                  if (isAppLockEnabled) PixelIndigo else MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("app_lock_button"),
          ) {
            Icon(
              imageVector = if (isAppLockEnabled) Icons.Default.Lock else Icons.Default.LockOpen,
              contentDescription = stringResource(R.string.cd_app_lock),
            )
          }

          IconButton(
            onClick = onOpenServerConfig,
            colors =
              IconButtonDefaults.iconButtonColors(
                containerColor = if (alertsReady) PixelIndigoContainerLight else Color.Transparent,
                contentColor = if (alertsReady) PixelIndigo else MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("push_settings_button"),
          ) {
            Icon(
              imageVector =
                if (alertsReady) Icons.Default.NotificationsActive
                else Icons.Default.NotificationsNone,
              contentDescription = stringResource(R.string.server_dialog_title),
            )
          }

          if (activeTab == WorkspaceTab.WEB_PORTAL) {
            IconButton(
              onClick = onBack,
              enabled = canGoBack,
              colors =
                IconButtonDefaults.iconButtonColors(
                  containerColor =
                    if (canGoBack) PixelIndigoContainerLight else Color.Transparent,
                  contentColor = PixelIndigo,
                ),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("nav_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
              )
            }

            IconButton(
              onClick = onForward,
              enabled = canGoForward,
              colors =
                IconButtonDefaults.iconButtonColors(
                  containerColor =
                    if (canGoForward) PixelIndigoContainerLight else Color.Transparent,
                  contentColor = PixelIndigo,
                ),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("nav_forward_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.cd_forward),
              )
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
              modifier = Modifier.minimumInteractiveComponentSize().testTag("nav_reload_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = stringResource(R.string.cd_reload),
              )
            }

            IconButton(
              onClick = onToggleFullscreen,
              colors =
                IconButtonDefaults.iconButtonColors(
                  containerColor = PixelMagentaContainerLight,
                  contentColor = PixelMagenta,
                ),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("fullscreen_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Fullscreen,
                contentDescription = stringResource(R.string.cd_fullscreen),
              )
            }
          }

          Box {
            IconButton(
              onClick = { menuExpanded = true },
              colors =
                IconButtonDefaults.iconButtonColors(
                  contentColor = MaterialTheme.colorScheme.onSurface,
                ),
              modifier = Modifier.minimumInteractiveComponentSize().testTag("more_options_button"),
            ) {
              Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.cd_more_options),
              )
            }

            DropdownMenu(
              expanded = menuExpanded,
              onDismissRequest = { menuExpanded = false },
              containerColor = Color.White,
              modifier =
                Modifier.border(
                  width = 1.dp,
                  color = MaterialTheme.colorScheme.outline,
                  shape = MaterialTheme.shapes.medium,
                ),
            ) {
              DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_server_config)) },
                leadingIcon = {
                  Icon(Icons.Default.Settings, contentDescription = null, tint = PixelIndigo)
                },
                onClick = {
                  menuExpanded = false
                  onOpenServerConfig()
                },
                modifier = Modifier.testTag("menu_server_config_item"),
              )
              DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_app_lock)) },
                leadingIcon = {
                  Icon(Icons.Default.Security, contentDescription = null, tint = PixelIndigo)
                },
                trailingIcon = {
                  if (isAppLockEnabled) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      tint = PixelEmerald,
                    )
                  }
                },
                onClick = {
                  menuExpanded = false
                  onToggleAppLock()
                },
                modifier = Modifier.testTag("menu_app_lock_item"),
              )
              if (isAppLockEnabled) {
                DropdownMenuItem(
                  text = { Text(stringResource(R.string.menu_lock_now)) },
                  leadingIcon = {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = PixelMagenta)
                  },
                  onClick = {
                    menuExpanded = false
                    onLockNow()
                  },
                  modifier = Modifier.testTag("menu_lock_now_item"),
                )
              }
              DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_home)) },
                leadingIcon = {
                  Icon(Icons.Default.Home, contentDescription = null, tint = PixelIndigo)
                },
                onClick = {
                  menuExpanded = false
                  onHome()
                },
                modifier = Modifier.testTag("menu_home_item"),
              )
              DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_share_link)) },
                leadingIcon = {
                  Icon(Icons.Default.Share, contentDescription = null, tint = PixelCyan)
                },
                onClick = {
                  menuExpanded = false
                  onShareUrl()
                },
                modifier = Modifier.testTag("menu_share_item"),
              )
              if (activeTab == WorkspaceTab.WEB_PORTAL) {
                DropdownMenuItem(
                  text = { Text(stringResource(R.string.menu_share_snapshot)) },
                  leadingIcon = {
                    Icon(Icons.Default.Image, contentDescription = null, tint = PixelIndigo)
                  },
                  onClick = {
                    menuExpanded = false
                    onShareSnapshot()
                  },
                  modifier = Modifier.testTag("menu_share_snapshot_item"),
                )
              }
              DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_open_browser)) },
                leadingIcon = {
                  Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = PixelMagenta)
                },
                onClick = {
                  menuExpanded = false
                  onOpenInBrowser()
                },
                modifier = Modifier.testTag("menu_browser_item"),
              )
              HorizontalDivider()
              DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_desktop_mode)) },
                leadingIcon = {
                  Icon(Icons.Default.DesktopWindows, contentDescription = null, tint = PixelAmber)
                },
                trailingIcon = {
                  if (isDesktopMode) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      tint = PixelEmerald,
                    )
                  }
                },
                onClick = {
                  menuExpanded = false
                  onToggleDesktopMode()
                },
                modifier = Modifier.testTag("menu_desktop_item"),
              )
              DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_force_white_page)) },
                leadingIcon = {
                  Icon(Icons.Default.LightMode, contentDescription = null, tint = PixelAmber)
                },
                trailingIcon = {
                  if (isForceWhitePage) {
                    Icon(
                      imageVector = Icons.Default.Check,
                      contentDescription = null,
                      tint = PixelEmerald,
                    )
                  }
                },
                onClick = {
                  menuExpanded = false
                  onToggleForceWhitePage()
                },
                modifier = Modifier.testTag("menu_force_white_item"),
              )
              DropdownMenuItem(
                text = { Text(stringResource(R.string.menu_clear_cache)) },
                leadingIcon = {
                  Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = PixelMagenta)
                },
                onClick = {
                  menuExpanded = false
                  onClearCache()
                },
                modifier = Modifier.testTag("menu_clear_cache_item"),
              )
            }
          }
        }
      }

      // Pure white mode switcher between All AI Features and marsbot.com WebView
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        WorkspaceTabButton(
          label = stringResource(R.string.tab_ai_studio),
          icon = Icons.Default.AutoAwesome,
          selected = activeTab == WorkspaceTab.AI_STUDIO,
          accent = PixelIndigo,
          onClick = {
            HapticFeedbackHelper.performTick(view)
            onSelectTab(WorkspaceTab.AI_STUDIO)
          },
          modifier = Modifier.weight(1f).testTag("tab_ai_studio"),
        )
        WorkspaceTabButton(
          label = UrlPolicy.sanitizeDisplayHost(serverHomeUrl),
          icon = Icons.Default.Language,
          selected = activeTab == WorkspaceTab.WEB_PORTAL,
          accent = PixelCyan,
          onClick = {
            HapticFeedbackHelper.performTick(view)
            onSelectTab(WorkspaceTab.WEB_PORTAL)
          },
          modifier = Modifier.weight(1f).testTag("tab_web_portal"),
        )
        if (activeTab == WorkspaceTab.WEB_PORTAL) {
          Surface(
            onClick = {
              HapticFeedbackHelper.performTick(view)
              onOpenShareSheet()
            },
            shape = CircleShape,
            color = Color.White,
            border = BorderStroke(1.dp, StudioBorderLight),
            modifier = Modifier.height(40.dp).widthIn(min = 48.dp).testTag("webview_share_button"),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.Share,
                contentDescription = stringResource(R.string.cd_share),
                tint = PixelIndigo,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      val animatedProgress by
        animateFloatAsState(
          targetValue = (progress.coerceIn(0, 100)) / 100f,
          animationSpec = tween(durationMillis = 180),
          label = "topbar_loading_progress",
        )

      AnimatedVisibility(
        visible = activeTab == WorkspaceTab.WEB_PORTAL && progress in 1..99,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        LinearProgressIndicator(
          progress = { animatedProgress },
          modifier =
            Modifier.fillMaxWidth()
              .height(3.5.dp)
              .testTag("top_progress_bar"),
          color = PixelIndigo,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
      }

      HorizontalDivider(color = StudioBorderLight, thickness = 1.dp)
    }
  }
}

@Composable
private fun WorkspaceTabButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (selected) accent.copy(alpha = 0.1f) else Color.White,
    border = BorderStroke(1.dp, if (selected) accent else StudioBorderLight),
    modifier = modifier.height(40.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun MarsBotTopBarPreview() {
  PixelAiTheme(darkTheme = false) {
    PixelAiTopBar(
      activeTab = WorkspaceTab.WEB_PORTAL,
      title = "MarsBot",
      currentUrl = "https://marsbot.com/",
      serverHomeUrl = "https://marsbot.com/",
      progress = 65,
      canGoBack = true,
      canGoForward = false,
      isOnline = true,
      isDesktopMode = false,
      isForceWhitePage = true,
      alertsReady = true,
      isAppLockEnabled = true,
      onSelectTab = {},
      onOpenServerConfig = {},
      onToggleAppLock = {},
      onLockNow = {},
      onBack = {},
      onForward = {},
      onReload = {},
      onHome = {},
      onToggleFullscreen = {},
      onOpenShareSheet = {},
      onShareUrl = {},
      onShareSnapshot = {},
      onOpenInBrowser = {},
      onToggleDesktopMode = {},
      onToggleForceWhitePage = {},
      onClearCache = {},
    )
  }
}
