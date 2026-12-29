package com.fabringo.mobile

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

internal const val FreeCell = 12
internal const val MaxCards = 10
internal const val BallCount = 75
internal val BingoLetters = "BINGO"
internal val DrawIntervals = listOf(5, 10, 15, 20, 30)

internal enum class Pattern(val label: String, val cells: Set<Int>) {
    Full("Cartón lleno", (0 until 25).toSet()),
    ColumnB("Columna B", columnCells(0)),
    ColumnI("Columna I", columnCells(1)),
    ColumnN("Columna N", columnCells(2)),
    ColumnG("Columna G", columnCells(3)),
    ColumnO("Columna O", columnCells(4)),
    H("Letra H", columnCells(0) + columnCells(4) + (10..14)),
    Corners("Cuatro esquinas", setOf(0, 4, 20, 24)),
    X("Letra X", (0..4).flatMap { listOf(it * 6, 4 + it * 4) }.toSet()),
    Plus("Más (+)", columnCells(2) + (10..14)),
    O("Letra O", columnCells(0) + columnCells(4) + (0..4) + (20..24)),
    Diamond("Diamante", (0 until 25).filter {
        kotlin.math.abs(it / 5 - 2) + kotlin.math.abs(it % 5 - 2) <= 2
    }.toSet());

    val requiredColumns: Set<Int> = cells.filter { it != FreeCell }.map { it % 5 }.toSet()

    fun ballPool(filtered: Boolean): List<Int> = (1..BallCount).filter {
        !filtered || (it - 1) / 15 in requiredColumns
    }
}

private fun columnCells(column: Int) = (0..4).map { it * 5 + column }.toSet()

internal fun ballLetter(number: Int): Char = BingoLetters[(number - 1) / 15]

internal sealed interface Session {
    data class Host(
        val pattern: Pattern,
        val filtered: Boolean,
        val interval: Int? = null,
        val called: List<Int> = emptyList(),
        val voice: Voice = Voice.Alex,
        val limitStreaks: Boolean = true,
    ) : Session {
        val pool: List<Int> get() = pattern.ballPool(filtered)
    }

    data class Player(val cards: List<BingoCard>, val pattern: Pattern = Pattern.Full) : Session {
        val editable get() = cards.all { it.marks.isEmpty() }
        val winners get() = cards.indices.filter { cards[it].remaining(pattern) == 0 }

        fun replay() = copy(cards = cards.map { it.copy(marks = emptySet()) })

        fun addCards(extra: List<BingoCard>): Player {
            if (!editable || extra.isEmpty() || cards.size + extra.size > MaxCards) return this
            val combined = cards + extra
            if (combined.distinctBy { it.numbers }.size != combined.size) return this
            return copy(cards = combined)
        }

        fun removeCard(card: BingoCard): Player =
            if (editable && cards.size > 1) copy(cards = cards - card) else this

        fun toggleNumber(index: Int, position: Int): Player {
            val source = cards[index]
            val number = source.numbers[position]
            if (number == 0) return this
            val mark = position !in source.marks
            return copy(cards = cards.map { card ->
                val cell = card.numbers.indexOf(number)
                if (cell >= 0 && (cell in card.marks) != mark) card.toggle(cell) else card
            })
        }
    }
}

internal fun Session.Host.nextBall(random: kotlin.random.Random = kotlin.random.Random.Default): Int? {
    val remaining = pool - called.toSet()
    if (limitStreaks && called.size >= 2) {
        val last = ballLetter(called.last())
        if (ballLetter(called[called.lastIndex - 1]) == last) {
            remaining.filter { ballLetter(it) != last }.randomOrNull(random)?.let { return it }
        }
    }
    return remaining.randomOrNull(random)
}

internal data class CardCheck(val card: BingoCard, val missing: List<Int>) {
    val won get() = missing.isEmpty()
}

internal fun Session.Host.checkCard(text: String): CardCheck? {
    val card = decodeCardQr(text) ?: return null
    val history = called.toSet()
    val covered = card.numbers.indices.filterTo(mutableSetOf()) {
        card.numbers[it] == 0 || card.numbers[it] in history
    }
    val missing = (pattern.cells - covered).map { card.numbers[it] }
    return CardCheck(card.copy(marks = covered), missing)
}

internal data class BingoCard(val numbers: List<Int>, val marks: Set<Int> = emptySet()) {
    val qrText: String get() = numbers.joinToString("") { it.toString().padStart(2, '0') }
    fun remaining(pattern: Pattern): Int = pattern.cells.count { numbers[it] != 0 && it !in marks }

    fun toggle(position: Int): BingoCard = copy(
        marks = if (position in marks) marks - position else marks + position,
    )
}

internal sealed interface CardScan {
    data class Ready(val card: BingoCard) : CardScan
    data object Invalid : CardScan
    data object Duplicate : CardScan
    data object Limit : CardScan
}

internal fun decodeCardQr(text: String): BingoCard? {
    if (text.length != 50 || text.any { it !in '0'..'9' }) return null
    val numbers = text.chunked(2).map(String::toInt)
    val nonzero = numbers.filter { it != 0 }
    if (nonzero.size != nonzero.toSet().size) return null
    val valid = numbers.withIndex().all { (index, number) ->
        val first = 1 + (index % 5) * 15
        (number == 0 && index == FreeCell) || number in first..(first + 14)
    }
    return if (valid) BingoCard(numbers) else null
}

