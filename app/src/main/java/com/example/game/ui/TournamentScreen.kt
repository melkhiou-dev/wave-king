package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.core.ALL_TRACKS
import com.example.game.core.LocalizedStrings
import com.example.game.core.TournamentManager
import com.example.game.core.TournamentMatch
import com.example.game.core.TournamentMatchSummary
import com.example.game.core.TournamentRound
import com.example.game.core.TournamentState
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
 * Full landscape 1 vs 1 Tournament Bracket Screen showing:
 * - All 4 Quarter-Finals -> 2 Semi-Finals -> 1 Final -> Trophy
 * - Distinct track assigned per round (Nile #2, Japan #8, Four Seasons #10)
 * - Highlighted player slot (YOU), match winners, trophy count & coin payout
 */
@Composable
fun TournamentBracketScreen(
    state: TournamentState,
    trophiesWon: Int,
    strings: LocalizedStrings,
    onStartNextMatch: (TournamentMatch) -> Unit,
    onNewTournament: () -> Unit,
    onBack: () -> Unit
) {
    val activeMatch = TournamentManager.activePlayerMatch(state)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD061318))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: Back + title + trophies won badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PanelHeader(
                    title = "${strings.modeTournament} · 1V1",
                    backDesc = strings.back,
                    onBack = onBack
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC1E1608),
                    border = BorderStroke(1.dp, VenetianGold.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Trophies",
                            tint = VenetianGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "x$trophiesWon",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = VenetianGold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Visual 3-column knockout bracket tree (QF -> SF -> Final & Trophy)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Column 1: Quarter-Finals (4 matches)
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    RoundColumnLabel("QUARTER-FINAL", "Nile River", active = state.currentRound == TournamentRound.QUARTER_FINAL && !state.playerEliminated)
                    state.qfMatches.forEach { m ->
                        BracketMatchCard(
                            match = m,
                            isPlayerActive = activeMatch?.id == m.id,
                            playerTeamId = state.playerTeamId
                        )
                    }
                }

                // Column 2: Semi-Finals (2 matches)
                Column(
                    modifier = Modifier
                        .weight(1.0f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    RoundColumnLabel("SEMI-FINAL", "Sakura Canal", active = state.currentRound == TournamentRound.SEMI_FINAL && !state.playerEliminated)
                    if (state.sfMatches.isEmpty()) {
                        PlaceholderSlotCard("SF 1 · TBD")
                        PlaceholderSlotCard("SF 2 · TBD")
                    } else {
                        state.sfMatches.forEach { m ->
                            BracketMatchCard(
                                match = m,
                                isPlayerActive = activeMatch?.id == m.id,
                                playerTeamId = state.playerTeamId
                            )
                        }
                    }
                }

                // Column 3: Final + Championship Trophy
                Column(
                    modifier = Modifier
                        .weight(1.0f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RoundColumnLabel("FINAL", "Four Seasons", active = state.currentRound == TournamentRound.FINAL && !state.playerEliminated && !state.championWon)
                    Spacer(modifier = Modifier.height(10.dp))
                    if (state.finalMatch == null) {
                        PlaceholderSlotCard("CHAMPIONSHIP FINAL · TBD")
                    } else {
                        BracketMatchCard(
                            match = state.finalMatch,
                            isPlayerActive = activeMatch?.id == state.finalMatch.id,
                            playerTeamId = state.playerTeamId
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    // Trophy pedestal badge
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (state.championWon) Color(0xCC2C2008) else LagoonGlass,
                        border = BorderStroke(
                            width = if (state.championWon) 2.dp else 1.dp,
                            color = if (state.championWon) VenetianGold else LagoonBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "Championship Trophy",
                                tint = if (state.championWon) VenetianGold else MutedMist.copy(alpha = 0.55f),
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = if (state.championWon) "CHAMPION!" else "+4,000 COINS",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (state.championWon) VenetianGold else MutedMist
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom action bar: Next match launch OR status + New Tournament
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LagoonSurface,
                border = BorderStroke(1.dp, LagoonBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (activeMatch != null) {
                        val trackKey = ALL_TRACKS.firstOrNull { it.id == activeMatch.trackId }?.key ?: "nile"
                        val trackLabel = strings.trackNames[trackKey] ?: trackKey
                        val opp = activeMatch.opponentOf(state.playerTeamId)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeMatch.round.labelKey} · VS ${opp.name.uppercase()}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = VenetianGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$trackLabel · ${activeMatch.round.laps} ${strings.lapsLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedMist
                            )
                        }
                        Button(
                            onClick = { onStartNextMatch(activeMatch) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VenetianGold,
                                contentColor = LagoonDeep
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("tournament_play_match_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "RACE MATCH",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    } else {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.championWon) "TOURNAMENT CHAMPION · TROPHY EARNED!" else "ELIMINATED · +${state.coinsEarnedTotal} ${strings.coinsLabel}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (state.championWon) VenetianGold else VenetianCrimson
                            )
                            Text(
                                text = "Total earned this run: +${state.coinsEarnedTotal} ${strings.coinsLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedMist
                            )
                        }
                        Button(
                            onClick = onNewTournament,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AdriaticCyan,
                                contentColor = LagoonDeep
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("tournament_new_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "NEW TOURNAMENT",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundColumnLabel(title: String, trackShort: String, active: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            ),
            color = if (active) VenetianGold else AdriaticCyan
        )
        Text(
            text = trackShort,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MutedMist
        )
    }
}

@Composable
private fun BracketMatchCard(
    match: TournamentMatch,
    isPlayerActive: Boolean,
    playerTeamId: String
) {
    val containsPlayer = match.containsTeam(playerTeamId)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            isPlayerActive -> Color(0xEE112D38)
            containsPlayer -> Color(0xCC0D232B)
            else -> LagoonGlass
        },
        border = BorderStroke(
            width = if (isPlayerActive) 2.dp else 1.dp,
            color = when {
                isPlayerActive -> VenetianGold
                containsPlayer -> AdriaticCyan.copy(alpha = 0.7f)
                else -> LagoonBorder
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
            TeamRow(
                name = match.teamA.name,
                color = Color(match.teamA.colorRgb),
                score = if (match.completed) match.scoreA.toString() else "–",
                isWinner = match.completed && match.winnerId == match.teamA.id,
                isPlayer = match.teamA.isPlayerTeam
            )
            Spacer(modifier = Modifier.height(3.dp))
            TeamRow(
                name = match.teamB.name,
                color = Color(match.teamB.colorRgb),
                score = if (match.completed) match.scoreB.toString() else "–",
                isWinner = match.completed && match.winnerId == match.teamB.id,
                isPlayer = match.teamB.isPlayerTeam
            )
        }
    }
}

@Composable
private fun TeamRow(
    name: String,
    color: Color,
    score: String,
    isWinner: Boolean,
    isPlayer: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = if (isPlayer) "$name ★" else name,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isWinner || isPlayer) FontWeight.Bold else FontWeight.Normal,
                fontSize = 11.sp
            ),
            color = when {
                isWinner -> VenetianGold
                isPlayer -> AdriaticCyan
                else -> MarbleIvory
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = score,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            ),
            color = if (isWinner) VenetianGold else MutedMist
        )
    }
}

@Composable
private fun PlaceholderSlotCard(label: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0x5508181F),
        border = BorderStroke(1.dp, LagoonBorder.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedMist.copy(alpha = 0.7f)
            )
        }
    }
}

