package com.shoaib.glassplayer

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore.Audio.Media as AudioMedia
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

const val RECENT_ADDED = "Recently added"
const val RECENT_PLAYED = "Recently played"
const val MOST_PLAYED = "Most played"

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val added: Long
) {
    val uri: Uri get() = ContentUris.withAppendedId(AudioMedia.EXTERNAL_CONTENT_URI, id)
    val artUri: Uri
        get() = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
}

data class Playlist(val name: String, val songs: List<Song>)
data class LrcLine(val timeMs: Long, val text: String)

/** Read-only scan of the music stored on the device. Nothing is ever written to the files. */
fun loadSongs(ctx: Context): List<Song> {
    val out = ArrayList<Song>()
    val proj = arrayOf(
        AudioMedia._ID, AudioMedia.TITLE, AudioMedia.ARTIST, AudioMedia.ALBUM,
        AudioMedia.ALBUM_ID, AudioMedia.DURATION, AudioMedia.DATE_ADDED
    )
    val sel = "${AudioMedia.IS_MUSIC} != 0 AND ${AudioMedia.DURATION} >= 30000"
    try {
        ctx.contentResolver.query(
            AudioMedia.EXTERNAL_CONTENT_URI, proj, sel, null, "${AudioMedia.DATE_ADDED} DESC"
        )?.use { c ->
        val iId = c.getColumnIndexOrThrow(AudioMedia._ID)
        val iTitle = c.getColumnIndexOrThrow(AudioMedia.TITLE)
        val iArtist = c.getColumnIndexOrThrow(AudioMedia.ARTIST)
        val iAlbum = c.getColumnIndexOrThrow(AudioMedia.ALBUM)
        val iAlbumId = c.getColumnIndexOrThrow(AudioMedia.ALBUM_ID)
        val iDur = c.getColumnIndexOrThrow(AudioMedia.DURATION)
        val iAdded = c.getColumnIndexOrThrow(AudioMedia.DATE_ADDED)
        while (c.moveToNext()) {
            val artist = c.getString(iArtist)?.takeIf { it != "<unknown>" } ?: "Unknown artist"
            out += Song(
                c.getLong(iId), c.getString(iTitle) ?: "Unknown title", artist,
                c.getString(iAlbum) ?: "", c.getLong(iAlbumId), c.getLong(iDur), c.getLong(iAdded)
            )
        }
        }
    } catch (_: SecurityException) {
        // Permission may be revoked while the library is being scanned.
    } catch (_: IllegalArgumentException) {
        // A vendor MediaStore provider may reject an unsupported query.
    }
    return out
}

/** Play counts and recent plays, kept in app storage only. */
class Stats(ctx: Context) {
    private val p = ctx.getSharedPreferences("stats", Context.MODE_PRIVATE)

    fun counts(): Map<Long, Int> = p.all.mapNotNull { (key, value) ->
        if (!key.startsWith("c_")) null
        else key.drop(2).toLongOrNull()?.let { id -> id to ((value as? Int) ?: 0) }
    }.toMap()

