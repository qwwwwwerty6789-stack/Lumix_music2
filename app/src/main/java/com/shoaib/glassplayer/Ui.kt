package com.shoaib.glassplayer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.util.LruCache
import android.util.Size
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Image as ImageIcon
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal val Ink = Color.White
internal val Dim = Color.White.copy(alpha = 0.65f)

private val Fa = mapOf(
    "Let Glass Player find your music" to "اجازه بده Glass Player موسیقی‌هات رو پیدا کنه",
    "The app only reads the audio files on this phone. It never changes them." to "این برنامه فقط فایل‌های صوتی گوشی رو می‌خونه و هیچ‌وقت تغییرشون نمی‌ده.",
    "Allow access" to "اجازهٔ دسترسی",
    "Find lyrics for your songs?" to "متن آهنگ‌هات پیدا بشه؟",
    "Lyrics are downloaded from LRCLIB and saved inside the app. Your song files are never changed." to "متن آهنگ‌ها از LRCLIB دانلود می‌شه و داخل خود برنامه ذخیره می‌شه. فایل آهنگ‌هات هیچ‌وقت تغییر نمی‌کنه.",
    "Yes, find lyrics" to "بله، پیدا کن",
    "No" to "نه",
    "Home" to "خانه", "Songs" to "آهنگ‌ها", "Playlists" to "پلی‌لیست‌ها", "Artists" to "خواننده‌ها", "Albums" to "آلبوم‌ها",
    "Library" to "کتابخانه", "songs" to "آهنگ", "Favorites" to "علاقه‌مندی‌ها",
    "Sort" to "مرتب‌سازی", "No music found" to "موسیقی‌ای پیدا نشد",
    "No matching songs" to "آهنگ مرتبطی پیدا نشد",
    "Title" to "عنوان", "Artist" to "خواننده", "Duration" to "مدت زمان",
    "Recently added" to "تازه اضافه‌شده", "Recently played" to "اخیراً پخش‌شده", "Most played" to "پرپخش‌ترین",
    "Search songs or artists" to "جستجوی آهنگ یا خواننده",
    "Made automatically from your music" to "خودکار از روی موسیقی‌هات ساخته شده",
    "Grouped by artist" to "بر اساس خواننده", "Grouped by album" to "بر اساس آلبوم",
    "Cover" to "کاور", "Lyrics" to "متن آهنگ",
    "Sleep" to "خواب", "Off" to "خاموش", "min" to "دقیقه",
    "No lyrics for this song yet" to "هنوز متنی برای این آهنگ نیست",
    "Turn on lyrics to see them here" to "برای دیدن متن، قابلیت متن آهنگ رو روشن کن"
)

/** Shows Persian when the phone language is Persian, English otherwise. */
@Composable
fun tr(en: String): String =
    if (LocalConfiguration.current.locales[0].language == "fa") Fa[en] ?: FaMore[en] ?: en else en

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scheme = if (Build.VERSION.SDK_INT >= 31) dynamicDarkColorScheme(this) else darkColorScheme()
            MaterialTheme(colorScheme = scheme) { App() }
        }
    }
}

// ---------- glass + background ----------

fun Modifier.glass(shape: Shape = RoundedCornerShape(24.dp), tint: Float = 0.12f): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Color.White.copy(tint + 0.05f), Color.White.copy((tint - 0.05f).coerceAtLeast(0.02f)))))
    .border(
        1.dp,
        Brush.linearGradient(listOf(Color.White.copy(0.5f), Color.White.copy(0.06f), Color.White.copy(0.22f))),
        shape
    )

internal class Preset(val name: String, val colors: List<Color>)

internal val Presets = listOf(
    Preset("Night city", listOf(Color(0xFF0F0C29), Color(0xFF302B63), Color(0xFF24243E))),
    Preset("Sunset drive", listOf(Color(0xFFFF512F), Color(0xFFDD2476), Color(0xFF1A0B2E))),
    Preset("Forest mist", listOf(Color(0xFF0B3D2E), Color(0xFF1B6B5A), Color(0xFF08201A))),
    Preset("Neon", listOf(Color(0xFF00C6FF), Color(0xFF0072FF), Color(0xFF0B0B2B))),
    Preset("Plum", listOf(Color(0xFF42275A), Color(0xFF734B6D), Color(0xFF1B1030)))
)

