package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AudiencePrivacy
import com.example.data.model.PostItem
import com.example.data.model.UserProfile
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.PostMediaImage
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.VersionFooter
import com.example.ui.theme.VoraCyan

@Composable
fun FriendsScreen(
  creators: List<UserProfile>,
  posts: List<PostItem>,
  onFollowClick: (String) -> Unit,
  onCreatorClick: (String) -> Unit,
  onLikeClick: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val friends = creators.filter { it.isFriend }
  val suggested = creators.filterNot { it.isFriend }
  val friendsPosts = posts.filter { it.privacy == AudiencePrivacy.FRIENDS || it.isFollowingAuthor }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .windowInsetsPadding(WindowInsets.statusBars),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Column {
        Text(
          text = "Friends",
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Mutual creators and friends-only drops",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (friends.isNotEmpty()) {
      item {
        Text(
          text = "Mutual circle (${friends.size})",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          items(friends, key = { it.id }) { creator ->
            Column(
              modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable { onCreatorClick(creator.id) }
                .padding(4.dp)
                .testTag("friend_chip_${creator.username}"),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              CreatorAvatar(
                displayName = creator.displayName,
                size = 62.dp,
                ringColor = VoraCyan,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = creator.displayName.substringBefore(" "),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = "@${creator.username}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    item {
      Text(
        text = "Friends feed",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    if (friendsPosts.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(Icons.Rounded.Group, null, tint = VoraCyan, modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("No friends posts yet", style = MaterialTheme.typography.titleMedium)
            Text(
              "Follow creators back to unlock their Friends-only posts.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(friendsPosts, key = { it.id }) { post ->
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .clickable { onCreatorClick(post.authorId) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                CreatorAvatar(displayName = post.authorName, size = 40.dp)
                Column {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(post.authorName, style = MaterialTheme.typography.titleMedium)
                    if (post.authorVerified) VerifiedBadge(size = 14.dp)
                  }
                  Text(
                    "@${post.authorUsername}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(12.dp))
                  Text(
                    post.privacy.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = post.description,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(10.dp))
            PostMediaImage(
              mediaResName = post.mediaResName,
              mediaUri = post.mediaUri,
              contentDescription = post.description,
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(16.dp)),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (post.collabTags.isNotEmpty()) "Collab: @${post.collabTags.joinToString(", @")}"
                else post.audioLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              OutlinedButton(
                onClick = { onLikeClick(post.id) },
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("friends_like_${post.id}"),
              ) {
                Text(if (post.isLiked) "Liked (${post.likesCount})" else "Like (${post.likesCount})")
              }
            }
          }
        }
      }
    }

    if (suggested.isNotEmpty()) {
      item {
        Text(
          text = "Discover creators",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }
      items(suggested, key = { "sug_${it.id}" }) { creator ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clickable { onCreatorClick(creator.id) }
            .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CreatorAvatar(displayName = creator.displayName, size = 46.dp)
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(creator.displayName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
              if (creator.isVerified) VerifiedBadge(size = 14.dp)
            }
            Text(
              text = "@${creator.username} · ${creator.bioDescription}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Button(
            onClick = { onFollowClick(creator.id) },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (creator.isFollowedByMe) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
              contentColor = if (creator.isFollowedByMe) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.testTag("discover_follow_${creator.username}"),
          ) {
            Text(if (creator.isFollowedByMe) "Following" else "Follow")
          }
        }
      }
    }

    item {
      VersionFooter()
    }
  }
}
