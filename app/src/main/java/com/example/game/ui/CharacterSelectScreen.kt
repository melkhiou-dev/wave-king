package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Swipe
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.core.CharacterCatalog
import com.example.game.core.CharacterDef
import com.example.game.core.LocalizedStrings
import com.example.game.core.PlayerProgression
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
 * Landscape-optimized 3D Fantasy Warrior selection & shop roster screen:
 * - Left panel: 3 free starters, 5 Rare/Epic/Legendary shop warriors, and 4 locked silhouettes
 *   labeled "Coming soon".
 * - Right open 3D area: Live rotating 3D warrior standing on the jet ski — drag horizontally
 *   to spin 360° smoothly!
 */
@Composable
fun CharacterSelectScreen(
    strings: LocalizedStrings,
    progression: PlayerProgression,
    selectedCharacterId: String,
    isFirstTimeStarterPick: Boolean,
    onSelectCharacter: (CharacterDef) -> Unit,
    onLockedClick: (String) -> Unit,
    onConfirmOrEquip: (CharacterDef) -> Unit,
    onBuyCharacter: (CharacterDef) -> Unit,
    onDragRotate: (Float) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val roster = remember(isFirstTimeStarterPick) {
        if (isFirstTimeStarterPick) {
            CharacterCatalog.starters + CharacterCatalog.lockedSlots
        } else {
            CharacterCatalog.allRosterWithLocked
        }
    }
    val selectedChar = remember(selectedCharacterId) { CharacterCatalog.byId(selectedCharacterId) }
    val isOwned = selectedChar.id in progression.ownedCharacterIds
    val isEquipped = progression.equipped.characterId == selectedChar.id
    val canAfford = progression.coins >= selectedChar.price
    val rarityColor = Color(selectedChar.rarity.colorHex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xCC061A26), Color(0x44061A26), Color.Transparent)
                )
            )
            // Drag anywhere across the open right 3D area to smoothly rotate the warrior!
            .pointerInput(Unit) {
                detectHorizontalDragGestures { _, dragAmount ->
                    onDragRotate(-dragAmount * 0.0085f)
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("character_select_screen")
    ) {
        // Top Header + Coin Balance Pill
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
                        modifier = Modifier.testTag("char_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = MarbleIvory
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isFirstTimeStarterPick) strings.chooseStarterTitle else strings.characters,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = MarbleIvory
                    )
                    if (isFirstTimeStarterPick) {
                        Text(
                            text = strings.chooseStarterDesc,
                            style = MaterialTheme.typography.labelSmall,
                            color = VenetianGold
                        )
                    }
                }
            }
            CoinBalancePill(coins = progression.coins, label = strings.coinsLabel)
        }

        // Left Roster & Details Panel (leaves right half completely open for the 3D warrior!)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = LagoonSurface.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, LagoonBorder),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .widthIn(max = 390.dp)
                .fillMaxWidth(0.50f)
                .fillMaxHeight(0.84f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Grid of warriors + 4 locked dark silhouette slots!
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(roster, key = { it.id }) { warrior ->
                        if (warrior.isLockedPlaceholder) {
                            LockedSilhouetteTile(
                                comingSoon = strings.comingSoon,
                                onClick = { onLockedClick(strings.comingSoon) }
                            )
                        } else {
                            WarriorRosterTile(
                                warrior = warrior,
                                selected = warrior.id == selectedChar.id,
                                owned = warrior.id in progression.ownedCharacterIds,
                                equipped = progression.equipped.characterId == warrior.id,
                                strings = strings,
                                onClick = { onSelectCharacter(warrior) }
                            )
                        }
                    }
                }

                // Active Selected Warrior Summary Bar
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LagoonGlass,
                    border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.72f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedChar.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MarbleIvory,
                                maxLines = 1
                            )
                            Text(
                                text = strings.characterRole(selectedChar.archetype),
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedMist,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = rarityColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.75f))
                        ) {
                            Text(
                                text = if (selectedChar.isStarter) strings.starterBadge
                                else strings.rarityName(selectedChar.rarity),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (selectedChar.isStarter) AdriaticCyan else rarityColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Confirm / Buy / Equip Button
                val btnLabel = when {
                    isFirstTimeStarterPick -> strings.confirmWarrior
                    isEquipped -> strings.equippedLabel
                    isOwned -> strings.equipLabel
                    canAfford -> "${strings.buyLabel} · ${selectedChar.price}"
                    else -> "${strings.notEnoughCoins} (${selectedChar.price})"
                }
                Button(
                    onClick = {
                        when {
                            isFirstTimeStarterPick -> onConfirmOrEquip(selectedChar)
                            isEquipped -> Unit
                            isOwned -> onConfirmOrEquip(selectedChar)
                            canAfford -> onBuyCharacter(selectedChar)
                        }
                    },
                    enabled = isFirstTimeStarterPick || (!isEquipped && (isOwned || canAfford)),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            isFirstTimeStarterPick || isOwned -> AdriaticCyan
                            canAfford -> VenetianGold
                            else -> VenetianCrimson.copy(alpha = 0.4f)
                        },
                        contentColor = LagoonDeep,
                        disabledContainerColor = if (isEquipped) Color(0x332ECC70) else Color(0x33EB3D38),
                        disabledContentColor = if (isEquipped) Color(0xFF4ADE80) else MutedMist
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("char_action_button")
                ) {
                    Icon(
                        imageVector = if (isOwned || isFirstTimeStarterPick) Icons.Rounded.CheckCircle
                        else Icons.Rounded.ShoppingCart,
                        contentDescription = btnLabel,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = btnLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        // Subtle "Drag to rotate 3D" hint pinned bottom-end over the open 3D hero!
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0x99061A26),
            border = BorderStroke(1.dp, LagoonBorder),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 8.dp, end = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Swipe,
                    contentDescription = strings.dragToRotate,
                    tint = AdriaticCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = strings.dragToRotate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MarbleIvory
                )
            }
        }
    }
}