internal fun reviewCardScan(text: String, accepted: Collection<String>): CardScan {
    val card = decodeCardQr(text) ?: return CardScan.Invalid
    if (card.qrText in accepted) return CardScan.Duplicate
    if (accepted.size >= MaxCards) return CardScan.Limit
    return CardScan.Ready(card)
}

internal fun generateCards(count: Int, existing: List<BingoCard> = emptyList()): List<BingoCard> {
    require(count in 1..(MaxCards - existing.size))
    val excluded = existing.map { it.numbers }.toSet()
    val issued = linkedSetOf<List<Int>>()
    while (issued.size < count) {
        val columns = (0..4).map { column ->
            (column * 15 + 1..column * 15 + 15).shuffled().take(5)
        }
        val numbers = List(25) { position ->
            if (position == FreeCell) 0 else columns[position % 5][position / 5]
        }
        if (numbers !in excluded) issued += numbers
    }
    return issued.map { BingoCard(it) }
}

internal data class HostSettings(
    val pattern: Pattern = Pattern.Full,
    val filtered: Boolean = false,
    val interval: Int? = null,
    val voice: Voice = Voice.Alex,
    val limitStreaks: Boolean = true,
    val urnSound: Boolean = true,
    val musicVolume: Int = 20,
    val musicEnabled: Boolean = true,
) {
    fun restoreMusic(volume: Int, enabled: Boolean = volume > 0) = copy(
        musicEnabled = enabled,
        musicVolume = if (volume == 0) 20 else volume.coerceIn(1, 100),
    )

    fun newGame() = Session.Host(pattern, filtered, interval, voice = voice, limitStreaks = limitStreaks)

    fun updatedFrom(game: Session.Host) = copy(
        pattern = game.pattern, filtered = game.filtered, interval = game.interval,
        voice = game.voice, limitStreaks = game.limitStreaks,
    )
}

internal class SessionStore(context: Context) {
    private val preferences = context.getSharedPreferences("fabringo", Context.MODE_PRIVATE)

    var compactCards: Boolean
        get() = preferences.getBoolean("player_compact", false)
        set(value) { preferences.edit { putBoolean("player_compact", value) } }

    fun hostSettings() = HostSettings(
        pattern = Pattern.entries.find { it.name == preferences.getString("host_pattern", null) } ?: Pattern.Full,
        filtered = preferences.getBoolean("host_filtered", false),
        interval = preferences.getInt("host_interval", 0).takeIf { it in DrawIntervals },
        voice = Voice.restore(preferences.getString("host_voice", null).orEmpty()),
        limitStreaks = preferences.getBoolean("host_limit", true),
        urnSound = preferences.getBoolean("host_urn_sound", true),
    ).let { settings ->
        val volume = preferences.getInt("host_music_volume", settings.musicVolume)
        settings.restoreMusic(volume, preferences.getBoolean("host_music_enabled", volume > 0))
    }

    fun saveSettings(settings: HostSettings) {
        preferences.edit {
            putString("host_pattern", settings.pattern.name)
            putBoolean("host_filtered", settings.filtered)
            putInt("host_interval", settings.interval ?: 0)
            putString("host_voice", settings.voice.name)
            putBoolean("host_limit", settings.limitStreaks)
            putBoolean("host_urn_sound", settings.urnSound)
            putInt("host_music_volume", settings.musicVolume)
            putBoolean("host_music_enabled", settings.musicEnabled)
        }
    }

    fun load(): Session? {
        val saved = preferences.getString("active_session", null) ?: return null
        return runCatching {
            val json = JSONObject(saved)
            when (json.getString("role")) {
                "host" -> {
                    val pattern = Pattern.valueOf(json.getString("pattern"))
                    val filtered = json.getBoolean("filtered")
                    val pool = pattern.ballPool(filtered).toSet()
                    Session.Host(
                        pattern,
                        filtered,
                        json.optInt("interval").takeIf { it in DrawIntervals },
                        json.getJSONArray("called").integers().filter { it in pool }.distinct(),
                        Voice.restore(json.optString("voice")),
                        json.optBoolean("limitStreaks", false),
                    )
                }
                "player" -> {
                    val cards = json.getJSONArray("cards")
                    val pattern = Pattern.entries.find { it.name == json.optString("pattern") } ?: Pattern.Full
                    Session.Player(List(cards.length()) { index ->
                        val card = cards.getJSONObject(index)
                        BingoCard(card.getJSONArray("numbers").integers(), card.getJSONArray("marks").integers().toSet())
                    }, pattern)
                }
                else -> null
            }
        }.getOrNull()
    }

    fun save(session: Session?) {
        val json = when (session) {
            is Session.Host -> JSONObject()
                .put("role", "host").put("pattern", session.pattern.name)
                .put("filtered", session.filtered).put("interval", session.interval ?: 0)
                .put("voice", session.voice.name)
                .put("limitStreaks", session.limitStreaks)
                .put("called", JSONArray(session.called))
            is Session.Player -> JSONObject().put("role", "player").put("pattern", session.pattern.name).put("cards", JSONArray(
                session.cards.map { card ->
                    JSONObject().put("numbers", JSONArray(card.numbers)).put("marks", JSONArray(card.marks.toList()))
                },
            ))
            null -> null
        }
        preferences.edit {
            if (json == null) remove("active_session") else putString("active_session", json.toString())
        }
    }
}

private fun JSONArray.integers(): List<Int> = List(length(), ::getInt)
