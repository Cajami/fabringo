package com.fabringo.mobile

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PlayerFlowTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val game = mutableStateOf<Session?>(null)

    // In-memory game. The phone's saved game and preferences stay untouched.
    private fun open(initial: Session): StateRestorationTester {
        game.value = initial
        val application = ui.activity.application
        val restoration = StateRestorationTester(ui)
        restoration.setContent {
            MaterialTheme {
                Fabringo(game.value, true, false, remember { TvLink(application) {} }, HostSettings(), {},
                    { game.value = it }, { index, cell -> game.value = player().toggleNumber(index, cell) },
                    {}, {}, {})
            }
        }
        return restoration
    }

    private fun player() = game.value as Session.Player

    private fun nearWins(count: Int) = (0 until count).map { i ->
            val numbers = MutableList(25) { it % 5 * 15 + it / 5 + 1 }
            numbers[FreeCell] = 0
            numbers[1] = 21 + i
            if (i == 1) numbers[5] = 7
            if (i == 7 || i == 9) {
                numbers[0] = 7
                BingoCard(numbers, setOf(4, 20, 24))
            } else BingoCard(numbers)
        }
    @Test fun singleWinnerFitsAndRestoresQr() {
        val restoration = open(Session.Player(nearWins(9), Pattern.Corners))
        ui.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        ui.onNodeWithText("7").performClick()
        ui.onNodeWithText("¡Bingo! Cartilla 8").assertIsDisplayed()
        val ticket = ui.onNodeWithTag("player-card-7").fetchSemanticsNode()
        assertTrue("Cartilla recortada en alto", ticket.boundsInRoot.height >= ticket.size.height - 1)
        assertTrue("Cartilla recortada en ancho", ticket.boundsInRoot.width >= ticket.size.width - 1)
        ui.onNode(hasContentDescription("Ampliar código QR de la cartilla") and
            hasAnyAncestor(hasTestTag("player-card-7"))).performClick()
        restoration.emulateSavedInstanceStateRestore()
        ui.onNodeWithText("QR de la cartilla 8").assertIsDisplayed()
        ui.onNodeWithText("Cerrar").performClick()
        ui.onNodeWithText("¡Bingo! Cartilla 8").assertIsDisplayed()
    }

    @Test fun sharedNumberBringsWinnersIntoViewAndReplayKeepsCards() {
        val cards = nearWins(10)
        open(Session.Player(cards, Pattern.Corners))
        ui.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        ui.onNodeWithText("7").performClick()
        ui.onNodeWithText("¡Bingo! 2 cartillas ganadoras").assertIsDisplayed()
        ui.onNodeWithText("Cartilla 8 de 10").assertIsDisplayed()
        ui.onNodeWithText("Ver otra ›").performClick()
        ui.onNodeWithText("Cartilla 10 de 10").assertIsDisplayed()
        ui.onNodeWithText("Terminar").performClick()
        ui.onNodeWithText("Seguir jugando").performScrollTo().performClick()
        ui.onNodeWithText("¡Bingo! 2 cartillas ganadoras").assertIsDisplayed()
        ui.onNodeWithText("Terminar").performClick()
        ui.onNodeWithText("Jugar de nuevo").performClick()
        ui.onNodeWithText("Cartilla 1 de 10").assertIsDisplayed()
        ui.runOnIdle { assertEquals(Session.Player(cards.map { it.copy(marks = emptySet()) }, Pattern.Corners), player()) }
    }

    @Test fun addSwipeDeleteAndReturnToPlayer() {
        open(Session.Player(generateCards(1)))
        ui.onNodeWithText("1 cartilla ▾").performClick()
        ui.onNodeWithText("Eliminar cartillas").assertIsNotEnabled()
        ui.onNodeWithText("Agregar cartillas").performClick()
        ui.onNodeWithContentDescription("Añadir una cartilla").performClick()
        ui.onNodeWithText("Agregar 2 cartillas").performClick()
        ui.onNodeWithText("3 cartillas ▾").performClick()
        ui.onNodeWithText("Eliminar cartillas").performClick()
        ui.onNodeWithContentDescription("Eliminar cartilla 2").performClick()
        ui.onNodeWithText("Cartilla 2").performTouchInput { swipeLeft() }
        ui.onNodeWithText("1 cartilla ▾").assertIsDisplayed()
        ui.onNodeWithText("Terminar").performClick()
        ui.onNodeWithText("Terminar la partida").performClick()
        ui.onNodeWithText("Cartillas nuevas").assertIsDisplayed()
    }

    @Test fun hostReturnsToSetupWithoutTV() {
        open(HostSettings().newGame())
        ui.onNodeWithText("Terminar").performClick()
        ui.onAllNodesWithText("Terminar").onLast().performClick()
        ui.onNodeWithText("Comenzar el bingo").assertIsDisplayed()
    }
}
