package com.fabringo.mobile

import androidx.activity.viewModels
import android.media.AudioManager
import android.os.Bundle
import androidx.annotation.DrawableRes
import androidx.fragment.app.FragmentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

class MainActivity : FragmentActivity() {
    private lateinit var storage: SessionStore
    private val announcer by viewModels<BallAnnouncer>()
    private var active by mutableStateOf<Session?>(null)
    private var settings by mutableStateOf(HostSettings())
    private var foreground by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prepareCast(this)
        storage = SessionStore(this)
        volumeControlStream = AudioManager.STREAM_MUSIC
        active = storage.load()
        settings = storage.hostSettings()
        (active as? Session.Host)?.let { updateSettings(settings.updatedFrom(it)) }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            MaterialTheme(colorScheme = GameColors) {
                Box(
                    Modifier.fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF172D75), Color(0xFF0A143D), Color(0xFF241854))))
                        .safeDrawingPadding(),
                ) {
                    var previewPrint by rememberSaveable {
                        mutableStateOf(BuildConfig.DEBUG && intent.getBooleanExtra("previewPrint", false))
                    }
                    if (previewPrint) {
                        BackHandler { previewPrint = false }
                        PrintScreen { previewPrint = false }
                    } else {
                        Fabringo(active, foreground, announcer.playing || announcer.tv.speaking || announcer.tv.pending,
                            announcer.tv, settings, ::updateSettings, ::updateSession, ::markCard,
                            announcer::stop, announcer::review, announcer::sample, storage)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        announcer.foreground = true
        foreground = true
        syncMusic()
    }

    override fun onStop() {
        foreground = false
        announcer.foreground = false
        if (isFinishing) announcer.tv.close()
        if (!isChangingConfigurations) {
            syncMusic()
            announcer.stop()
        }
        super.onStop()
    }

    private fun syncMusic() {
        announcer.tv.update(active as? Session.Host, settings)
        val started = (active as? Session.Host)?.called?.isNotEmpty() == true
        announcer.updateMusic(started && settings.musicEnabled, if (foreground) settings.musicVolume else 0)
    }

    private fun updateSettings(value: HostSettings) {
        if (settings == value) return
        settings = value
        storage.saveSettings(value)
        syncMusic()
    }

    private fun updateSession(session: Session?) {
        if (session is Session.Host) updateSettings(settings.updatedFrom(session))
        val previous = active as? Session.Host
        storage.save(session)
        active = session
        syncMusic()
        if (session is Session.Host && previous != null && session.called.size > previous.called.size) {
            announcer.announce(session.called.last(), session.voice)
        } else if (session == null) {
            announcer.stop()
        }
    }

    private fun markCard(index: Int, position: Int) {
        val current = active as? Session.Player ?: return
        updateSession(current.toggleNumber(index, position))
    }
}

internal val Gold = Color(0xFFFFD16A)
internal val Ice = Color(0xFFD9E6FF)
internal val Navy = Color(0xFF101E50)
internal val BlueEdge = Color(0xFF5B93FF)
internal val BallInk = Color(0xFF251743)
private val GameColors = darkColorScheme(
    primary = Gold,
    onPrimary = BallInk,
    secondary = Color(0xFF90C3FF),
    onSecondary = Navy,
    surface = Color(0xFF162756),
    onSurface = Color(0xFFF6F8FF),
    background = Navy,
    onBackground = Ice,
)

private enum class Setup { Home, Host, Player, Print }

