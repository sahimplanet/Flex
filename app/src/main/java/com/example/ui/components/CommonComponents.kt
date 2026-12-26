package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppVersion
import com.example.ui.theme.VoraCyan

@Composable
fun VersionFooter(
  modifier: Modifier = Modifier,
  lightOnDark: Boolean = false,
) {
  val color = if (lightOnDark) {
    Color.White.copy(alpha = 0.65f)
  } else {
    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
  }
  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = AppVersion.CURRENT,
      style = MaterialTheme.typography.labelSmall,
      color = color,
      modifier = Modifier.testTag("version_footer"),
    )
  }
}

@Composable
fun CreatorAvatar(
  displayName: String,
  size: Dp = 44.dp,
  ringColor: Color = Color.White.copy(alpha = 0.75f),
  backgroundColor: Color? = null,
) {
  val bg = backgroundColor ?: MaterialTheme.colorScheme.surfaceVariant
  val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "V"
  Box(
    modifier = Modifier
      .size(size)
      .clip(CircleShape)
      .background(
        Brush.linearGradient(
          listOf(bg, VoraCyan.copy(alpha = 0.25f))
        )
      )
      .border(1.5.dp, ringColor, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    if (displayName.isBlank()) {
      Icon(
        imageVector = Icons.Rounded.Person,
        contentDescription = "User avatar",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(size * 0.55f),
      )
    } else {
      Text(
        text = initial,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun VerifiedBadge(
  modifier: Modifier = Modifier,
  tint: Color = VoraCyan,
  size: Dp = 18.dp,
) {
  Icon(
    imageVector = Icons.Rounded.Verified,
    contentDescription = "Verified account",
    tint = tint,
    modifier = modifier.size(size),
  )
}

@Composable
fun PostMediaImage(
  mediaResName: String?,
  mediaUri: String?,
  contentDescription: String,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
) {
  val resId = resolveDrawable(mediaResName)
  val model: Any = when {
    !mediaUri.isNullOrBlank() -> Uri.parse(mediaUri)
    resId != null -> resId
    else -> R.drawable.img_post_neon_city_1798277673962
  }
  val previewPainter = if (LocalInspectionMode.current && resId != null) {
    painterResource(resId)
  } else {
    null
  }
  AsyncImage(
    model = model,
    contentDescription = contentDescription,
    placeholder = previewPainter,
    error = previewPainter,
    contentScale = contentScale,
    modifier = modifier,
  )
}

fun resolveDrawable(name: String?): Int? = when (name) {
  "img_post_neon_city" -> R.drawable.img_post_neon_city_1798277673962
  "img_post_studio_music" -> R.drawable.img_post_studio_music_1798277674221
  "img_post_coastal_drive" -> R.drawable.img_post_coastal_drive_1798277673099
  "img_profile_banner", "res:img_profile_banner" -> R.drawable.img_profile_banner_1798277674384
  else -> null
}

@Composable
fun AuthGateDialog(
  reason: String,
  onContinueToSignUp: () -> Unit,
  onDismiss: () -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Card(
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp))
        .testTag("auth_gate_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier.size(56.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = "Sign in required",
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(28.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "Join Vora to continue",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = reason.ifBlank { "Create an account or log in to interact with posts and creators." },
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
          onClick = onContinueToSignUp,
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("auth_gate_open_signup_button"),
        ) {
          Text("Log in / Sign up", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
          onClick = onDismiss,
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("auth_gate_cancel_button"),
        ) {
          Text("Keep browsing", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "You can always view public posts without signing in.",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

fun formatCompactCount(count: Int): String {
  return when {
    count >= 1_000_000 -> "%.1fM".format(count / 1_000_000.0)
    count >= 10_000 -> "%.1fK".format(count / 1_000.0)
    count >= 1_000 -> "%.1fK".format(count / 1_000.0)
    else -> count.toString()
  }
}
