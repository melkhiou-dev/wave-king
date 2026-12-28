package com.example

import com.example.game.core.RaceStanding
import com.example.game.core.TournamentManager
import com.example.game.core.TournamentRound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TournamentManagerTest {

    private fun standingsWin1v1(): List<RaceStanding> = listOf(
        RaceStanding("YOU", true, 1, 2, 2f, true, 50000L, 0xFF31D5DE.toInt(), isTeammate = false),
        RaceStanding("Marco", false, 2, 2, 2f, true, 51500L, 0xFFEB3D38.toInt(), isTeammate = false)
    )

    private fun standingsLoss1v1(): List<RaceStanding> = listOf(
        RaceStanding("Marco", false, 1, 2, 2f, true, 50000L, 0xFFEB3D38.toInt(), isTeammate = false),
        RaceStanding("YOU", true, 2, 2, 2f, true, 51500L, 0xFF31D5DE.toInt(), isTeammate = false)
    )

    @Test
    fun tournamentIsStrictlyOneVsOneWithNoTeammate() {
        val state = TournamentManager.createNewTournament()
        val teams = TournamentManager.defaultTeams()
        assertEquals(8, teams.size)
        assertTrue(teams.all { it.memberB.isEmpty() })
        assertTrue(teams.none { it.memberA == "Maya" || it.memberB == "Maya" })
        assertEquals(4, state.qfMatches.size)
    }

    @Test
    fun fullChampionshipRunAdvancesAcrossThreeDistinctTracks() {
        var state = TournamentManager.createNewTournament()
        assertEquals(4, state.qfMatches.size)
        assertEquals(TournamentRound.QUARTER_FINAL, state.currentRound)
        assertEquals(2, checkNotNull(TournamentManager.activePlayerMatch(state)).trackId) // Nile

        // Win Quarter-Final 1v1
        state = TournamentManager.resolvePlayerMatch(state, standingsWin1v1(), seed = 10)
        assertEquals(TournamentRound.SEMI_FINAL, state.currentRound)
        assertEquals(2, state.sfMatches.size)
        assertTrue(state.qfMatches.all { it.completed && it.scoreA + it.scoreB == 1 })
        assertEquals(8, checkNotNull(TournamentManager.activePlayerMatch(state)).trackId) // Japan
        assertEquals(TournamentManager.QF_WIN_COINS, state.coinsEarnedTotal)
        assertTrue(checkNotNull(state.lastSummary).won)
        assertEquals(1, checkNotNull(state.lastSummary).playerScore)
        assertEquals(0, checkNotNull(state.lastSummary).opponentScore)

        // Win Semi-Final 1v1
        state = TournamentManager.resolvePlayerMatch(state, standingsWin1v1(), seed = 20)
        assertEquals(TournamentRound.FINAL, state.currentRound)
        assertNotNull(state.finalMatch)
        assertTrue(state.sfMatches.all { it.completed && it.scoreA + it.scoreB == 1 })
        assertEquals(10, checkNotNull(TournamentManager.activePlayerMatch(state)).trackId) // Four Seasons

        // Win Final -> Trophy & 4,000-coin bonus!
        state = TournamentManager.resolvePlayerMatch(state, standingsWin1v1(), seed = 30)
        assertTrue(state.championWon)
        assertFalse(state.playerEliminated)
        assertTrue(checkNotNull(state.lastSummary).championTrophy)
        assertNull(TournamentManager.activePlayerMatch(state))
        assertEquals(
            TournamentManager.QF_WIN_COINS + TournamentManager.SF_WIN_COINS + TournamentManager.CHAMPION_BONUS_COINS,
            state.coinsEarnedTotal
        )
    }

    @Test
    fun losingQuarterFinalEliminatesPlayerWithConsolationCoins() {
        var state = TournamentManager.createNewTournament()
        state = TournamentManager.resolvePlayerMatch(state, standingsLoss1v1(), seed = 7)
        assertTrue(state.playerEliminated)
        assertFalse(state.championWon)
        assertEquals(TournamentManager.QF_EXIT_COINS, state.coinsEarnedTotal)
        assertFalse(checkNotNull(state.lastSummary).won)
        assertEquals(0, checkNotNull(state.lastSummary).playerScore)
        assertEquals(1, checkNotNull(state.lastSummary).opponentScore)
        assertNull(TournamentManager.activePlayerMatch(state))
    }

    @Test
    fun losingSemiFinalAndFinalEliminatePlayerWithCorrectCoins() {
        var semiState = TournamentManager.createNewTournament()
        semiState = TournamentManager.resolvePlayerMatch(semiState, standingsWin1v1(), seed = 3)
        semiState = TournamentManager.resolvePlayerMatch(semiState, standingsLoss1v1(), seed = 4)
        assertTrue(semiState.playerEliminated)
        assertFalse(semiState.championWon)
        assertEquals(TournamentManager.QF_WIN_COINS + TournamentManager.SEMI_EXIT_COINS, semiState.coinsEarnedTotal)
        assertNull(TournamentManager.activePlayerMatch(semiState))

        var finalState = TournamentManager.createNewTournament()
        finalState = TournamentManager.resolvePlayerMatch(finalState, standingsWin1v1(), seed = 5)
        finalState = TournamentManager.resolvePlayerMatch(finalState, standingsWin1v1(), seed = 6)
        finalState = TournamentManager.resolvePlayerMatch(finalState, standingsLoss1v1(), seed = 7)
        assertTrue(finalState.playerEliminated)
        assertFalse(finalState.championWon)
        assertEquals(
            TournamentManager.QF_WIN_COINS + TournamentManager.SF_WIN_COINS + TournamentManager.FINALIST_COINS,
            finalState.coinsEarnedTotal
        )
        assertNull(TournamentManager.activePlayerMatch(finalState))
    }
}
