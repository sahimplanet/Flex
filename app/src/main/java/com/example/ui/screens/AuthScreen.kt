package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.components.VersionFooter
import com.example.ui.theme.VoraCyan
import com.google.firebase.auth.FirebaseUser

/**
 * Firebase Auth screen using Google Sign-In via Jetpack Credential Manager exclusively.
 * Phone number sign-in button remains visible and disabled per user request.
 */
@Composable
fun AuthScreen(
  isLoading: Boolean,
  errorMessage: String?,
  onBack: () -> Unit,
  onStartLoading: () -> Unit,
  onAuthSuccess: (FirebaseUser) -> Unit,
  onAuthCancelled: () -> Unit,
  onAuthError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = CredentialManager.create(context)

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.testTag("auth_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Back to timeline",
        )
      }
      Spacer(modifier = Modifier.weight(1f))
      Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CloudDone,
            contentDescription = null,
            tint = VoraCyan,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "Firebase Connected",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(44.dp))

    Text(
      text = "Join Flex",
      style = MaterialTheme.typography.displayLarge,
      color = MaterialTheme.colorScheme.onBackground,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(10.dp))
    Text(
      text = "Share posts on the X-style timeline, invite collaborators, control your privacy, and manage creator earnings—synced with Firebase.",
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(36.dp))

    // Primary Continue with Google button (GetSignInWithGoogleOption via CredentialManager)
    Button(
      onClick = {
        onStartLoading()
        onGoogleSignInClicked(
          context = context,
          credentialManager = credentialManager,
          scope = scope,
          onAuthSuccess = onAuthSuccess,
          onAuthError = onAuthError,
          onAuthCancelled = onAuthCancelled,
        )
      },
      enabled = !isLoading,
      shape = RoundedCornerShape(50),
      colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .height(54.dp)
        .testTag("continue_with_google_button"),
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.AccountCircle,
          contentDescription = null,
          modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.size(10.dp))
        Text(
          text = "Continue with Google",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Phone number button — explicitly DISABLED per user request
    OutlinedButton(
      onClick = {},
      enabled = false,
      shape = RoundedCornerShape(50),
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .alpha(0.55f)
        .testTag("continue_with_phone_disabled_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Phone,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.size(10.dp))
      Text(
        text = "Continue with phone number (Disabled)",
        style = MaterialTheme.typography.labelLarge,
      )
    }

    if (!errorMessage.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(16.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f))
          .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
          .padding(12.dp),
      ) {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.tertiary,
        )
      }
    }

    Spacer(modifier = Modifier.height(28.dp))

    Text(
      text = "You can continue browsing public posts without signing in.",
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(40.dp))
    VersionFooter()
  }
}
