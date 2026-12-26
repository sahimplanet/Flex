package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.MonetizeTab
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.components.VersionFooter
import com.example.ui.theme.VoraEmerald
import com.example.ui.theme.VoraRose
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Monetization screen faithfully matching user's Image 2 layout:
 * - Centered segmented tabs: Earned | Overview (solid pill!) | Sales
 * - Clean rounded bordered Balance card with refresh icon & 3-decimal tabular figure (0.000)
 * - 3 square rounded action buttons: Add Funds, Redeem, Withdraw
 * - Centered "Transaction" heading + live transaction list
 */
@Composable
fun MonetizeScreen(
  user: UserProfile,
  transactions: List<WalletTransaction>,
  onBack: () -> Unit,
  onWalletAction: (type: String, amount: Double) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  var selectedTab by remember { mutableStateOf(MonetizeTab.OVERVIEW) }
  var dialogType by remember { mutableStateOf<String?>(null) }
  var amountText by remember { mutableStateOf("") }
  var refreshTurns by remember { mutableStateOf(0f) }
  val refreshAngle by animateFloatAsState(
    targetValue = refreshTurns,
    animationSpec = tween(durationMillis = 450),
    label = "refreshSpin",
  )

  val displayedAmount = when (selectedTab) {
    MonetizeTab.EARNED -> user.earnedTotal
    MonetizeTab.OVERVIEW -> user.balance
    MonetizeTab.SALES -> user.salesTotal
  }

  val filteredTransactions = remember(transactions, selectedTab) {
    when (selectedTab) {
      MonetizeTab.EARNED -> transactions.filter { it.type == "earned" || it.type == "redeem" }
      MonetizeTab.SALES -> transactions.filter { it.type == "sale" }
      MonetizeTab.OVERVIEW -> transactions
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .windowInsetsPadding(WindowInsets.statusBars)
      .windowInsetsPadding(WindowInsets.navigationBars),
  ) {
    // Minimal header with Back button
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("monetize_back_button")) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
      }
      Spacer(modifier = Modifier.weight(1f))
      Text(
        text = "Monetize",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.weight(1f))
      Spacer(modifier = Modifier.size(48.dp))
    }

    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      // Top centered pill tabs: Earned | Overview | Sales matching Image 2
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          MonetizeTab.entries.forEach { tab ->
            val selected = selectedTab == tab
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.background,
              modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable { selectedTab = tab }
                .padding(horizontal = 2.dp)
                .testTag("monetize_tab_${tab.name.lowercase()}"),
            ) {
              Text(
                text = tab.label,
                style = MaterialTheme.typography.titleMedium.copy(
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
              )
            }
          }
        }
      }

      // Clean bordered Balance card matching Image 2
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .testTag("monetize_balance_card"),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 22.dp),
          ) {
            IconButton(
              onClick = { refreshTurns += 360f },
              modifier = Modifier.align(Alignment.TopEnd),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh balance",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                  .size(22.dp)
                  .rotate(refreshAngle),
              )
            }
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = when (selectedTab) {
                  MonetizeTab.EARNED -> "Earned"
                  MonetizeTab.OVERVIEW -> "Balance"
                  MonetizeTab.SALES -> "Sales"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = "%.3f".format(Locale.US, displayedAmount),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("monetize_balance_value"),
              )
            }
          }
        }
      }

      // 3 square rounded action buttons matching Image 2: Add Funds | Redeem | Withdraw
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          MonetizeSquareAction(
            icon = Icons.Rounded.ArrowDownward,
            label = "Add Funds",
            testTag = "monetize_add_funds_button",
            onClick = {
              amountText = ""
              dialogType = "add_funds"
            },
          )
          MonetizeSquareAction(
            icon = Icons.Rounded.ArrowUpward,
            label = "Redeem",
            testTag = "monetize_redeem_button",
            onClick = {
              amountText = ""
              dialogType = "redeem"
            },
          )
          MonetizeSquareAction(
            icon = Icons.Rounded.SwapHoriz,
            label = "Withdraw",
            testTag = "monetize_withdraw_button",
            onClick = {
              amountText = ""
              dialogType = "withdraw"
            },
          )
        }
      }

      // Centered "Transaction" header matching Image 2
      item {
        Text(
          text = "Transaction",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onBackground,
          textAlign = TextAlign.Center,
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        )
      }

      if (filteredTransactions.isEmpty()) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 28.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "No transactions yet. Creator ledger updates appear here.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      } else {
        items(filteredTransactions, key = { it.id }) { tx ->
          val dateStr = remember(tx.createdAtMillis) {
            SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(tx.createdAtMillis))
          }
          val isPositive = tx.amount >= 0
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.surface)
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
              .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(tx.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
              Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              text = (if (isPositive) "+" else "") + "%.3f".format(Locale.US, tx.amount),
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = if (isPositive) VoraEmerald else VoraRose,
            )
          }
        }
      }
    }

    VersionFooter()
  }

  // Action dialog for Add Funds / Redeem / Withdraw
  if (dialogType != null) {
    val activeType = dialogType!!
    val title = when (activeType) {
      "add_funds" -> "Add Funds"
      "redeem" -> "Redeem Reward"
      else -> "Withdraw Balance"
    }
    AlertDialog(
      onDismissRequest = { dialogType = null },
      title = { Text(title) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Current balance: ${"%.3f".format(Locale.US, user.balance)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it },
            label = { Text("Amount") },
            placeholder = { Text("10.000") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("monetize_amount_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val parsed = amountText.toDoubleOrNull() ?: 0.0
            onWalletAction(activeType, parsed)
            dialogType = null
          },
          modifier = Modifier.testTag("monetize_confirm_button"),
        ) {
          Text("Confirm")
        }
      },
      dismissButton = {
        TextButton(onClick = { dialogType = null }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun MonetizeSquareAction(
  icon: ImageVector,
  label: String,
  testTag: String,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(8.dp)
      .testTag(testTag),
  ) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = MaterialTheme.colorScheme.surface,
      modifier = Modifier
        .size(62.dp)
        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(26.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
  }
}
