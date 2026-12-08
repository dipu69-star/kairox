package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LEVEL_BADGES
import com.example.data.model.SHOP_ITEMS
import com.example.ui.viewmodel.ShopViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Rewards & Shop (1.9.0), ported 1:1 from the AnimeX theme's Shop
 * design and wired to the real points wallet on users/{uid}: the
 * daily claim and every purchase run inside Firestore transactions
 * (SocialRepository), so balances can never go negative or double.
 * Guests see the catalogue but must sign in to hold a wallet.
 */
@Composable
fun ShopScreen(
    viewModel: ShopViewModel,
    onBack: () -> Unit,
    onSignInRequired: () -> Unit
) {
    val wallet by viewModel.wallet.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val today = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    val dailyClaimed = wallet.lastDailyClaim == today

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                Text(
                    "Rewards & Shop",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, null, tint = Color(0xFFFACC15))
                    Text(
                        " ${wallet.points} points · Level ${wallet.level}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!viewModel.isSignedIn) {
                    Text(
                        "You are browsing as a guest — sign in to earn and spend points.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Daily login reward", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "+50 points, once per day",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            if (viewModel.isSignedIn) viewModel.claimDaily()
                            else onSignInRequired()
                        },
                        enabled = !dailyClaimed && !busy
                    ) {
                        Text(if (dailyClaimed) "Claimed ✓" else "Claim")
                    }
                }
                if (message != null) {
                    Text(
                        message!!,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text("Levels & Badges", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LEVEL_BADGES.forEachIndexed { i, name ->
                        val unlocked = wallet.level > i
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (unlocked) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                name,
                                fontSize = 11.sp,
                                color = if (unlocked) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("Avatar & Profile Shop", style = MaterialTheme.typography.titleMedium)
            }
        }
        item {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.height(430.dp)
            ) {
                gridItems(SHOP_ITEMS, key = { it.id }) { item ->
                    val owned = wallet.inventory.contains(item.id)
                    Column(
                        Modifier.clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(10.dp)
                    ) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(1.4f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(item.hueA), Color(item.hueB))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                item.name.take(1),
                                color = Color.White,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(item.name, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        Text(
                            item.kind,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                if (viewModel.isSignedIn) viewModel.buy(item)
                                else onSignInRequired()
                            },
                            enabled = !owned && !busy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (owned) "Owned ✓" else "Buy · ${item.price} pts")
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text("Inventory", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                if (wallet.inventory.isEmpty()) {
                    Text(
                        "Nothing owned yet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    wallet.inventory.forEach { id ->
                        val item = SHOP_ITEMS.firstOrNull { it.id == id }
                        Text(
                            "• ${item?.name ?: id} (${item?.kind ?: "Item"})",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
                Text(
                    "Points, purchases and inventory are stored on your KaiRox account.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
