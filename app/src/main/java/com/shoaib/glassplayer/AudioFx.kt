package com.shoaib.glassplayer

import android.content.Context
import android.content.SharedPreferences
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.ln

/** Equalizer, bass boost and spatial sound, shared by the player service and the settings screens. */
object AudioFx {
    private val FREQS = intArrayOf(60, 230, 910, 3600, 14000)

    class Profile(val bands: List<Int>, val bass: Int, val virt: Int)

    val PRESETS = linkedMapOf(
        "Flat" to listOf(0, 0, 0, 0, 0),
        "Bass boost" to listOf(6, 4, 1, 0, 0),
        "Rock" to listOf(4, 2, -1, 2, 4),
        "Pop" to listOf(-1, 2, 4, 2, -1),
        "Jazz" to listOf(3, 1, -1, 1, 3),
        "Vocal" to listOf(-2, 0, 3, 3, 1),
        "Treble boost" to listOf(0, 0, 0, 3, 6)
    )

    val PROFILES = linkedMapOf(
        "Balanced" to Profile(listOf(0, 0, 0, 0, 0), 0, 0),
        "Deep bass" to Profile(listOf(5, 4, 0, -1, 0), 600, 0),
        "Clear vocals" to Profile(listOf(-2, -1, 3, 4, 1), 0, 0),
        "Bright" to Profile(listOf(-1, 0, 1, 4, 5), 0, 0),
        "Spatial" to Profile(listOf(1, 0, 0, 1, 2), 200, 700)
    )

    var enabled by mutableStateOf(false); private set
    var bands by mutableStateOf(List(5) { 0 }); private set
    var bass by mutableIntStateOf(0); private set
    var virt by mutableIntStateOf(0); private set
    var preset by mutableStateOf("Flat"); private set

    private var prefs: SharedPreferences? = null
    private var eq: Equalizer? = null
    private var bb: BassBoost? = null
    private var vz: Virtualizer? = null

    fun init(ctx: Context) {
        if (prefs != null) return
        val p = ctx.applicationContext.getSharedPreferences("fx", Context.MODE_PRIVATE)
        prefs = p
        enabled = p.getBoolean("on", false)
        bands = List(5) { p.getInt("b$it", 0) }
        bass = p.getInt("bass", 0)
        virt = p.getInt("virt", 0)
        preset = p.getString("preset", "Flat") ?: "Flat"
    }

    private fun save() {
        prefs?.edit()
            ?.putBoolean("on", enabled)
            ?.putInt("bass", bass)
            ?.putInt("virt", virt)
            ?.putString("preset", preset)
            ?.apply {
                bands.forEachIndexed { i, v -> putInt("b$i", v) }
                apply()
            }
    }

    fun attach(sessionId: Int) {
        if (sessionId == 0) return
        release()
        try { eq = Equalizer(0, sessionId) } catch (_: Exception) { }
        try { bb = BassBoost(0, sessionId) } catch (_: Exception) { }
        try { vz = Virtualizer(0, sessionId) } catch (_: Exception) { }
        apply()
    }

    fun release() {
        try { eq?.release(); bb?.release(); vz?.release() } catch (_: Exception) { }
        eq = null; bb = null; vz = null
    }

    private fun apply() {
        try {
            eq?.let { e ->
                e.setEnabled(enabled)
                val range = e.bandLevelRange
                for (i in 0 until e.numberOfBands.toInt()) {
                    val hz = e.getCenterFreq(i.toShort()) / 1000.0
                    val ui = FREQS.indices.minByOrNull { abs(ln(FREQS[it].toDouble()) - ln(hz)) } ?: 0
                    val mb = (bands[ui] * 100).coerceIn(range[0].toInt(), range[1].toInt())
                    e.setBandLevel(i.toShort(), mb.toShort())
                }
            }
            bb?.let { if (it.strengthSupported) { it.setStrength(bass.toShort()); it.setEnabled(enabled && bass > 0) } }
            vz?.let { if (it.strengthSupported) { it.setStrength(virt.toShort()); it.setEnabled(enabled && virt > 0) } }
        } catch (_: Exception) { }
    }

    private fun change() { save(); apply() }

    fun updateEnabled(v: Boolean) { enabled = v; change() }
    fun setBand(i: Int, db: Int) { bands = bands.toMutableList().also { it[i] = db }; preset = "Custom"; enabled = true; change() }
    fun updateBass(v: Int) { bass = v; preset = "Custom"; enabled = true; change() }
    fun updateVirt(v: Int) { virt = v; preset = "Custom"; enabled = true; change() }

    fun usePreset(name: String) {
        val b = PRESETS[name] ?: return
        bands = b; bass = 0; virt = 0; preset = name; enabled = true; change()
    }

    fun useProfile(name: String) {
        val p = PROFILES[name] ?: return
        bands = p.bands; bass = p.bass; virt = p.virt; preset = name; enabled = true; change()
    }
}
