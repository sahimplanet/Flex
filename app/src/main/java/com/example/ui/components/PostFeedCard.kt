package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AudiencePrivacy
import com.example.data.model.PostItem
import com.example.ui.theme.VoraCyan
import com.example.ui.theme.VoraEmerald
import com.example.ui.theme.VoraRose
import kotlin.math.max

/**
 * X (Twitter) style timeline post card:
 * - Left circular avatar column
 * - Right header: Display Name + verified badge + @handle + relative time + compact Follow pill
 * - Body text + optional collab & audience privacy pills + optional audio chip
 * - Clean rounded 16:9 / 4:3 inline media image
 * - Bottom horizontal X-style engagement bar: Reply, Repost, Like, Bookmark, Share
 */
@Composable
fun PostFeedCard(
  post: PostItem,
  onLike: () -> Unit,
  onComment: () -> Unit,
  onBookmark: () -> Unit,
  onShare: () -> Unit,
  onRepost: () -> Unit,
  onFollow: () -> Unit,
  onAuthorClick: () -> Unit,
  onAiInsight: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val likeScale by animateFloatAsState(
    targetValue = if (post.isLiked) 1.2f else 1f,
    animationSpec = spring(dampingRatio = 0.5f),
    label = "likeScale",
  )

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onComment)
      .padding(horizontal = 16.dp, vertical = 14.dp),
  ) {
    // Optional repost/collab header line (classic X style)
    if (post.collabTags.isNotEmpty() || post.privacy != AudiencePrivacy.ANYONE) {
      Row(
        modifier = Modifier.padding(start = 52.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (post.privacy != AudiencePrivacy.ANYONE) {
          val privIcon = when (post.privacy) {
            AudiencePrivacy.FRIENDS -> Icons.Rounded.Group
            AudiencePrivacy.FOLLOWED -> Icons.Rounded.People
            AudiencePrivacy.SUBSCRIBED -> Icons.Rounded.Star
            AudiencePrivacy.ANYONE -> Icons.Rounded.Group
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(privIcon, null, tint = VoraCyan, modifier = Modifier.size(12.dp))
              Text(
                text = post.privacy.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
        if (post.collabTags.isNotEmpty()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              Icons.Rounded.Repeat,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = "Collab with @${post.collabTags.joinToString(", @")}",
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
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      // Left avatar column
      Column(
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .clickable(onClick = onAuthorClick),
      ) {
        CreatorAvatar(
          displayName = post.authorName,
          size = 44.dp,
          ringColor = MaterialTheme.colorScheme.outlineVariant,
        )
      }

      // Right content column
      Column(modifier = Modifier.weight(1f)) {
        // Author header line
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier
              .weight(1f)
              .clickable(onClick = onAuthorClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = post.authorName,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onBackground,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (post.authorVerified) {
              VerifiedBadge(size = 15.dp)
            }
            Text(
              text = "@${post.authorUsername} · ${formatRelativeTime(post.createdAtMillis)}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Surface(
            shape = RoundedCornerShape(50),
            color = if (post.isFollowingAuthor) MaterialTheme.colorScheme.surfaceVariant
            else MaterialTheme.colorScheme.primary,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(50))
              .clickable(onClick = onFollow)
              .testTag("post_follow_button"),
          ) {
            Text(
              text = if (post.isFollowingAuthor) "Following" else "Follow",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = if (post.isFollowingAuthor) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
          }
        }

        // Body text
        Text(
          text = post.description,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(top = 4.dp),
        )

        // Optional audio chip
        if (post.audioLabel.isNotBlank() && post.audioLabel != "Original audio") {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = VoraCyan,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = post.audioLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        // Inline rounded image attachment (X style)
        if (!post.mediaUri.isNullOrBlank() || !post.mediaResName.isNullOrBlank()) {
          Spacer(modifier = Modifier.height(10.dp))
          PostMediaImage(
            mediaResName = post.mediaResName,
            mediaUri = post.mediaUri,
            contentDescription = post.description,
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(16f / 10f)
              .clip(RoundedCornerShape(16.dp))
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Horizontal X-style engagement action bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TimelineActionButton(
            icon = Icons.Outlined.ChatBubbleOutline,
            label = formatCompactCount(post.commentsCount),
            contentDescription = "Comment",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            testTag = "post_comment_button",
            onClick = onComment,
          )
          TimelineActionButton(
            icon = Icons.Rounded.Repeat,
            label = formatCompactCount(post.repostsCount),
            contentDescription = "Repost",
            tint = if (post.isReposted) VoraEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            testTag = "post_repost_button",
            onClick = onRepost,
          )
          TimelineActionButton(
            icon = if (post.isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
            label = formatCompactCount(post.likesCount),
            contentDescription = "Like",
            tint = if (post.isLiked) VoraRose else MaterialTheme.colorScheme.onSurfaceVariant,
            iconModifier = Modifier.scale(likeScale),
            testTag = "post_like_button",
            onClick = onLike,
          )
          TimelineActionButton(
            icon = if (post.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
            label = formatCompactCount(post.bookmarksCount),
            contentDescription = "Bookmark",
            tint = if (post.isBookmarked) VoraCyan else MaterialTheme.colorScheme.onSurfaceVariant,
            testTag = "post_bookmark_button",
            onClick = onBookmark,
          )
          TimelineActionButton(
            icon = Icons.Rounded.AutoAwesome,
            label = "",
            contentDescription = "Ask Gemini about this post",
            tint = VoraCyan,
            testTag = "post_ai_insight_button",
            onClick = onAiInsight,
          )
          TimelineActionButton(
            icon = Icons.Outlined.Share,
            label = if (post.sharesCount > 0) formatCompactCount(post.sharesCount) else "",
            contentDescription = "Share",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            testTag = "post_share_button",
            onClick = onShare,
          )
        }
      }
    }
  }
  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun TimelineActionButton(
  icon: ImageVector,
  label: String,
  contentDescription: String,
  tint: Color,
  testTag: String,
  onClick: () -> Unit,
  iconModifier: Modifier = Modifier,
) {
  Row(
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(50))
      .clickable(onClick = onClick)
      .padding(horizontal = 6.dp, vertical = 6.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = tint,
      modifier = iconModifier.size(19.dp),
    )
    if (label.isNotEmpty()) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = tint,
      )
    }
  }
}

private fun formatRelativeTime(createdAtMillis: Long): String {
  if (createdAtMillis <= 0L) return "now"
  val diffSec = max(0L, (System.currentTimeMillis() - createdAtMillis) / 1000L)
  return when {
    diffSec < 60 -> "now"
    diffSec < 3600 -> "${diffSec / 60}m"
    diffSec < 86400 -> "${diffSec / 3600}h"
    else -> "${diffSec / 86400}d"
  }
}
