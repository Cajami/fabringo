package com.fabringo.mobile

import org.junit.Assert.*
import org.junit.Test

class PlayerTest {
    private fun card(vararg changes: Pair<Int, Int>): BingoCard {
        val numbers = MutableList(25) { it % 5 * 15 + it / 5 + 1 }
        numbers[FreeCell] = 0
        for ((cell, number) in changes) numbers[cell] = number
        return BingoCard(numbers)
    }

    @Test fun sameNumberAcrossRowsAndOldMixedMarks() {
        val cards = listOf(card(1 to 23).toggle(1), card(), card(21 to 23))
        val marked = Session.Player(cards).toggleNumber(2, 21)
        assertEquals(listOf(setOf(1), emptySet(), setOf(21)), marked.cards.map { it.marks })
        val cleared = marked.toggleNumber(0, 1)
        assertTrue(cleared.cards.all { it.marks.isEmpty() })
        assertEquals(cards.map { it.qrText }, cleared.cards.map { it.qrText })
    }

    @Test fun fifthTicketStaysFifthOnWinPatternChangeAndUndo() {
        val cards = (6..10).map { card(0 to it) }
        val game = Session.Player(cards, Pattern.Corners)
        val marked = game.toggleNumber(4, 0)
        val original = cards.map { it.qrText }
        assertEquals(original, marked.cards.map { it.qrText })
        val won = listOf(4, 20, 24).fold(marked) { state, pos -> state.toggleNumber(1, pos) }
        assertEquals(0, won.cards[4].remaining(won.pattern))
        assertEquals(original, won.cards.map { it.qrText })
        assertEquals(original, won.copy(pattern = Pattern.ColumnI).cards.map { it.qrText })
        assertEquals(original, won.toggleNumber(4, 0).cards.map { it.qrText })
        assertEquals(game, marked.toggleNumber(4, 0))
    }

    @Test fun numberedCenterAndFreeSpace() {
        val game = Session.Player(listOf(card(), card(12 to 38), card(2 to 38)), Pattern.ColumnN)
        assertSame(game, game.toggleNumber(0, FreeCell))
        val marked = game.toggleNumber(1, FreeCell)
        assertEquals(listOf(4, 4, 3), marked.cards.map { it.remaining(game.pattern) })
        assertEquals(game, marked.toggleNumber(2, 2))
    }

    @Test fun sharedTapCompletesTwoRemoteCardsAndUndoRemovesBothWins() {
        val cards = (6..15).map { card(0 to it) }.toMutableList()
        for (i in listOf(7, 9)) cards[i] = cards[i].copy(marks = setOf(0, 4, 20))
        val game = Session.Player(cards, Pattern.Corners)
        val marked = game.toggleNumber(1, 24)
        assertEquals(listOf(7, 9), marked.winners)
        assertTrue(marked.copy(pattern = Pattern.Full).winners.isEmpty())
        assertEquals(game, marked.toggleNumber(9, 24))
        assertEquals(Pattern.Corners, marked.replay().pattern)
        assertTrue(marked.replay().editable)
        assertEquals(cards.map { it.qrText }, marked.replay().cards.map { it.qrText })
    }

    @Test fun editOnlyUnmarkedCardsWithinLimits() {
        val first = card()
        val one = Session.Player(listOf(first), Pattern.X)
        assertSame(one, one.removeCard(first))
        assertSame(one, one.addCards(listOf(first)))
        val extra = generateCards(9, one.cards)
        val full = one.addCards(extra)
        assertEquals(10, full.cards.distinctBy { it.qrText }.size)
        assertSame(full, full.addCards(listOf(card(0 to 9))))
        val reduced = full.removeCard(extra.first())
        assertEquals(one.cards + extra.drop(1), reduced.cards)
        val playing = reduced.toggleNumber(0, 0)
        assertFalse(playing.editable)
        assertSame(playing, playing.removeCard(first))
        assertSame(playing, playing.addCards(extra.take(1)))
        assertEquals(reduced.cards + extra.first(), playing.toggleNumber(0, 0).addCards(extra.take(1)).cards)
    }
}
