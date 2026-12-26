package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AudiencePrivacy
import com.example.data.model.CommentItem
import com.example.data.model.PostItem
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.PostFeedCard
import com.example.ui.components.PostMediaImage
import com.example.ui.components.VersionFooter
import com.example.ui.theme.VoraCyan
import com.example.ui.viewmodel.GeminiInsightUiState

/**
 * X (Twitter) style scrolling timeline feed:
 * - Clean sticky top bar: + (top-left upload button), Flex wordmark + Search (top-right)
 * - Two-tab underline switcher: Home (For You) | Following
 * - Smooth vertical LazyColumn of X-style post cards with inline media & horizontal actions
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
  posts: List<PostItem>,
  isFollowingFeed: Boolean,
  isSignedIn: Boolean,
  activeCommentsPostId: String?,
  comments: List<CommentItem>,
  searchSheetVisible: Boolean,
  searchQuery: String,
  onToggleFeedTab: (Boolean) -> Unit,
  onAddPostClick: () -> Unit,
  onSearchClick: () -> Unit,
  onSearchDismiss: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onLike: (String) -> Unit,
  onComment: (String) -> Unit,
  onDismissComments: () -> Unit,
  onSendComment: (String, String) -> Unit,
  onBookmark: (String) -> Unit,
  onShare: (String) -> Unit,
  onRepost: (String) -> Unit,
  onFollow: (String) -> Unit,
  onAuthorClick: (String) -> Unit,
  onOpenAuth: () -> Unit,
  aiInsightState: GeminiInsightUiState = GeminiInsightUiState.Idle,
  onAiInsight: (PostItem) -> Unit = {},
  onDismissAiInsight: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val filteredPosts = remember(posts, isFollowingFeed, isSignedIn) {
    val visible = posts.filter { post ->
      when (post.privacy) {
        AudiencePrivacy.ANYONE -> true
        AudiencePrivacy.FOLLOWED -> isSignedIn && post.isFollowingAuthor
        AudiencePrivacy.FRIENDS -> isSignedIn
        AudiencePrivacy.SUBSCRIBED -> isSignedIn
      }
    }
    if (isFollowingFeed) visible.filter { it.isFollowingAuthor }.ifEmpty { visible }
    else visible
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .windowInsetsPadding(WindowInsets.statusBars),
  ) {
    // Clean X-style top bar with + strictly at top-left corner
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      IconButton(
        onClick = onAddPostClick,
        modifier = Modifier
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceVariant)
          .testTag("top_left_add_post_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = "Create post",
          tint = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.size(26.dp),
        )
      }

      Text(
        text = "Flex",
        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
      )

      IconButton(
        onClick = onSearchClick,
        modifier = Modifier.testTag("feed_search_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = "Search posts and creators",
          tint = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.size(24.dp),
        )
      }
    }

    // X-style full-width tab strip: Home | Following
    Row(modifier = Modifier.fillMaxWidth()) {
      TimelineTab(
        label = "Home",
        selected = !isFollowingFeed,
        testTag = "top_tab_home",
        onClick = { onToggleFeedTab(false) },
        modifier = Modifier.weight(1f),
      )
      TimelineTab(
        label = "Following",
        selected = isFollowingFeed,
        testTag = "top_tab_following",
        onClick = { onToggleFeedTab(true) },
        modifier = Modifier.weight(1f),
      )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    if (!isSignedIn) {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onOpenAuth)
          .testTag("guest_signin_banner"),
      ) {
        Text(
          text = "Viewing public timeline · Tap here to sign in with Google",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        )
      }
    }

    if (filteredPosts.isEmpty()) {
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Explore,
          contentDescription = "Empty feed",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(52.dp),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = "No posts yet",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Tap + at the top left to share your first Flex post.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        VersionFooter()
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .testTag("feed_timeline_list"),
      ) {
        items(filteredPosts, key = { it.id }) { post ->
          PostFeedCard(
            post = post,
            onLike = { onLike(post.id) },
            onComment = { onComment(post.id) },
            onBookmark = { onBookmark(post.id) },
            onShare = { onShare(post.id) },
            onRepost = { onRepost(post.id) },
            onFollow = { onFollow(post.authorId) },
            onAuthorClick = { onAuthorClick(post.authorId) },
            onAiInsight = { onAiInsight(post) },
          )
        }
        item {
          Spacer(modifier = Modifier.height(8.dp))
          VersionFooter()
        }
      }
    }
  }

  // Comments modal bottom sheet
  if (activeCommentsPostId != null) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentDraft by remember { mutableStateOf("") }
    ModalBottomSheet(
      onDismissRequest = onDismissComments,
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .padding(horizontal = 16.dp),
      ) {
        Text(
          text = "Replies (${comments.size})",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (comments.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 28.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "No replies yet. Start the thread!",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .height(260.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(comments, key = { it.id }) { item ->
              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
              ) {
                CreatorAvatar(displayName = item.authorName, size = 34.dp)
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "@${item.authorUsername}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = commentDraft,
            onValueChange = { commentDraft = it },
            placeholder = { Text("Post your reply") },
            singleLine = true,
            shape = RoundedCornerShape(50),
            modifier = Modifier
              .weight(1f)
              .testTag("comment_input_field"),
          )
          IconButton(
            onClick = {
              if (commentDraft.isNotBlank()) {
                onSendComment(activeCommentsPostId, commentDraft)
                commentDraft = ""
              }
            },
            modifier = Modifier.testTag("send_comment_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Send,
              contentDescription = "Send reply",
              tint = VoraCyan,
            )
          }
        }
        VersionFooter()
      }
    }
  }

  // Search modal bottom sheet
  if (searchSheetVisible) {
    ModalBottomSheet(
      onDismissRequest = onSearchDismiss,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      val matches = remember(posts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) posts.take(6)
        else posts.filter {
          it.description.lowercase().contains(q) ||
            it.authorUsername.lowercase().contains(q) ||
            it.authorName.lowercase().contains(q) ||
            it.collabTags.any { tag -> tag.lowercase().contains(q) }
        }
      }
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = { Text("Search Flex posts, @creators, collabs") },
          leadingIcon = { Icon(Icons.Rounded.Search, null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(Icons.Rounded.Close, "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("search_posts_input"),
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
          contentPadding = PaddingValues(bottom = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(matches, key = { it.id }) { post ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                  onSearchDismiss()
                  onAuthorClick(post.authorId)
                }
                .padding(8.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              PostMediaImage(
                mediaResName = post.mediaResName,
                mediaUri = post.mediaUri,
                contentDescription = post.description,
                modifier = Modifier
                  .size(56.dp)
                  .clip(RoundedCornerShape(10.dp)),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "@${post.authorUsername}",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = post.description,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                )
              }
            }
          }
        }
        VersionFooter()
      }
    }
  }

  // Gemini AI Post Insight modal bottom sheet
  if (aiInsightState !is GeminiInsightUiState.Idle) {
    ModalBottomSheet(
      onDismissRequest = onDismissAiInsight,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = VoraCyan,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = "Gemini Insight",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        when (aiInsightState) {
          is GeminiInsightUiState.Loading -> {
            Row(
              modifier = Modifier.padding(vertical = 20.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = VoraCyan)
              Text(
                text = "Analyzing post with Gemini…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          is GeminiInsightUiState.Streaming -> {
            Text(
              text = aiInsightState.text,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("gemini_insight_text"),
            )
          }
          is GeminiInsightUiState.Success -> {
            Text(
              text = aiInsightState.text,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.testTag("gemini_insight_text"),
            )
          }
          is GeminiInsightUiState.Error -> {
            Text(
              text = aiInsightState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.testTag("gemini_insight_error_text"),
            )
          }
          GeminiInsightUiState.Idle -> Unit
        }
        Spacer(modifier = Modifier.height(6.dp))
        VersionFooter()
      }
    }
  }
}

@Composable
private fun TimelineTab(
  label: String,
  selected: Boolean,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clickable(onClick = onClick)
      .padding(top = 12.dp)
      .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.titleMedium.copy(
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      ),
      color = if (selected) MaterialTheme.colorScheme.onBackground
      else MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(10.dp))
    Box(
      modifier = Modifier
        .width(58.dp)
        .height(3.dp)
        .clip(RoundedCornerShape(50))
        .background(if (selected) VoraCyan else MaterialTheme.colorScheme.background),
    )
  }
}