@Composable
fun VibeBackground(vm: PlayerViewModel) {
    val ctx = LocalContext.current
    val photo by produceState<ImageBitmap?>(null, vm.bg, vm.bgVersion) {
        value = if (vm.bg == -1) withContext(Dispatchers.IO) {
            val f = File(ctx.filesDir, "bg.jpg")
            if (f.exists()) BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 4 })
                ?.asImageBitmap() else null
        } else null
    }
    val p = photo
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (vm.bg == -1 && p != null) {
            Image(p, null, Modifier.fillMaxSize().blur(18.dp, BlurredEdgeTreatment.Unbounded), contentScale = ContentScale.Crop)
        } else {
            val colors = Presets[vm.bg.coerceIn(0, Presets.lastIndex)].colors
            Box(
                Modifier.fillMaxSize()
                    .background(Brush.linearGradient(colors))
                    .drawBehind {
                        val c1 = Offset(size.width * 0.15f, size.height * 0.16f)
                        val c2 = Offset(size.width * 0.9f, size.height * 0.7f)
                        drawCircle(Brush.radialGradient(listOf(Color.White.copy(0.22f), Color.Transparent), c1, size.width * 0.8f), size.width * 0.8f, c1)
                        drawCircle(Brush.radialGradient(listOf(colors.first().copy(0.55f), Color.Transparent), c2, size.width * 0.9f), size.width * 0.9f, c2)
                    }
            )
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(0.25f), Color.Black.copy(0.6f)))))
    }
}

// ---------- album art ----------

object ArtCache {
    private val cache = LruCache<Long, ImageBitmap>(60)
    private val missing = HashSet<Long>()

    /** Reads the cover exactly as it is in the file. Never modified. */
    @Synchronized
    fun get(ctx: Context, s: Song): ImageBitmap? {
        cache[s.albumId]?.let { return it }
        if (s.albumId in missing) return null
        return try {
            ctx.contentResolver.loadThumbnail(s.uri, Size(400, 400), null).asImageBitmap()
                .also { cache.put(s.albumId, it) }
        } catch (_: Exception) {
            missing.add(s.albumId)
            null
        }
    }
}

@Composable
fun AlbumArt(song: Song?, modifier: Modifier, shape: Shape = RoundedCornerShape(20.dp)) {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, song?.id) {
        value = if (song == null) null else withContext(Dispatchers.IO) { ArtCache.get(ctx, song) }
    }
    val b = bmp
    Box(
        modifier.clip(shape).background(Brush.linearGradient(listOf(Color(0xFF3A3A5C), Color(0xFF1B1B2F)))),
        contentAlignment = Alignment.Center
    ) {
        if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(0.5f), modifier = Modifier.size(32.dp))
    }
}

// ---------- app shell ----------

private fun audioPermission() =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

private fun hasAudio(ctx: Context) =
    ContextCompat.checkSelfPermission(ctx, audioPermission()) == PackageManager.PERMISSION_GRANTED

