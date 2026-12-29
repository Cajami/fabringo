package com.fabringo.mobile

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class HostTest {
    @Test fun completeReadingSurvivesBriefOcrDropButNotAnotherCard() {
        val readings = StableReadings()
        assertNull(readings.observe("a", 24, 100))
        assertNull(readings.observe(null, 23, 300))
        assertEquals("a", readings.observe("a", 24, 500))
        assertNull(readings.observe("b", 24, 600))
        assertNull(readings.observe(null, 0, 700))
        assertNull(readings.observe("b", 24, 800))
        assertNull(readings.observe("b", 24, 2200))
    }

    @Test fun paperCardRoundTripsThroughPlayerQrAndHost() {
        val text = "08263751740123324762072700596412213356730417364875"
        val card = (reviewCardScan(text, emptyList()) as CardScan.Ready).card
        assertEquals(0, card.numbers[FreeCell])
        assertEquals(text, card.qrText)
        val batch = listOf(card.qrText)
        assertEquals(CardScan.Duplicate, reviewCardScan(text, batch))
        assertEquals(CardScan.Invalid, reviewCardScan("1402", batch))
        val next = generateCards(1, listOf(card)).single().qrText
        assertTrue(reviewCardScan(next, batch) is CardScan.Ready)
        assertEquals(CardScan.Limit, reviewCardScan(next, List(MaxCards) { text }))
        val host = Session.Host(Pattern.Corners, false, called = listOf(8, 74, 4))
        assertEquals(listOf(75), host.checkCard(card.qrText)!!.missing)
        assertTrue(host.copy(called = host.called + 75).checkCard(card.qrText)!!.won)
    }

    @Test fun tvCodesAndStateAreSeparateFromPlayerCards() {
        val code = "ABCD2345"
        assertEquals(code, tvCode("FABRINGO-TV:$code"))
        assertEquals(code, tvCode("abcd 2345"))
        assertNull(tvCode("ABCD234"))
        assertNull(tvCode("ABCD23456"))
        assertNull(tvCode("ABCD01OI"))
        for (length in 0..8) {
            val value = code.take(length)
            val formatted = TvCodeGroups.filter(androidx.compose.ui.text.AnnotatedString(value))
            assertEquals("ABCD 2345".take(if (length > 4) length + 1 else length), formatted.text.text)
            for (i in 0..length) with(formatted.offsetMapping) {
                assertEquals(i, transformedToOriginal(originalToTransformed(i)))
            }
        }
        assertNull(tvCode("0".repeat(50)))
        assertNull(tvCode("ABCDEFGH/3456789"))
        assertNull(tvCode("../rooms"))
        val host = Session.Host(Pattern.X, true, called = listOf(1, 75))
        val state = host.tvState(HostSettings(musicEnabled = false), "sync", 1)
        assertEquals("0175", state["called"])
        assertEquals(0, state["music"])
        assertEquals(setOf("rev","time","called","pattern","filtered","voice","music","urn","event"), state.keys)
    }

    private val free = "02203148610321324962102300506311274159721230456075"
    private val numeric = "06194354611127314768032038566909173557670524395362"

    @Test fun tvSharesCardOnlyDuringReview() {
        val host = Session.Host(Pattern.X, false)
        for (text in listOf(free, numeric)) {
            val card = host.checkCard(text)!!.card
            assertEquals(text, host.tvState(HostSettings(), "more", 1, card)["card"])
            for (event in listOf("sync", "check", "waiting", "ball")) {
                assertFalse("card" in host.tvState(HostSettings(), event, 2, card))
            }
        }
    }

    @Test fun reviewAudioUsesOnlyMissingPatternNumbers() {
        val host = Session.Host(Pattern.ColumnB, true)
        val numbers = listOf(2, 3, 10, 11, 12)
        listOf("winner", "one", "two", "three", "more", "more").forEachIndexed { count, clip ->
            val result = host.copy(called = numbers.drop(count)).checkCard(free)
            assertEquals(clip, result?.reviewClip(host.pool))
        }
        assertNull(host.checkCard("invalid")?.reviewClip(host.pool))
        val card = requireNotNull(decodeCardQr(numeric))
        assertEquals("more", CardCheck(card, listOf(38)).reviewClip(host.pool))
    }

    @Test fun drawConsumesEveryPoolWithoutRepeatingOrBlocking() {
        val random = Random(530)
        for (pattern in Pattern.entries) for (filtered in listOf(true, false)) {
            for (limit in listOf(true, false)) repeat(20) {
                var host = Session.Host(pattern, filtered, limitStreaks = limit)
                val remaining = host.pool.toMutableSet()
                while (remaining.isNotEmpty()) {
                    val n = requireNotNull(host.nextBall(random))
                    if (limit && host.called.size >= 2 && remaining.any { ballLetter(it) != ballLetter(n) }) {
                        assertFalse(host.called.takeLast(2).all { ballLetter(it) == ballLetter(n) })
                    }
                    assertTrue(remaining.remove(n))
                    host = host.copy(called = host.called + n)
                }
                assertNull(host.nextBall(random))
            }
        }
    }

    @Test fun streakLimitIsOptionalAndDoesNotBlockASingleColumn() {
        val host = Session.Host(Pattern.Full, false, called = listOf(12, 14))
        val random = Random(15)
        repeat(200) { assertTrue(host.nextBall(random)!! > 15) }
        assertTrue((1..200).any { host.copy(limitStreaks = false).nextBall(random)!! <= 15 })
        assertTrue(host.copy(pattern = Pattern.ColumnB, filtered = true).nextBall(random)!! <= 15)
    }

    @Test fun checkAllPatternsWithFreeAndNumericCenters() {
        for (qr in listOf(free, numeric)) for (pattern in Pattern.entries) {
            val card = requireNotNull(decodeCardQr(qr))
            val required = pattern.cells.map { card.numbers[it] }.filter { it != 0 }
            val host = Session.Host(pattern, false, called = required)
            val winner = requireNotNull(host.checkCard(qr))
            assertTrue(winner.won)
            assertEquals(card.numbers, winner.card.numbers)
            for (n in required) {
                val result = requireNotNull(host.copy(called = (1..75).toList() - n).checkCard(qr))
                assertFalse(result.won)
                assertEquals(listOf(n), result.missing)
            }
        }
    }

    @Test fun checkOnlyCalledBallsAndRejectMalformedCards() {
        val host = Session.Host(Pattern.Corners, false, called = listOf(2, 61, 12, 75, 20))
        assertTrue(host.checkCard(free)!!.won)
        assertEquals(setOf(0, 1, 4, 12, 20, 24), host.checkCard(free)!!.card.marks)
        assertNull(host.checkCard("invalid"))
        assertNull(host.checkCard("00" + free.drop(2)))
        assertNull(host.checkCard("03" + free.drop(2)))
        assertNull(host.checkCard("45" + free.drop(2)))
    }

    @Test fun filteredCenterCannotWinWithoutItsNumber() {
        for (pattern in listOf(Pattern.H, Pattern.X)) {
            val host = Session.Host(pattern, true, called = pattern.ballPool(true))
            assertEquals(listOf(38), host.checkCard(numeric)!!.missing)
            assertTrue(host.checkCard(free)!!.won)
        }
    }

    @Test fun playerProgressUsesOnlyTheChosenPattern() {
        for (qr in listOf(free, numeric)) {
            val card = requireNotNull(decodeCardQr(qr))
            for (pattern in Pattern.entries) {
                val required = pattern.cells.filter { card.numbers[it] != 0 }
                val unrelated = card.numbers.indices.filter { it !in pattern.cells }.toSet()
                var playing = card.copy(marks = unrelated)
                assertEquals(required.size, playing.remaining(pattern))
                for (position in required) playing = playing.toggle(position)
                assertEquals(0, playing.remaining(pattern))
                assertEquals(1, playing.toggle(required.last()).remaining(pattern))
            }
        }
    }

    @Test fun changingPlayerPatternPreservesMarksAndQr() {
        val card = requireNotNull(decodeCardQr(free)).copy(marks = Pattern.Corners.cells)
        val player = Session.Player(listOf(card))
        assertEquals(20, player.cards.first().remaining(player.pattern))
        val corners = player.copy(pattern = Pattern.Corners)
        assertEquals(0, corners.cards.first().remaining(corners.pattern))
        assertEquals(free, corners.cards.first().qrText)
        assertEquals(player.cards, corners.cards)
    }

    @Test fun musicSwitchPreservesVolumeAndMigratesLegacySilence() {
        val defaults = HostSettings()
        assertTrue(defaults.musicEnabled)
        val silent = defaults.restoreMusic(0)
        assertFalse(silent.musicEnabled)
        assertEquals(20, silent.musicVolume)
        val muted = defaults.restoreMusic(37, false).updatedFrom(defaults.newGame())
        assertFalse(muted.musicEnabled)
        assertEquals(37, muted.copy(musicEnabled = true).musicVolume)
        assertTrue(defaults.restoreMusic(1).musicEnabled)
    }

    @Test fun musicVolumeIsIndependentOfVoiceAndUrn() {
        val initial = HostSettings()
        assertEquals(20, initial.musicVolume)
        for (level in listOf(1, 45, 100)) {
            val saved = initial.copy(musicVolume = level, urnSound = false)
                .updatedFrom(initial.newGame().copy(voice = Voice.Camila, called = listOf(5)))
            assertEquals(level, saved.musicVolume)
            assertFalse(saved.urnSound)
            assertEquals(Voice.Camila, saved.voice)
        }
    }

    @Test fun urnSoundDefaultsOnAndStaysMutedAcrossDrawsAndNewGames() {
        val defaults = HostSettings()
        assertTrue(defaults.urnSound)
        val muted = defaults.copy(urnSound = false)
        val game = muted.newGame().copy(called = listOf(11), voice = Voice.Jorge)
        val saved = muted.updatedFrom(game)
        assertFalse(saved.urnSound)
        assertFalse(saved.updatedFrom(saved.newGame()).urnSound)
        assertEquals(game.voice, saved.voice)
    }

    @Test fun hostPreferencesNeverCarryOverDraws() {
        val settings = HostSettings(musicVolume = 37)
        for (voice in Voice.entries) {
            val game = Session.Host(Pattern.H, true, 10, listOf(1, 17), voice, false)
            val saved = settings.updatedFrom(game)
            assertEquals(37, saved.musicVolume)
            assertEquals(game.copy(called = emptyList()), saved.newGame())
            assertNull(saved.copy(interval = null).newGame().interval)
        }
    }
}
