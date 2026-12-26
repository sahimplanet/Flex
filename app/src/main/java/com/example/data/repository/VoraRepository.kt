package com.example.data.repository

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
import com.example.data.model.CollabInvite
import com.example.data.model.CommentItem
import com.example.data.model.InboxActivity
import com.example.data.model.PostItem
import com.example.data.model.PostKind
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class VoraRepository(
  private val dao: VoraDao,
  private val prefs: ThemePreferences,
  private val db: FirebaseFirestore,
) {
  private val auth get() = Firebase.auth

  val themeMode: Flow<ThemeMode> = prefs.themeMode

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

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Please sign in with Google before writing to Firestore.")

  suspend fun ensureSeeded() {
    dao.insertUsersIfMissing(SeedData.initialCreators)
    dao.insertPostsIfMissing(SeedData.initialPosts)
    dao.insertCommentsIfMissing(SeedData.initialComments)
    dao.insertCollabInvitesIfMissing(SeedData.initialCollabInvites)
    dao.insertInboxIfMissing(SeedData.initialInbox)
    syncPublicPostsFromFirestore()
  }

  fun observePublicPostsRemote(): Flow<Unit> =
    db.collection("posts")
      .whereEqualTo("privacy", "anyone")
      .snapshots()
      .map { snapshot ->
        snapshot.documents.forEach { doc ->
          doc.toPostEntity()?.let { entity -> dao.upsertPost(entity) }
        }
      }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        handleFirestoreError(firestoreError ?: error, OperationType.LIST, "posts")
      }

  suspend fun syncPublicPostsFromFirestore() {
    try {
      val snapshot = db.collection("posts")
        .whereEqualTo("privacy", "anyone")
        .get()
        .await()
      snapshot.documents.forEach { doc ->
        doc.toPostEntity()?.let { dao.upsertPost(it) }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, "posts")
    }
  }

  suspend fun syncAuthenticatedUser(firebaseUser: FirebaseUser): Result<UserProfile> {
    val uid = firebaseUser.uid
    val docPath = "users/$uid"
    return try {
      val docRef = db.collection("users").document(uid)
      val snap = docRef.get().await()
      val baseName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
        ?: firebaseUser.email?.substringBefore("@")
        ?: "Flex Creator"
      val baseHandle = (firebaseUser.email?.substringBefore("@") ?: baseName)
        .lowercase()
        .replace(Regex("[^a-z0-9_]"), "")
        .ifBlank { "creator_${uid.take(6).lowercase()}" }

      val entity = if (snap.exists()) {
        val data = snap.data.orEmpty()
        UserEntity(
          id = uid,
          displayName = (data["displayName"] as? String)?.ifBlank { baseName } ?: baseName,
          username = (data["username"] as? String)?.ifBlank { baseHandle } ?: baseHandle,
          email = (data["email"] as? String) ?: firebaseUser.email.orEmpty(),
          bioDescription = (data["bioDescription"] as? String).orEmpty(),
          bioDetails = (data["bioDetails"] as? String).orEmpty(),
          website = (data["website"] as? String).orEmpty(),
          location = (data["location"] as? String).orEmpty(),
          statusText = (data["statusText"] as? String).orEmpty(),
          isVerified = (data["verified"] as? Boolean) ?: false,
          followingCount = (data["followingCount"] as? Number)?.toInt() ?: 0,
          followersCount = (data["followersCount"] as? Number)?.toInt() ?: 0,
          likesCount = (data["likesCount"] as? Number)?.toInt() ?: 0,
          bannerUri = "res:img_profile_banner",
          balance = (data["balance"] as? Number)?.toDouble() ?: 0.0,
          earnedTotal = (data["earnedTotal"] as? Number)?.toDouble() ?: 0.0,
          salesTotal = (data["salesTotal"] as? Number)?.toDouble() ?: 0.0,
        )
      } else {
        val createPayload = mapOf(
          "userId" to uid,
          "displayName" to baseName.take(80),
          "username" to baseHandle.take(40),
          "email" to firebaseUser.email.orEmpty().take(160),
          "bioDescription" to "Creator on Flex",
          "bioDetails" to "Open for collaborations",
          "website" to "flex.social/@$baseHandle".take(160),
          "location" to "",
          "statusText" to "Just joined",
          "verified" to false,
          "followingCount" to 0,
          "followersCount" to 0,
          "likesCount" to 0,
          "balance" to 0.0,
          "earnedTotal" to 0.0,
          "salesTotal" to 0.0,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(createPayload).await()
        UserEntity(
          id = uid,
          displayName = baseName,
          username = baseHandle,
          email = firebaseUser.email.orEmpty(),
          bioDescription = "Creator on Flex",
          bioDetails = "Open for collaborations",
          website = "flex.social/@$baseHandle",
          statusText = "Just joined",
          bannerUri = "res:img_profile_banner",
        )
      }

      dao.upsertUser(entity)
      prefs.saveSession(uid, null)
      syncUserPrivateCollections(uid)
      Result.success(entity.toDomain())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  private suspend fun syncUserPrivateCollections(uid: String) {
    try {
      val txSnap = db.collection("users").document(uid).collection("transactions").get().await()
      txSnap.documents.forEach { doc ->
        val d = doc.data ?: return@forEach
        dao.insertTransaction(
          TransactionEntity(
            id = doc.id,
            userId = uid,
            type = (d["type"] as? String) ?: "add_funds",
            title = (d["title"] as? String) ?: "Transaction",
            amount = (d["amount"] as? Number)?.toDouble() ?: 0.0,
            createdAtMillis = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?.toDate()?.time ?: System.currentTimeMillis(),
          )
        )
      }

      val blockedSnap = db.collection("users").document(uid).collection("blockedUsers").get().await()
      blockedSnap.documents.forEach { doc ->
        val d = doc.data ?: return@forEach
        dao.blockUser(
          BlockedUserEntity(
            blockedUserId = (d["blockedUserId"] as? String) ?: doc.id,
            blockedUsername = (d["blockedUsername"] as? String) ?: "user",
            blockedDisplayName = (d["blockedDisplayName"] as? String) ?: "Blocked user",
          )
        )
      }

      val inboxSnap = db.collection("users").document(uid).collection("inbox").get().await()
      inboxSnap.documents.forEach { doc ->
        val d = doc.data ?: return@forEach
        dao.insertInbox(
          InboxEntity(
            id = doc.id,
            title = (d["title"] as? String) ?: "",
            subtitle = (d["subtitle"] as? String) ?: "",
            timestampLabel = (d["timestampLabel"] as? String) ?: "now",
            type = (d["type"] as? String) ?: "message",
            isUnread = (d["unread"] as? Boolean) ?: false,
          )
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, "users/$uid/*")
    }
  }

  suspend fun clearLocalSession() {
    prefs.clearSession()
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    prefs.setThemeMode(mode)
  }

  suspend fun toggleLike(postId: String): Result<Unit> {
    val post = dao.getPost(postId) ?: return Result.success(Unit)
    val nextLiked = !post.isLiked
    val nextCount = (post.likesCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
    dao.upsertPost(post.copy(isLiked = nextLiked, likesCount = nextCount))
    return updatePostCounter(postId, "likesCount", nextCount)
  }

  suspend fun toggleBookmark(postId: String): Result<Unit> {
    val post = dao.getPost(postId) ?: return Result.success(Unit)
    val nextBookmarked = !post.isBookmarked
    val nextCount = (post.bookmarksCount + if (nextBookmarked) 1 else -1).coerceAtLeast(0)
    dao.upsertPost(post.copy(isBookmarked = nextBookmarked, bookmarksCount = nextCount))
    return updatePostCounter(postId, "bookmarksCount", nextCount)
  }

  suspend fun toggleRepost(postId: String): Result<Unit> {
    val post = dao.getPost(postId) ?: return Result.success(Unit)
    val nextReposted = !post.isReposted
    val nextCount = (post.repostsCount + if (nextReposted) 1 else -1).coerceAtLeast(0)
    dao.upsertPost(post.copy(isReposted = nextReposted, repostsCount = nextCount))
    return updatePostCounter(postId, "repostsCount", nextCount)
  }

  suspend fun incrementShare(postId: String): Result<Unit> {
    val post = dao.getPost(postId) ?: return Result.success(Unit)
    val nextCount = post.sharesCount + 1
    dao.upsertPost(post.copy(sharesCount = nextCount))
    return if (auth.currentUser != null) updatePostCounter(postId, "sharesCount", nextCount)
    else Result.success(Unit)
  }

  private suspend fun updatePostCounter(postId: String, field: String, value: Int): Result<Unit> {
    val path = "posts/$postId"
    return try {
      requireUserId()
      val docRef = db.collection("posts").document(postId)
      val snap = docRef.get().await()
      if (snap.exists()) {
        docRef.update(mapOf(field to value, "updatedAt" to FieldValue.serverTimestamp())).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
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
      val nextFollowing = (me.followingCount + delta).coerceAtLeast(0)
      dao.updateUser(me.copy(followingCount = nextFollowing))
      try {
        val uid = requireUserId()
        db.collection("users").document(uid)
          .update(mapOf("followingCount" to nextFollowing, "updatedAt" to FieldValue.serverTimestamp()))
          .await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$meId")
      }
    }
  }

  suspend fun addComment(postId: String, author: UserProfile, text: String): Result<Unit> {
    val trimmed = text.trim().take(500)
    if (trimmed.isEmpty()) return Result.success(Unit)
    val commentId = "c_${UUID.randomUUID().toString().take(12)}"
    val path = "posts/$postId/comments/$commentId"
    dao.insertComment(
      CommentEntity(
        id = commentId,
        postId = postId,
        authorName = author.displayName,
        authorUsername = author.username,
        text = trimmed,
      )
    )
    val post = dao.getPost(postId)
    if (post != null) {
      dao.upsertPost(post.copy(commentsCount = post.commentsCount + 1))
    }
    return try {
      val uid = requireUserId()
      val payload = mapOf(
        "authorId" to uid,
        "authorName" to author.displayName.take(80),
        "authorUsername" to author.username.take(40),
        "text" to trimmed,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      db.collection("posts").document(postId).collection("comments").document(commentId)
        .set(payload)
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun createPost(
    author: UserProfile,
    description: String,
    audioLabel: String,
    mediaUri: String?,
    privacy: AudiencePrivacy,
    collabUsernames: List<String>,
    category: String,
  ): Result<PostItem> {
    val cleanTags = collabUsernames
      .map { it.trim().removePrefix("@").lowercase() }
      .filter { it.isNotBlank() }
      .distinct()
      .take(10)
    val safeDesc = description.trim().ifBlank { "New post on Flex" }.take(1000)
    val safeAudio = audioLabel.trim().ifBlank { "Original audio" }.take(120)
    val id = "post_${UUID.randomUUID().toString().take(12)}"
    val path = "posts/$id"

    val postEntity = PostEntity(
      id = id,
      authorId = author.id,
      authorName = author.displayName,
      authorUsername = author.username,
      authorVerified = author.isVerified,
      authorAvatarUri = author.avatarUri,
      description = safeDesc,
      audioLabel = safeAudio,
      mediaResName = if (mediaUri == null) "img_post_neon_city" else null,
      mediaUri = mediaUri,
      kind = PostKind.POST.key,
      privacy = privacy.key,
      category = category.take(40),
      collabTagsCsv = cleanTags.joinToString(","),
    )
    dao.upsertPost(postEntity)

    return try {
      val uid = requireUserId()
      val payload = mapOf(
        "authorId" to uid,
        "authorName" to author.displayName.take(80),
        "authorUsername" to author.username.take(40),
        "authorVerified" to author.isVerified,
        "description" to safeDesc,
        "audioLabel" to safeAudio,
        "mediaResName" to (if (mediaUri == null) "img_post_neon_city" else null),
        "mediaUri" to mediaUri?.take(500),
        "kind" to PostKind.POST.key,
        "privacy" to privacy.key,
        "category" to category.take(40),
        "collabTags" to cleanTags,
        "likesCount" to 0,
        "commentsCount" to 0,
        "bookmarksCount" to 0,
        "sharesCount" to 0,
        "repostsCount" to 0,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }

      db.collection("posts").document(id).set(payload).await()

      cleanTags.forEach { targetHandle ->
        val inviteId = "inv_${UUID.randomUUID().toString().take(12)}"
        dao.upsertCollabInvite(
          CollabInviteEntity(
            id = inviteId,
            postId = id,
            postPreview = safeDesc.take(72),
            fromUserId = uid,
            fromUsername = author.username,
            toUsername = targetHandle,
            status = "pending",
          )
        )
        val invitePayload = mapOf(
          "postId" to id,
          "postPreview" to safeDesc.take(200),
          "fromUserId" to uid,
          "fromUsername" to author.username.take(40),
          "toUserId" to "creator_${targetHandle}",
          "toUsername" to targetHandle.take(40),
          "status" to "pending",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("collabInvites").document(inviteId).set(invitePayload).await()

        val inboxId = "msg_${UUID.randomUUID().toString().take(12)}"
        dao.insertInbox(
          InboxEntity(
            id = inboxId,
            title = "Collab invite sent to @$targetHandle",
            subtitle = "Privacy: ${privacy.label} · \"${safeDesc.take(48)}\"",
            timestampLabel = "now",
            type = "collab",
            isUnread = true,
          )
        )
        val inboxPayload = mapOf(
          "title" to "Collab invite sent to @$targetHandle".take(160),
          "subtitle" to "Privacy: ${privacy.label} · \"${safeDesc.take(48)}\"".take(300),
          "timestampLabel" to "now",
          "type" to "collab",
          "unread" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("users").document(uid).collection("inbox").document(inboxId).set(inboxPayload).await()
      }
      Result.success(postEntity.toDomain(isFollowingAuthor = false))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun respondToInvite(inviteId: String, accept: Boolean) {
    val nextStatus = if (accept) "accepted" else "declined"
    dao.updateInviteStatus(inviteId, nextStatus)
    try {
      requireUserId()
      val ref = db.collection("collabInvites").document(inviteId)
      if (ref.get().await().exists()) {
        ref.update(mapOf("status" to nextStatus, "updatedAt" to FieldValue.serverTimestamp())).await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "collabInvites/$inviteId")
    }
  }

  suspend fun markAllInboxRead() {
    dao.markAllInboxRead()
  }

  suspend fun blockUser(target: UserProfile): Result<Unit> {
    dao.blockUser(
      BlockedUserEntity(
        blockedUserId = target.id,
        blockedUsername = target.username,
        blockedDisplayName = target.displayName,
      )
    )
    return try {
      val uid = requireUserId()
      val payload = mapOf(
        "blockedUserId" to target.id.take(128),
        "blockedUsername" to target.username.take(40),
        "blockedDisplayName" to target.displayName.take(80),
        "createdAt" to FieldValue.serverTimestamp(),
      )
      db.collection("users").document(uid).collection("blockedUsers").document(target.id)
        .set(payload)
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "users/blockedUsers/${target.id}")
      Result.failure(e)
    }
  }

  suspend fun unblockUser(userId: String): Result<Unit> {
    dao.unblockUser(userId)
    return try {
      val uid = requireUserId()
      db.collection("users").document(uid).collection("blockedUsers").document(userId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "users/blockedUsers/$userId")
      Result.failure(e)
    }
  }

  suspend fun updateProfile(
    userId: String,
    displayName: String,
    bioDescription: String,
    bioDetails: String,
    website: String,
    location: String,
    statusText: String,
  ): Result<Unit> {
    val existing = dao.getUserById(userId) ?: return Result.success(Unit)
    val safeName = displayName.trim().ifBlank { existing.displayName }.take(80)
    val safeBio = bioDescription.trim().take(300)
    val safeDetails = bioDetails.trim().take(160)
    val safeWeb = website.trim().take(160)
    val safeLoc = location.trim().take(120)
    val safeStatus = statusText.trim().take(60)

    dao.updateUser(
      existing.copy(
        displayName = safeName,
        bioDescription = safeBio,
        bioDetails = safeDetails,
        website = safeWeb,
        location = safeLoc,
        statusText = safeStatus,
      )
    )
    return try {
      val uid = requireUserId()
      db.collection("users").document(uid).update(
        mapOf(
          "displayName" to safeName,
          "bioDescription" to safeBio,
          "bioDetails" to safeDetails,
          "website" to safeWeb,
          "location" to safeLoc,
          "statusText" to safeStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
      Result.failure(e)
    }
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
    dao.updateUser(existing.copy(balance = newBalance, earnedTotal = newEarned, salesTotal = newSales))
    val txId = "tx_${UUID.randomUUID().toString().take(12)}"
    dao.insertTransaction(
      TransactionEntity(
        id = txId,
        userId = userId,
        type = type,
        title = title,
        amount = signedAmount,
      )
    )
    try {
      val uid = requireUserId()
      db.collection("users").document(uid).update(
        mapOf(
          "balance" to newBalance,
          "earnedTotal" to newEarned,
          "salesTotal" to newSales,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      db.collection("users").document(uid).collection("transactions").document(txId).set(
        mapOf(
          "userId" to uid,
          "type" to type,
          "title" to title,
          "amount" to signedAmount,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$userId/transactions/$txId")
    }
    return true
  }

  private fun DocumentSnapshot.toPostEntity(): PostEntity? {
    val d = data ?: return null
    val rawTags = (d["collabTags"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
    return PostEntity(
      id = id,
      authorId = (d["authorId"] as? String) ?: return null,
      authorName = (d["authorName"] as? String) ?: "Creator",
      authorUsername = (d["authorUsername"] as? String) ?: "creator",
      authorVerified = (d["authorVerified"] as? Boolean) ?: false,
      description = (d["description"] as? String).orEmpty(),
      audioLabel = (d["audioLabel"] as? String) ?: "Original audio",
      mediaResName = d["mediaResName"] as? String,
      mediaUri = d["mediaUri"] as? String,
      kind = (d["kind"] as? String) ?: PostKind.POST.key,
      privacy = (d["privacy"] as? String) ?: AudiencePrivacy.ANYONE.key,
      category = (d["category"] as? String) ?: "Category 1",
      collabTagsCsv = rawTags.joinToString(","),
      likesCount = (d["likesCount"] as? Number)?.toInt() ?: 0,
      commentsCount = (d["commentsCount"] as? Number)?.toInt() ?: 0,
      bookmarksCount = (d["bookmarksCount"] as? Number)?.toInt() ?: 0,
      sharesCount = (d["sharesCount"] as? Number)?.toInt() ?: 0,
      repostsCount = (d["repostsCount"] as? Number)?.toInt() ?: 0,
      createdAtMillis = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        ?.toDate()?.time ?: System.currentTimeMillis(),
    )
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
}
