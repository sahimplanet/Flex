package com.example.data.repository

import com.example.core.PasswordHasher
import com.example.data.local.BlockedUserEntity
import com.example.data.local.CollabInviteEntity
import com.example.data.local.CommentEntity
import com.example.data.local.InboxEntity
import com.example.data.local.PostEntity
import com.example.data.local.SeedData
import com.example.data.local.ThemePreferences
import com.example.data.local.TransactionEntity
import com.example.data.local.UserEntity
import com.example.data.local.VoraDao
import com.example.data.model.AudiencePrivacy
import com.example.data.model.AuthResult
import com.example.data.model.CollabInvite
import com.example.data.model.CommentItem
import com.example.data.model.InboxActivity
import com.example.data.model.PostItem
import com.example.data.model.PostKind
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.remote.SupabaseClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class VoraRepository(
  private val dao: VoraDao,
  private val prefs: ThemePreferences,
  private val supabase: SupabaseClient,
) {
  val isSupabaseConfigured: Boolean get() = supabase.isConfigured

  val themeMode: Flow<ThemeMode> = prefs.themeMode
  val sessionUserId: Flow<String?> = prefs.sessionUserId

  val currentUser: Flow<UserProfile?> = prefs.sessionUserId.flatMapLatest { id ->
    if (id.isNullOrBlank()) flowOf(null)
    else dao.observeUser(id).map { it?.toDomain() }
  }

  val creators: Flow<List<UserProfile>> = dao.observeUsers().map { list ->
    list.map { it.toDomain() }
  }

  val blockedUsers: Flow<List<BlockedUserEntity>> = dao.observeBlockedUsers()

  val posts: Flow<List<PostItem>> = combine(
    dao.observePosts(),
    dao.observeUsers(),
    dao.observeBlockedUsers(),
  ) { posts, users, blocked ->
    val userMap = users.associateBy { it.id }
    val blockedIds = blocked.map { it.blockedUserId }.toSet()
    posts
      .filterNot { it.authorId in blockedIds }
      .map { entity ->
        val author = userMap[entity.authorId]
        entity.toDomain(isFollowingAuthor = author?.isFollowedByMe == true)
      }
  }

  val collabInvites: Flow<List<CollabInvite>> = dao.observeCollabInvites().map { list ->
    list.map {
      CollabInvite(
        id = it.id,
        postId = it.postId,
        postPreview = it.postPreview,
        fromUserId = it.fromUserId,
        fromUsername = it.fromUsername,
        toUsername = it.toUsername,
        status = it.status,
        createdAtMillis = it.createdAtMillis,
      )
    }
  }

  val inbox: Flow<List<InboxActivity>> = dao.observeInbox().map { list ->
    list.map {
      InboxActivity(
        id = it.id,
        title = it.title,
        subtitle = it.subtitle,
        timestampLabel = it.timestampLabel,
        type = it.type,
        isUnread = it.isUnread,
      )
    }
  }

  val transactions: Flow<List<WalletTransaction>> = prefs.sessionUserId.flatMapLatest { id ->
    if (id.isNullOrBlank()) flowOf(emptyList())
    else dao.observeTransactions(id).map { list ->
      list.map {
        WalletTransaction(
          id = it.id,
          userId = it.userId,
          type = it.type,
          title = it.title,
          amount = it.amount,
          createdAtMillis = it.createdAtMillis,
        )
      }
    }
  }

  fun observeComments(postId: String): Flow<List<CommentItem>> =
    dao.observeComments(postId).map { list ->
      list.map {
        CommentItem(
          id = it.id,
          postId = it.postId,
          authorName = it.authorName,
          authorUsername = it.authorUsername,
          text = it.text,
          createdAtMillis = it.createdAtMillis,
        )
      }
    }

  suspend fun ensureSeeded() {
    dao.insertUsersIfMissing(SeedData.initialCreators)
    dao.insertPostsIfMissing(SeedData.initialPosts)
    dao.insertCommentsIfMissing(SeedData.initialComments)
    dao.insertCollabInvitesIfMissing(SeedData.initialCollabInvites)
    dao.insertInboxIfMissing(SeedData.initialInbox)
    if (supabase.isConfigured) {
      supabase.fetchPublicPosts().onSuccess { remotePosts ->
        remotePosts.forEach { p ->
          dao.upsertPost(p.toEntity())
        }
      }
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    prefs.setThemeMode(mode)
  }

  suspend fun signInOrSignUpWithEmail(
    email: String,
    password: String,
    isSignUp: Boolean,
    displayName: String,
    username: String,
  ): AuthResult {
    val cleanEmail = email.trim().lowercase()
    if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
      return AuthResult.Error("Enter a valid email address.")
    }
    if (password.length < 6) {
      return AuthResult.Error("Password must be at least 6 characters.")
    }

    if (supabase.isConfigured) {
      val remote = if (isSignUp) {
        val safeName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
        val safeUser = username.trim().removePrefix("@").lowercase()
          .ifBlank { cleanEmail.substringBefore("@").replace(Regex("[^a-z0-9_]"), "") }
        supabase.signUpWithEmail(cleanEmail, password, safeName, safeUser)
      } else {
        supabase.signInWithEmail(cleanEmail, password)
      }
      if (remote.isSuccess) {
        val session = remote.getOrThrow()
        val existing = dao.getUserById(session.userId)
        val userEntity = existing ?: UserEntity(
          id = session.userId,
          displayName = session.displayName,
          username = username.trim().removePrefix("@").lowercase()
            .ifBlank { session.email.substringBefore("@").replace(Regex("[^a-z0-9_]"), "") },
          email = session.email,
          bioDescription = "Creator on Vora",
          bioDetails = "Open for collaborations",
          bannerUri = "res:img_profile_banner",
          statusText = "Just joined",
        )
        dao.upsertUser(userEntity)
        prefs.saveSession(userEntity.id, session.accessToken)
        supabase.upsertProfile(userEntity.toDomain(), session.accessToken)
        return AuthResult.Success(userEntity.toDomain(), isRemote = true, message = "Synced with Supabase")
      } else {
        return AuthResult.Error(remote.exceptionOrNull()?.message ?: "Authentication failed.")
      }
    }

    // Local encrypted-hash fallback when Supabase Secrets are not yet configured
    return if (isSignUp) {
      val existing = dao.getUserByEmail(cleanEmail)
      if (existing != null) {
        AuthResult.Error("An account with this email already exists. Switch to Log In.")
      } else {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hash(password, salt)
        val safeName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
        val safeHandle = username.trim().removePrefix("@").lowercase()
          .ifBlank { cleanEmail.substringBefore("@").replace(Regex("[^a-z0-9_]"), "") }
        val userEntity = UserEntity(
          id = "user_${UUID.randomUUID().toString().take(8)}",
          displayName = safeName,
          username = safeHandle,
          email = cleanEmail,
          passwordSalt = salt,
          passwordHash = hash,
          bioDescription = "Visual posts, collabs & stories.",
          bioDetails = "Add bio details",
          website = "vora.social/@$safeHandle",
          location = "Add location",
          statusText = "New on Vora",
          isVerified = false,
          followingCount = 3,
          followersCount = 2,
          likesCount = 0,
          bannerUri = "res:img_profile_banner",
          balance = 0.0,
        )
        dao.upsertUser(userEntity)
        prefs.saveSession(userEntity.id, null)
        AuthResult.Success(
          user = userEntity.toDomain(),
          isRemote = false,
          message = "Account created locally. Add Supabase keys in Secrets for cloud sync.",
        )
      }
    } else {
      val existing = dao.getUserByEmail(cleanEmail)
      if (existing == null || existing.passwordHash.isBlank()) {
        AuthResult.Error("Account not found. Switch to Sign Up to create one.")
      } else if (!PasswordHasher.verify(password, existing.passwordSalt, existing.passwordHash)) {
        AuthResult.Error("Incorrect password. Please try again.")
      } else {
        prefs.saveSession(existing.id, null)
        AuthResult.Success(existing.toDomain(), isRemote = false)
      }
    }
  }

  suspend fun signInWithGoogleToken(idToken: String): AuthResult {
    if (!supabase.isConfigured) {
      return AuthResult.Error("Configure SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets to enable Google Sign-In.")
    }
    val result = supabase.signInWithGoogleIdToken(idToken)
    return result.fold(
      onSuccess = { session ->
        val existing = dao.getUserById(session.userId)
        val entity = existing ?: UserEntity(
          id = session.userId,
          displayName = session.displayName,
          username = session.email.substringBefore("@").replace(Regex("[^a-z0-9_]"), ""),
          email = session.email,
          bioDescription = "Creator on Vora",
          bannerUri = "res:img_profile_banner",
        )
        dao.upsertUser(entity)
        prefs.saveSession(entity.id, session.accessToken)
        AuthResult.Success(entity.toDomain(), isRemote = true, message = "Signed in with Google")
      },
      onFailure = { err ->
        AuthResult.Error(err.message ?: "Google sign-in failed.")
      },
    )
  }

  suspend fun signOut() {
    prefs.clearSession()
  }

  suspend fun toggleLike(postId: String) {
    val post = dao.getPost(postId) ?: return
    val nextLiked = !post.isLiked
    val delta = if (nextLiked) 1 else -1
    dao.upsertPost(post.copy(isLiked = nextLiked, likesCount = (post.likesCount + delta).coerceAtLeast(0)))
  }

  suspend fun toggleBookmark(postId: String) {
    val post = dao.getPost(postId) ?: return
    val nextBookmarked = !post.isBookmarked
    val delta = if (nextBookmarked) 1 else -1
    dao.upsertPost(
      post.copy(isBookmarked = nextBookmarked, bookmarksCount = (post.bookmarksCount + delta).coerceAtLeast(0))
    )
  }

  suspend fun toggleRepost(postId: String) {
    val post = dao.getPost(postId) ?: return
    val nextReposted = !post.isReposted
    val delta = if (nextReposted) 1 else -1
    dao.upsertPost(
      post.copy(isReposted = nextReposted, repostsCount = (post.repostsCount + delta).coerceAtLeast(0))
    )
  }

  suspend fun incrementShare(postId: String) {
    val post = dao.getPost(postId) ?: return
    dao.upsertPost(post.copy(sharesCount = post.sharesCount + 1))
  }

  suspend fun toggleFollow(targetUserId: String) {
    val target = dao.getUserById(targetUserId) ?: return
    val meId = prefs.sessionUserId.firstOrNull()
    val me = if (!meId.isNullOrBlank()) dao.getUserById(meId) else null
    val nextFollow = !target.isFollowedByMe
    val delta = if (nextFollow) 1 else -1
    dao.updateUser(
      target.copy(
        isFollowedByMe = nextFollow,
        followersCount = (target.followersCount + delta).coerceAtLeast(0),
      )
    )
    if (me != null && me.id != target.id) {
      dao.updateUser(me.copy(followingCount = (me.followingCount + delta).coerceAtLeast(0)))
    }
  }

  suspend fun addComment(postId: String, author: UserProfile, text: String) {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return
    dao.insertComment(
      CommentEntity(
        id = "c_${UUID.randomUUID().toString().take(8)}",
        postId = postId,
        authorName = author.displayName,
        authorUsername = author.username,
        text = trimmed,
      )
    )
    val post = dao.getPost(postId) ?: return
    dao.upsertPost(post.copy(commentsCount = post.commentsCount + 1))
  }

  suspend fun createPost(
    author: UserProfile,
    description: String,
    audioLabel: String,
    mediaUri: String?,
    privacy: AudiencePrivacy,
    collabUsernames: List<String>,
    category: String,
  ): PostItem {
    val cleanTags = collabUsernames.map { it.trim().removePrefix("@").lowercase() }
      .filter { it.isNotBlank() }
      .distinct()
    val id = "post_${UUID.randomUUID().toString().take(8)}"
    val postEntity = PostEntity(
      id = id,
      authorId = author.id,
      authorName = author.displayName,
      authorUsername = author.username,
      authorVerified = author.isVerified,
      authorAvatarUri = author.avatarUri,
      description = description.trim(),
      audioLabel = audioLabel.trim().ifBlank { "Original audio" },
      mediaResName = if (mediaUri == null) "img_post_neon_city" else null,
      mediaUri = mediaUri,
      kind = PostKind.POST.key,
      privacy = privacy.key,
      category = category,
      collabTagsCsv = cleanTags.joinToString(","),
    )
    dao.upsertPost(postEntity)

    cleanTags.forEach { targetHandle ->
      dao.upsertCollabInvite(
        CollabInviteEntity(
          id = "inv_${UUID.randomUUID().toString().take(8)}",
          postId = id,
          postPreview = description.trim().take(72),
          fromUserId = author.id,
          fromUsername = author.username,
          toUsername = targetHandle,
          status = "pending",
        )
      )
      dao.insertInbox(
        InboxEntity(
          id = "msg_${UUID.randomUUID().toString().take(8)}",
          title = "Collab invite sent to @$targetHandle",
          subtitle = "Privacy: ${privacy.label} • \"${description.trim().take(48)}\"",
          timestampLabel = "now",
          type = "collab",
          isUnread = true,
        )
      )
    }

    val domain = postEntity.toDomain(isFollowingAuthor = false)
    val token = prefs.sessionAccessToken.firstOrNull()
    supabase.pushPost(domain, token)
    return domain
  }

  suspend fun respondToInvite(inviteId: String, accept: Boolean) {
    dao.updateInviteStatus(inviteId, if (accept) "accepted" else "declined")
  }

  suspend fun markAllInboxRead() {
    dao.markAllInboxRead()
  }

  suspend fun blockUser(target: UserProfile) {
    dao.blockUser(
      BlockedUserEntity(
        blockedUserId = target.id,
        blockedUsername = target.username,
        blockedDisplayName = target.displayName,
      )
    )
  }

  suspend fun unblockUser(userId: String) {
    dao.unblockUser(userId)
  }

  suspend fun updateProfile(
    userId: String,
    displayName: String,
    bioDescription: String,
    bioDetails: String,
    website: String,
    location: String,
    statusText: String,
  ) {
    val existing = dao.getUserById(userId) ?: return
    val updated = existing.copy(
      displayName = displayName.trim().ifBlank { existing.displayName },
      bioDescription = bioDescription.trim(),
      bioDetails = bioDetails.trim(),
      website = website.trim(),
      location = location.trim(),
      statusText = statusText.trim(),
    )
    dao.updateUser(updated)
    val token = prefs.sessionAccessToken.firstOrNull()
    supabase.upsertProfile(updated.toDomain(), token)
  }

  suspend fun recordWalletAction(userId: String, type: String, amount: Double): Boolean {
    if (amount <= 0.0) return false
    val existing = dao.getUserById(userId) ?: return false
    val (newBalance, newEarned, newSales, title, signedAmount) = when (type) {
      "add_funds" -> WalletDelta(existing.balance + amount, existing.earnedTotal, existing.salesTotal, "Funds added", amount)
      "redeem" -> WalletDelta(existing.balance + amount, existing.earnedTotal + amount, existing.salesTotal, "Creator reward redeemed", amount)
      "withdraw" -> {
        if (amount > existing.balance) return false
        WalletDelta(existing.balance - amount, existing.earnedTotal, existing.salesTotal, "Withdrawal requested", -amount)
      }
      else -> return false
    }
    dao.updateUser(
      existing.copy(
        balance = newBalance,
        earnedTotal = newEarned,
        salesTotal = newSales,
      )
    )
    dao.insertTransaction(
      TransactionEntity(
        id = "tx_${UUID.randomUUID().toString().take(8)}",
        userId = userId,
        type = type,
        title = title,
        amount = signedAmount,
      )
    )
    return true
  }

  private data class WalletDelta(
    val balance: Double,
    val earned: Double,
    val sales: Double,
    val title: String,
    val signedAmount: Double,
  )

  private fun UserEntity.toDomain() = UserProfile(
    id = id,
    displayName = displayName,
    username = username,
    email = email,
    bioDescription = bioDescription,
    bioDetails = bioDetails,
    website = website,
    location = location,
    statusText = statusText,
    isVerified = isVerified,
    followingCount = followingCount,
    followersCount = followersCount,
    likesCount = likesCount,
    avatarUri = avatarUri,
    bannerUri = bannerUri,
    balance = balance,
    earnedTotal = earnedTotal,
    salesTotal = salesTotal,
    isFollowedByMe = isFollowedByMe,
    followsMe = followsMe,
    isSubscribedByMe = isSubscribedByMe,
  )

  private fun PostEntity.toDomain(isFollowingAuthor: Boolean) = PostItem(
    id = id,
    authorId = authorId,
    authorName = authorName,
    authorUsername = authorUsername,
    authorVerified = authorVerified,
    authorAvatarUri = authorAvatarUri,
    description = description,
    audioLabel = audioLabel,
    mediaResName = mediaResName,
    mediaUri = mediaUri,
    kind = PostKind.fromKey(kind),
    privacy = AudiencePrivacy.fromKey(privacy),
    category = category,
    collabTags = collabTagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() },
    likesCount = likesCount,
    commentsCount = commentsCount,
    bookmarksCount = bookmarksCount,
    sharesCount = sharesCount,
    repostsCount = repostsCount,
    isLiked = isLiked,
    isBookmarked = isBookmarked,
    isReposted = isReposted,
    isFollowingAuthor = isFollowingAuthor,
    createdAtMillis = createdAtMillis,
  )

  private fun PostItem.toEntity() = PostEntity(
    id = id,
    authorId = authorId,
    authorName = authorName,
    authorUsername = authorUsername,
    authorVerified = authorVerified,
    authorAvatarUri = authorAvatarUri,
    description = description,
    audioLabel = audioLabel,
    mediaResName = mediaResName,
    mediaUri = mediaUri,
    kind = kind.key,
    privacy = privacy.key,
    category = category,
    collabTagsCsv = collabTags.joinToString(","),
    likesCount = likesCount,
    commentsCount = commentsCount,
    bookmarksCount = bookmarksCount,
    sharesCount = sharesCount,
    repostsCount = repostsCount,
    isLiked = isLiked,
    isBookmarked = isBookmarked,
    isReposted = isReposted,
    createdAtMillis = createdAtMillis,
  )
}
