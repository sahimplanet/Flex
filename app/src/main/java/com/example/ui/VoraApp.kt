package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppRoute
import com.example.ui.components.AuthGateDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.MonetizeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.VoraCyan
import com.example.ui.viewmodel.VoraViewModel

private data class NavDestinationItem(
  val route: AppRoute,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val PrimaryDestinations = listOf(
  NavDestinationItem(AppRoute.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
  NavDestinationItem(AppRoute.FOLLOWING, "Following", Icons.Rounded.People, Icons.Outlined.PeopleOutline, "nav_following"),
  NavDestinationItem(AppRoute.FRIENDS, "Friends", Icons.Rounded.Group, Icons.Outlined.Group, "nav_friends"),
  NavDestinationItem(AppRoute.INBOX, "Inbox", Icons.Rounded.Inbox, Icons.Outlined.Inbox, "nav_inbox"),
  NavDestinationItem(AppRoute.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.PersonOutline, "nav_profile"),
)

@Composable
fun VoraApp(viewModel: VoraViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val comments by viewModel.activeComments.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(state.snackbarMessage) {
    val msg = state.snackbarMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.consumeSnackbar()
    }
  }

  val unreadInboxCount = remember(state.inbox, state.collabInvites) {
    state.inbox.count { it.isUnread } + state.collabInvites.count { it.status == "pending" }
  }

  val showMainNav = state.currentRoute in setOf(
    AppRoute.HOME,
    AppRoute.FOLLOWING,
    AppRoute.FRIENDS,
    AppRoute.INBOX,
    AppRoute.PROFILE,
  )
  val isFullScreenDarkFeed = state.currentRoute == AppRoute.HOME || state.currentRoute == AppRoute.FOLLOWING

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (showMainNav && !useRail) {
          val barBg = if (isFullScreenDarkFeed) Color(0xFF0A0A0E) else MaterialTheme.colorScheme.surface
          val barContent = if (isFullScreenDarkFeed) Color.White else MaterialTheme.colorScheme.onSurface
          val barMuted = if (isFullScreenDarkFeed) Color.White.copy(alpha = 0.62f) else MaterialTheme.colorScheme.onSurfaceVariant

          NavigationBar(
            containerColor = barBg,
            contentColor = barContent,
            windowInsets = WindowInsets.navigationBars,
          ) {
            PrimaryDestinations.forEach { dest ->
              val selected = state.currentRoute == dest.route
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.navigateTo(dest.route) },
                icon = {
                  val iconVec = if (selected) dest.selectedIcon else dest.unselectedIcon
                  if (dest.route == AppRoute.INBOX && unreadInboxCount > 0 && state.isSignedIn) {
                    BadgedBox(badge = { Badge(containerColor = VoraCyan) { Text(unreadInboxCount.toString()) } }) {
                      Icon(iconVec, contentDescription = dest.label)
                    }
                  } else {
                    Icon(iconVec, contentDescription = dest.label)
                  }
                },
                label = { Text(dest.label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = if (isFullScreenDarkFeed) Color.Black else MaterialTheme.colorScheme.onSecondaryContainer,
                  selectedTextColor = barContent,
                  indicatorColor = if (isFullScreenDarkFeed) Color.White else MaterialTheme.colorScheme.secondaryContainer,
                  unselectedIconColor = barMuted,
                  unselectedTextColor = barMuted,
                ),
                modifier = Modifier.testTag(dest.testTag),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(bottom = if (showMainNav && !useRail) innerPadding.calculateBottomPadding() else 0.dp),
      ) {
        if (showMainNav && useRail) {
          NavigationRail(
            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            PrimaryDestinations.forEach { dest ->
              val selected = state.currentRoute == dest.route
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.navigateTo(dest.route) },
                icon = {
                  Icon(
                    if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = dest.label,
                  )
                },
                label = { Text(dest.label) },
                modifier = Modifier.testTag("rail_${dest.testTag}"),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          when (state.currentRoute) {
            AppRoute.HOME, AppRoute.FOLLOWING -> {
              FeedScreen(
                posts = state.posts,
                isFollowingFeed = state.currentRoute == AppRoute.FOLLOWING,
                isSignedIn = state.isSignedIn,
                activeCommentsPostId = state.activeCommentsPostId,
                comments = comments,
                searchSheetVisible = state.searchSheetVisible,
                searchQuery = state.searchQuery,
                onToggleFeedTab = { following ->
                  viewModel.navigateTo(if (following) AppRoute.FOLLOWING else AppRoute.HOME)
                },
                onAddPostClick = { viewModel.navigateTo(AppRoute.CREATE_POST) },
                onSearchClick = { viewModel.setSearchVisible(true) },
                onSearchDismiss = { viewModel.setSearchVisible(false) },
                onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                onLike = { viewModel.onLikeClick(it) },
                onComment = { viewModel.onCommentClick(it) },
                onDismissComments = { viewModel.dismissComments() },
                onSendComment = { postId, text -> viewModel.sendComment(postId, text) },
                onBookmark = { viewModel.onBookmarkClick(it) },
                onShare = { viewModel.onShareClick(it) },
                onRepost = { viewModel.onRepostClick(it) },
                onFollow = { viewModel.onFollowClick(it) },
                onAuthorClick = { viewModel.openCreatorProfile(it) },
                onOpenAuth = { viewModel.openAuthScreenDirectly() },
              )
            }

            AppRoute.FRIENDS -> {
              FriendsScreen(
                creators = state.creators,
                posts = state.posts,
                onFollowClick = { viewModel.onFollowClick(it) },
                onCreatorClick = { viewModel.openCreatorProfile(it) },
                onLikeClick = { viewModel.onLikeClick(it) },
              )
            }

            AppRoute.INBOX -> {
              InboxScreen(
                invites = state.collabInvites,
                activity = state.inbox,
                onRespondInvite = { id, accept -> viewModel.respondToInvite(id, accept) },
                onMarkAllRead = { viewModel.markAllInboxRead() },
              )
            }

            AppRoute.PROFILE -> {
              val targetProfile = remember(state.viewingCreatorId, state.creators, state.currentUser) {
                if (state.viewingCreatorId != null) {
                  state.creators.firstOrNull { it.id == state.viewingCreatorId } ?: state.currentUser
                } else {
                  state.currentUser
                }
              }
              if (targetProfile != null) {
                val isOwn = state.currentUser?.id == targetProfile.id
                ProfileScreen(
                  profile = targetProfile,
                  isOwnProfile = isOwn,
                  posts = state.posts,
                  themeMode = state.themeMode,
                  onBack = { viewModel.navigateBack() },
                  onOpenMonetize = { viewModel.navigateTo(AppRoute.MONETIZE) },
                  onOpenSettings = { viewModel.navigateTo(AppRoute.SETTINGS) },
                  onOpenCreatePost = { viewModel.navigateTo(AppRoute.CREATE_POST) },
                  onChangeTheme = { viewModel.setThemeMode(it) },
                  onFollowClick = { viewModel.onFollowClick(targetProfile.id) },
                  onBlockCreator = { viewModel.blockCreator(targetProfile) },
                  onSignOut = { viewModel.signOut() },
                  onSaveProfile = { name, bio, details, website, location, status ->
                    viewModel.updateMyProfile(name, bio, details, website, location, status)
                  },
                )
              }
            }

            AppRoute.CREATE_POST -> {
              state.currentUser?.let { me ->
                CreatePostScreen(
                  currentUser = me,
                  creators = state.creators,
                  onBack = { viewModel.navigateBack() },
                  onPublish = { desc, audio, uri, privacy, tags, cat ->
                    viewModel.createPost(desc, audio, uri, privacy, tags, cat)
                  },
                )
              }
            }

            AppRoute.MONETIZE -> {
              state.currentUser?.let { me ->
                MonetizeScreen(
                  user = me,
                  transactions = state.transactions,
                  onBack = { viewModel.navigateBack() },
                  onWalletAction = { type, amount -> viewModel.executeWalletAction(type, amount) },
                )
              }
            }

            AppRoute.SETTINGS -> {
              SettingsScreen(
                themeMode = state.themeMode,
                blockedUsers = state.blockedUsers,
                isSupabaseConfigured = state.isSupabaseConfigured,
                isSignedIn = state.isSignedIn,
                onBack = { viewModel.navigateBack() },
                onThemeModeChange = { viewModel.setThemeMode(it) },
                onUnblock = { viewModel.unblockCreator(it) },
                onSignOut = { viewModel.signOut() },
              )
            }

            AppRoute.AUTH -> {
              AuthScreen(
                isSupabaseConfigured = state.isSupabaseConfigured,
                isLoading = state.authLoading,
                errorMessage = state.authError,
                onBack = { viewModel.navigateBack() },
                onSubmitEmail = { email, password, isSignUp, displayName, username ->
                  viewModel.submitEmailAuth(email, password, isSignUp, displayName, username)
                },
                onGoogleIdToken = { viewModel.submitGoogleIdToken(it) },
                onGoogleError = { viewModel.reportAuthError(it) },
              )
            }
          }
        }
      }
    }
  }

  // Strict pop-up menu prompting sign-up/log-in when guest attempts restricted actions/tabs
  if (state.authGateVisible) {
    AuthGateDialog(
      reason = state.authGateReason,
      onContinueToSignUp = { viewModel.proceedFromAuthGateToAuthScreen() },
      onDismiss = { viewModel.dismissAuthGate() },
    )
  }
}
