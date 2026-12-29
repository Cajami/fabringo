package com.fabringo.mobile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlin.math.floor
import kotlinx.coroutines.launch

private val TicketShape = RoundedCornerShape(18.dp)
private val CellShape = RoundedCornerShape(6.dp)
private val CompletedCellGold = Color(0xFF996600)
private val MarkInk = Color(0xFF2B0E1B).copy(alpha = .30f)
private val ScannedCardsSaver = listSaver<List<String>, String>(save = { it }, restore = { it })
private data class TicketPalette(val rim: Color, val paper: Color, val marked: Color)

private val TicketColors = listOf(
    TicketPalette(Color(0xFFB22B4D), Color(0xFFFFF0EB), Color(0xFFAA3050)),
    TicketPalette(Color(0xFF267253), Color(0xFFF0F8E9), Color(0xFF2F6D55)),
    TicketPalette(Color(0xFFA65A1C), Color(0xFFFFF2D8), Color(0xFF965624)),
)



internal val BoxWithConstraintsScope.hasRoomForPlayerColumns: Boolean
    get() = maxWidth >= 520.dp && maxWidth > maxHeight

@Composable
internal fun ScanConfirmation(card: BingoCard, count: Int, duplicate: Boolean = false, done: () -> Unit) {
    val scale = remember(card) { Animatable(1f) }
    LaunchedEffect(card) {
        kotlinx.coroutines.delay(if (duplicate) 1100 else 850)
        scale.animateTo(0f, tween(if (duplicate) 220 else 350))
        done()
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Navy.copy(alpha = .88f * scale.value)),
        contentAlignment = Alignment.Center,
    ) {
        val height = ((maxHeight - 118.dp) / 5).coerceIn(28.dp, 48.dp)
        Column(
            Modifier.widthIn(max = minOf(342.dp, maxWidth * .88f)).graphicsLayer {
                if (duplicate) {
                    alpha = scale.value
                } else {
                    scaleX = scale.value
                    scaleY = scale.value
                    alpha = (scale.value * 2).coerceAtMost(1f)
                }
            },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!duplicate) {
                Text("✓ ¡Cartilla leída!", color = Color(0xFF78F0BF), fontSize = 24.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Box(contentAlignment = Alignment.Center) {
                Ticket(card, count - 1, compact = true, minCellHeight = height)
                if (duplicate) {
                    Box(Modifier.matchParentSize().background(Color(0xDC240A1B), TicketShape)
                        .border(3.dp, Color(0xFFFF6475), TicketShape))
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Canvas(Modifier.size(64.dp)) {
                            drawCircle(Color(0xFFCC203C))
                            val inset = size.width * .31f
                            val end = size.width - inset
                            drawLine(Color.White, Offset(inset, inset), Offset(end, end), 6.dp.toPx(), StrokeCap.Round)
                            drawLine(Color.White, Offset(inset, end), Offset(end, inset), 6.dp.toPx(), StrokeCap.Round)
                        }
                        Text("CARTILLA\nREPETIDA", color = Color.White, fontWeight = FontWeight.Black,
                            fontSize = 36.sp, lineHeight = 38.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
                    }
                }
            }
            Text(if (duplicate) "Ya es la cartilla $count. Acerca otra." else "Cartilla $count de $MaxCards",
                color = Ice, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun PlayerSetup(onBack: () -> Unit, start: (List<BingoCard>) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        PlayerSetupContent(hasRoomForPlayerColumns, onBack, start)
    }
}

@Composable
private fun PlayerSetupContent(
    wide: Boolean,
    onBack: () -> Unit,
    start: (List<BingoCard>) -> Unit,
    existing: List<BingoCard> = emptyList(),
) {
    val adding = existing.isNotEmpty()
    val available = MaxCards - existing.size
    var quantity by rememberSaveable { mutableIntStateOf(1) }
    var scanning by rememberSaveable { mutableStateOf<ScanMode?>(null) }
    var accepted by rememberSaveable(stateSaver = ScannedCardsSaver) { mutableStateOf(emptyList<String>()) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    var duplicateIndex by rememberSaveable { mutableIntStateOf(-1) }
    var notice by rememberSaveable { mutableStateOf<String?>(null) }

    fun finishScanning() {
        scanning = null
        confirming = false
        duplicateIndex = -1
        notice = null
        if (accepted.isNotEmpty()) start(accepted.mapNotNull(::decodeCardQr))
    }
    BackHandler(scanning != null || adding) {
        if (scanning != null) finishScanning() else onBack()
    }

    scanning?.let { mode ->
        val codes = existing.map { it.qrText } + accepted
        val paused = confirming || duplicateIndex >= 0
        val action = when {
            accepted.isEmpty() -> "Cancelar escaneo"
            adding -> "Agregar a la partida"
            else -> "Empezar a jugar"
        }
        Box(Modifier.fillMaxSize()) {
            CardCamera(codes.size, wide, ::finishScanning,
                mode = mode, playerAction = action, notice = notice, paused = paused,
                onModeChange = { scanning = it; notice = null }) { text ->
                if (scanning == null || confirming || duplicateIndex >= 0) return@CardCamera
                notice = when (val scan = reviewCardScan(text, codes)) {
                    is CardScan.Ready -> {
                        accepted = accepted + scan.card.qrText
                        confirming = true
                        if (accepted.size == available) "Has llegado al máximo de $MaxCards cartillas." else null
                    }
                    CardScan.Invalid -> "QR no válido. Prueba con otra cartilla."
                    CardScan.Duplicate -> {
                        duplicateIndex = codes.indexOf(text)
                        null
                    }
                    CardScan.Limit -> "Límite de 10 cartillas."
                }
            }
            if (paused) {
                val index = if (confirming) codes.lastIndex else duplicateIndex
                val card = remember(codes[index]) { requireNotNull(decodeCardQr(codes[index])) }
                ScanConfirmation(card, index + 1, duplicate = !confirming) {
                    confirming = false
                    duplicateIndex = -1
                }
            }
        }
        return
    }

    val newCards: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier.fillMaxWidth().clip(TicketShape).background(Color(0xFF1A285A))
                .border(1.dp, Gold.copy(alpha = .68f), TicketShape).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Cartillas nuevas", color = Gold, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(if (available == 1) "Puedes agregar una cartilla más." else "Elige de 1 a $available cartillas.", color = Ice)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { quantity = (quantity - 1).coerceAtLeast(1) }, enabled = quantity > 1,
                    modifier = Modifier.size(48.dp).semantics { contentDescription = "Quitar una cartilla" },
                    contentPadding = PaddingValues(0.dp),
                ) { Text("−", fontSize = 24.sp) }
                Text(
                    quantity.toString(), color = Gold, fontSize = 34.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                OutlinedButton(
                    onClick = { quantity = (quantity + 1).coerceAtMost(available) }, enabled = quantity < available,
                    modifier = Modifier.size(48.dp).semantics { contentDescription = "Añadir una cartilla" },
                    contentPadding = PaddingValues(0.dp),
                ) { Text("+", fontSize = 24.sp) }
            }
            Button(onClick = { start(generateCards(quantity, existing)) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (!adding) "Generar cartillas" else if (quantity == 1) "Agregar 1 cartilla" else "Agregar $quantity cartillas", fontWeight = FontWeight.Bold)
            }
        }
    }

    val importCards: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier.fillMaxWidth().clip(TicketShape).background(Color(0xFF142549))
                .border(1.dp, BlueEdge, TicketShape).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Escanear cartillas", color = Gold, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Escanea una tras otra. Cada cartilla se agrega automáticamente.", color = Ice)
            if (wide) Spacer(Modifier.weight(1f))
            ScanOptions { scanning = it }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = if (wide) 8.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(if (wide) 10.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (adding) {
            Row(
                Modifier.widthIn(max = 880.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack) { Text("Volver") }
                Text("Agregar cartillas", style = MaterialTheme.typography.headlineSmall, color = Gold, fontWeight = FontWeight.Black)
            }
        } else {
            ModeHeader("Jugador", onBack, Modifier.widthIn(max = 880.dp).fillMaxWidth())
        }
        if (wide) {
            Row(
                Modifier.widthIn(max = 880.dp).fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                newCards(Modifier.weight(1f).fillMaxHeight())
                importCards(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                newCards(Modifier)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    HorizontalDivider(Modifier.weight(1f), color = BlueEdge.copy(alpha = .48f))
                    Text("o", color = Ice, style = MaterialTheme.typography.labelLarge)
                    HorizontalDivider(Modifier.weight(1f), color = BlueEdge.copy(alpha = .48f))
                }
                importCards(Modifier)
            }
        }
    }
}

