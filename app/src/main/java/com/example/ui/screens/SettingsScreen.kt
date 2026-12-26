package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BlockedUserEntity
import com.example.data.model.ThemeMode
import com.example.ui.components.VersionFooter
import com.example.ui.theme.VoraCyan

@Composable
fun SettingsScreen(
  themeMode: ThemeMode,
  blockedUsers: List<BlockedUserEntity>,
  isSupabaseConfigured: Boolean,
  isSignedIn: Boolean,
  onBack: () -> Unit,
  onThemeModeChange: (ThemeMode) -> Unit,
  onUnblock: (String) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
      }
      Text(
        text = "Settings",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Light / Dark / Auto (System) selector
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Appearance",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          ThemeMode.entries.forEach { mode ->
            val selected = themeMode == mode
            val icon = when (mode) {
              ThemeMode.LIGHT -> Icons.Rounded.LightMode
              ThemeMode.DARK -> Icons.Rounded.DarkMode
              ThemeMode.SYSTEM -> Icons.Rounded.Tune
            }
            val desc = when (mode) {
              ThemeMode.LIGHT -> "Always use bright porcelain surfaces"
              ThemeMode.DARK -> "Always use obsidian dark surfaces"
              ThemeMode.SYSTEM -> "Match your device appearance automatically"
            }
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                  if (selected) MaterialTheme.colorScheme.secondaryContainer
                  else MaterialTheme.colorScheme.surface
                )
                .border(
                  width = if (selected) 1.5.dp else 1.dp,
                  color = if (selected) VoraCyan else MaterialTheme.colorScheme.outlineVariant,
                  shape = RoundedCornerShape(16.dp),
                )
                .clickable { onThemeModeChange(mode) }
                .padding(14.dp)
                .testTag("settings_theme_${mode.name.lowercase()}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) VoraCyan else MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(mode.label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              if (selected) {
                Icon(Icons.Rounded.CheckCircle, null, tint = VoraCyan)
              }
            }
          }
        }
      }

      // Supabase Database Status card
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = if (isSupabaseConfigured) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
              contentDescription = null,
              tint = if (isSupabaseConfigured) VoraCyan else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(26.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isSupabaseConfigured) "Supabase connected" else "Supabase ready to connect",
                style = MaterialTheme.typography.titleMedium,
              )
              Text(
                text = if (isSupabaseConfigured) {
                  "Auth and posts sync with your Supabase project."
                } else {
                  "Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets to enable cloud sync."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Blocked users & privacy
      item {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Rounded.Block, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
          Text(
            text = "Blocked users (${blockedUsers.size})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }

      if (blockedUsers.isEmpty()) {
        item {
          Text(
            text = "No blocked accounts. Block any creator from their profile to stop them from seeing your posts.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        items(blockedUsers, key = { it.blockedUserId }) { blocked ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.surface)
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(blocked.blockedDisplayName, style = MaterialTheme.typography.titleMedium)
              Text("@${blocked.blockedUsername}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
              onClick = { onUnblock(blocked.blockedUserId) },
              shape = RoundedCornerShape(50),
              modifier = Modifier.testTag("unblock_${blocked.blockedUsername}"),
            ) {
              Text("Unblock")
            }
          }
        }
      }

      if (isSignedIn) {
        item {
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("settings_sign_out_button"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = MaterialTheme.colorScheme.tertiary)
            Spacer(modifier = Modifier.size(8.dp))
            Text("Log out", color = MaterialTheme.colorScheme.tertiary)
          }
        }
      }
    }

    VersionFooter()
  }
}