@Composable
internal fun Fabringo(
    session: Session?,
    foreground: Boolean,
    announcing: Boolean,
    tv: TvLink,
    settings: HostSettings,
    onSettings: (HostSettings) -> Unit,
    onSession: (Session?) -> Unit,
    onMarkCard: (Int, Int) -> Unit,
    stopSample: () -> Unit,
    onReviewAudio: (String?) -> Unit,
    onVoiceSample: (Voice) -> Unit,
    store: SessionStore? = null,
) {
    var setup by rememberSaveable { mutableStateOf(Setup.Home) }
    var askToEnd by rememberSaveable { mutableStateOf(false) }
    var round by rememberSaveable { mutableIntStateOf(0) }
    val back = {
        if (session != null) askToEnd = true else {
            if (setup == Setup.Host) {
                stopSample()
                tv.close()
            }
            setup = Setup.Home
        }
    }
    BackHandler(session != null || setup != Setup.Home, onBack = back)

    when (session) {
        is Session.Host -> HostGame(
            session, foreground && !askToEnd, announcing, { askToEnd = true },
            onSession, onVoiceSample, onReviewAudio, settings, onSettings, tv,
        )
        is Session.Player -> key(round) {
            PlayerGame(session, { askToEnd = true }, onMarkCard, onSession, store)
        }
        null -> when (setup) {
            Setup.Home -> Welcome(
                onHost = { setup = Setup.Host },
                onPlayer = { setup = Setup.Player },
                onPrint = { setup = Setup.Print },
            )
            Setup.Print -> PrintScreen(back)
            Setup.Host -> HostSetup(back, announcing, onVoiceSample, settings, onSettings, tv) {
                setup = Setup.Home
                onSession(settings.newGame())
            }
            Setup.Player -> PlayerSetup(back) { cards ->
                setup = Setup.Home
                onSession(Session.Player(cards))
            }
        }
    }

    if (askToEnd && session != null) {
        fun finishGame() {
            askToEnd = false
            setup = if (session is Session.Host) Setup.Host else Setup.Player
            onSession(null)
        }
        if (session is Session.Player) {
            PlayerEndDialog(
                resume = { askToEnd = false },
                replay = {
                    askToEnd = false
                    round++
                    onSession(session.replay())
                },
                finish = ::finishGame,
            )
        } else AlertDialog(
            onDismissRequest = { askToEnd = false },
            title = { Text("¿Terminar la partida?") },
            text = { Text(if (tv.connected) "La pantalla seguirá vinculada para la siguiente partida."
                else "Volverás a preparar el bingo.") },
            confirmButton = {
                TextButton(onClick = ::finishGame) { Text("Terminar") }
            },
            dismissButton = { TextButton(onClick = { askToEnd = false }) { Text("Continuar") } },
        )
    }
}

@Composable
private fun PlayerEndDialog(resume: () -> Unit, replay: () -> Unit, finish: () -> Unit) {
    Dialog(onDismissRequest = resume, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.padding(16.dp).widthIn(max = 440.dp).fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = Navy,
            border = BorderStroke(1.dp, BlueEdge.copy(alpha = .45f)),
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("¿Qué quieres hacer?", Modifier.padding(vertical = 6.dp),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = Color.White)
                ActionCard("Jugar de nuevo", "Mismas cartillas, sin marcas.", R.drawable.ic_replay, true, replay)
                ActionCard("Terminar la partida", "Volver a elegir cartillas.", R.drawable.ic_exit_game, false, finish)
                HorizontalDivider(color = BlueEdge.copy(alpha = .35f))
                TextButton(onClick = resume, modifier = Modifier.fillMaxWidth()) {
                    Icon(painterResource(R.drawable.ic_resume), null, Modifier.size(20.dp))
                    Text("Seguir jugando", Modifier.padding(start = 8.dp), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun ModeHeader(mode: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_role_next), "Volver", Modifier.rotate(180f), tint = Ice)
        }
        Image(painterResource(R.drawable.fabringo_launcher_art), null, Modifier.size(42.dp))
        Column(Modifier.padding(start = 6.dp)) {
            Text("Fabringo", color = Ice, fontSize = 13.sp, lineHeight = 15.sp, fontWeight = FontWeight.Bold)
            Text(mode, color = Gold, fontWeight = FontWeight.Black, fontSize = 20.sp, lineHeight = 24.sp)
        }
    }
}

