package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BlockedUserEntity
import com.example.data.model.AppRoute
import com.example.data.model.AudiencePrivacy
import com.example.data.model.CollabInvite
import com.example.data.model.CommentItem
import com.example.data.model.InboxActivity
import com.example.data.model.PostItem
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.remote.CaptionDraftResult
import com.example.data.remote.GeminiAssistant
import com.example.data.repository.VoraRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GeminiDraftUiState {
  data object Idle : GeminiDraftUiState
  data object Loading : GeminiDraftUiState
  data class Success(val result: CaptionDraftResult) : GeminiDraftUiState
  data class Error(val message: String) : GeminiDraftUiState
}

sealed interface GeminiInsightUiState {
  data object Idle : GeminiInsightUiState
  data class Loading(val postId: String) : GeminiInsightUiState
  data class Streaming(val postId: String, val text: String) : GeminiInsightUiState
  data class Success(val postId: String, val text: String) : GeminiInsightUiState
  data class Error(val postId: String, val message: String) : GeminiInsightUiState
}

data class VoraUiState(
  val currentRoute: AppRoute = AppRoute.HOME,
  val previousRoute: AppRoute = AppRoute.HOME,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val currentUser: UserProfile? = null,
  val posts: List<PostItem> = emptyList(),
  val creators: List<UserProfile> = emptyList(),
  val collabInvites: List<CollabInvite> = emptyList(),
  val inbox: List<InboxActivity> = emptyList(),
  val blockedUsers: List<BlockedUserEntity> = emptyList(),
  val transactions: List<WalletTransaction> = emptyList(),
  val authGateVisible: Boolean = false,
  val authGateReason: String = "",
  val pendingRouteAfterAuth: AppRoute? = null,
  val authLoading: Boolean = false,
  val authError: String? = null,
  val activeCommentsPostId: String? = null,
  val searchQuery: String = "",
  val searchSheetVisible: Boolean = false,
  val viewingCreatorId: String? = null,
  val snackbarMessage: String? = null,
) {
  val isSignedIn: Boolean get() = currentUser != null
}

@OptIn(ExperimentalCoroutinesApi::class)
class VoraViewModel(private val repo: VoraRepository) : ViewModel() {
  private val _route = MutableStateFlow(AppRoute.HOME)
  private val _previousRoute = MutableStateFlow(AppRoute.HOME)
  private val _authGate = MutableStateFlow<Pair<Boolean, String>>(false to "")
  private val _pendingRouteAfterAuth = MutableStateFlow<AppRoute?>(null)
  private val _authLoading = MutableStateFlow(false)
  private val _authError = MutableStateFlow<String?>(null)
  private val _activeCommentsPostId = MutableStateFlow<String?>(null)
  private val _searchQuery = MutableStateFlow("")
  private val _searchSheetVisible = MutableStateFlow(false)
  private val _viewingCreatorId = MutableStateFlow<String?>(null)
  private val _snackbar = MutableStateFlow<String?>(null)
  private val _geminiDraftState = MutableStateFlow<GeminiDraftUiState>(GeminiDraftUiState.Idle)
  val geminiDraftState: StateFlow<GeminiDraftUiState> = _geminiDraftState.asStateFlow()
  private val _geminiInsightState = MutableStateFlow<GeminiInsightUiState>(GeminiInsightUiState.Idle)
  val geminiInsightState: StateFlow<GeminiInsightUiState> = _geminiInsightState.asStateFlow()
  private var lastSyncedUid: String? = null

