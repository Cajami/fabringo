package com.fabringo.mobile

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import androidx.fragment.app.FragmentActivity
import androidx.mediarouter.app.MediaRouteChooserDialog
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.cast.CastMediaControlIntent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastOptions
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.OptionsProvider
import com.google.android.gms.cast.framework.SessionManager
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.SessionProvider
import org.json.JSONObject
import java.util.concurrent.ForkJoinPool

private const val Channel = "urn:x-cast:com.cajami.fabringo.pair"
private const val ReceiverId = "36755870"

private fun standardCastSelector() = MediaRouteSelector.Builder().addControlCategory(
    CastMediaControlIntent.categoryForCast(CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID)
).build()

// Start discovery with the Activity lifecycle, before the first chooser opens.
internal fun prepareCast(activity: FragmentActivity) {
    val task = runCatching {
        CastContext.getSharedInstance(activity.applicationContext, ForkJoinPool.commonPool())
    }.getOrNull() ?: return
    if (!BuildConfig.DEBUG || !activity.intent.getBooleanExtra("castDiagnostics", false)) return
    activity.intent.removeExtra("castDiagnostics")
    task.addOnSuccessListener(activity) { cast ->
        val router = MediaRouter.getInstance(activity)
        val standard = standardCastSelector()
        val custom = cast.mergedSelector ?: return@addOnSuccessListener
        val filter = MediaRouteSelector.Builder(custom).addSelector(standard).build()
        val callback = object : MediaRouter.Callback() {}
        activity.lifecycleScope.launch {
            router.addCallback(filter, callback, MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN)
            try {
                repeat(5) {
                    delay(4000)
                    val routes = router.routes.filter { it.isEnabled }
                    val normal = routes.count { it.matchesSelector(standard) }
                    val bingo = routes.count { it.matchesSelector(custom) }
                    android.util.Log.i("FabringoDiscovery", "standard=$normal fabringo=$bingo")
                }
            } finally {
                router.removeCallback(callback)
            }
        }
    }
}

class FabringoCastOptions : OptionsProvider {
    override fun getCastOptions(context: Context) = CastOptions.Builder()
        .setReceiverApplicationId(ReceiverId)
        .setResumeSavedSession(false)
        .setStopReceiverApplicationWhenEndingSession(true)
        .build()

    override fun getAdditionalSessionProviders(context: Context): List<SessionProvider> = emptyList()
}

// Cast carries the private invitation. The board and audio use the same TV link as a browser.
internal class FabringoCast(
    private val pair: (String) -> Unit,
    private val mixStarted: (Long) -> Unit,
    private val finish: (String?) -> Unit,
) : SessionManagerListener<CastSession> {
    private val handler = Handler(Looper.getMainLooper())
    private var manager: SessionManager? = null
    private var session: CastSession? = null
    private var closed = false
    private var paired = false

    fun choose(activity: FragmentActivity) {
        CastContext.getSharedInstance(activity.applicationContext, ForkJoinPool.commonPool())
            .addOnFailureListener { if (!closed) finish("Google Cast no está disponible en este móvil.") }
            .addOnSuccessListener { cast ->
                if (closed) return@addOnSuccessListener
                if (activity.isFinishing || activity.isDestroyed) return@addOnSuccessListener finish(null)
                manager = cast.sessionManager
                cast.sessionManager.addSessionManagerListener(this, CastSession::class.java)
                val current = cast.sessionManager.currentCastSession
                if (current != null && current.isConnected) {
                    attach(current)
                    return@addOnSuccessListener
                }
                val themed = ContextThemeWrapper(activity, androidx.appcompat.R.style.Theme_AppCompat_DayNight)
                val custom = requireNotNull(cast.mergedSelector)
                val router = MediaRouter.getInstance(activity)
                val standard = standardCastSelector()
                val probe = object : MediaRouter.Callback() {}
                if (BuildConfig.DEBUG) router.addCallback(standard, probe, MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY)
                MediaRouteChooserDialog(themed).apply {
                    routeSelector = custom
                    setOnDismissListener {
                        val filtered = BuildConfig.DEBUG &&
                            router.routes.any { it.isEnabled && it.matchesSelector(standard) } &&
                            router.routes.none { it.isEnabled && it.matchesSelector(custom) }
                        if (BuildConfig.DEBUG) router.removeCallback(probe)
                        handler.postDelayed({
                            if (!closed && session == null) finish(
                                if (filtered) "Hay dispositivos Cast, pero ninguno ofrece Fabringo. Revisa el registro de prueba en Google Cast."
                                else null
                            )
                        }, 1500)
                    }
                    show()
                }
            }
    }

    private fun attach(value: CastSession) {
        if (closed || paired) return
        session = value
        try {
            value.setMessageReceivedCallbacks(Channel) { _, _, message ->
                val payload = runCatching { JSONObject(message) }.getOrNull()
                if (paired && !closed && session === value && payload?.optString("type") == "mixStarted") {
                    mixStarted(payload.optLong("rev", -1L))
                }
                if (BuildConfig.DEBUG && paired && !closed && payload?.optString("type") == "playback") {
                    val metrics = listOf("video", "startupMs", "elapsedMs", "durationMs", "waits", "frames", "dropped", "error")
                    android.util.Log.i("FabringoPlayback", metrics.joinToString(" ") { "$it=${payload.optInt(it, -1)}" })
                }
                val code = payload?.optString("code")
                if (!closed && !paired && session === value && code != null && tvCode(code) != null) {
                    paired = true
                    pair(code)
                }
            }
            fun invite(attempt: Int) {
                if (closed || paired || session !== value) return
                value.sendMessage(Channel, """{"type":"pair"}""").setResultCallback {
                    if (!it.isSuccess && attempt == 3 && !closed && !paired) finish("El Chromecast no respondió.")
                }
                if (attempt < 3) handler.postDelayed({ invite(attempt + 1) }, 3000L)
            }
            invite(1)
        } catch (_: Exception) {
            finish("No se pudo comunicar con Chromecast.")
        }
    }

    fun close() {
        closed = true
        handler.removeCallbacksAndMessages(null)
        manager?.removeSessionManagerListener(this, CastSession::class.java)
        session?.let {
            runCatching { it.removeMessageReceivedCallbacks(Channel) }
            if (manager?.currentCastSession === it) manager?.endCurrentSession(true)
        }
        session = null
        manager = null
    }

    override fun onSessionStarting(value: CastSession) { session = value }
    override fun onSessionStarted(value: CastSession, id: String) = attach(value)
    override fun onSessionStartFailed(value: CastSession, error: Int) = finish("No se pudo iniciar Chromecast ($error).")
    override fun onSessionEnding(value: CastSession) = Unit
    override fun onSessionEnded(value: CastSession, error: Int) {
        if (!closed) {
            session = null
            finish("Se cerró la transmisión.")
        }
    }
    override fun onSessionResuming(value: CastSession, id: String) = Unit
    override fun onSessionResumed(value: CastSession, suspended: Boolean) = attach(value)
    override fun onSessionResumeFailed(value: CastSession, error: Int) = finish("Se perdió Chromecast.")
    override fun onSessionSuspended(value: CastSession, reason: Int) = finish("Se interrumpió Chromecast.")
}