@Composable
fun App(vm: PlayerViewModel = viewModel()) {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(hasAudio(ctx)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasAudio(ctx)
        if (granted) vm.reload()
    }
    LaunchedEffect(Unit) { if (granted) vm.reload() }

    Box(Modifier.fillMaxSize()) {
        VibeBackground(vm)
        if (!granted) {
            Column(
                Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(Modifier.glass().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(tr("Let Glass Player find your music"), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(tr("The app only reads the audio files on this phone. It never changes them."), color = Dim, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = {
                        val perms = mutableListOf(audioPermission())
                        if (Build.VERSION.SDK_INT >= 33) perms += Manifest.permission.POST_NOTIFICATIONS
                        launcher.launch(perms.toTypedArray())
                    }) { Text(tr("Allow access")) }
                }
            }
        } else {
            MainScreen(vm)
        }
    }
}

private class TabDef(val key: String, val label: String, val icon: ImageVector)

private val AllTabs = listOf(
    TabDef("home", "Home", Icons.Rounded.Home),
    TabDef("songs", "Songs", Icons.Rounded.MusicNote),
    TabDef("playlists", "Playlists", Icons.Rounded.LibraryMusic),
    TabDef("artists", "Artists", Icons.Rounded.Person),
    TabDef("albums", "Albums", Icons.Rounded.Album)
)

@Composable
fun MainScreen(vm: PlayerViewModel) {
    var tab by rememberSaveable { mutableStateOf("home") }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var open by remember { mutableStateOf<Playlist?>(null) }
    val stack = remember { mutableStateListOf<String>() }
    val tabs = AllTabs.filter { it.key !in vm.hiddenTabs }
    val current = if (tabs.any { it.key == tab }) tab else "home"

    BackHandler(stack.isNotEmpty()) { stack.removeAt(stack.lastIndex) }
    BackHandler(stack.isEmpty() && expanded) { expanded = false }
    BackHandler(stack.isEmpty() && !expanded && open != null) { open = null }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.weight(1f)) {
                when (current) {
                    "home" -> HomeScreen(
                        vm,
                        onOpenPlaylist = { open = it; tab = "playlists" },
                        onSettings = { stack.add("settings") },
                        onAbout = { stack.add("about") }
                    )
                    "songs" -> SongsScreen(vm)
                    "playlists" -> GroupsScreen(vm, "Playlists", "Made automatically from your music", vm.playlists, open) { open = it }
                    "artists" -> GroupsScreen(vm, "Artists", "Grouped by artist", vm.artists, open) { open = it }
                    else -> GroupsScreen(vm, "Albums", "Grouped by album", vm.albums, open) { open = it }
                }
            }
            if (vm.current != null) MiniPlayer(vm) { expanded = true }
            BottomBar(tabs, current) { tab = it; open = null }
        }

        AnimatedVisibility(
            visible = expanded && vm.current != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) { NowPlaying(vm, onClose = { expanded = false }, onEqualizer = { stack.add("eq") }) }

        if (stack.isNotEmpty()) {
            Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
                VibeBackground(vm)
                when (stack.last()) {
                    "settings" -> SettingsScreen(vm, onBack = { stack.removeAt(stack.lastIndex) }, onOpen = { stack.add(it) })
                    "eq" -> EqualizerScreen(vm) { stack.removeAt(stack.lastIndex) }
                    else -> AboutScreen { stack.removeAt(stack.lastIndex) }
                }
            }
        }

        if (vm.lyricsChoice == null && vm.online && vm.songs.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = {},
                containerColor = Color(0xFF1E1E2C),
                title = { Text(tr("Find lyrics for your songs?"), color = Ink) },
                text = { Text(tr("Lyrics are downloaded from LRCLIB and saved inside the app. Your song files are never changed."), color = Dim) },
                confirmButton = { TextButton(onClick = { vm.chooseLyrics(true) }) { Text(tr("Yes, find lyrics")) } },
                dismissButton = { TextButton(onClick = { vm.chooseLyrics(false) }) { Text(tr("No")) } }
            )
        }
    }
}

