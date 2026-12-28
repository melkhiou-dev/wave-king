package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.core.LocalizedStrings
import com.example.game.core.PlayerProgression
import com.example.game.core.SkinCatalog
import com.example.game.core.SkinCategory
import com.example.game.core.SkinItem
import com.example.ui.theme.AdriaticCyan
import com.example.ui.theme.LagoonBorder
import com.example.ui.theme.LagoonDeep
import com.example.ui.theme.LagoonGlass
import com.example.ui.theme.LagoonSurface
import com.example.ui.theme.MarbleIvory
import com.example.ui.theme.MutedMist
import com.example.ui.theme.VenetianCrimson
import com.example.ui.theme.VenetianGold

/**
 * Interactive 3D Skins Shop keeping the live rotating jet ski & realistic rider unobstructed
 * in the upper half (portrait) or open side (landscape), with category tabs, rarity-bordered
 * cards, live preview on tap, Buy & Equip actions.
 */
@Composable
fun SkinsShopScreen(
    strings: LocalizedStrings,
    progression: PlayerProgression,
    selectedCategory: SkinCategory,
    selectedSkinId: String,
    onSelectCategory: (SkinCategory) -> Unit,
    onSelectSkin: (SkinItem) -> Unit,
    onBuySkin: (SkinItem) -> Unit,
    onEquipSkin: (SkinItem) -> Unit,
    onDragRotate: (Float) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryItems = remember(selectedCategory) { SkinCatalog.byCategory(selectedCategory) }
    val activeSkin = remember(selectedSkinId, categoryItems) {
        categoryItems.firstOrNull { it.id == selectedSkinId } ?: categoryItems.first()
    }
    val isOwned = activeSkin.id in progression.ownedIds
    val isEquipped = progression.equipped.get(activeSkin.category) == activeSkin.id
    val canAfford = progression.coins >= activeSkin.price
    val rarityColor = Color(activeSkin.rarity.colorHex)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0x55061A26), Color.Transparent, Color(0x99061A26))
                )
            )
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    onDragRotate(-dragAmount * 0.0085f)
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("skins_shop_screen")
    ) {
        val isWide = maxWidth > maxHeight

        // Top Bar: Back + Title + Coin Balance Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = LagoonGlass,
                    border = BorderStroke(1.dp, LagoonBorder)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("skins_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = MarbleIvory
                        )
                    }
                }
                Text(
                    text = strings.skinsTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 22.sp,
                        letterSpacing = 1.8.sp
                    ),
                    color = MarbleIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            CoinBalancePill(coins = progression.coins, label = strings.coinsLabel)
        }

        // Shop drawer: bottom sheet in portrait, compact left panel in landscape
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = LagoonSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, LagoonBorder),
            modifier = Modifier
                .align(if (isWide) Alignment.BottomStart else Alignment.BottomCenter)
                .then(
                    if (isWide) Modifier.widthIn(max = 390.dp).fillMaxHeight(0.84f)
                    else Modifier.fillMaxWidth()
                )
                .padding(top = if (isWide) 8.dp else 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Category Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SkinCategory.entries.forEach { cat ->
                        val selected = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) AdriaticCyan else LagoonGlass)
                                .border(
                                    1.dp,
                                    if (selected) AdriaticCyan else LagoonBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectCategory(cat) }
                                .padding(horizontal = 14.dp)
                                .testTag("skin_cat_${cat.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.categoryName(cat),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) LagoonDeep else MarbleIvory,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Selected Skin Title + Rarity Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color(activeSkin.previewRgb))
                                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                        )
                        Text(
                            text = activeSkin.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MarbleIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = rarityColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.8f))
                    ) {
                        Text(
                            text = strings.rarityName(activeSkin.rarity),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = rarityColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Horizontal scrollable skin cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categoryItems.forEach { item ->
                        SkinPreviewCard(
                            item = item,
                            selected = item.id == activeSkin.id,
                            owned = item.id in progression.ownedIds,
                            equipped = progression.equipped.get(item.category) == item.id,
                            strings = strings,
                            onClick = { onSelectSkin(item) }
                        )
                    }
                }

                // Bottom Buy / Equip Action Button
                val btnText = when {
                    isEquipped -> strings.equippedLabel
                    isOwned -> strings.equipLabel
                    canAfford -> "${strings.buyLabel} · ${activeSkin.price}"
                    else -> "${strings.notEnoughCoins} (${activeSkin.price})"
                }
                Button(
                    onClick = {
                        when {
                            isEquipped -> Unit
                            isOwned -> onEquipSkin(activeSkin)
                            canAfford -> onBuySkin(activeSkin)
                        }
                    },
                    enabled = !isEquipped && (isOwned || canAfford),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            isOwned -> AdriaticCyan
                            canAfford -> VenetianGold
                            else -> VenetianCrimson.copy(alpha = 0.4f)
                        },
                        contentColor = LagoonDeep,
                        disabledContainerColor = if (isEquipped) Color(0x332ECC70) else Color(0x33EB3D38),
                        disabledContentColor = if (isEquipped) Color(0xFF4ADE80) else MutedMist
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("skin_action_button")
                ) {
                    Icon(
                        imageVector = when {
                            isEquipped || isOwned -> Icons.Rounded.CheckCircle
                            else -> Icons.Rounded.ShoppingCart
                        },
                        contentDescription = btnText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = btnText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun CoinBalancePill(
    coins: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xCC0A2230),
        border = BorderStroke(1.dp, VenetianGold.copy(alpha = 0.78f)),
        modifier = modifier.testTag("coin_balance_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = label,
                tint = VenetianGold,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = VenetianGold
            )
        }
    }
}

@Composable
private fun SkinPreviewCard(
    item: SkinItem,
    selected: Boolean,
    owned: Boolean,
    equipped: Boolean,
    strings: LocalizedStrings,
    onClick: () -> Unit
) {
    val rarityColor = Color(item.rarity.colorHex)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) rarityColor.copy(alpha = 0.20f) else LagoonGlass,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) rarityColor else rarityColor.copy(alpha = 0.48f)
        ),
        modifier = Modifier
            .width(106.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("skin_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(item.previewRgb))
                    .border(
                        width = 2.dp,
                        color = if (equipped) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.5f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (equipped) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = strings.equippedLabel,
                        tint = LagoonDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = item.name,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MarbleIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            when {
                equipped -> Text(
                    text = strings.equippedLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = Color(0xFF4ADE80),
                    maxLines = 1
                )
                owned -> Text(
                    text = strings.equipLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = AdriaticCyan,
                    maxLines = 1
                )
                else -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = VenetianGold,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = item.price.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = VenetianGold
                    )
                }
            }
        }
    }
}