@Composable
private fun WarriorRosterTile(
    warrior: CharacterDef,
    selected: Boolean,
    owned: Boolean,
    equipped: Boolean,
    strings: LocalizedStrings,
    onClick: () -> Unit
) {
    val rarityColor = Color(warrior.rarity.colorHex)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) rarityColor.copy(alpha = 0.22f) else LagoonGlass,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) rarityColor else rarityColor.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .height(92.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("char_tile_${warrior.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Color emblem showing hair/armour palette
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(warrior.previewRgb))
                    .border(
                        width = 2.dp,
                        color = if (equipped) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.45f),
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
                text = warrior.name,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MarbleIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            when {
                equipped -> Text(
                    text = strings.equippedLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                    color = Color(0xFF4ADE80),
                    maxLines = 1
                )
                owned -> Text(
                    text = if (warrior.isStarter) "FREE" else strings.equipLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = AdriaticCyan,
                    maxLines = 1
                )
                else -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = VenetianGold, modifier = Modifier.size(10.dp))
                    Text(
                        text = warrior.price.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = VenetianGold
                    )
                }
            }
        }
    }
}

/**
 * Dark fantasy warrior silhouette tile marked "Coming soon" for the 4 locked roster slots!
 */
@Composable
fun LockedSilhouetteTile(
    comingSoon: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xBB07131B),
        border = BorderStroke(1.dp, Color(0xFF284252)),
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("locked_warrior_slot")
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // Dark shrouded warrior bust silhouette
            Canvas(modifier = Modifier.fillMaxSize().padding(top = 6.dp)) {
                val cx = size.width * 0.5f
                val w = size.width
                val h = size.height
                val silColor = Color(0xFF0E1D27)
                val rim = Color(0xFF284456)
                // Head
                drawCircle(color = silColor, radius = w * 0.14f, center = Offset(cx, h * 0.28f))
                drawCircle(color = rim.copy(alpha = 0.4f), radius = w * 0.14f, center = Offset(cx, h * 0.28f))
                // Broad armoured shoulders / pauldrons
                val torso = Path().apply {
                    moveTo(cx - w * 0.36f, h * 0.90f)
                    lineTo(cx - w * 0.32f, h * 0.50f)
                    lineTo(cx - w * 0.14f, h * 0.42f)
                    lineTo(cx + w * 0.14f, h * 0.42f)
                    lineTo(cx + w * 0.32f, h * 0.50f)
                    lineTo(cx + w * 0.36f, h * 0.90f)
                    close()
                }
                drawPath(torso, color = silColor)
                drawRect(color = rim.copy(alpha = 0.2f), topLeft = Offset(cx - w * 0.14f, h * 0.42f), size = Size(w * 0.28f, h * 0.04f))
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = comingSoon,
                    tint = VenetianGold.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = comingSoon,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = VenetianGold.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
        }
    }
}