  val activeComments: StateFlow<List<CommentItem>> = _activeCommentsPostId
    .flatMapLatest { postId ->
      if (postId == null) flowOf(emptyList()) else repo.observeComments(postId)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private val baseDataFlow = combine(
    repo.themeMode,
    repo.currentUser,
    repo.posts,
    repo.creators,
    repo.collabInvites,
  ) { theme, user, posts, creators, invites ->
    BaseBundle(theme, user, posts, creators, invites)
  }

  private val secondaryDataFlow = combine(
    repo.inbox,
    repo.blockedUsers,
    repo.transactions,
    _route,
    _previousRoute,
  ) { inbox, blocked, txs, route, prev ->
    SecondaryBundle(inbox, blocked, txs, route, prev)
  }

  private val uiModalFlow = combine(
    _authGate,
    _authLoading,
    _authError,
    _activeCommentsPostId,
    _snackbar,
  ) { gate, loading, error, commentPostId, snackbar ->
    ModalBundle(gate, loading, error, commentPostId, snackbar)
  }

  val uiState: StateFlow<VoraUiState> = combine(
    baseDataFlow,
    secondaryDataFlow,
    uiModalFlow,
    _searchQuery,
    _searchSheetVisible,
  ) { base, sec, modal, query, showSearch ->
    VoraUiState(
      currentRoute = sec.route,
      previousRoute = sec.prevRoute,
      themeMode = base.theme,
      currentUser = base.user,
      posts = base.posts,
      creators = base.creators,
      collabInvites = base.invites,
      inbox = sec.inbox,
      blockedUsers = sec.blocked,
      transactions = sec.txs,
      authGateVisible = modal.gate.first,
      authGateReason = modal.gate.second,
      pendingRouteAfterAuth = _pendingRouteAfterAuth.value,
      authLoading = modal.loading,
      authError = modal.error,
      activeCommentsPostId = modal.commentPostId,
      searchQuery = query,
      searchSheetVisible = showSearch,
      viewingCreatorId = _viewingCreatorId.value,
      snackbarMessage = modal.snackbar,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VoraUiState())

  init {
    viewModelScope.launch { repo.ensureSeeded() }
    repo.observePublicPostsRemote().launchIn(viewModelScope)
  }

  fun onFirebaseSignedIn(user: FirebaseUser) {
    if (lastSyncedUid == user.uid && uiState.value.currentUser?.id == user.uid) {
      val dest = _pendingRouteAfterAuth.value
      if (dest != null && _route.value == AppRoute.AUTH) {
        _pendingRouteAfterAuth.value = null
        _route.value = dest
      }
      return
    }
    lastSyncedUid = user.uid
    viewModelScope.launch {
      _authLoading.value = true
      _authError.value = null
      val res = repo.syncAuthenticatedUser(user)
      _authLoading.value = false
      res.onSuccess { profile ->
        val dest = _pendingRouteAfterAuth.value ?: AppRoute.HOME
        _pendingRouteAfterAuth.value = null
        if (_route.value == AppRoute.AUTH) _route.value = dest
        _snackbar.value = "Signed in as ${profile.displayName}"
      }.onFailure { err ->
        lastSyncedUid = null
        Log.e("VoraViewModel", "Profile sync failed", err)
        _authError.value = sanitizeUserMessage(err.message, "Couldn't sync your profile. Please try again.")
      }
    }
  }

  fun onSignedOut() {
    lastSyncedUid = null
    viewModelScope.launch {
      repo.clearLocalSession()
      _viewingCreatorId.value = null
      if (_route.value in setOf(AppRoute.FRIENDS, AppRoute.INBOX, AppRoute.PROFILE, AppRoute.CREATE_POST, AppRoute.MONETIZE)) {
        _route.value = AppRoute.HOME
      }
      _snackbar.value = "Signed out"
    }
  }

  fun generateCaptionDraft(context: Context, topicHint: String, imageUri: String?) {
    if (_geminiDraftState.value is GeminiDraftUiState.Loading) return
    val appCtx = context.applicationContext
    viewModelScope.launch {
      _geminiDraftState.value = GeminiDraftUiState.Loading
      try {
        val result = GeminiAssistant.draftPostCaption(appCtx, topicHint, imageUri)
        _geminiDraftState.value = GeminiDraftUiState.Success(result)
      } catch (e: TimeoutCancellationException) {
        Log.e("VoraViewModel", "Gemini draft timed out", e)
        _geminiDraftState.value = GeminiDraftUiState.Error("Generation timed out. Please try again.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("VoraViewModel", "Gemini draft failed", e)
        _geminiDraftState.value = GeminiDraftUiState.Error(
          sanitizeUserMessage(e.localizedMessage, "Couldn't generate caption draft. Please try again."),
        )
      }
    }
  }

  fun clearGeminiDraft() {
    _geminiDraftState.value = GeminiDraftUiState.Idle
  }

  fun generatePostInsight(post: PostItem) {
    viewModelScope.launch {
      _geminiInsightState.value = GeminiInsightUiState.Loading(post.id)
      try {
        val text = GeminiAssistant.streamPostInsight(
          authorUsername = post.authorUsername,
          postDescription = post.description,
          collabTags = post.collabTags,
          onDelta = { partial ->
            _geminiInsightState.value = GeminiInsightUiState.Streaming(post.id, partial)
          },
        )
        if (text.isNotBlank()) {
          _geminiInsightState.value = GeminiInsightUiState.Success(post.id, text)
        } else {
          _geminiInsightState.value = GeminiInsightUiState.Error(post.id, "Gemini returned an empty response.")
        }
      } catch (e: TimeoutCancellationException) {
        Log.e("VoraViewModel", "Gemini insight timed out", e)
        _geminiInsightState.value = GeminiInsightUiState.Error(post.id, "Insight timed out. Please try again.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e("VoraViewModel", "Gemini insight failed", e)
        _geminiInsightState.value = GeminiInsightUiState.Error(
          post.id,
          sanitizeUserMessage(e.localizedMessage, "Couldn't generate AI insight. Please try again."),
        )
      }
    }
  }

  fun clearGeminiInsight() {
    _geminiInsightState.value = GeminiInsightUiState.Idle
  }

  fun setAuthLoading(loading: Boolean) {
    _authLoading.value = loading
  }

  fun reportAuthError(message: String) {
    _authLoading.value = false
    _authError.value = sanitizeUserMessage(message, "Sign in failed. Please try again.")
  }

  private fun sanitizeUserMessage(raw: String?, fallback: String): String {
    val msg = raw?.trim().orEmpty()
    if (msg.isEmpty()) return fallback
    val lower = msg.lowercase()
    return if ("firebase" in lower || "firestore" in lower || "app check" in lower || "google-services" in lower) {
      fallback
    } else {
      msg
    }
  }

  fun navigateTo(route: AppRoute) {
    val requiresAuth = route in setOf(
      AppRoute.FRIENDS,
      AppRoute.INBOX,
      AppRoute.PROFILE,
      AppRoute.CREATE_POST,
      AppRoute.MONETIZE,
    )
    if (requiresAuth && uiState.value.currentUser == null) {
      val reason = when (route) {
        AppRoute.FRIENDS -> "Sign in with Google to view your Friends feed and mutual connections."
        AppRoute.INBOX -> "Sign in with Google to read messages and collaboration invites."
        AppRoute.PROFILE -> "Sign in with Google to open your Profile and creator tools."
        AppRoute.CREATE_POST -> "Sign in with Google to publish posts and invite collaborators."
        AppRoute.MONETIZE -> "Sign in with Google to access creator monetization and balance."
        else -> "Sign in with Google to continue."
      }
      _pendingRouteAfterAuth.value = route
      _authGate.value = true to reason
      return
    }
    if (route != AppRoute.PROFILE) _viewingCreatorId.value = null
    _previousRoute.value = _route.value
    _route.value = route
  }

  fun openCreatorProfile(creatorId: String) {
    if (uiState.value.currentUser == null) {
      _authGate.value = true to "Sign in with Google to view full creator profiles."
      return
    }
    _viewingCreatorId.value = creatorId
    _previousRoute.value = _route.value
    _route.value = AppRoute.PROFILE
  }

  fun navigateBack() {
    val current = _route.value
    _route.value = when (current) {
      AppRoute.CREATE_POST, AppRoute.SETTINGS, AppRoute.MONETIZE, AppRoute.AUTH -> {
        val target = _previousRoute.value
        if (target == current || target == AppRoute.AUTH) AppRoute.HOME else target
      }
      AppRoute.PROFILE -> {
        if (_viewingCreatorId.value != null) {
          _viewingCreatorId.value = null
          _previousRoute.value.takeIf { it != AppRoute.PROFILE } ?: AppRoute.HOME
        } else AppRoute.HOME
      }
      else -> AppRoute.HOME
    }
  }

  fun dismissAuthGate() {
    _authGate.value = false to ""
    _pendingRouteAfterAuth.value = null
  }

  fun proceedFromAuthGateToAuthScreen() {
    _authGate.value = false to ""
    _authError.value = null
    _previousRoute.value = _route.value
    _route.value = AppRoute.AUTH
  }

  fun openAuthScreenDirectly() {
    _authError.value = null
    _previousRoute.value = _route.value
    _route.value = AppRoute.AUTH
  }

  fun requireAuthAction(reason: String, onAuthenticated: () -> Unit) {
    if (uiState.value.currentUser == null) _authGate.value = true to reason
    else onAuthenticated()
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repo.setThemeMode(mode) }
  }

  fun onLikeClick(postId: String) = requireAuthAction("Sign in with Google to like posts.") {
    viewModelScope.launch { repo.toggleLike(postId) }
  }

  fun onBookmarkClick(postId: String) = requireAuthAction("Sign in with Google to save posts.") {
    viewModelScope.launch { repo.toggleBookmark(postId) }
  }

  fun onRepostClick(postId: String) = requireAuthAction("Sign in with Google to repost.") {
    viewModelScope.launch {
      repo.toggleRepost(postId)
      _snackbar.value = "Repost updated"
    }
  }

  fun onShareClick(postId: String) {
    viewModelScope.launch {
      repo.incrementShare(postId)
      _snackbar.value = "Post link ready to share"
    }
  }

  fun onCommentClick(postId: String) = requireAuthAction("Sign in with Google to reply to posts.") {
    _activeCommentsPostId.value = postId
  }

  fun dismissComments() {
    _activeCommentsPostId.value = null
  }

  fun sendComment(postId: String, text: String) {
    val user = uiState.value.currentUser ?: return
    viewModelScope.launch { repo.addComment(postId, user, text) }
  }

  fun onFollowClick(targetUserId: String) = requireAuthAction("Sign in with Google to follow creators.") {
    viewModelScope.launch { repo.toggleFollow(targetUserId) }
  }

  fun createPost(
    description: String,
    audioLabel: String,
    mediaUri: String?,
    privacy: AudiencePrivacy,
    collabUsernames: List<String>,
    category: String,
  ) {
    val author = uiState.value.currentUser ?: return
    viewModelScope.launch {
      val result = repo.createPost(author, description, audioLabel, mediaUri, privacy, collabUsernames, category)
      _route.value = AppRoute.HOME
      _snackbar.value = if (result.isSuccess) {
        val collabMsg = if (collabUsernames.isNotEmpty()) " · Collab invite sent" else ""
        "Post published (${privacy.label})$collabMsg"
      } else {
        "Saved locally · sync pending"
      }
    }
  }

  fun respondToInvite(inviteId: String, accept: Boolean) {
    viewModelScope.launch {
      repo.respondToInvite(inviteId, accept)
      _snackbar.value = if (accept) "Collaboration invite accepted" else "Collaboration invite declined"
    }
  }

  fun markAllInboxRead() {
    viewModelScope.launch { repo.markAllInboxRead() }
  }

  fun blockCreator(creator: UserProfile) {
    viewModelScope.launch {
      repo.blockUser(creator)
      _snackbar.value = "Blocked @${creator.username} from your feeds"
      if (_viewingCreatorId.value == creator.id) {
        _viewingCreatorId.value = null
        _route.value = AppRoute.HOME
      }
    }
  }

  fun unblockCreator(userId: String) {
    viewModelScope.launch {
      repo.unblockUser(userId)
      _snackbar.value = "User unblocked"
    }
  }

  fun updateMyProfile(
    displayName: String,
    bioDescription: String,
    bioDetails: String,
    website: String,
    location: String,
    statusText: String,
  ) {
    val me = uiState.value.currentUser ?: return
    viewModelScope.launch {
      repo.updateProfile(me.id, displayName, bioDescription, bioDetails, website, location, statusText)
      _snackbar.value = "Profile saved"
    }
  }

  fun executeWalletAction(type: String, amount: Double) {
    val me = uiState.value.currentUser ?: return
    viewModelScope.launch {
      val ok = repo.recordWalletAction(me.id, type, amount)
      _snackbar.value = if (ok) {
        when (type) {
          "add_funds" -> "Added ${"%.3f".format(amount)} to balance"
          "redeem" -> "Redeemed ${"%.3f".format(amount)}"
          else -> "Withdrawal requested for ${"%.3f".format(amount)}"
        }
      } else {
        "Enter a valid amount within your available balance."
      }
    }
  }

  fun setSearchVisible(visible: Boolean) {
    _searchSheetVisible.value = visible
    if (!visible) _searchQuery.value = ""
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun consumeSnackbar() {
    _snackbar.value = null
  }

  private data class BaseBundle(
    val theme: ThemeMode,
    val user: UserProfile?,
    val posts: List<PostItem>,
    val creators: List<UserProfile>,
    val invites: List<CollabInvite>,
  )

  private data class SecondaryBundle(
    val inbox: List<InboxActivity>,
    val blocked: List<BlockedUserEntity>,
    val txs: List<WalletTransaction>,
    val route: AppRoute,
    val prevRoute: AppRoute,
  )

  private data class ModalBundle(
    val gate: Pair<Boolean, String>,
    val loading: Boolean,
    val error: String?,
    val commentPostId: String?,
    val snackbar: String?,
  )

  class Factory(private val repo: VoraRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = VoraViewModel(repo) as T
  }
}
