package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "users")
data class UserEntity(
  @PrimaryKey val id: String,
  val displayName: String,
  val username: String,
  val email: String = "",
  val passwordSalt: String = "",
  val passwordHash: String = "",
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
)

@Entity(tableName = "posts")
data class PostEntity(
  @PrimaryKey val id: String,
  val authorId: String,
  val authorName: String,
  val authorUsername: String,
  val authorVerified: Boolean = false,
  val authorAvatarUri: String? = null,
  val description: String,
  val audioLabel: String = "Original audio",
  val mediaResName: String? = null,
  val mediaUri: String? = null,
  val kind: String = "post",
  val privacy: String = "anyone",
  val category: String = "Category 1",
  val collabTagsCsv: String = "",
  val likesCount: Int = 0,
  val commentsCount: Int = 0,
  val bookmarksCount: Int = 0,
  val sharesCount: Int = 0,
  val repostsCount: Int = 0,
  val isLiked: Boolean = false,
  val isBookmarked: Boolean = false,
  val isReposted: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "comments")
data class CommentEntity(
  @PrimaryKey val id: String,
  val postId: String,
  val authorName: String,
  val authorUsername: String,
  val text: String,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "collab_invites")
data class CollabInviteEntity(
  @PrimaryKey val id: String,
  val postId: String,
  val postPreview: String,
  val fromUserId: String,
  val fromUsername: String,
  val toUsername: String,
  val status: String = "pending",
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "inbox_activity")
data class InboxEntity(
  @PrimaryKey val id: String,
  val title: String,
  val subtitle: String,
  val timestampLabel: String,
  val type: String,
  val isUnread: Boolean = false,
)

@Entity(tableName = "blocked_users")
data class BlockedUserEntity(
  @PrimaryKey val blockedUserId: String,
  val blockedUsername: String,
  val blockedDisplayName: String,
  val blockedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "transactions")
data class TransactionEntity(
  @PrimaryKey val id: String,
  val userId: String,
  val type: String,
  val title: String,
  val amount: Double,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Dao
interface VoraDao {
  @Query("SELECT * FROM users ORDER BY displayName ASC")
  fun observeUsers(): Flow<List<UserEntity>>

  @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
  fun observeUser(id: String): Flow<UserEntity?>

  @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
  suspend fun getUserById(id: String): UserEntity?

  @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
  suspend fun getUserByEmail(email: String): UserEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertUser(user: UserEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertUsersIfMissing(users: List<UserEntity>)

  @Update
  suspend fun updateUser(user: UserEntity)

  @Query("SELECT * FROM posts ORDER BY createdAtMillis DESC")
  fun observePosts(): Flow<List<PostEntity>>

  @Query("SELECT * FROM posts WHERE id = :postId LIMIT 1")
  suspend fun getPost(postId: String): PostEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPost(post: PostEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertPostsIfMissing(posts: List<PostEntity>)

  @Query("SELECT * FROM comments WHERE postId = :postId ORDER BY createdAtMillis ASC")
  fun observeComments(postId: String): Flow<List<CommentEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertComment(comment: CommentEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertCommentsIfMissing(comments: List<CommentEntity>)

  @Query("SELECT * FROM collab_invites ORDER BY createdAtMillis DESC")
  fun observeCollabInvites(): Flow<List<CollabInviteEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCollabInvite(invite: CollabInviteEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertCollabInvitesIfMissing(invites: List<CollabInviteEntity>)

  @Query("UPDATE collab_invites SET status = :status WHERE id = :inviteId")
  suspend fun updateInviteStatus(inviteId: String, status: String)

  @Query("SELECT * FROM inbox_activity ORDER BY rowid DESC")
  fun observeInbox(): Flow<List<InboxEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertInbox(item: InboxEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertInboxIfMissing(items: List<InboxEntity>)

  @Query("UPDATE inbox_activity SET isUnread = 0")
  suspend fun markAllInboxRead()

  @Query("SELECT * FROM blocked_users ORDER BY blockedAtMillis DESC")
  fun observeBlockedUsers(): Flow<List<BlockedUserEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun blockUser(entity: BlockedUserEntity)

  @Query("DELETE FROM blocked_users WHERE blockedUserId = :userId")
  suspend fun unblockUser(userId: String)

  @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY createdAtMillis DESC")
  fun observeTransactions(userId: String): Flow<List<TransactionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransaction(tx: TransactionEntity)

  @Query("SELECT COUNT(*) FROM users")
  suspend fun countUsers(): Int
}

@Database(
  entities = [
    UserEntity::class,
    PostEntity::class,
    CommentEntity::class,
    CollabInviteEntity::class,
    InboxEntity::class,
    BlockedUserEntity::class,
    TransactionEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class VoraDatabase : RoomDatabase() {
  abstract fun dao(): VoraDao

  companion object {
    @Volatile
    private var instance: VoraDatabase? = null

    fun get(context: Context): VoraDatabase =
      instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          VoraDatabase::class.java,
          "vora_social.db",
        ).build().also { instance = it }
      }
  }
}
