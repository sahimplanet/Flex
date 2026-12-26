package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AudiencePrivacy
import com.example.data.model.UserProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.VersionFooter
import com.example.ui.theme.VoraCyan
import com.example.ui.viewmodel.GeminiDraftUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePostScreen(
  currentUser: UserProfile,
  creators: List<UserProfile>,
  geminiDraftState: GeminiDraftUiState,
  onGenerateAiDraft: (topicHint: String, imageUri: String?) -> Unit,
  onClearAiDraft: () -> Unit,
  onBack: () -> Unit,
  onPublish: (
    description: String,
    audioLabel: String,
    mediaUri: String?,
    privacy: AudiencePrivacy,
    collabUsernames: List<String>,
    category: String,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
  var description by remember { mutableStateOf("") }
  var audioLabel by remember { mutableStateOf("") }
  var customCollabInput by remember { mutableStateOf("") }
  var selectedPrivacy by remember { mutableStateOf(AudiencePrivacy.ANYONE) }
  var selectedCategory by remember { mutableStateOf("Category 1") }
  val invitedHandles = remember { mutableStateListOf<String>() }

  LaunchedEffect(geminiDraftState) {
    if (geminiDraftState is GeminiDraftUiState.Success) {
      description = geminiDraftState.result.caption
      if (audioLabel.isBlank() && geminiDraftState.result.audioSuggestion.isNotBlank()) {
        audioLabel = geminiDraftState.result.audioSuggestion
      }
      onClearAiDraft()
    }
  }

  // Zero-permission Android Photo Picker (Google Play compliant)
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    selectedImageUri = uri
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .imePadding(),
  ) {
    // Top bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("create_post_back_button")) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
      }
      Text(
        text = "Create Post",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Button(
        onClick = {
          onPublish(
            description.ifBlank { "New post on Flex" },
            audioLabel.ifBlank { "Original audio" },
            selectedImageUri?.toString(),
            selectedPrivacy,
            invitedHandles.toList(),
            selectedCategory,
          )
        },
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier.testTag("publish_post_button"),
      ) {
        Text("Post")
      }
    }

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Visual preview matching user's Image 1 "Add post" layout verbatim!
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(9f / 12f)
          .clip(RoundedCornerShape(24.dp))
          .background(
            Brush.verticalGradient(
              listOf(
                Color(0xFFD6D8DD),
                Color(0xFFECEEF2),
                Color(0xFFAEB2BC),
              )
            )
          )
          .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
          .clickable {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          }
          .testTag("pick_post_image_card"),
      ) {
        if (selectedImageUri != null) {
          AsyncImage(
            model = selectedImageUri,
            contentDescription = "Selected post photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                )
              )
          )
        } else {
          Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Outlined.Image,
              contentDescription = "Add post picture",
              tint = Color(0xFF6B707C),
              modifier = Modifier.size(64.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Add post",
              style = MaterialTheme.typography.titleLarge,
              color = Color(0xFF5A5F6A),
            )
            Text(
              text = "Tap to pick a picture",
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFF6F7480),
            )
          }
        }

        // Right ghost rail preview echoing Image 1
        Column(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 12.dp, bottom = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(Icons.Outlined.FavoriteBorder, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
          Icon(Icons.Outlined.ChatBubbleOutline, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
          Icon(Icons.Outlined.BookmarkBorder, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
          Icon(Icons.Rounded.Share, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
          Icon(Icons.Rounded.Repeat, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
          Box(
            modifier = Modifier
              .size(30.dp)
              .border(1.5.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(7.dp)),
          )
        }

        // Bottom-left preview overlay echoing Image 1
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .fillMaxWidth(0.78f)
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CreatorAvatar(displayName = currentUser.displayName, size = 34.dp, ringColor = Color.White)
            Text(
              text = "@${currentUser.username}",
              style = MaterialTheme.typography.titleMedium,
              color = Color.White,
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = Color.Transparent,
              modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(50)),
            ) {
              Text(
                text = "+ Follow",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
          Text(
            text = description.ifBlank { "Add description" },
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 2,
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.25f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(13.dp))
              Text(
                text = audioLabel.ifBlank { "Add audio" },
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
              )
            }
          }
        }
      }

      // Description field + Gemini AI draft helper
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description") },
          placeholder = { Text("Write a caption or enter an idea for Gemini…") },
          minLines = 2,
          maxLines = 4,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("post_description_input"),
        )
        val isDrafting = geminiDraftState is GeminiDraftUiState.Loading
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = { onGenerateAiDraft(description, selectedImageUri?.toString()) },
            enabled = !isDrafting,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .height(48.dp)
              .testTag("gemini_draft_caption_button"),
          ) {
            if (isDrafting) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = VoraCyan,
              )
            } else {
              Icon(Icons.Rounded.AutoAwesome, null, tint = VoraCyan, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isDrafting) "Drafting…" else "Draft with Gemini")
          }
          if (selectedImageUri != null && !isDrafting) {
            Text(
              text = "Uses your photo",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (geminiDraftState is GeminiDraftUiState.Error) {
          Text(
            text = geminiDraftState.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("gemini_draft_error_text"),
          )
        }
      }

      // Audio label field
      OutlinedTextField(
        value = audioLabel,
        onValueChange = { audioLabel = it },
        label = { Text("Audio track (optional)") },
        leadingIcon = { Icon(Icons.Rounded.MusicNote, null) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("post_audio_input"),
      )

      // Tag & Collaboration Invite section
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Rounded.GroupAdd, null, tint = VoraCyan, modifier = Modifier.size(20.dp))
          Text(
            text = "Tag & collaboration invite",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
        Text(
          text = "Tag creators to send them a collaboration invite directly in their inbox.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = customCollabInput,
            onValueChange = { customCollabInput = it },
            placeholder = { Text("Invite @creator") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("collab_invite_input"),
          )
          OutlinedButton(
            onClick = {
              val clean = customCollabInput.trim().removePrefix("@").lowercase()
              if (clean.isNotBlank() && clean !in invitedHandles) {
                invitedHandles.add(clean)
                customCollabInput = ""
              }
            },
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .height(52.dp)
              .testTag("add_collab_invite_button"),
          ) {
            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Tag")
          }
        }
        // Quick creator chips
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          creators.filter { it.id != currentUser.id }.forEach { creator ->
            val handle = creator.username.lowercase()
            val selected = handle in invitedHandles
            FilterChip(
              selected = selected,
              onClick = {
                if (selected) invitedHandles.remove(handle) else invitedHandles.add(handle)
              },
              label = { Text("@$handle") },
              leadingIcon = if (selected) {
                { Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp)) }
              } else null,
              modifier = Modifier.testTag("collab_chip_$handle"),
            )
          }
        }
        if (invitedHandles.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            invitedHandles.forEach { handle ->
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .clickable { invitedHandles.remove(handle) },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    "Invite: @$handle",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  Icon(Icons.Rounded.Close, "Remove invite", modifier = Modifier.size(14.dp))
                }
              }
            }
          }
        }
      }

      // Privacy / Who can see this post
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Who can see this post",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        AudiencePrivacy.entries.forEach { option ->
          val icon = when (option) {
            AudiencePrivacy.ANYONE -> Icons.Rounded.Public
            AudiencePrivacy.FRIENDS -> Icons.Rounded.Group
            AudiencePrivacy.FOLLOWED -> Icons.Rounded.People
            AudiencePrivacy.SUBSCRIBED -> Icons.Rounded.Star
          }
          val isSelected = selectedPrivacy == option
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(
                if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surface
              )
              .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) VoraCyan else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp),
              )
              .clickable { selectedPrivacy = option }
              .padding(horizontal = 14.dp, vertical = 12.dp)
              .testTag("privacy_option_${option.key}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = if (isSelected) VoraCyan else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = option.label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = option.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (isSelected) {
              Icon(Icons.Rounded.CheckCircle, null, tint = VoraCyan)
            }
          }
        }
      }

      // Category chips
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Profile category",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("Category 1", "Category 2", "Category 3").forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = cat },
              label = { Text(cat) },
            )
          }
        }
      }

      VersionFooter()
    }
  }
}
