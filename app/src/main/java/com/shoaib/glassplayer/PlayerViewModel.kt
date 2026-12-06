package com.shoaib.glassplayer

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.database.ContentObserver
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx: Context = app.applicationContext
    private val prefs = ctx.getSharedPreferences("glass", Context.MODE_PRIVATE)
    private val stats = Stats(ctx)
    private var controller: MediaController? = null
    private var reloadJob: Job? = null
    private var fetching = false

    var songs by mutableStateOf<List<Song>>(emptyList()); private set
    var playlists by mutableStateOf<List<Playlist>>(emptyList()); private set
    var favoriteIds by mutableStateOf(stats.favorites()); private set
    var current by mutableStateOf<Song?>(null); private set
    var isPlaying by mutableStateOf(false); private set
    var position by mutableLongStateOf(0L); private set
    var shuffle by mutableStateOf(false); private set
    var repeat by mutableIntStateOf(Player.REPEAT_MODE_OFF); private set
    var lyrics by mutableStateOf<List<LrcLine>>(emptyList()); private set
    var lyricsStatus by mutableStateOf(""); private set
    var lyricsChoice by mutableStateOf(prefs.getString("lyrics", null)); private set
    var online by mutableStateOf(false); private set
    var artists by mutableStateOf<List<Playlist>>(emptyList()); private set
    var albums by mutableStateOf<List<Playlist>>(emptyList()); private set
    var sleepMinutes by mutableIntStateOf(0); private set
    private var sleepJob: Job? = null

    var eqOn by mutableStateOf(prefs.getBoolean("eq_on", false)); private set
    var eqVals by mutableStateOf(
        (prefs.getString("eq_vals", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }.let { if (it.size == 5) it else List(5) { 0 } }
    ); private set
    var eqPreset by mutableStateOf(prefs.getString("eq_preset", "Flat") ?: "Flat"); private set
    var bass by mutableIntStateOf(prefs.getInt("bass", 0)); private set
    var surround by mutableIntStateOf(prefs.getInt("surround", 0)); private set
    var skipSilence by mutableStateOf(prefs.getBoolean("skip_silence", false)); private set
    var pauseUnplug by mutableStateOf(prefs.getBoolean("pause_unplug", true)); private set
    var speed by mutableFloatStateOf(prefs.getFloat("speed", 1f)); private set
    var fade by mutableIntStateOf(prefs.getInt("fade", 0)); private set
    var queueSingle by mutableStateOf(prefs.getBoolean("queue_single", false)); private set
    var hiddenTabs by mutableStateOf<Set<String>>(prefs.getStringSet("hidden_tabs", emptySet())?.toSet() ?: emptySet()); private set
    var bg by mutableIntStateOf(prefs.getInt("bg", 0)); private set
    var bgVersion by mutableIntStateOf(0); private set

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) { this@PlayerViewModel.isPlaying = isPlaying }
        override fun onShuffleModeEnabledChanged(enabled: Boolean) { shuffle = enabled }
        override fun onRepeatModeChanged(mode: Int) { repeat = mode }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            controller?.volume = 1f
            updateCurrent(mediaItem, true)
        }
    }

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) { scheduleReload() }
    }

    private val cm = ctx.getSystemService(ConnectivityManager::class.java)
    private val netCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            online = true
            if (lyricsChoice == "yes") fetchLyrics()
        }
        override fun onLost(network: Network) { online = false }
    }

    init {
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                isPlaying = c.isPlaying
                shuffle = c.shuffleModeEnabled
                repeat = c.repeatMode
                c.setPlaybackSpeed(speed)
                updateCurrent(c.currentMediaItem, false)
            } catch (_: Exception) { }
        }, ContextCompat.getMainExecutor(ctx))

        ctx.contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)
        try { cm.registerDefaultNetworkCallback(netCallback) } catch (_: Exception) { }

        viewModelScope.launch {
            var lastVolume = 1f
            while (true) {
                delay(200)
                val c = controller ?: continue
                if (!c.isPlaying) continue
                position = c.currentPosition
                var v = 1f
                val fadeMs = fade * 1000L
                val total = c.duration
                if (fadeMs > 0 && total > 0) {
                    // Fade only at the end of a track. The next track starts at full volume.
                    v = ((total - position).toFloat() / fadeMs.toFloat()).coerceIn(0f, 1f)
                }
                if (kotlin.math.abs(v - lastVolume) > 0.01f) { c.volume = v; lastVolume = v }
            }
        }
    }

    // ---- library ----
    fun reload() {
        viewModelScope.launch {
            val list = withContext(Dispatchers.IO) { loadSongs(ctx) }
            songs = list
            favoriteIds = stats.favorites()
            playlists = buildPlaylists(list, stats)
            artists = artistGroups(list)
            albums = albumGroups(list)
            controller?.currentMediaItem?.let { updateCurrent(it, false) }
            if (lyricsChoice == "yes") fetchLyrics()
        }
    }

    private fun scheduleReload() {
        reloadJob?.cancel()
        reloadJob = viewModelScope.launch { delay(1500); reload() }
    }

    private fun updateCurrent(item: MediaItem?, count: Boolean) {
        val id = item?.mediaId?.toLongOrNull()
        current = songs.firstOrNull { it.id == id }
        position = controller?.currentPosition ?: 0L
        loadLyricsForCurrent()
        if (count && id != null) {
            stats.played(id)
            playlists = buildPlaylists(songs, stats)
        }
    }

    fun isFavorite(songId: Long): Boolean = songId in favoriteIds

    fun toggleFavorite(songId: Long) {
        val favorite = songId !in favoriteIds
        stats.setFavorite(songId, favorite)
        favoriteIds = if (favorite) favoriteIds + songId else favoriteIds - songId
        playlists = buildPlaylists(songs, stats)
    }

    // ---- playback ----
    private fun Song.toItem() = MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder().setTitle(title).setArtist(artist).setAlbumTitle(album).setArtworkUri(artUri).build()
        ).build()

    fun play(list: List<Song>, index: Int) {
        val c = controller ?: return
        if (list.isEmpty() || index !in list.indices) return
        val (items, start) = if (queueSingle) listOf(list[index]) to 0 else list to index
        c.setMediaItems(items.map { it.toItem() }, start, 0L)
        c.prepare()
        c.setPlaybackSpeed(speed)
        c.play()
    }

    fun toggle() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun next() { controller?.seekToNext() }
    fun prev() { controller?.seekToPrevious() }
    fun seekTo(ms: Long) { controller?.seekTo(ms); position = ms }
    fun toggleShuffle() { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }
    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun cycleSleep() {
        sleepMinutes = when (sleepMinutes) { 0 -> 15; 15 -> 30; 30 -> 60; else -> 0 }
        sleepJob?.cancel()
        if (sleepMinutes > 0) {
            val minutes = sleepMinutes
            sleepJob = viewModelScope.launch {
                delay(minutes * 60_000L)
                controller?.pause()
                sleepMinutes = 0
            }
        }
    }

    // ---- lyrics ----
    fun chooseLyrics(yes: Boolean) {
        lyricsChoice = if (yes) "yes" else "no"
        prefs.edit().putString("lyrics", lyricsChoice).apply()
        if (yes) fetchLyrics()
    }

    private fun loadLyricsForCurrent() {
        lyrics = current?.let { Lyrics.load(ctx, it.id) } ?: emptyList()
    }

    fun fetchLyrics() {
        if (fetching || songs.isEmpty()) return
        fetching = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val todo = songs.filter { !Lyrics.exists(ctx, it.id) }
                for ((i, s) in todo.withIndex()) {
                    if (!online) break
                    Lyrics.fetch(ctx, s)
                    lyricsStatus = "Lyrics ${i + 1}/${todo.size}"
                    delay(120)
                }
            } finally {
                fetching = false
                lyricsStatus = ""
                loadLyricsForCurrent()
            }
        }
    }

    // ---- sound and playback settings ----
    private fun save(block: android.content.SharedPreferences.Editor.() -> Unit) {
        val e = prefs.edit()
        e.block()
        e.apply()
    }

    fun updateEqOn(v: Boolean) { eqOn = v; save { putBoolean("eq_on", v) } }
    fun setEqBand(i: Int, v: Int) {
        eqVals = eqVals.toMutableList().also { it[i] = v }
        eqPreset = "Custom"
        save { putString("eq_vals", eqVals.joinToString(",")); putString("eq_preset", eqPreset) }
    }
    fun setEqPreset(name: String, vals: List<Int>) {
        eqVals = vals; eqPreset = name; eqOn = true
        save { putString("eq_vals", vals.joinToString(",")); putString("eq_preset", name); putBoolean("eq_on", true) }
    }
    fun updateBass(v: Int) { bass = v; save { putInt("bass", v) } }
    fun updateSurround(v: Int) { surround = v; save { putInt("surround", v) } }
    fun updateSkipSilence(v: Boolean) { skipSilence = v; save { putBoolean("skip_silence", v) } }
    fun updatePauseUnplug(v: Boolean) { pauseUnplug = v; save { putBoolean("pause_unplug", v) } }
    fun updateSpeed(v: Float) { speed = v; save { putFloat("speed", v) }; controller?.setPlaybackSpeed(v) }
    fun updateFade(v: Int) { fade = v; save { putInt("fade", v) } }
    fun updateQueueSingle(v: Boolean) { queueSingle = v; save { putBoolean("queue_single", v) } }
    fun toggleTab(key: String) {
        hiddenTabs = if (key in hiddenTabs) hiddenTabs - key else hiddenTabs + key
        save { putStringSet("hidden_tabs", hiddenTabs) }
    }

    // ---- background ----
    fun setPreset(i: Int) {
        bg = i
        prefs.edit().putInt("bg", i).apply()
    }

    fun setPhoto(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                File(ctx.filesDir, "bg.jpg").outputStream().use { input.copyTo(it) }
            }
            prefs.edit().putInt("bg", -1).apply()
            bg = -1
            bgVersion++
        }
    }

    override fun onCleared() {
        ctx.contentResolver.unregisterContentObserver(observer)
        try { cm.unregisterNetworkCallback(netCallback) } catch (_: Exception) { }
        controller?.release()
        super.onCleared()
    }
}
