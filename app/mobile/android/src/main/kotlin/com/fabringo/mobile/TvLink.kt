package com.fabringo.mobile

import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

internal const val TvUrl = "https://fabringo-55657.web.app"
internal fun tvCode(input: String): String? = input.trim().uppercase()
    .removePrefix("FABRINGO-TV:").replace(" ", "").replace("-", "")
    .takeIf { it.matches(Regex("[A-HJ-NP-Z2-9]{8}")) }

private val reviewEvents = setOf("winner", "one", "two", "three", "more")

internal fun Session.Host.tvState(settings: HostSettings, event: String, revision: Long, card: BingoCard? = null) = mutableMapOf(
    "rev" to revision, "time" to ServerValue.TIMESTAMP,
    "called" to called.joinToString("") { it.toString().padStart(2, '0') },
    "pattern" to pattern.name, "filtered" to filtered, "voice" to voice.assetDirectory,
    "music" to if (settings.musicEnabled) settings.musicVolume else 0,
    "urn" to settings.urnSound, "event" to event,
).apply {
    if (card != null && event in reviewEvents) put("card", card.qrText)
}

// Owned by the activity's ViewModel. Firebase is initialized only on explicit pairing.
internal class TvLink(private val app: Application, private val audioChanged: (String?) -> Unit) {
    var connected by mutableStateOf(false)
        private set
    var pending by mutableStateOf(false)
        private set
    var speaking by mutableStateOf(false)
        private set
    var castMixPending by mutableStateOf(false)
        private set
    var castMixStarted by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var host: Session.Host? = null
    private var settings = HostSettings()
    private var room: DatabaseReference? = null
    private var observer: ValueEventListener? = null
    private var connection: DatabaseReference? = null
    private var connectionObserver: ValueEventListener? = null
    private var settingsPending = false
    private var callPending = false
    private var revision = 0L
    private var generation = 0
    private val handler = Handler(Looper.getMainLooper())
    private val lost = Runnable { close("Se perdió la conexión con la pantalla. El sorteo sigue en el móvil.") }
    private var unconfirmedClip: String? = null
    private var cast: FabringoCast? = null
    var casting by mutableStateOf(false)
        private set

    fun chooseCast(activity: androidx.fragment.app.FragmentActivity) {
        if (pending || connected || host == null) return
        if (BuildConfig.TV_APP.isBlank()) return close("No se puede vincular la pantalla.")
        val id = ++generation
        error = null
        casting = true
        pending = true
        handler.postDelayed(lost, 60000)
        val bridge = FabringoCast(
            mixStarted = { rev ->
                if (generation == id && castMixPending && revision == rev) castMixStarted = true
            },
            pair = { code ->
                if (generation == id) {
                    handler.removeCallbacks(lost)
                    pending = false
                    connect(code)
                }
            },
            finish = { reason -> if (generation == id) close(reason) },
        )
        cast = bridge
        runCatching { bridge.choose(activity) }.onFailure { close("No se pudo abrir Google Cast.") }
    }

    private fun firebase(): FirebaseApp {
        val name = "tv"
        return FirebaseApp.getApps(app).find { it.name == name } ?: FirebaseApp.initializeApp(
            app, FirebaseOptions.Builder()
                .setApplicationId(BuildConfig.TV_APP).setApiKey(BuildConfig.TV_KEY)
                .setDatabaseUrl(BuildConfig.TV_DB).setProjectId(BuildConfig.TV_PROJECT).build(), name
        )
    }

    fun update(session: Session.Host?, preferences: HostSettings) {
        val previous = host
        val changed = settings != preferences || previous?.voice != session?.voice
        host = session
        settings = preferences
        if (session == null) {
            if (connected && previous != null) {
                settingsPending = false
                send("waiting")
            } else if (!connected && (pending || error != null)) close()
        } else if (connected && previous == null) {
            send("sync")
        } else if (connected && changed) {
            if (speaking) settingsPending = true else send("settings")
        }
    }