/**
 * Shown right after a 1v1 Tournament race finishes, displaying the duel outcome,
 * coins awarded, and Trophy Celebration when the Final is won!
 */
@Composable
fun TournamentMatchResultOverlay(
    summary: TournamentMatchSummary,
    strings: LocalizedStrings,
    onContinueToBracket: () -> Unit,
    onMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (summary.championTrophy) {
                    Brush.radialGradient(listOf(Color(0xDD3A2806), Color(0xEE050F14)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xCC06141A), Color(0xDD040C10)))
                }
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = LagoonSurface,
            border = BorderStroke(
                width = if (summary.championTrophy || summary.won) 2.dp else 1.5.dp,
                color = if (summary.won) VenetianGold else VenetianCrimson
            ),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Tournament Result",
                    tint = if (summary.won) VenetianGold else VenetianCrimson,
                    modifier = Modifier.size(if (summary.championTrophy) 64.dp else 44.dp)
                )
                Text(
                    text = when {
                        summary.championTrophy -> "WAVE KINGS CHAMPION!"
                        summary.won -> "${summary.round.labelKey} WON!"
                        else -> "${summary.round.labelKey} COMPLETE"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    ),
                    color = if (summary.won) VenetianGold else MarbleIvory,
                    textAlign = TextAlign.Center
                )

                // 1v1 Duel Result scoreboard
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x66061318))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(summary.playerTeamName, style = MaterialTheme.typography.labelSmall, color = AdriaticCyan)
                        Text(
                            text = if (summary.won) "WIN" else "LOSS",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (summary.won) VenetianGold else VenetianCrimson
                        )
                    }
                    Text("VS", style = MaterialTheme.typography.labelMedium, color = MutedMist)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(summary.opponentTeamName, style = MaterialTheme.typography.labelSmall, color = MutedMist)
                        Text(
                            text = if (summary.won) "LOSS" else "WIN",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (summary.won) MutedMist else VenetianGold
                        )
                    }
                }

                // Coin payout badge
                Text(
                    text = "+${summary.coinsAwarded} ${strings.coinsLabel}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = VenetianGold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onMenu,
                        border = BorderStroke(1.dp, LagoonBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(strings.menu, color = MarbleIvory)
                    }
                    Button(
                        onClick = onContinueToBracket,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VenetianGold,
                            contentColor = LagoonDeep
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("tournament_view_bracket_button")
                    ) {
                        Text(
                            text = "VIEW BRACKET",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