    fun recent(): List<Long> = (p.getString("recent", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }

    fun favorites(): Set<Long> = (p.getString("favorites", "") ?: "")
        .split(",").mapNotNull { it.toLongOrNull() }.toSet()

    fun setFavorite(id: Long, favorite: Boolean) {
        val updated = favorites().toMutableSet().apply {
            if (favorite) add(id) else remove(id)
        }
        p.edit().putString("favorites", updated.joinToString(",")).apply()
    }

    fun played(id: Long) {
        val n = p.getInt("c_$id", 0) + 1
        val r = (listOf(id) + recent().filter { it != id }).take(40)
        p.edit().putInt("c_$id", n).putString("recent", r.joinToString(",")).apply()
    }
}

fun buildPlaylists(songs: List<Song>, stats: Stats): List<Playlist> {
    val byId = songs.associateBy { it.id }
    val out = mutableListOf<Playlist>()
    out += Playlist(RECENT_ADDED, songs.take(40))
    val favorites = stats.favorites().mapNotNull { byId[it] }
        .sortedBy { it.title.lowercase() }
    if (favorites.isNotEmpty()) out += Playlist("Favorites", favorites)
    val recent = stats.recent().mapNotNull { byId[it] }
    if (recent.isNotEmpty()) out += Playlist(RECENT_PLAYED, recent)
    val top = stats.counts().entries
        .filter { it.value > 0 && byId.containsKey(it.key) }
        .sortedByDescending { it.value }
        .take(30)
        .mapNotNull { byId[it.key] }
    if (top.isNotEmpty()) out += Playlist(MOST_PLAYED, top)
    songs.groupBy { it.artist }
        .filter { it.value.size >= 3 && it.key != "Unknown artist" }
        .entries.sortedByDescending { it.value.size }
        .take(30)
        .forEach { out += Playlist(it.key, it.value) }
    return out
}

fun artistGroups(songs: List<Song>): List<Playlist> =
    songs.groupBy { it.artist }
        .map { Playlist(it.key, it.value.sortedBy { x -> x.title.lowercase() }) }
        .sortedBy { it.name.lowercase() }

fun albumGroups(songs: List<Song>): List<Playlist> =
    songs.filter { it.album.isNotBlank() }
        .groupBy { it.albumId to it.album }
        .map { Playlist(it.key.second, it.value.sortedBy { x -> x.title.lowercase() }) }
        .sortedBy { it.name.lowercase() }

/** Lyrics from LRCLIB, saved as small text files inside the app (never in the song files). */
object Lyrics {
    private val tag = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")

    private fun file(ctx: Context, id: Long) =
        File(File(ctx.filesDir, "lyrics").apply { mkdirs() }, "$id.txt")

    fun exists(ctx: Context, id: Long) = file(ctx, id).exists()

    fun load(ctx: Context, id: Long): List<LrcLine> {
        val f = file(ctx, id)
        return if (f.exists()) parse(f.readText()) else emptyList()
    }

    fun parse(raw: String): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        for (line in raw.lines()) {
            val hits = tag.findAll(line).toList()
            val text = tag.replace(line, "").trim()
            if (hits.isEmpty()) {
                if (text.isNotBlank()) out += LrcLine(-1, text)
            } else {
                for (m in hits) {
                    val frac = m.groupValues[3]
                    val f = when (frac.length) {
                        0 -> 0L
                        1 -> frac.toLong() * 100
                        2 -> frac.toLong() * 10
                        else -> frac.toLong()
                    }
                    out += LrcLine(m.groupValues[1].toLong() * 60000 + m.groupValues[2].toLong() * 1000 + f, text)
                }
            }
        }
        return out.sortedBy { it.timeMs }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun request(query: String): String? {
        val con = URL("https://lrclib.net/api/get?$query").openConnection() as HttpURLConnection
        return try {
            con.connectTimeout = 8000
            con.readTimeout = 8000
            con.setRequestProperty("User-Agent", "GlassPlayer/1.1")
            when (con.responseCode) {
                200 -> {
                    val j = JSONObject(con.inputStream.bufferedReader().use { it.readText() })
                    fun field(k: String) = j.optString(k).takeIf { it.isNotBlank() && it != "null" }
                    field("syncedLyrics") ?: field("plainLyrics") ?: ""
                }
                404 -> ""
                else -> null
            }
        } finally {
            con.disconnect()
        }
    }

    /** Blocking. Returns true when lyrics were found and saved. */
    fun fetch(ctx: Context, s: Song): Boolean {
        if (s.artist == "Unknown artist") { file(ctx, s.id).writeText(""); return false }
        return try {
            val base = "artist_name=${enc(s.artist)}&track_name=${enc(s.title)}"
            var raw = request(
                if (s.album.isNotBlank()) "$base&album_name=${enc(s.album)}&duration=${s.durationMs / 1000}" else base
            )
            if (raw == "") raw = request(base)
            if (raw != null) file(ctx, s.id).writeText(raw)
            !raw.isNullOrEmpty()
        } catch (e: Exception) {
            false
        }
    }
}