    fun connect(input: String) {
        if (pending || connected || host == null) return
        val code = tvCode(input) ?: return close("Código no válido.")
        if (BuildConfig.TV_APP.isBlank()) return close("No se puede vincular la pantalla.")
        val id = if (casting) generation else ++generation
        error = null
        pending = true
        handler.postDelayed(lost, 18000)
        val service = firebase()
        val auth = FirebaseAuth.getInstance(service)
        fun claim(uid: String) {
            if (id != generation) return
            val ref = FirebaseDatabase.getInstance(service).getReference("tv1").child(code)
            ref.child("host").setValue(uid).addOnCompleteListener { task ->
                if (id != generation) {
                    if (task.isSuccessful) ref.removeValue()
                    return@addOnCompleteListener
                }
                if (!task.isSuccessful) {
                    close("Código incorrecto, vencido o ya utilizado.")
                    return@addOnCompleteListener
                }
                room = ref
                val online = FirebaseDatabase.getInstance(service).getReference(".info/connected")
                connection = online
                connectionObserver = online.addValueEventListener(object : ValueEventListener {
                    override fun onCancelled(e: DatabaseError) {
                        if (generation == id) lost.run()
                    }
                    override fun onDataChange(snapshot: DataSnapshot) {
                        if (generation == id && connected && snapshot.value == false) lost.run()
                    }
                })
                ref.onDisconnect().removeValue().addOnFailureListener { if (generation == id) lost.run() }
                observer = ref.child("ack").addValueEventListener(object : ValueEventListener {
                    override fun onCancelled(e: DatabaseError) {
                        if (generation == id) lost.run()
                    }
                    override fun onDataChange(snapshot: DataSnapshot) {
                        if (id != generation) return
                        if (connected && !snapshot.exists()) return close("La pantalla se desvinculó.")
                        if (snapshot.getValue(Long::class.java) != revision) return
                        handler.removeCallbacks(lost)
                        val initial = pending
                        connected = true
                        pending = false
                        callPending = false
                        speaking = false
                        castMixPending = false
                        castMixStarted = false
                        unconfirmedClip = null
                        if (initial) audioChanged(null)
                        if (settingsPending) {
                            settingsPending = false
                            send("settings")
                        }
                    }
                })
                send("sync")
            }
        }
        val current = auth.currentUser
        if (current != null) claim(current.uid)
        else auth.signInAnonymously().addOnSuccessListener { claim(it.user!!.uid) }
            .addOnFailureListener { if (id == generation) close("No se pudo iniciar la conexión. Revisa internet.") }
    }

    fun send(event: String, card: BingoCard? = null) {
        val target = room ?: return
        val game = host ?: settings.newGame()
        val id = generation
        // Scanner events can replace the visible state before both repetitions finish.
        callPending = when (event) {
            "ball", "sample" -> true
            "check", "sync" -> callPending
            else -> false
        }
        val result = event in reviewEvents
        unconfirmedClip = when {
            event == "ball" -> game.called.lastOrNull()?.let {
                "calls/${game.voice.assetDirectory}/${it.toString().padStart(2, '0')}.ogg"
            }
            result -> "results/$event.ogg"
            callPending -> unconfirmedClip
            else -> null
        }
        speaking = callPending || result
        castMixPending = casting && event == "mix"
        castMixStarted = false
        handler.removeCallbacks(lost)
        handler.postDelayed(lost, when {
            pending && casting -> 25000L
            speaking -> 15000L
            else -> 8000L
        })
        target.child("state").setValue(game.tvState(settings, event, ++revision, card))
            .addOnFailureListener { if (id == generation) lost.run() }
    }

    fun close(reason: String? = null) {
        val fallback = if (connected && reason != null) unconfirmedClip else null
        unconfirmedClip = null
        generation++
        cast?.close()
        cast = null
        casting = false
        handler.removeCallbacksAndMessages(null)
        observer?.let { room?.child("ack")?.removeEventListener(it) }
        observer = null
        connectionObserver?.let { connection?.removeEventListener(it) }
        connectionObserver = null
        connection = null
        settingsPending = false
        room?.removeValue()
        room = null
        revision = 0
        castMixPending = false
        castMixStarted = false
        callPending = false
        pending = false
        speaking = false
        connected = false
        error = reason
        audioChanged(fallback)
    }
}
