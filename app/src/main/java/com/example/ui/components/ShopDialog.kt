package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.UserState
import com.example.game.PowerUpType

@Composable
fun ShopDialog(
    userState: UserState?,
    purchasedThemeIds: List<String>,
    onDismissRequest: () -> Unit,
    onPurchasePowerUp: (PowerUpType) -> Unit,
    onBuyTheme: (themeId: String, cost: Int) -> Unit,
    onUpgradePremium: () -> Unit,
    coins: Int = userState?.coins ?: 0,
    gems: Int = userState?.gems ?: 0
) {
    val isPremium = userState?.isPremium ?: false

    var activeTab by remember { mutableIntStateOf(0) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(8.dp)
                .testTag("shop_dialog_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Text(
                    text = "🛒 BUBBLE SHOP 🛒",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Your Balance: $coins 🪙",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF27AE60),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Tabs: 0: POWERUPS, 1: THEMES, 2: PREMIUM
                TabRow(
                    selectedTabIndex = activeTab,
                    containerColor = Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0; successMsg = null },
                        text = { Text("Powerups", fontSize = 12.sp) }
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1; successMsg = null },
                        text = { Text("Themes", fontSize = 12.sp) }
                    )
                    Tab(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2; successMsg = null },
                        text = { Text("VIP Pro", fontSize = 12.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Category List
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (activeTab) {
                        0 -> PowerUpsList(coins, onPurchasePowerUp = {
                            if (coins >= it.costCoins) {
                                onPurchasePowerUp(it)
                                successMsg = "Bought 1x ${it.displayName}!"
                            } else {
                                successMsg = "Inadequate Coins!"
                            }
                        })
                        1 -> ThemesList(coins, purchasedThemeIds, onBuyTheme = { id, cost ->
                            if (coins >= cost) {
                                onBuyTheme(id, cost)
                                successMsg = "Successfully bought Theme!"
                            } else {
                                successMsg = "Inadequate Coins!"
                            }
                        })
                        2 -> PremiumPanel(isPremium, onUpgradePremium = {
                            onUpgradePremium()
                            successMsg = "VIP Upgrade Activated! +10k Coins!"
                        })
                    }
                }

                // Status Toast Notice
                successMsg?.let { msg ->
                    Text(
                        text = msg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (msg.contains("Inadequate")) Color.Red else Color(0xFF27AE60),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close")
                }
            }
        }
    }
}

@Composable
fun PowerUpsList(
    playerCoins: Int,
    onPurchasePowerUp: (PowerUpType) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(PowerUpType.entries.size) { index ->
            val p = PowerUpType.entries[index]
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(p.icon, fontSize = 24.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = p.displayName,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = p.category.displayName.uppercase(),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(p.spec.primaryColorHex)
                                )
                            }
                            Text(
                                text = p.spec.tacticalDescription,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { onPurchasePowerUp(p) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (playerCoins >= p.costCoins) Color(0xFF27AE60) else Color.Gray
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("buy_${p.name.lowercase()}")
                    ) {
                        Text("${p.costCoins} 🪙", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ThemesList(
    playerCoins: Int,
    purchasedThemeIds: List<String>,
    onBuyTheme: (themeId: String, cost: Int) -> Unit
) {
    val items = listOf(
        Triple("theme_neon", 500, "Neon Cyberpunk (Cyber lights)"),
        Triple("theme_cosmo", 800, "Cosmic Gala (Planet stardust)"),
        Triple("theme_candy", 600, "Sweet Land (Cookie pops)")
    )

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(items.size) { index ->
            val (themeId, cost, name) = items[index]
            val isOwned = purchasedThemeIds.contains(themeId)

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "🎨",
                            fontSize = 24.sp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isOwned) "Owned & Ready" else "Standard custom vibe skin",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isOwned) {
                        Surface(
                            color = Color(0xFF27AE60).copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "OWNED",
                                color = Color(0xFF27AE60),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Button(
                            onClick = { onBuyTheme(themeId, cost) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (playerCoins >= cost) Color(0xFF2D9CDB) else Color.Gray
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("buy_theme_${themeId}")
                        ) {
                            Text("$cost 🪙", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PremiumPanel(
    isPremium: Boolean,
    onUpgradePremium: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "👑 BUBBLE PRO VIP 👑",
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFFF2C94C)
        )
        Text(
            text = "Get Premium Privileges!",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        val items = listOf(
            "🚫 NO ADS EVER (Simulation block)",
            "🪙 Dynamic +10,000 FREE COINS BONUS",
            "💎 sack of +500 GEMS INSTANTLY",
            "🎁 Double Daily Rewards Streak Claim multiplier!"
        )

        for (desc in items) {
            Text(
                text = desc,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(vertical = 4.dp),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (isPremium) {
            Surface(
                color = Color(0xFFF2C94C).copy(alpha = 0.2f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "ACTIVE PREMIUM VIP MEMBER",
                    color = Color(0xFFF2C94C),
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        } else {
            Button(
                onClick = onUpgradePremium,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF2C94C)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("buy_vip_button")
            ) {
                Text(
                    "UNLOCK VIP PRO (Only $4.99)",
                    color = Color.Black,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