@Composable
private fun BottomBar(tabs: List<TabDef>, tab: String, onTab: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)
            .glass(RoundedCornerShape(30.dp), 0.14f).padding(6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        tabs.forEach { t ->
            Row(
                Modifier.clip(RoundedCornerShape(24.dp))
                    .background(if (tab == t.key) Color.White.copy(0.22f) else Color.Transparent)
                    .clickable { onTab(t.key) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .animateContentSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(t.icon, null, tint = Ink, modifier = Modifier.size(22.dp))
                if (tab == t.key) Text(tr(t.label), color = Ink, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun MiniPlayer(vm: PlayerViewModel, onOpen: () -> Unit) {
    val s = vm.current ?: return
    var drag by remember { mutableFloatStateOf(0f) }
    val progress = if (s.durationMs > 0) (vm.position.toFloat() / s.durationMs).coerceIn(0f, 1f) else 0f
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp)
            .glass(RoundedCornerShape(26.dp), 0.14f)
            .clickable { onOpen() }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(onDragEnd = {
                    if (drag < -120f) vm.next() else if (drag > 120f) vm.prev()
                    drag = 0f
                }) { _, d -> drag += d }
            }
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AlbumArt(s, Modifier.size(46.dp), RoundedCornerShape(14.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(s.title, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                Text(s.artist, color = Dim, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
            }
            IconButton(onClick = { vm.toggleFavorite(s.id) }) {
                Icon(
                    if (vm.isFavorite(s.id)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = tr("Favorites"),
                    tint = if (vm.isFavorite(s.id)) Color(0xFFFF6B91) else Dim,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = { vm.toggle() }) {
                Icon(if (vm.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Ink, modifier = Modifier.size(30.dp))
            }
        }
        Box(Modifier.fillMaxWidth(progress).height(2.dp).background(Color.White.copy(0.7f)))
    }
}

// ---------- tabs ----------

@Composable
fun HomeScreen(vm: PlayerViewModel, onOpenPlaylist: (Playlist) -> Unit, onSettings: () -> Unit, onAbout: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var colors by remember { mutableStateOf(false) }
    fun list(name: String) = vm.playlists.firstOrNull { it.name == name }?.songs.orEmpty()

    if (colors) ColorDialog(vm) { colors = false }

    LazyColumn(contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).padding(top = 12.dp)) {
                    Text(tr("Library"), color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Text("${vm.songs.size} ${tr("songs")}" + (if (vm.lyricsStatus.isNotEmpty()) "  ·  ${vm.lyricsStatus}" else ""), color = Dim)
                }
                if (vm.songs.isNotEmpty()) {
                    IconButton(onClick = {
                        if (!vm.shuffle) vm.toggleShuffle()
                        vm.play(vm.songs, 0)
                    }) { Icon(Icons.Rounded.Shuffle, tr("Shuffle"), tint = Ink) }
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, null, tint = Ink) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(tr("Change color")) }, onClick = { menu = false; colors = true })
                        DropdownMenuItem(text = { Text(tr("Settings")) }, onClick = { menu = false; onSettings() })
                        DropdownMenuItem(text = { Text(tr("About")) }, onClick = { menu = false; onAbout() })
                    }
                }
            }
        }
        item { Shelf("Recently added", list(RECENT_ADDED).take(15), vm) }
        item { Shelf("Favorites", list("Favorites").take(15), vm) }
        item { Shelf("Recently played", list(RECENT_PLAYED).take(15), vm) }
        item { Shelf("Most played", list(MOST_PLAYED).take(15), vm) }
        val artistLists = vm.playlists.filter { it.name !in listOf(RECENT_ADDED, RECENT_PLAYED, MOST_PLAYED, "Favorites") }
        if (artistLists.isNotEmpty()) item {
            Column {
                Text(tr("Playlists"), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    itemsIndexed(vm.playlists) { _, p ->
                        CardBase(p.songs.firstOrNull(), tr(p.name), "${p.songs.size} ${tr("songs")}") { onOpenPlaylist(p) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Shelf(title: String, songs: List<Song>, vm: PlayerViewModel) {
    if (songs.isEmpty()) return
    Column {
        Text(tr(title), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(10.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            itemsIndexed(songs) { i, s -> CardBase(s, s.title, s.artist) { vm.play(songs, i) } }
        }
    }
}

@Composable
private fun CardBase(art: Song?, title: String, subtitle: String, onClick: () -> Unit) {
    Column(Modifier.width(150.dp).glass(RoundedCornerShape(26.dp)).clickable { onClick() }.padding(8.dp)) {
        AlbumArt(art, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(20.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 4.dp))
        Text(subtitle, color = Dim, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

@Composable
private fun SongRow(
    s: Song,
    active: Boolean,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp), if (active) 0.22f else 0.10f).clickable { onClick() }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(s, Modifier.size(52.dp), RoundedCornerShape(14.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(s.title, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            Text(s.artist, color = Dim, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
        }
        Text(fmt(s.durationMs), color = Dim, fontSize = 13.sp)
        IconButton(onClick = onFavorite, modifier = Modifier.size(40.dp)) {
            Icon(
                if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = tr("Favorites"),
                tint = if (favorite) Color(0xFFFF6B91) else Dim,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun SongsScreen(vm: PlayerViewModel) {
    var q by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf("Recently added") }
    var sortMenu by remember { mutableStateOf(false) }
    val list = remember(vm.songs, q, sort) {
        val filtered = if (q.isBlank()) vm.songs else vm.songs.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
        }
        when (sort) {
            "Title" -> filtered.sortedBy { it.title.lowercase() }
            "Artist" -> filtered.sortedBy { it.artist.lowercase() }
            "Duration" -> filtered.sortedByDescending { it.durationMs }
            else -> filtered.sortedByDescending { it.added }
        }
    }
    Column {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(tr("Songs"), color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box {
                IconButton(onClick = { sortMenu = true }) { Icon(Icons.Rounded.Sort, tr("Sort"), tint = Ink) }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    listOf("Recently added", "Title", "Artist", "Duration").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(tr(option)) },
                            onClick = { sort = option; sortMenu = false }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        TextField(
            value = q, onValueChange = { q = it }, singleLine = true,
            placeholder = { Text(tr("Search songs or artists")) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = Ink, unfocusedTextColor = Ink, cursorColor = Ink,
                focusedPlaceholderColor = Dim, unfocusedPlaceholderColor = Dim
            ),
            modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth().glass(RoundedCornerShape(22.dp))
        )
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (list.isEmpty()) {
                item {
                    Text(
                        if (q.isBlank()) tr("No music found") else tr("No matching songs"),
                        color = Dim,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp)
                    )
                }
            }
            itemsIndexed(list, key = { _, s -> s.id }) { i, s ->
                SongRow(s, vm.current?.id == s.id, vm.isFavorite(s.id), { vm.toggleFavorite(s.id) }) { vm.play(list, i) }
            }
        }
    }
}

@Composable
fun GroupsScreen(vm: PlayerViewModel, title: String, subtitle: String, groups: List<Playlist>, open: Playlist?, setOpen: (Playlist?) -> Unit) {
    if (open != null) {
        Column {
            Text(tr("‹  ") + tr(title), color = Dim, modifier = Modifier.clickable { setOpen(null) }.padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 4.dp))
            Text(tr(open.name), color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 20.dp))
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(open.songs, key = { _, s -> s.id }) { i, s ->
                    SongRow(s, vm.current?.id == s.id, vm.isFavorite(s.id), { vm.toggleFavorite(s.id) }) { vm.play(open.songs, i) }
                }
            }
        }
    } else {
        Column {
            Text(tr(title), color = Ink, fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 20.dp))
            Text(tr(subtitle), color = Dim, modifier = Modifier.padding(start = 20.dp, bottom = 12.dp))
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(groups) { _, p ->
                    Row(
                        Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp), 0.10f).clickable { setOpen(p) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AlbumArt(p.songs.firstOrNull(), Modifier.size(56.dp), RoundedCornerShape(16.dp))
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(tr(p.name), color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                            Text("${p.songs.size} ${tr("songs")}", color = Dim, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

// ---------- now playing ----------

fun fmt(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun NowPlaying(vm: PlayerViewModel, onClose: () -> Unit, onEqualizer: () -> Unit) {
    val song = vm.current ?: return
    val ctx = LocalContext.current
    var showLyrics by remember { mutableStateOf(false) }
    var seek by remember { mutableStateOf<Float?>(null) }
    var drag by remember { mutableFloatStateOf(0f) }
    var menu by remember { mutableStateOf(false) }
    val art by produceState<ImageBitmap?>(null, song.id) { value = withContext(Dispatchers.IO) { ArtCache.get(ctx, song) } }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B0B12)).pointerInput(Unit) { detectTapGestures { } }) {
        art?.let {
            Image(it, null, Modifier.fillMaxSize().blur(60.dp, BlurredEdgeTreatment.Unbounded).alpha(0.9f), contentScale = ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(0.35f), Color.Black.copy(0.75f)))))
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp).pointerInput(Unit) {
                    detectVerticalDragGestures(onDragEnd = { if (drag > 120f) onClose(); drag = 0f }) { _, d -> drag += d }
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) { Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Ink, modifier = Modifier.size(32.dp)) }
                Spacer(Modifier.weight(1f))
                Box {
                    Box(
                        Modifier.size(40.dp).glass(CircleShape, 0.16f).clickable { menu = true },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.Menu, null, tint = Ink, modifier = Modifier.size(22.dp)) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(tr("Equalizer")) }, onClick = { menu = false; onEqualizer() })
                        DropdownMenuItem(
                            text = { Text(tr("Sleep timer") + ": " + if (vm.sleepMinutes == 0) tr("Off") else "${vm.sleepMinutes} " + tr("min")) },
                            onClick = { vm.cycleSleep() }
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (showLyrics) tr("Cover") else tr("Lyrics"), color = Ink, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.glass(CircleShape, 0.16f).clickable { showLyrics = !showLyrics }.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }

            Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                if (showLyrics) {
                    LyricsView(vm, Modifier.fillMaxSize().glass(RoundedCornerShape(28.dp), 0.10f))
                } else {
                    AlbumArt(
                        song,
                        Modifier.fillMaxWidth().aspectRatio(1f, matchHeightConstraintsFirst = true).shadow(28.dp, RoundedCornerShape(32.dp)),
                        RoundedCornerShape(32.dp)
                    )
                }
            }

            Text(song.title, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, color = Dim, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)

            val total = song.durationMs.coerceAtLeast(1L).toFloat()
            Slider(
                value = (seek ?: vm.position.toFloat()).coerceIn(0f, total),
                onValueChange = { seek = it },
                onValueChangeFinished = { seek?.let { vm.seekTo(it.toLong()) }; seek = null },
                valueRange = 0f..total,
                colors = SliderDefaults.colors(thumbColor = Ink, activeTrackColor = Ink, inactiveTrackColor = Color.White.copy(0.25f))
            )
            Row(Modifier.fillMaxWidth()) {
                Text(fmt((seek ?: vm.position.toFloat()).toLong()), color = Dim, fontSize = 12.sp)
                Spacer(Modifier.weight(1f))
                Text(fmt(song.durationMs), color = Dim, fontSize = 12.sp)
            }

            Row(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { vm.toggleShuffle() }) { Icon(Icons.Rounded.Shuffle, null, tint = if (vm.shuffle) Ink else Dim) }
                IconButton(onClick = { vm.prev() }, modifier = Modifier.size(56.dp)) { Icon(Icons.Rounded.SkipPrevious, null, tint = Ink, modifier = Modifier.size(36.dp)) }
                Box(Modifier.size(76.dp).glass(CircleShape, 0.2f).clickable { vm.toggle() }, contentAlignment = Alignment.Center) {
                    Icon(if (vm.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Ink, modifier = Modifier.size(40.dp))
                }
                IconButton(onClick = { vm.next() }, modifier = Modifier.size(56.dp)) { Icon(Icons.Rounded.SkipNext, null, tint = Ink, modifier = Modifier.size(36.dp)) }
                IconButton(onClick = { vm.cycleRepeat() }) {
                    Icon(
                        if (vm.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, null,
                        tint = if (vm.repeat != Player.REPEAT_MODE_OFF) Ink else Dim
                    )
                }
            }
        }
    }
}

@Composable
fun LyricsView(vm: PlayerViewModel, modifier: Modifier) {
    val lines = vm.lyrics
    Box(modifier, contentAlignment = Alignment.Center) {
        if (lines.isEmpty()) {
            Text(
                if (vm.lyricsChoice == "yes") tr("No lyrics for this song yet") else tr("Turn on lyrics to see them here"),
                color = Dim, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp)
            )
        } else {
            val timed = lines.any { it.timeMs >= 0 }
            val active = if (timed) lines.indexOfLast { it.timeMs in 0..vm.position } else -1
            val state = rememberLazyListState()
            LaunchedEffect(active) { if (active >= 0) state.animateScrollToItem((active - 2).coerceAtLeast(0)) }
            LazyColumn(state = state, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                itemsIndexed(lines) { i, l ->
                    Text(
                        l.text.ifBlank { "♪" },
                        color = if (!timed || i == active) Ink else Color.White.copy(0.4f),
                        fontSize = if (i == active) 22.sp else 18.sp,
                        fontWeight = if (i == active) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
