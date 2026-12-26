package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BlockedUserEntity
import com.example.data.model.AppRoute
import com.example.data.model.AudiencePrivacy
import com.example.data.model.AuthResult
import com.example.data.model.CollabInvite
import com.example.data.model.CommentItem
import com.example.data.model.InboxActivity
import com.example.data.model.PostItem
import com.example.data.model.ThemeMode
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.repository.VoraRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class VoraUiState(
  val currentRoute: AppRoute = AppRoute.HOME,
  val previousRoute: AppRoute = AppRoute.HOME,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val currentUser: UserProfile? = null,
  val isSupabaseConfigured: Boolean = false,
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
      isSupabaseConfigured = repo.isSupabaseConfigured,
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
  }.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    VoraUiState(isSupabaseConfigured = repo.isSupabaseConfigured),
  )

  init {
    viewModelScope.launch { repo.ensureSeeded() }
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
        AppRoute.FRIENDS -> "Log in or sign up to view your Friends feed and mutual connections."
        AppRoute.INBOX -> "Log in or sign up to read messages and collaboration invites."
        AppRoute.PROFILE -> "Log in or sign up to open your Profile and creator tools."
        AppRoute.CREATE_POST -> "Log in or sign up to upload posts and invite collaborators."
        AppRoute.MONETIZE -> "Log in or sign up to access creator monetization and balance."
        else -> "Log in or sign up to continue."
      }
      _pendingRouteAfterAuth.value = route
      _authGate.value = true to reason
      return
    }
    if (route != AppRoute.PROFILE) {
      _viewingCreatorId.value = null
    }
    _previousRoute.value = _route.value
    _route.value = route
  }

  fun openCreatorProfile(creatorId: String) {
    if (uiState.value.currentUser == null) {
      _authGate.value = true to "Log in or sign up to view full creator profiles."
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
        } else {
          AppRoute.HOME
        }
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
    if (uiState.value.currentUser == null) {
      _authGate.value = true to reason
    } else {
      onAuthenticated()
    }
  }

  fun submitEmailAuth(
    email: String,
    password: String,
    isSignUp: Boolean,
    displayName: String,
    username: String,
  ) {
    viewModelScope.launch {
      _authLoading.value = true
      _authError.value = null
      when (val res = repo.signInOrSignUpWithEmail(email, password, isSignUp, displayName, username)) {
        is AuthResult.Success -> {
          _authLoading.value = false
          val dest = _pendingRouteAfterAuth.value ?: AppRoute.HOME
          _pendingRouteAfterAuth.value = null
          _route.value = dest
          _snackbar.value = res.message ?: "Welcome, ${res.user.displayName}!"
        }
        is AuthResult.Error -> {
          _authLoading.value = false
          _authError.value = res.message
        }
      }
    }
  }

  fun submitGoogleIdToken(idToken: String) {
    viewModelScope.launch {
      _authLoading.value = true
      _authError.value = null
      when (val res = repo.signInWithGoogleToken(idToken)) {
        is AuthResult.Success -> {
          _authLoading.value = false
          val dest = _pendingRouteAfterAuth.value ?: AppRoute.HOME
          _pendingRouteAfterAuth.value = null
          _route.value = dest
          _snackbar.value = res.message ?: "Signed in with Google"
        }
        is AuthResult.Error -> {
          _authLoading.value = false
          _authError.value = res.message
        }
      }
    }
  }

  fun reportAuthError(message: String) {
    _authError.value = message
  }

  fun signOut() {
    viewModelScope.launch {
      repo.signOut()
      _viewingCreatorId.value = null
      _route.value = AppRoute.HOME
      _snackbar.value = "Signed out"
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repo.setThemeMode(mode) }
  }

  fun onLikeClick(postId: String) = requireAuthAction("Sign up or log in to like posts.") {
    viewModelScope.launch { repo.toggleLike(postId) }
  }

  fun onBookmarkClick(postId: String) = requireAuthAction("Sign up or log in to save posts.") {
    viewModelScope.launch { repo.toggleBookmark(postId) }
  }

  fun onRepostClick(postId: String) = requireAuthAction("Sign up or log in to repost content.") {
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

  fun onCommentClick(postId: String) = requireAuthAction("Sign up or log in to comment on posts.") {
    _activeCommentsPostId.value = postId
  }

  fun dismissComments() {
    _activeCommentsPostId.value = null
  }

  fun sendComment(postId: String, text: String) {
    val user = uiState.value.currentUser ?: return
    viewModelScope.launch { repo.addComment(postId, user, text) }
  }

  fun onFollowClick(targetUserId: String) = requireAuthAction("Sign up or log in to follow creators.") {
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
      repo.createPost(author, description, audioLabel, mediaUri, privacy, collabUsernames, category)
      _route.value = AppRoute.HOME
      val collabMsg = if (collabUsernames.isNotEmpty()) " • Collab invite sent" else ""
      _snackbar.value = "Post published (${privacy.label})$collabMsg"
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
