package com.example.game.core

import androidx.compose.runtime.Immutable
import kotlin.random.Random

enum class TournamentRound(val labelKey: String, val trackId: Int, val laps: Int) {
    QUARTER_FINAL("QUARTER-FINAL", trackId = 2, laps = 2), // Nile River
    SEMI_FINAL("SEMI-FINAL", trackId = 8, laps = 2),       // Japan Cherry Blossoms
    FINAL("FINAL", trackId = 10, laps = 3)                 // Four Seasons (changes every lap!)
}

@Immutable
data class TournamentTeam(
    val id: String,
    val name: String,
    val memberA: String,
    val memberB: String,
    val colorRgb: Int,
    val isPlayerTeam: Boolean = false
)

@Immutable
data class TournamentMatch(
    val id: String,
    val round: TournamentRound,
    val teamA: TournamentTeam,
    val teamB: TournamentTeam,
    val trackId: Int,
    val scoreA: Int = 0,
    val scoreB: Int = 0,
    val winnerId: String? = null,
    val completed: Boolean = false
) {
    fun containsTeam(teamId: String): Boolean = teamA.id == teamId || teamB.id == teamId
    fun opponentOf(teamId: String): TournamentTeam = if (teamA.id == teamId) teamB else teamA
}

@Immutable
data class TournamentMatchSummary(
    val round: TournamentRound,
    val playerTeamName: String,
    val opponentTeamName: String,
    val playerScore: Int,
    val opponentScore: Int,
    val won: Boolean,
    val coinsAwarded: Int,
    val championTrophy: Boolean
)

@Immutable
data class TournamentState(
    val currentRound: TournamentRound = TournamentRound.QUARTER_FINAL,
    val qfMatches: List<TournamentMatch> = emptyList(),
    val sfMatches: List<TournamentMatch> = emptyList(),
    val finalMatch: TournamentMatch? = null,
    val playerTeamId: String = PLAYER_TEAM_ID,
    val playerEliminated: Boolean = false,
    val championWon: Boolean = false,
    val coinsEarnedTotal: Int = 0,
    val lastSummary: TournamentMatchSummary? = null
) {
    companion object {
        const val PLAYER_TEAM_ID = "team_player"
    }
}

/**
 * Pure-Kotlin 1 vs 1 knockout Tournament engine:
 * - 8 solo racers enter Quarter-Finals (4 matches) -> Semi-Finals (2 matches) -> Final (1 match)
 * - Each round runs on a distinct track: Nile (#2) -> Japan (#8) -> Four Seasons (#10)
 * - Strict 1v1: winner (1st place) advances (score 1), loser (2nd place) is eliminated (score 0)
 * - Awards coin payouts per round and a 4,000-coin Championship Trophy bonus for winning the Final.
 */
object TournamentManager {

    const val CHAMPION_BONUS_COINS = 4000
    const val FINALIST_COINS = 1200
    const val SEMI_EXIT_COINS = 600
    const val QF_EXIT_COINS = 250
    const val QF_WIN_COINS = 300
    const val SF_WIN_COINS = 600

    fun defaultTeams(): List<TournamentTeam> = listOf(
        TournamentTeam(TournamentState.PLAYER_TEAM_ID, "YOU", "YOU", "", 0xFF31D5DE.toInt(), isPlayerTeam = true),
        TournamentTeam("team_sol", "Marco", "Marco", "", 0xFFEB3D38.toInt()),
        TournamentTeam("team_fjord", "Sven", "Sven", "", 0xFF3D8FF5.toInt()),
        TournamentTeam("team_jade", "Sora", "Sora", "", 0xFF2ECC70.toInt()),
        TournamentTeam("team_dune", "Nabil", "Nabil", "", 0xFFF57A29.toInt()),
        TournamentTeam("team_frost", "Luka", "Luka", "", 0xFFAD5CEB.toInt()),
        TournamentTeam("team_reef", "Dario", "Dario", "", 0xFFF5B829.toInt()),
        TournamentTeam("team_mist", "Theo", "Theo", "", 0xFF38D6E0.toInt())
    )

    fun createNewTournament(): TournamentState {
        val teams = defaultTeams()
        val qf = listOf(
            TournamentMatch("qf_0", TournamentRound.QUARTER_FINAL, teams[0], teams[1], TournamentRound.QUARTER_FINAL.trackId),
            TournamentMatch("qf_1", TournamentRound.QUARTER_FINAL, teams[2], teams[3], TournamentRound.QUARTER_FINAL.trackId),
            TournamentMatch("qf_2", TournamentRound.QUARTER_FINAL, teams[4], teams[5], TournamentRound.QUARTER_FINAL.trackId),
            TournamentMatch("qf_3", TournamentRound.QUARTER_FINAL, teams[6], teams[7], TournamentRound.QUARTER_FINAL.trackId)
        )
        return TournamentState(
            currentRound = TournamentRound.QUARTER_FINAL,
            qfMatches = qf
        )
    }

