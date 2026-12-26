package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.example.ui.components.VersionFooter
import com.example.ui.theme.VoraCyan
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
  isSupabaseConfigured: Boolean,
  isLoading: Boolean,
  errorMessage: String?,
  onBack: () -> Unit,
  onSubmitEmail: (email: String, password: String, isSignUp: Boolean, displayName: String, username: String) -> Unit,
  onGoogleIdToken: (String) -> Unit,
  onGoogleError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var isSignUp by remember { mutableStateOf(true) }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var displayName by remember { mutableStateOf("") }
  var username by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }

  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars)
      .imePadding()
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
          contentDescription = "Back to feed",
        )
      }
      Spacer(modifier = Modifier.weight(1f))
      Surface(
        shape = RoundedCornerShape(50),
        color = if (isSupabaseConfigured) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = if (isSupabaseConfigured) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
            contentDescription = null,
            tint = if (isSupabaseConfigured) VoraCyan else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = if (isSupabaseConfigured) "Supabase Live" else "Local Mode",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Text(
      text = if (isSignUp) "Sign up for Vora" else "Log in to Vora",
      style = MaterialTheme.typography.headlineLarge,
      color = MaterialTheme.colorScheme.onBackground,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "Post visuals, collaborate with creators, and control who sees every update.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )

    Spacer(modifier = Modifier.height(24.dp))

    // Continue with Google button
    OutlinedButton(
      onClick = {
        if (!isSupabaseConfigured) {
          onGoogleError("Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets to enable Google Sign-In.")
          return@OutlinedButton
        }
        scope.launch {
          runCatching {
            val manager = CredentialManager.create(context)
            val option = GetGoogleIdOption.Builder()
              .setFilterByAuthorizedAccounts(false)
              .setServerClientId(context.packageName)
              .build()
            val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val response = manager.getCredential(context = context, request = req)
            val cred = GoogleIdTokenCredential.createFrom(response.credential.data)
            onGoogleIdToken(cred.idToken)
          }.onFailure { err ->
            onGoogleError(err.message ?: "Google Sign-In requires a configured Web Client ID in Supabase.")
          }
        }
      },
      shape = RoundedCornerShape(50),
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("continue_with_google_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.AccountCircle,
        contentDescription = null,
        tint = VoraCyan,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.size(10.dp))
      Text(
        text = "Continue with Google",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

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

    Spacer(modifier = Modifier.height(20.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
      Text(
        text = "or use email",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
    }

    Spacer(modifier = Modifier.height(18.dp))

    if (isSignUp) {
      OutlinedTextField(
        value = displayName,
        onValueChange = { displayName = it },
        label = { Text("Display name") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("auth_display_name_input"),
      )
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = username,
        onValueChange = { username = it },
        label = { Text("Username") },
        prefix = { Text("@") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("auth_username_input"),
      )
      Spacer(modifier = Modifier.height(10.dp))
    }

    OutlinedTextField(
      value = email,
      onValueChange = { email = it },
      label = { Text("Email address") },
      leadingIcon = { Icon(Icons.Rounded.Email, null) },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      singleLine = true,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("auth_email_input"),
    )
    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
      value = password,
      onValueChange = { password = it },
      label = { Text("Password") },
      leadingIcon = { Icon(Icons.Rounded.Lock, null) },
      trailingIcon = {
        IconButton(onClick = { passwordVisible = !passwordVisible }) {
          Icon(
            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = if (passwordVisible) "Hide password" else "Show password",
          )
        }
      },
      visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
      singleLine = true,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("auth_password_input"),
    )

    if (!errorMessage.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(10.dp))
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

    Spacer(modifier = Modifier.height(18.dp))

    // Primary Next / Continue action button
    Button(
      onClick = { onSubmitEmail(email, password, isSignUp, displayName, username) },
      enabled = !isLoading,
      shape = RoundedCornerShape(50),
      colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("auth_next_button"),
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.dp,
          color = MaterialTheme.colorScheme.onPrimary,
        )
      } else {
        Text(
          text = if (isSignUp) "Next · Create account" else "Next · Log in",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier
        .clip(RoundedCornerShape(50))
        .clickable { isSignUp = !isSignUp }
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .testTag("auth_toggle_mode_button"),
    ) {
      Text(
        text = if (isSignUp) "Already have an account? " else "Don't have an account? ",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = if (isSignUp) "Log in" else "Sign up",
        style = MaterialTheme.typography.labelLarge,
        color = VoraCyan,
      )
    }

    Spacer(modifier = Modifier.height(16.dp))
    if (!isSupabaseConfigured) {
      Text(
        text = "Supabase keys aren't set yet, so email accounts run in secure local mode until you add SUPABASE_URL & SUPABASE_ANON_KEY in AI Studio Secrets.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
    Spacer(modifier = Modifier.height(16.dp))
    VersionFooter()
  }
}
