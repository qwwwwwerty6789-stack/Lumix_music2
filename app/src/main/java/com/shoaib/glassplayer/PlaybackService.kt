package com.shoaib.glassplayer

import android.content.Context
import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import kotlin.math.abs
import kotlin.math.ln

/** The five equalizer sliders shown in the app (Hz). */
val EQ_FREQS = listOf(60, 230, 910, 3600, 14000)

class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private var player: ExoPlayer? = null
    private var eq: Equalizer? = null
    private var bass: BassBoost? = null
    private var virt: Virtualizer? = null
    private lateinit var prefs: SharedPreferences
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> applySettings() }

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences("glass", Context.MODE_PRIVATE)
        val p = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        player = p
        p.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) { attachEffects(audioSessionId) }
        })
        session = MediaSession.Builder(this, p).build()
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        attachEffects(p.audioSessionId)
        applySettings()
    }

    private fun releaseEffects() {
        try { eq?.release() } catch (_: Exception) { }
        try { bass?.release() } catch (_: Exception) { }
        try { virt?.release() } catch (_: Exception) { }
        eq = null; bass = null; virt = null
    }

    private fun attachEffects(id: Int) {
        releaseEffects()
        if (id == C.AUDIO_SESSION_ID_UNSET || id == 0) return
        eq = try { Equalizer(0, id) } catch (e: Exception) { null }
        bass = try { BassBoost(0, id) } catch (e: Exception) { null }
        virt = try { Virtualizer(0, id) } catch (e: Exception) { null }
        applySettings()
    }

    private fun applySettings() {
        val p = player ?: return
        p.skipSilenceEnabled = prefs.getBoolean("skip_silence", false)
        p.setHandleAudioBecomingNoisy(prefs.getBoolean("pause_unplug", true))

        try {
            eq?.let { e ->
                val on = prefs.getBoolean("eq_on", false)
                e.setEnabled(on)
                if (on) {
                    val vals = (prefs.getString("eq_vals", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }
                    val range = e.bandLevelRange
                    for (b in 0 until e.numberOfBands.toInt()) {
                        val hz = (e.getCenterFreq(b.toShort()) / 1000.0).coerceAtLeast(1.0)
                        val idx = EQ_FREQS.indices.minByOrNull { abs(ln(EQ_FREQS[it].toDouble()) - ln(hz)) } ?: 0
                        val level = (vals.getOrElse(idx) { 0 } * 100).coerceIn(range[0].toInt(), range[1].toInt())
                        e.setBandLevel(b.toShort(), level.toShort())
                    }
                }
            }
        } catch (_: Exception) { }

        try {
            bass?.let {
                val s = prefs.getInt("bass", 0)
                it.setEnabled(s > 0)
                if (it.strengthSupported) it.setStrength((s * 10).toShort())
            }
        } catch (_: Exception) { }

        try {
            virt?.let {
                val s = prefs.getInt("surround", 0)
                it.setEnabled(s > 0)
                if (it.strengthSupported) it.setStrength((s * 10).toShort())
            }
        } catch (_: Exception) { }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        releaseEffects()
        session?.release()
        session = null
        player?.release()
        player = null
        super.onDestroy()
    }
}