@Composable
private fun PlayerTicketAndControls(
    controls: @Composable () -> Unit,
    ticket: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Row(
            Modifier.widthIn(max = 840.dp).fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier.weight(0.8f).verticalScroll(rememberScrollState()).clip(TicketShape)
                    .background(Navy).border(1.dp, BlueEdge.copy(alpha = .45f), TicketShape).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { controls() }
            Column(
                Modifier.weight(1.2f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { ticket() }
        }
    }
}

// A vertical list keeps both swipe directions free, even on a landscape phone.
@Composable
private fun RemoveCards(cards: List<BingoCard>, first: Int, done: () -> Unit, remove: (BingoCard) -> Unit) {
    val originalOrder = rememberSaveable(saver = ScannedCardsSaver) { cards.map { it.qrText } }
    val canRemove = cards.size > 1
    BackHandler { done() }
    val red = Color(0xFFB52143)
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max = 520.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Eliminar cartillas", Modifier.weight(1f), color = Gold, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            TextButton(onClick = done) { Text("Listo", color = Gold) }
        }
        Text(if (canRemove) "Desliza a un lado o toca la papelera." else "Debes conservar una cartilla.",
            color = Ice, modifier = Modifier.padding(bottom = 8.dp))
        LazyColumn(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth().weight(1f),
            state = rememberLazyListState(initialFirstVisibleItemIndex = first),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            itemsIndexed(cards, key = { _, card -> card.qrText }) { _, card ->
                val index = originalOrder.indexOf(card.qrText)
                val swipe = rememberSwipeToDismissBoxState(positionalThreshold = { it * .4f })
                LaunchedEffect(swipe.currentValue) {
                    if (swipe.currentValue != SwipeToDismissBoxValue.Settled) remove(card)
                }
                SwipeToDismissBox(
                    state = swipe,
                    gesturesEnabled = canRemove,
                    backgroundContent = {
                        Row(Modifier.fillMaxSize().clip(TicketShape).background(red).padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            repeat(2) { Icon(painterResource(R.drawable.ic_delete_card), null, tint = Color.White) }
                        }
                    },
                ) {
                    Column(Modifier.fillMaxWidth().clip(TicketShape).background(Navy)) {
                        Text("Cartilla ${index + 1}", Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            color = Color.White, fontWeight = FontWeight.Bold)
                        Box(contentAlignment = Alignment.Center) {
                            Ticket(card, index, compact = true, minCellHeight = 36.dp)
                            if (canRemove) {
                                Row(Modifier.clip(RoundedCornerShape(50)).background(red).padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Icon(painterResource(R.drawable.ic_role_next), null,
                                        Modifier.size(32.dp).graphicsLayer { scaleX = -1f }, tint = Color.White)
                                    Box(Modifier.size(64.dp).clickable(role = Role.Button) { remove(card) },
                                        contentAlignment = Alignment.Center) {
                                        Icon(painterResource(R.drawable.ic_delete_card), "Eliminar cartilla ${index + 1}",
                                            Modifier.size(40.dp), tint = Color.White)
                                    }
                                    Icon(painterResource(R.drawable.ic_role_next), null, Modifier.size(32.dp), tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Leave single-finger taps and list scrolling to the existing controls.
private fun Modifier.cardZoom(expand: Boolean, onZoom: () -> Unit) = pointerInput(expand) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var multi = false
        var factor = 1f
        var triggered = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } >= 2) multi = true
            if (multi) {
                factor *= event.calculateZoom()
                event.changes.forEach { it.consume() }
                if (!triggered && (if (expand) factor > 1.15f else factor < .85f)) {
                    triggered = true
                    onZoom()
                }
            }
        } while (event.changes.any { it.pressed })
    }
}

@Composable
internal fun PlayerGame(session: Session.Player, onEnd: () -> Unit, onMarkCard: (Int, Int) -> Unit, onChange: (Session.Player) -> Unit, store: SessionStore?) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        PlayerGameContent(session, hasRoomForPlayerColumns, onEnd, onMarkCard, onChange, store)
    }
}

@Composable
private fun PlayerGameContent(session: Session.Player, wide: Boolean, onEnd: () -> Unit, onMarkCard: (Int, Int) -> Unit, onChange: (Session.Player) -> Unit, store: SessionStore?) {
    val total = session.cards.size
    var compactView by rememberSaveable { mutableStateOf(store?.compactCards ?: false) }
    val grid = compactView && !wide && total > 1
    val columns = if (grid) 2 else 1
    var zoomed by rememberSaveable { mutableStateOf<Int?>(null) }
    var currentCard by rememberSaveable { mutableIntStateOf(0) }
    var openQr by rememberSaveable { mutableStateOf<Int?>(null) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var removing by rememberSaveable { mutableStateOf(false) }
    val winners = session.winners
    val count = if (total == 1) "1 cartilla" else "$total cartillas"
    if (adding && session.editable && total < MaxCards) {
        PlayerSetupContent(wide, onBack = { adding = false }, existing = session.cards, start = { extra ->
            adding = false
            currentCard = total
            onChange(session.addCards(extra))
        })
        return
    }
    if (removing && session.editable) {
        RemoveCards(session.cards, currentCard, done = { removing = false }) { card ->
            val updated = session.removeCard(card)
            currentCard = updated.cards.indexOf(session.cards[currentCard]).takeIf { it >= 0 }
                ?: currentCard.coerceAtMost(updated.cards.lastIndex)
            onChange(updated)
        }
        return
    }
    if (choosing) {
        Dialog(onDismissRequest = { choosing = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.padding(12.dp).widthIn(max = 600.dp), shape = TicketShape, color = Navy) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Patrón de juego", Modifier.weight(1f), color = Gold, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        TextButton(onClick = { choosing = false }) { Text("Cerrar") }
                    }
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Elige el patrón anunciado. Se aplica a todas tus cartillas y conserva tus marcas.", color = Ice)
                        PatternPicker(session.pattern) {
                            onChange(session.copy(pattern = it))
                            choosing = false
                        }
                    }
                }
            }
        }
    }
    val gameTicket: @Composable (Int, BingoCard, Modifier, Dp) -> Unit = { index, card, modifier, minCellHeight ->
        val enlarge = { currentCard = index; zoomed = index }
        Ticket(
            card = card,
            index = index,
            modifier = modifier.testTag("player-card-$index").then(if (grid) Modifier.cardZoom(true, enlarge) else Modifier),
            onEnlarge = if (grid) enlarge else null,
            footer = "Cartilla ${index + 1} de $total",
            playerPattern = session.pattern,
            compact = wide || grid,
            minCellHeight = minCellHeight,
            onQr = {
                currentCard = index
                openQr = index
            },
        ) { position ->
            currentCard = index
            onMarkCard(index, position)
        }
    }

    key(wide, grid) {
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentCard / columns)
        val scope = rememberCoroutineScope()
        var previousWinners by remember { mutableStateOf(winners) }
        var selectedWinner by remember { mutableIntStateOf(0) }
        LaunchedEffect(winners) {
            val newlyCompleted = winners.any { it !in previousWinners }
            previousWinners = winners
            selectedWinner = 0
            if (newlyCompleted) {
                listState.animateScrollToItem(winners.first() / columns)
                currentCard = winners.first()
            }
        }
        LaunchedEffect(listState) {
            snapshotFlow {
                if (!listState.isScrollInProgress) return@snapshotFlow null
                val viewport = listState.layoutInfo
                viewport.visibleItemsInfo.maxByOrNull { item ->
                    minOf(item.offset + item.size, viewport.viewportEndOffset) -
                        maxOf(item.offset, viewport.viewportStartOffset)
                }?.index
            }.collect { index -> if (index != null && currentCard / columns != index) currentCard = index * columns }
        }
        Column(
            Modifier.fillMaxSize().padding(if (wide) 0.dp else if (grid) 6.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (wide) 0.dp else if (grid) 6.dp else 12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = if (wide) 16.dp else 0.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (session.editable || (!wide && total > 1)) {
                    Box {
                        OutlinedButton(onClick = { menu = true }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                            Text("$count ▾", color = Gold, fontWeight = FontWeight.Bold)
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            if (!wide && total > 1) {
                                DropdownMenuItem(
                                    text = { Text(if (grid) "Vista de lista" else "Vista compacta") },
                                    leadingIcon = { LayoutIcon(grid) },
                                    onClick = {
                                        menu = false
                                        compactView = !grid
                                        store?.compactCards = compactView
                                    },
                                )
                            }
                            if (session.editable) {
                                DropdownMenuItem(text = { Text("Agregar cartillas") }, enabled = total < MaxCards,
                                    leadingIcon = { Icon(painterResource(R.drawable.ic_add_card), null) },
                                    onClick = { menu = false; adding = true })
                                DropdownMenuItem(text = { Text("Eliminar cartillas") }, enabled = total > 1,
                                    leadingIcon = { Icon(painterResource(R.drawable.ic_delete_card), null) },
                                    onClick = { menu = false; removing = true })
                            }
                        }
                    }
                } else {
                    Text(count, color = Gold, fontWeight = FontWeight.Bold, fontSize = if (wide) 18.sp else 15.sp)
                }
                Row(
                    Modifier.weight(1f, fill = false).heightIn(min = 48.dp).clip(TicketShape)
                        .background(Navy).border(1.dp, BlueEdge, TicketShape)
                        .clickable(role = Role.Button, onClickLabel = "Cambiar patrón") { choosing = true }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PatternGrid(session.pattern, Modifier.size(25.dp))
                    Column(Modifier.weight(1f, fill = false)) {
                        Text("Patrón", color = Ice, fontSize = 11.sp, lineHeight = 13.sp)
                        Text(session.pattern.label, color = Color.White, fontSize = 13.sp,
                            lineHeight = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("▾", color = Gold)
                }
                TextButton(onClick = onEnd) { Text("Terminar") }
            }
            if (wide) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val cardWidth = (maxWidth / 2.35f).coerceIn(252.dp, 330.dp)
                    // Reserve space for the column letters, footer, and outer margins.
                    val cellHeight = ((maxHeight - 72.dp) / 5).coerceIn(30.dp, 48.dp)
                    LazyRow(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(total) { index ->
                            gameTicket(index, session.cards[index], Modifier.width(cardWidth).verticalScroll(rememberScrollState()), cellHeight)
                        }
                    }
                }
            } else if (grid) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val cellHeight = ((maxWidth - 32.dp) / 11).coerceIn(26.dp, 44.dp)
                    LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((total + 1) / 2) { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (index in row * 2..row * 2 + 1) {
                                    if (index < total) {
                                        gameTicket(index, session.cards[index], Modifier.weight(1f), cellHeight)
                                    } else Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    items(total) { index ->
                        gameTicket(index, session.cards[index], Modifier, 48.dp)
                    }
                }
            }
            if (winners.isNotEmpty()) {
                val label = if (winners.size == 1) "¡Bingo! Cartilla ${winners.first() + 1}"
                    else "¡Bingo! ${winners.size} cartillas ganadoras"
                Row(
                    Modifier.fillMaxWidth().clip(TicketShape).background(Gold)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .clickable(role = Role.Button) {
                            selectedWinner = (selectedWinner + 1) % winners.size
                            val target = winners[selectedWinner]
                            scope.launch {
                                listState.animateScrollToItem(target / columns)
                                currentCard = target
                            }
                        }.heightIn(min = if (wide) 36.dp else 48.dp).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, Modifier.weight(1f), fontWeight = FontWeight.Black, color = BallInk)
                    Text(if (winners.size == 1) "Ver" else "Ver otra ›", fontWeight = FontWeight.Bold, color = BallInk)
                }
            }
        }
    }

    zoomed?.let { index ->
        val closeZoom = { zoomed = null }
        Dialog(onDismissRequest = closeZoom, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.padding(10.dp).widthIn(max = 460.dp), shape = TicketShape, color = Navy) {
                Column(Modifier.padding(8.dp).cardZoom(false, closeZoom)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Cartilla ${index + 1} de $total", Modifier.weight(1f), color = Gold, fontWeight = FontWeight.Bold)
                        TextButton(onClick = closeZoom) { Text("Cerrar") }
                    }
                    Ticket(session.cards[index], index,
                        Modifier.testTag("zoom-card-$index").verticalScroll(rememberScrollState()),
                        footer = "Cartilla ${index + 1} de $total", playerPattern = session.pattern,
                        onQr = { openQr = index }, onMark = { onMarkCard(index, it) })
                }
            }
        }
    }

    openQr?.let { index ->
        val close = { openQr = null }
        if (wide) {
            Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                BoxWithConstraints(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    val codeSize = minOf(280.dp, maxHeight - 24.dp, maxWidth * .48f).coerceAtLeast(1.dp)
                    Surface(shape = TicketShape) {
                        Row(
                            Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            QrCode(session.cards[index].qrText, Modifier.size(codeSize))
                            Column(
                                Modifier.widthIn(max = 180.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("QR de la cartilla ${index + 1}", style = MaterialTheme.typography.titleLarge)
                                TextButton(onClick = close) { Text("Cerrar") }
                            }
                        }
                    }
                }
            }
        } else {
            AlertDialog(
                onDismissRequest = close,
                title = { Text("QR de la cartilla ${index + 1}") },
                text = {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        QrCode(session.cards[index].qrText, Modifier.fillMaxWidth(.93f))
                    }
                },
                confirmButton = { TextButton(onClick = close) { Text("Cerrar") } },
            )
        }
    }
}

