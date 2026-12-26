package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppVersion
import com.example.data.model.AudiencePrivacy
import com.example.data.model.PostItem
import com.example.ui.theme.VoraCyan
import com.example.ui.theme.VoraRose

/**
 * Vertically immersive post card modeled directly on the user's feed reference layout:
 * - Full-bleed media background with gentle gradient scrims for crisp readability
 * - Right vertical action rail (Like, Comment, Bookmark, Share, Repost, Audio cover tile)
 * - Bottom-left creator avatar + @username + Follow pill, description, collab tags, and audio pill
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
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize()) {
    PostMediaImage(
      mediaResName = post.mediaResName,
      mediaUri = post.mediaUri,
      contentDescription = post.description,
      modifier = Modifier.fillMaxSize(),
    )

    // Top scrim for top navigation bar legibility
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(140.dp)
        .align(Alignment.TopCenter)
        .background(
          Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 0.52f), Color.Transparent)
          )
        )
    )

    // Bottom scrim for caption & rail legibility
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(340.dp)
        .align(Alignment.BottomCenter)
        .background(
          Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f), Color.Black.copy(alpha = 0.80f))
          )
        )
    )

    // Right vertical action rail matching reference Image 1
    Column(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 10.dp, bottom = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      val likeScale by animateFloatAsState(
        targetValue = if (post.isLiked) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.5f),
        label = "likeScale",
      )
      RailActionButton(
        icon = if (post.isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
        count = formatCompactCount(post.likesCount),
        contentDescription = "Like post",
        tint = if (post.isLiked) VoraRose else Color.White,
        iconModifier = Modifier.scale(likeScale),
        testTag = "post_like_button",
        onClick = onLike,
      )
      RailActionButton(
        icon = Icons.Outlined.ChatBubbleOutline,
        count = formatCompactCount(post.commentsCount),
        contentDescription = "Comment on post",
        tint = Color.White,
        testTag = "post_comment_button",
        onClick = onComment,
      )
      RailActionButton(
        icon = if (post.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
        count = formatCompactCount(post.bookmarksCount),
        contentDescription = "Bookmark post",
        tint = if (post.isBookmarked) VoraCyan else Color.White,
        testTag = "post_bookmark_button",
        onClick = onBookmark,
      )
      RailActionButton(
        icon = Icons.Rounded.Share,
        count = formatCompactCount(post.sharesCount),
        contentDescription = "Share post",
        tint = Color.White,
        testTag = "post_share_button",
        onClick = onShare,
      )
      RailActionButton(
        icon = Icons.Rounded.Repeat,
        count = formatCompactCount(post.repostsCount),
        contentDescription = "Repost",
        tint = if (post.isReposted) VoraCyan else Color.White,
        testTag = "post_repost_button",
        onClick = onRepost,
      )
      Spacer(modifier = Modifier.height(2.dp))
      // Bottom-right rounded square media/audio cover thumbnail
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(10.dp))
          .border(2.dp, Color.White, RoundedCornerShape(10.dp))
          .background(Color.Black.copy(alpha = 0.5f)),
      ) {
        PostMediaImage(
          mediaResName = post.mediaResName,
          mediaUri = post.mediaUri,
          contentDescription = "Audio cover",
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    // Bottom-left creator info & description stack matching Image 1
    Column(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .fillMaxWidth(0.80f)
        .padding(start = 16.dp, bottom = 18.dp, end = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Optional privacy & collab badges
      if (post.privacy != AudiencePrivacy.ANYONE || post.collabTags.isNotEmpty()) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (post.privacy != AudiencePrivacy.ANYONE) {
            val privIcon = when (post.privacy) {
              AudiencePrivacy.FRIENDS -> Icons.Rounded.Group
              AudiencePrivacy.FOLLOWED -> Icons.Rounded.Public
              AudiencePrivacy.SUBSCRIBED -> Icons.Rounded.Star
              AudiencePrivacy.ANYONE -> Icons.Rounded.Lock
            }
            Surface(
              shape = RoundedCornerShape(50),
              color = Color.Black.copy(alpha = 0.45f),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(privIcon, null, tint = VoraCyan, modifier = Modifier.size(12.dp))
                Text(
                  text = post.privacy.label,
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                )
              }
            }
          }
          if (post.collabTags.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(50),
              color = VoraCyan.copy(alpha = 0.24f),
            ) {
              Text(
                text = "Collab · @${post.collabTags.first()}" +
                  if (post.collabTags.size > 1) " +${post.collabTags.size - 1}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      // Avatar + @username + Follow pill
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onAuthorClick)
            .padding(end = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CreatorAvatar(
            displayName = post.authorName,
            size = 40.dp,
            ringColor = Color.White,
            backgroundColor = Color(0xFF1F232E),
          )
          Text(
            text = "@${post.authorUsername}",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (post.authorVerified) {
            VerifiedBadge(size = 15.dp)
          }
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = if (post.isFollowingAuthor) Color.White.copy(alpha = 0.22f) else Color.Transparent,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .border(1.2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onFollow)
            .testTag("post_follow_button"),
        ) {
          Text(
            text = if (post.isFollowingAuthor) "Following" else "+ Follow",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }

      // Post description
      Text(
        text = post.description,
        style = MaterialTheme.typography.bodyLarge,
        color = Color.White.copy(alpha = 0.95f),
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )

      // Audio chip + subtle version tag
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color.White.copy(alpha = 0.22f),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.MusicNote,
              contentDescription = "Audio track",
              tint = Color.White,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = post.audioLabel,
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Text(
          text = AppVersion.CURRENT,
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.55f),
        )
      }
    }
  }
}

@Composable
private fun RailActionButton(
  icon: ImageVector,
  count: String,
  contentDescription: String,
  tint: Color,
  testTag: String,
  onClick: () -> Unit,
  iconModifier: Modifier = Modifier,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    IconButton(
      onClick = onClick,
      modifier = Modifier.testTag(testTag),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = iconModifier.size(28.dp),
      )
    }
    Text(
      text = count,
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = Color.White,
    )
  }
}