    fun activePlayerMatch(state: TournamentState): TournamentMatch? {
        if (state.playerEliminated || state.championWon) return null
        return when (state.currentRound) {
            TournamentRound.QUARTER_FINAL -> state.qfMatches.firstOrNull { !it.completed && it.containsTeam(state.playerTeamId) }
            TournamentRound.SEMI_FINAL -> state.sfMatches.firstOrNull { !it.completed && it.containsTeam(state.playerTeamId) }
            TournamentRound.FINAL -> state.finalMatch?.takeIf { !it.completed && it.containsTeam(state.playerTeamId) }
        }
    }

    fun resolvePlayerMatch(
        state: TournamentState,
        standings: List<RaceStanding>,
        seed: Int = 42
    ): TournamentState {
        val match = activePlayerMatch(state) ?: return state
        val playerIsA = match.teamA.id == state.playerTeamId
        val playerTeam = if (playerIsA) match.teamA else match.teamB
        val oppTeam = if (playerIsA) match.teamB else match.teamA

        // Strict 1v1 duel: YOU vs 1 rival — winner finishes 1st and advances, loser is eliminated
        val playerStanding = standings.firstOrNull { it.isPlayer }
        val playerWon = (playerStanding?.position == 1)
        val playerScore = if (playerWon) 1 else 0
        val oppScore = if (playerWon) 0 else 1
        val resolvedPlayerMatch = match.copy(
            scoreA = if (playerIsA) playerScore else oppScore,
            scoreB = if (playerIsA) oppScore else playerScore,
            winnerId = if (playerWon) playerTeam.id else oppTeam.id,
            completed = true
        )

        val rng = Random(seed + state.currentRound.ordinal * 97 + playerScore * 13)
        fun simAiMatch(m: TournamentMatch): TournamentMatch {
            if (m.completed) return m
            val aWins = rng.nextBoolean()
            return m.copy(
                scoreA = if (aWins) 1 else 0,
                scoreB = if (aWins) 0 else 1,
                winnerId = if (aWins) m.teamA.id else m.teamB.id,
                completed = true
            )
        }

        val coinsAwarded = when {
            state.currentRound == TournamentRound.QUARTER_FINAL && playerWon -> QF_WIN_COINS
            state.currentRound == TournamentRound.QUARTER_FINAL && !playerWon -> QF_EXIT_COINS
            state.currentRound == TournamentRound.SEMI_FINAL && playerWon -> SF_WIN_COINS
            state.currentRound == TournamentRound.SEMI_FINAL && !playerWon -> SEMI_EXIT_COINS
            state.currentRound == TournamentRound.FINAL && playerWon -> CHAMPION_BONUS_COINS
            else -> FINALIST_COINS
        }

        val summary = TournamentMatchSummary(
            round = state.currentRound,
            playerTeamName = playerTeam.name,
            opponentTeamName = oppTeam.name,
            playerScore = playerScore,
            opponentScore = oppScore,
            won = playerWon,
            coinsAwarded = coinsAwarded,
            championTrophy = state.currentRound == TournamentRound.FINAL && playerWon
        )

        fun winnerTeamOf(m: TournamentMatch): TournamentTeam =
            if (m.winnerId == m.teamA.id) m.teamA else m.teamB

        return when (state.currentRound) {
            TournamentRound.QUARTER_FINAL -> {
                val updatedQf = state.qfMatches.map { m ->
                    if (m.id == match.id) resolvedPlayerMatch else simAiMatch(m)
                }
                val sf = listOf(
                    TournamentMatch("sf_0", TournamentRound.SEMI_FINAL, winnerTeamOf(updatedQf[0]), winnerTeamOf(updatedQf[1]), TournamentRound.SEMI_FINAL.trackId),
                    TournamentMatch("sf_1", TournamentRound.SEMI_FINAL, winnerTeamOf(updatedQf[2]), winnerTeamOf(updatedQf[3]), TournamentRound.SEMI_FINAL.trackId)
                )
                state.copy(
                    currentRound = if (playerWon) TournamentRound.SEMI_FINAL else TournamentRound.QUARTER_FINAL,
                    qfMatches = updatedQf,
                    sfMatches = sf,
                    playerEliminated = !playerWon,
                    coinsEarnedTotal = state.coinsEarnedTotal + coinsAwarded,
                    lastSummary = summary
                )
            }
            TournamentRound.SEMI_FINAL -> {
                val updatedSf = state.sfMatches.map { m ->
                    if (m.id == match.id) resolvedPlayerMatch else simAiMatch(m)
                }
                val finalM = TournamentMatch(
                    "final_0",
                    TournamentRound.FINAL,
                    winnerTeamOf(updatedSf[0]),
                    winnerTeamOf(updatedSf[1]),
                    TournamentRound.FINAL.trackId
                )
                state.copy(
                    currentRound = if (playerWon) TournamentRound.FINAL else TournamentRound.SEMI_FINAL,
                    sfMatches = updatedSf,
                    finalMatch = finalM,
                    playerEliminated = !playerWon,
                    coinsEarnedTotal = state.coinsEarnedTotal + coinsAwarded,
                    lastSummary = summary
                )
            }
            TournamentRound.FINAL -> {
                state.copy(
                    finalMatch = resolvedPlayerMatch,
                    playerEliminated = !playerWon,
                    championWon = playerWon,
                    coinsEarnedTotal = state.coinsEarnedTotal + coinsAwarded,
                    lastSummary = summary
                )
            }
        }
    }
}