@Composable
private fun Welcome(onHost: () -> Unit, onPlayer: () -> Unit, onPrint: () -> Unit) {
    val context = LocalContext.current
    val versionName = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }
    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    var showSupport by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val compactHeight = maxHeight < 440.dp
        val wide = hasRoomForPlayerColumns
        val branding: @Composable () -> Unit = {
            Image(
                painter = painterResource(R.drawable.fabringo_welcome_logo),
                contentDescription = "Fabringo",
                modifier = Modifier.fillMaxWidth().heightIn(max = if (wide) 220.dp else if (compactHeight) 134.dp else 258.dp),
                contentScale = ContentScale.Fit,
            )
            Text("Bingo de 75 bolas", color = Ice)
        }
        val roles: @Composable () -> Unit = {
            ActionCard(
                title = "Anfitrión",
                detail = "Dirige el sorteo",
                icon = R.drawable.ic_role_host,
                emphasized = false,
                onClick = onHost,
            )
            ActionCard(
                title = "Jugador",
                detail = "Genera o escanea cartillas",
                icon = R.drawable.ic_role_player,
                emphasized = true,
                onClick = onPlayer,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = { showSupport = true }) { Text("♡ Apoyar Fabringo", color = Gold) }
                TextButton(onClick = { showPrivacy = true }) { Text("Privacidad", color = Ice) }
            }
            if (!versionName.isNullOrBlank()) {
                Text("Versión $versionName", color = Ice.copy(alpha = .82f), style = MaterialTheme.typography.labelMedium)
            }
        }
        // Symmetric clearance keeps the original center. Short screens scroll as one.
        Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
            contentAlignment = Alignment.Center) {
            if (wide) {
                Row(
                    Modifier.widthIn(max = 960.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 54.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { branding() }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)) { roles() }
                }
            } else {
                Column(
                    Modifier.widthIn(max = 480.dp).fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 54.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 12.dp),
                ) {
                    branding()
                    roles()
                }
            }
            Surface(
                onClick = onPrint,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 16.dp),
                shape = RoundedCornerShape(24.dp),
                color = Navy.copy(alpha = .7f),
                border = BorderStroke(1.dp, BlueEdge.copy(alpha = .7f)),
            ) {
                Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_print), null, Modifier.size(23.dp), tint = Gold)
                    Text("Cartillas Bingo", color = Ice, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (showSupport) {
        val browser = LocalUriHandler.current
        var failed by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showSupport = false },
            title = { Text("Apoyar Fabringo") },
            text = {
                Text(if (failed) "No se pudo abrir Ko-fi. Comprueba que tengas un navegador instalado."
                    else "Si disfrutas de Fabringo, puedes apoyar su desarrollo en la página de JavierSoft en Ko-fi.\n\nEl aporte es voluntario. Todas las funciones son gratuitas.\n\nSe abrirá Ko-fi en tu navegador.",
                    modifier = Modifier.verticalScroll(rememberScrollState()))
            },
            confirmButton = {
                TextButton(onClick = {
                    try {
                        browser.openUri("https://ko-fi.com/javiersoft")
                        showSupport = false
                    } catch (_: IllegalArgumentException) {
                        failed = true
                    }
                }) { Text("Abrir Ko-fi") }
            },
            dismissButton = { TextButton(onClick = { showSupport = false }) { Text("Cerrar") } },
        )
    }
    if (showPrivacy) {
        val policy = remember(context) {
            context.assets.open("privacidad.txt").bufferedReader().use { it.readText() }.substringAfter('\n').trim()
        }
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text("Política de privacidad") },
            text = { Text(policy, modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text("Cerrar") } },
        )
    }
}

@Composable
private fun ActionCard(
    title: String,
    detail: String,
    @DrawableRes icon: Int,
    emphasized: Boolean,
    onClick: () -> Unit,
) {
    val background = if (emphasized) {
        listOf(Color(0xFFFFE39A), Color(0xFFFFC458))
    } else {
        listOf(Color(0xFF293C7A), Color(0xFF162754))
    }
    val foreground = if (emphasized) BallInk else Color(0xFFF6F8FF)
    val secondary = if (emphasized) Color(0xFF523918) else Ice
    val outline = if (emphasized) Color(0xFFFFECC0) else BlueEdge.copy(alpha = .65f)
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { role = Role.Button },
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, outline),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 68.dp)
                .background(Brush.horizontalGradient(background)).padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(42.dp).background(foreground.copy(alpha = .12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = foreground, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = foreground, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                Text(detail, color = secondary, style = MaterialTheme.typography.bodySmall)
            }
            Icon(
                painterResource(R.drawable.ic_role_next), contentDescription = null,
                tint = foreground, modifier = Modifier.size(20.dp),
            )
        }
    }
}
