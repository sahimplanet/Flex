package com.example.data.model

enum class ThemeMode(val label: String) {
  SYSTEM("Auto (System)"),
  LIGHT("Light"),
  DARK("Dark"),
}

enum class AudiencePrivacy(val key: String, val label: String, val subtitle: String) {
  ANYONE("anyone", "Anyone", "Visible to everyone on Flex"),
  FRIENDS("friends", "Friends", "Only mutual followers can view"),
  FOLLOWED("followed", "Followed", "Only accounts you follow"),
  SUBSCRIBED("subscribed", "Subscribed", "Only your subscribers alone");

  companion object {
    fun fromKey(key: String): AudiencePrivacy =
      entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: ANYONE
  }
}

enum class PostKind(val key: String, val label: String) {
  POST("post", "Post"),
  SHORT("short", "Short");

  companion object {
    fun fromKey(key: String): PostKind =
      entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: POST
  }
}

enum class ProfileTab(val label: String) {
  HOME("Home"),
  POSTS("Posts"),
  SHORTS("Shorts"),
  PLAYLISTS("Playlists"),
  COMMUNITY("Community"),
}

enum class MonetizeTab(val label: String) {
  EARNED("Earned"),
  OVERVIEW("Overview"),
  SALES("Sales"),
}

data class UserProfile(
  val id: String,
  val displayName: String,
  val username: String,
  val email: String = "",
  val bioDescription: String = "",
  val bioDetails: String = "",
  val website: String = "",
  val location: String = "",
  val statusText: String = "",
  val isVerified: Boolean = false,
  val followingCount: Int = 0,
  val followersCount: Int = 0,
  val likesCount: Int = 0,
  val avatarUri: String? = null,
  val bannerUri: String? = null,
  val balance: Double = 0.0,
  val earnedTotal: Double = 0.0,
  val salesTotal: Double = 0.0,
  val isFollowedByMe: Boolean = false,
  val followsMe: Boolean = false,
  val isSubscribedByMe: Boolean = false,
) {
  val isFriend: Boolean get() = isFollowedByMe && followsMe
}

data class PostItem(
  val id: String,
  val authorId: String,
  val authorName: String,
  val authorUsername: String,
  val authorVerified: Boolean = false,
  val authorAvatarUri: String? = null,
  val description: String,
  val audioLabel: String = "Original audio",
  val mediaResName: String? = null,
  val mediaUri: String? = null,
  val kind: PostKind = PostKind.POST,
  val privacy: AudiencePrivacy = AudiencePrivacy.ANYONE,
  val category: String = "Category 1",
  val collabTags: List<String> = emptyList(),
  val likesCount: Int = 0,
  val commentsCount: Int = 0,
  val bookmarksCount: Int = 0,
  val sharesCount: Int = 0,
  val repostsCount: Int = 0,
  val isLiked: Boolean = false,
  val isBookmarked: Boolean = false,
  val isReposted: Boolean = false,
  val isFollowingAuthor: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class CommentItem(
  val id: String,
  val postId: String,
  val authorName: String,
  val authorUsername: String,
  val text: String,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class CollabInvite(
  val id: String,
  val postId: String,
  val postPreview: String,
  val fromUserId: String,
  val fromUsername: String,
  val toUsername: String,
  val status: String = "pending", // pending, accepted, declined
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class InboxActivity(
  val id: String,
  val title: String,
  val subtitle: String,
  val timestampLabel: String,
  val type: String, // message, like, comment, collab, follow
  val isUnread: Boolean = false,
)

data class WalletTransaction(
  val id: String,
  val userId: String,
  val type: String, // add_funds, redeem, withdraw, earned, sale
  val title: String,
  val amount: Double,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

enum class AppRoute {
  HOME,
  FOLLOWING,
  FRIENDS,
  INBOX,
  PROFILE,
  CREATE_POST,
  MONETIZE,
  SETTINGS,
  AUTH,
}

sealed interface AuthResult {
  data class Success(val user: UserProfile, val isRemote: Boolean, val message: String? = null) : AuthResult
  data class Error(val message: String) : AuthResult
}
