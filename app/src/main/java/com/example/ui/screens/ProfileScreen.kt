package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PostItem
import com.example.data.model.PostKind
import com.example.data.model.ProfileTab
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.PostMediaImage
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.VersionFooter
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.VoraCyan

/**
 * Profile screen faithfully structured after user's Image 3:
 * - Banner header with back/edit controls and right Bell, Share, Hamburger Menu
 * - Display Name + verified badge, @username, inline Following / Followers / Likes stats
 * - Right circular avatar with floating "Add status" chip and electric cyan + badge
 * - Follow / Join / Message / Add friend pill row
 * - Bio stack (description, details, email, link, location, "Add subscription / tools" pill)
 * - Home | Posts | Shorts | Playlists | Community tabs + Category 1 | Category 2 | Category 3 filter bar
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
  profile: UserProfile,
  isOwnProfile: Boolean,
  posts: List<PostItem>,
  themeMode: ThemeMode,
  onBack: () -> Unit,
  onOpenMonetize: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenCreatePost: () -> Unit,
  onChangeTheme: (ThemeMode) -> Unit,
  onFollowClick: () -> Unit,
  onBlockCreator: () -> Unit,
  onSignOut: () -> Unit,
  onSaveProfile: (displayName: String, bio: String, details: String, website: String, location: String, status: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  var selectedTab by remember { mutableStateOf(ProfileTab.POSTS) }
  var selectedCategory by remember { mutableStateOf("Category 1") }
  var menuSheetVisible by remember { mutableStateOf(false) }
  var editDialogVisible by remember { mutableStateOf(false) }
  var blockConfirmVisible by remember { mutableStateOf(false) }

  val profilePosts = remember(posts, profile.id, selectedTab, selectedCategory) {
    val mine = posts.filter { it.authorId == profile.id || it.collabTags.contains(profile.username.lowercase()) }
    when (selectedTab) {
      ProfileTab.SHORTS -> mine.filter { it.kind == PostKind.SHORT }
      ProfileTab.POSTS -> mine.filter { it.kind == PostKind.POST }.ifEmpty { mine }
      ProfileTab.HOME -> mine
      ProfileTab.PLAYLISTS -> mine.filter { it.category == selectedCategory }
      ProfileTab.COMMUNITY -> mine
    }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(bottom = 16.dp),
  ) {
    // Banner + overlaid top actions + hamburger menu
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(172.dp),
      ) {
        PostMediaImage(
          mediaResName = "img_profile_banner",
          mediaUri = null,
          contentDescription = "Profile banner",
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent, MaterialTheme.colorScheme.background.copy(alpha = 0.92f))
              )
            )
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 8.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            if (isOwnProfile) {
              IconButton(
                onClick = { editDialogVisible = true },
                modifier = Modifier
                  .clip(CircleShape)
                  .background(Color.Black.copy(alpha = 0.35f))
                  .testTag("profile_edit_button"),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = Color.White, modifier = Modifier.size(20.dp))
              }
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onOpenSettings) {
              Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = Color.White)
            }
            val shareCtx = androidx.compose.ui.platform.LocalContext.current
            IconButton(onClick = {
              val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_TEXT, "Check out @${profile.username} on Vora!")
              }
              shareCtx.startActivity(android.content.Intent.createChooser(sendIntent, "Share profile"))
            }) {
              Icon(Icons.Outlined.Share, contentDescription = "Share profile", tint = Color.White)
            }
            // Hamburger menu icon requested by user for Settings, Dark Mode, Monetize
            IconButton(
              onClick = { menuSheetVisible = true },
              modifier = Modifier.testTag("profile_hamburger_menu_button"),
            ) {
              Icon(Icons.Rounded.Menu, contentDescription = "Open menu", tint = Color.White)
            }
          }
        }
      }
    }

    // Identity row matching Image 3 closely
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = profile.displayName,
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (profile.isVerified) {
              VerifiedBadge(tint = MaterialTheme.colorScheme.onBackground, size = 20.dp)
            }
            Icon(
              Icons.Rounded.KeyboardArrowDown,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
          Text(
            text = "@${profile.username}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(14.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            ProfileStatItem(count = profile.followingCount, label = "Following")
            ProfileStatItem(count = profile.followersCount, label = "Followers")
            ProfileStatItem(count = profile.likesCount, label = "Likes")
          }
        }

        // Right avatar with "Add status" speech pill and cyan + badge
        Box(
          modifier = Modifier
            .padding(start = 12.dp)
            .clickable { if (isOwnProfile) editDialogVisible = true else onOpenCreatePost() },
          contentAlignment = Alignment.Center,
        ) {
          CreatorAvatar(
            displayName = profile.displayName,
            size = 92.dp,
            ringColor = MaterialTheme.colorScheme.outline,
          )
          // Floating "Add status" chip above avatar
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
              .align(Alignment.TopCenter)
              .offset(y = (-14).dp)
              .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50)),
          ) {
            Text(
              text = profile.statusText.ifBlank { "Add status" },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          // Cyan + badge on bottom-right corner matching Image 3
          Box(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .size(30.dp)
              .clip(CircleShape)
              .background(VoraCyan)
              .border(2.5.dp, MaterialTheme.colorScheme.background, CircleShape)
              .clickable { if (isOwnProfile) onOpenCreatePost() else onFollowClick() },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = "Add post",
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }

    // Pill action row matching Image 3: Follow / Edit | Join | Message | Add friend
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = { if (isOwnProfile) editDialogVisible = true else onFollowClick() },
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
          ),
          modifier = Modifier
            .weight(1.3f)
            .height(48.dp)
            .testTag("profile_primary_action_button"),
        ) {
          Icon(
            imageVector = if (isOwnProfile) Icons.Rounded.Edit else Icons.Outlined.Notifications,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = when {
              isOwnProfile -> "Edit profile"
              profile.isFollowedByMe -> "Following"
              else -> "Follow"
            },
            maxLines = 1,
          )
        }

        Button(
          onClick = onOpenMonetize,
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
          ),
          modifier = Modifier
            .weight(0.95f)
            .height(48.dp)
            .testTag("profile_join_monetize_button"),
        ) {
          Icon(Icons.Rounded.Star, null, modifier = Modifier.size(17.dp))
          Spacer(modifier = Modifier.width(5.dp))
          Text(if (isOwnProfile) "Earn" else "Join", maxLines = 1)
        }

        Button(
          onClick = { if (!isOwnProfile) blockConfirmVisible = true else onOpenSettings() },
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
          ),
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Text(if (isOwnProfile) "Settings" else "Message", maxLines = 1)
        }

        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.size(48.dp),
        ) {
          IconButton(onClick = { if (!isOwnProfile) blockConfirmVisible = true else onOpenCreatePost() }) {
            Icon(
              imageVector = if (!isOwnProfile) Icons.Rounded.Block else Icons.Rounded.PersonAdd,
              contentDescription = if (!isOwnProfile) "Block user" else "Add friends",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }

    // Bio details stack matching Image 3
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Text(
          text = profile.bioDescription.ifBlank { "Add description …more" },
          style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.onBackground,
        )
        BioInfoRow(Icons.Rounded.MusicNote, profile.bioDetails.ifBlank { "Add bio details" })
        if (profile.email.isNotBlank()) {
          BioInfoRow(Icons.Rounded.Email, profile.email)
        }
        BioInfoRow(Icons.Rounded.Link, profile.website.ifBlank { "website.com and links" })
        BioInfoRow(Icons.Rounded.LocationOn, profile.location.ifBlank { "Add location or text" })

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
          onClick = onOpenMonetize,
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .height(48.dp)
            .testTag("profile_subscription_tools_button"),
        ) {
          Icon(Icons.Rounded.Star, null, modifier = Modifier.size(16.dp), tint = VoraCyan)
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Subscription / creator tools",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }
    }

    // Sub-tabs row matching Image 3
    item {
      Spacer(modifier = Modifier.height(14.dp))
      LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
      ) {
        items(ProfileTab.entries) { tab ->
          val selected = selectedTab == tab
          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable { selectedTab = tab }
              .padding(vertical = 8.dp)
              .testTag("profile_tab_${tab.name.lowercase()}"),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = tab.label,
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              ),
              color = if (selected) MaterialTheme.colorScheme.onBackground
              else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
              modifier = Modifier
                .width(if (selected) 36.dp else 0.dp)
                .height(2.5.dp)
                .background(MaterialTheme.colorScheme.onBackground),
            )
          }
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }

    // Category filter bar matching Image 3 bottom row
    item {
      LazyRow(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        items(listOf("Category 1", "Category 2", "Category 3")) { cat ->
          val active = selectedCategory == cat
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable { selectedCategory = cat }
              .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Collections,
              contentDescription = null,
              tint = if (active) VoraCyan else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = cat,
              style = MaterialTheme.typography.labelLarge,
              color = if (active) MaterialTheme.colorScheme.onBackground
              else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Posts grid
    if (profilePosts.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "No ${selectedTab.label.lowercase()} yet",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (isOwnProfile) {
              Button(onClick = onOpenCreatePost, shape = RoundedCornerShape(50)) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Upload first post")
              }
            }
          }
        }
      }
    } else {
      val rows = profilePosts.chunked(2)
      items(rows) { rowItems ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          rowItems.forEach { post ->
            Box(
              modifier = Modifier
                .weight(1f)
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
            ) {
              PostMediaImage(
                mediaResName = post.mediaResName,
                mediaUri = post.mediaUri,
                contentDescription = post.description,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .align(Alignment.BottomCenter)
                  .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))
                  )
                  .padding(10.dp),
              ) {
                Text(
                  text = post.description,
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
          if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(10.dp))
      VersionFooter()
    }
  }

  // Hamburger Menu Bottom Sheet (Monetize, Dark/Light/Auto mode, Settings, Sign Out)
  if (menuSheetVisible) {
    ModalBottomSheet(
      onDismissRequest = { menuSheetVisible = false },
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Creator menu",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )

        // Monetize button prominently placed inside hamburger menu
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
              menuSheetVisible = false
              onOpenMonetize()
            }
            .testTag("menu_monetize_button"),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(Icons.Rounded.AccountBalanceWallet, null, tint = VoraCyan)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Monetize",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Text(
                text = "Balance ${"%.3f".format(profile.balance)} · Add funds, redeem, withdraw",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
              )
            }
          }
        }

        // Theme switch (Light / Dark / Auto) directly inside hamburger menu
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Appearance",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val options = listOf(
              ThemeMode.LIGHT to "Light",
              ThemeMode.DARK to "Dark",
              ThemeMode.SYSTEM to "Auto",
            )
            options.forEachIndexed { index, (mode, label) ->
              SegmentedButton(
                selected = themeMode == mode,
                onClick = { onChangeTheme(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = {
                  Icon(
                    when (mode) {
                      ThemeMode.LIGHT -> Icons.Rounded.LightMode
                      ThemeMode.DARK -> Icons.Rounded.DarkMode
                      ThemeMode.SYSTEM -> Icons.Rounded.Tune
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                modifier = Modifier.testTag("menu_theme_${mode.name.lowercase()}"),
              ) {
                Text(label)
              }
            }
          }
        }

        // Settings row
        MenuActionRow(
          icon = Icons.Rounded.Settings,
          label = "Settings & blocked users",
          testTag = "menu_settings_button",
          onClick = {
            menuSheetVisible = false
            onOpenSettings()
          },
        )

        if (isOwnProfile) {
          MenuActionRow(
            icon = Icons.AutoMirrored.Rounded.Logout,
            label = "Log out",
            tint = MaterialTheme.colorScheme.tertiary,
            testTag = "menu_sign_out_button",
            onClick = {
              menuSheetVisible = false
              onSignOut()
            },
          )
        } else {
          MenuActionRow(
            icon = Icons.Rounded.Block,
            label = "Block @${profile.username}",
            tint = MaterialTheme.colorScheme.tertiary,
            testTag = "menu_block_creator_button",
            onClick = {
              menuSheetVisible = false
              blockConfirmVisible = true
            },
          )
        }

        VersionFooter()
      }
    }
  }

  // Edit profile dialog
  if (editDialogVisible) {
    var name by remember { mutableStateOf(profile.displayName) }
    var bio by remember { mutableStateOf(profile.bioDescription) }
    var details by remember { mutableStateOf(profile.bioDetails) }
    var website by remember { mutableStateOf(profile.website) }
    var location by remember { mutableStateOf(profile.location) }
    var status by remember { mutableStateOf(profile.statusText) }

    AlertDialog(
      onDismissRequest = { editDialogVisible = false },
      title = { Text("Edit profile") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display name") }, singleLine = true)
          OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("Status pill") }, singleLine = true)
          OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio description") })
          OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Bio details") }, singleLine = true)
          OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website") }, singleLine = true)
          OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, singleLine = true)
        }
      },
      confirmButton = {
        Button(onClick = {
          onSaveProfile(name, bio, details, website, location, status)
          editDialogVisible = false
        }) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { editDialogVisible = false }) { Text("Cancel") }
      },
    )
  }

  if (blockConfirmVisible) {
    AlertDialog(
      onDismissRequest = { blockConfirmVisible = false },
      title = { Text("Block @${profile.username}?") },
      text = { Text("They will no longer see your posts or appear in your feeds. You can unblock them in Settings anytime.") },
      confirmButton = {
        Button(onClick = {
          blockConfirmVisible = false
          onBlockCreator()
        }) { Text("Block") }
      },
      dismissButton = {
        TextButton(onClick = { blockConfirmVisible = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun ProfileStatItem(count: Int, label: String) {
  Column {
    Text(
      text = if (count == 0) "—" else formatCompactCount(count),
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
      color = MaterialTheme.colorScheme.onBackground,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun BioInfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun MenuActionRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  testTag: String,
  tint: Color = MaterialTheme.colorScheme.onSurface,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 14.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(icon, null, tint = tint)
    Text(label, style = MaterialTheme.typography.titleMedium, color = tint)
  }
}