@Composable
private fun LayoutIcon(list: Boolean) {
    Canvas(Modifier.size(22.dp)) {
        val gap = 2.dp.toPx()
        val h = (size.height - gap) / 2
        for (row in 0..1) {
            for (col in 0..(if (list) 0 else 1)) {
                drawRoundRect(Gold, Offset(col * (h + gap), row * (h + gap)),
                    Size(if (list) size.width else h, h), androidx.compose.ui.geometry.CornerRadius(gap))
            }
        }
    }
}

@Composable
internal fun Ticket(
    card: BingoCard,
    index: Int,
    modifier: Modifier = Modifier,
    footer: String? = null,
    compact: Boolean = false,
    minCellHeight: Dp = 48.dp,
    onQr: (() -> Unit)? = null,
    checkPattern: Pattern? = null,
    playerPattern: Pattern = Pattern.Full,
    onEnlarge: (() -> Unit)? = null,
    onMark: ((Int) -> Unit)? = null,
) {
    val (rim, ticketPaper, markedPaper) = TicketColors[index % TicketColors.size]
    val remaining = if (footer != null) card.remaining(playerPattern) else null
    val completed = remaining == 0 || checkPattern?.cells?.all { it in card.marks } == true
    val frame = if (completed) Gold else rim
    val paper = if (completed) Color(0xFFFFF6E0) else ticketPaper
    val markedFill = if (completed) CompletedCellGold else markedPaper
    val frameShade = if (completed) Color(0xFFB77A27) else Color(0xFF241930)
    val frameText = if (completed) BallInk else Color.White
    val header = if (remaining != null && !completed) Modifier.background(frame) else Modifier
    val mini = onEnlarge != null
    val inCarousel = compact && footer != null
    val padding = if (inCarousel) 3.dp else if (compact) 6.dp else 8.dp
    val gap = if (inCarousel) 1.5.dp else if (compact) 3.dp else 4.dp
    val minLetterHeight = if (mini) 18.dp else if (inCarousel) 22.dp else if (compact) 24.dp else 35.dp
    Column(
        modifier.fillMaxWidth().clip(TicketShape)
            .background(Brush.verticalGradient(listOf(frame, frameShade)))
            .border(1.dp, frame, TicketShape).padding(padding),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        Row(Modifier.fillMaxWidth().then(header).then(if (onEnlarge != null)
            Modifier.clickable(onClickLabel = "Ampliar cartilla", onClick = onEnlarge) else Modifier), horizontalArrangement = Arrangement.spacedBy(gap)) {
            BingoLetters.forEach { letter ->
                Box(Modifier.weight(1f).heightIn(min = minLetterHeight), contentAlignment = Alignment.Center) {
                    Text(letter.toString(), fontSize = if (mini) 14.sp else if (compact) 19.sp else 24.sp,
                        lineHeight = if (mini) 17.sp else if (compact) 22.sp else 27.sp, fontWeight = FontWeight.Black, color = frameText)
                }
            }
        }
        for (row in 0..4) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (column in 0..4) {
                    val position = row * 5 + column
                    val target = playerPattern != Pattern.Full && position in playerPattern.cells
                    val targetPaper = if (target && !completed) Color(0xFFFFDF85) else paper
                    val cell = Modifier.weight(1f).heightIn(min = minCellHeight).clip(CellShape)
                        .then(if (target) Modifier.border(2.dp, Gold, CellShape)
                            .semantics { stateDescription = "Parte del patrón" } else Modifier)
                        .then(if (checkPattern != null && position in checkPattern.cells)
                            Modifier.border(2.dp, Gold, CellShape) else Modifier)
                    if (card.numbers[position] == 0) {
                        val qrCell = if (onQr == null) cell else cell.clickable(role = Role.Button, onClick = onQr)
                            .semantics { contentDescription = "Ampliar código QR de la cartilla" }
                        Box(qrCell.background(targetPaper), contentAlignment = Alignment.Center) {
                            if (checkPattern != null) {
                                Text("★", color = BallInk, fontSize = 20.sp)
                            } else QrCode(card.qrText, Modifier.size(if (inCarousel) minOf(35.dp, minCellHeight) else 39.dp))
                        }
                    } else {
                        val marked = position in card.marks
                        val numberCell = if (marked) {
                            cell.background(markedFill).border(1.5.dp, Color.White, CellShape)
                        } else {
                            cell.background(targetPaper)
                        }
                        Box(
                            if (onMark == null) numberCell else numberCell.toggleable(
                                value = marked, role = Role.Checkbox, onValueChange = { onMark(position) },
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (marked) {
                                Canvas(Modifier.matchParentSize().padding(4.dp)) {
                                    drawLine(MarkInk, Offset.Zero, Offset(size.width, size.height), 3.dp.toPx(), StrokeCap.Round)
                                    drawLine(MarkInk, Offset(0f, size.height), Offset(size.width, 0f), 3.dp.toPx(), StrokeCap.Round)
                                }
                            }
                            Text(
                                card.numbers[position].toString(),
                                color = if (marked) Color.White else BallInk,
                                fontSize = if (mini) 16.sp else 22.sp, fontWeight = FontWeight.Black,
                                lineHeight = if (mini) 18.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        if (footer != null && remaining != null && onEnlarge != null) {
            Row(Modifier.fillMaxWidth().background(frame).heightIn(min = 28.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clickable(role = Role.Button, onClick = onEnlarge)
                    .semantics { contentDescription = "Ampliar cartilla ${index + 1}" }
                    .heightIn(min = 28.dp).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("#${index + 1}", fontWeight = FontWeight.Black, fontSize = 12.sp, color = frameText)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (remaining == 0) Text("¡Bingo!", color = frameText, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        else TicketProgress(remaining, frameText, MaterialTheme.typography.labelSmall, playerPattern)
                    }
                    Canvas(Modifier.size(16.dp)) {
                        val center = Offset(size.width * .4f, size.height * .4f)
                        drawCircle(frameText, size.width * .32f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx()))
                        drawLine(frameText, Offset(size.width * .64f, size.height * .64f),
                            Offset(size.width * .94f, size.height * .94f), 2.dp.toPx(), StrokeCap.Round)
                        drawLine(frameText, center - Offset(2.dp.toPx(), 0f), center + Offset(2.dp.toPx(), 0f), 1.dp.toPx())
                        drawLine(frameText, center - Offset(0f, 2.dp.toPx()), center + Offset(0f, 2.dp.toPx()), 1.dp.toPx())
                    }
                }
                if (card.numbers[FreeCell] != 0 && onQr != null) {
                    Text("QR", color = frameText, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                        modifier = Modifier.clickable(role = Role.Button, onClick = onQr).padding(horizontal = 6.dp))
                }
            }
        } else if (footer != null && remaining != null) {
            val showQrLink = card.numbers[FreeCell] != 0 && onQr != null
            val footerStyle = if (inCarousel) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge
            Row(
                Modifier.fillMaxWidth().clip(CellShape)
                    .background(frame).padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1.15f), contentAlignment = Alignment.CenterStart) {
                    TicketProgress(remaining, frameText, footerStyle, playerPattern)
                }
                if (showQrLink && inCarousel) {
                    Text(
                        "Ver QR", color = frameText, style = footerStyle,
                        modifier = Modifier.clickable(role = Role.Button, onClick = onQr).padding(horizontal = 4.dp, vertical = 3.dp),
                    )
                } else if (showQrLink) {
                    TextButton(onClick = onQr) { Text("Ver QR", color = frameText) }
                }
                Text(
                    footer,
                    modifier = Modifier.weight(1f).padding(vertical = if (inCarousel) 3.dp else 8.dp),
                    color = frameText,
                    style = footerStyle,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun TicketProgress(remaining: Int, color: Color, style: TextStyle, pattern: Pattern) {
    var previous by remember(pattern) { mutableIntStateOf(remaining) }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(remaining) {
        val enteringLastNumber = previous == 2 && remaining == 1
        previous = remaining
        scale.snapTo(1f)
        if (enteringLastNumber) {
            scale.animateTo(1.08f, tween(160))
            scale.animateTo(1f, tween(240))
        }
    }
    val label = when (remaining) {
        0 -> if (pattern == Pattern.Full) "✓ Cartilla completa" else "✓ Patrón completo"
        1 -> "Falta 1"
        in 2..5 -> "Faltan $remaining"
        else -> return
    }
    Text(
        label,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
        color = color,
        style = style,
        fontWeight = if (remaining <= 1) FontWeight.Black else FontWeight.SemiBold,
    )
}

@Composable
private fun QrCode(text: String, modifier: Modifier) {
    val matrix = remember(text) {
        QRCodeWriter().encode(
            text, BarcodeFormat.QR_CODE, 0, 0,
            mapOf(EncodeHintType.MARGIN to 4, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M),
        )
    }
    Canvas(modifier.aspectRatio(1f).background(Color.White)) {
        val module = floor(size.width / matrix.width).coerceAtLeast(1f)
        val edge = floor((size.width - module * matrix.width) / 2)
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) {
                    drawRect(Color.Black, Offset(edge + x * module, edge + y * module), Size(module, module))
                }
            }
        }
    }
}
