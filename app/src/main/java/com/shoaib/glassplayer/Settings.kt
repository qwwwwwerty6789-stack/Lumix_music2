package com.shoaib.glassplayer

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

internal val FaMore = mapOf(
    "Change color" to "تغییر رنگ", "Settings" to "تنظیمات", "About" to "درباره ما",
    "Equalizer" to "اکولایزر", "Sleep timer" to "تایمر خواب", "On" to "روشن", "sec" to "ثانیه",
    "Sound" to "صدا", "Headphones" to "هدفون", "Playback" to "پخش", "Playlist" to "لیست پخش",
    "Appearance" to "ظاهر", "General" to "عمومی", "Manage tabs" to "مدیریت زبانه‌ها",
    "Bass boost" to "تقویت باس", "Surround" to "صدای فراگیر",
    "Pause when headphones unplug" to "توقف با جدا شدن هدفون",
    "Playback speed" to "سرعت پخش", "Fade between songs" to "محو شدن صدا بین آهنگ‌ها",
    "Skip silence" to "رد کردن بخش‌های بی‌صدا",
    "Play only the tapped song" to "فقط آهنگ انتخاب‌شده پخش شود",
    "When off, the whole list keeps playing" to "وقتی خاموش است، کل لیست ادامه پیدا می‌کند",
    "Permissions" to "مجوزها", "Choose photo" to "انتخاب عکس", "Done" to "تمام",
    "Flat" to "صاف", "Bass" to "باس", "Treble" to "تیز", "Vocal" to "صدای خواننده", "Rock" to "راک",
    "Pop" to "پاپ", "Electronic" to "الکترونیک", "Custom" to "دلخواه", "Version" to "نسخه",
    "A music player with a glass design that plays the music stored on your phone." to "پخش‌کنندهٔ موسیقی با طراحی شیشه‌ای که آهنگ‌های ذخیره‌شده روی گوشی‌ت رو پخش می‌کنه.",
    "It only reads your files and never changes them. Lyrics come from LRCLIB when you allow it." to "فقط فایل‌هات رو می‌خونه و هیچ‌وقت تغییرشون نمی‌ده. متن آهنگ‌ها فقط با اجازهٔ تو از LRCLIB گرفته می‌شن."
)

private val EqPresets = listOf(
    "Flat" to listOf(0, 0, 0, 0, 0),
    "Bass" to listOf(6, 4, 0, 0, 0),
    "Treble" to listOf(0, 0, 0, 4, 6),
    "Vocal" to listOf(-2, 0, 4, 3, -1),
    "Rock" to listOf(5, 3, -1, 3, 5),
    "Pop" to listOf(-1, 3, 4, 2, -1),
    "Electronic" to listOf(5, 3, 0, 3, 5)
)
private val EqLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")

// ---------- small building blocks ----------

@Composable
private fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 20.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Ink) }
        Text(tr(title), color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(tr(title), color = Dim, fontSize = 13.sp, modifier = Modifier.padding(start = 24.dp, top = 18.dp, bottom = 8.dp))
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().glass(RoundedCornerShape(26.dp), 0.10f), content = content)
}

@Composable
private fun RowItem(title: String, sub: String? = null, onClick: (() -> Unit)? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(tr(title), color = Ink, fontSize = 16.sp)
            if (sub != null) Text(sub, color = Dim, fontSize = 13.sp)
        }
        trailing?.invoke()
    }
}

@Composable
private fun SwitchItem(title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    RowItem(title, sub, onClick = { onChange(!checked) }) {
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF8B5CF6),
                uncheckedThumbColor = Color.White, uncheckedTrackColor = Color.White.copy(0.25f),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun SliderItem(title: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row {
            Text(tr(title), color = Ink, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text(valueText, color = Dim)
        }
        Slider(
            value = value, onValueChange = onChange, valueRange = range,
            colors = SliderDefaults.colors(thumbColor = Ink, activeTrackColor = Ink, inactiveTrackColor = Color.White.copy(0.25f))
        )
    }
}

// ---------- change color ----------

@Composable
fun ColorDialog(vm: PlayerViewModel, onDismiss: () -> Unit) {
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { vm.setPhoto(it) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E2C),
        title = { Text(tr("Change color"), color = Ink) },
        text = {
            Column {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Presets.forEachIndexed { i, p ->
                        Box40(vm.bg == i, p.colors) { vm.setPreset(i) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                TextButton(onClick = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Text(tr("Choose photo"))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Done")) } }
    )
}

@Composable
private fun Box40(selected: Boolean, colors: List<Color>, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        Modifier.size(42.dp).clip(CircleShape)
            .background(Brush.linearGradient(colors))
            .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color.White.copy(0.3f), CircleShape)
            .clickable { onClick() }
    )
}

// ---------- settings ----------

@Composable
fun SettingsScreen(vm: PlayerViewModel, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    var colors by remember { mutableStateOf(false) }
    if (colors) ColorDialog(vm) { colors = false }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ScreenHeader("Settings", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Section("Sound") {
                RowItem("Equalizer", if (vm.eqOn) tr("On") else tr("Off"), onClick = { onOpen("eq") })
                SwitchItem("Skip silence", null, vm.skipSilence) { vm.updateSkipSilence(it) }
            }
            Section("Headphones") {
                SliderItem("Bass boost", "${vm.bass}%", vm.bass.toFloat(), 0f..100f) { vm.updateBass(it.roundToInt()) }
                SliderItem("Surround", "${vm.surround}%", vm.surround.toFloat(), 0f..100f) { vm.updateSurround(it.roundToInt()) }
                SwitchItem("Pause when headphones unplug", null, vm.pauseUnplug) { vm.updatePauseUnplug(it) }
            }
            Section("Playback") {
                RowItem(
                    "Sleep timer",
                    if (vm.sleepMinutes == 0) tr("Off") else "${vm.sleepMinutes} " + tr("min"),
                    onClick = { vm.cycleSleep() }
                )
                SliderItem("Playback speed", "%.2fx".format(vm.speed), vm.speed, 0.5f..2f) { vm.updateSpeed((it * 20).roundToInt() / 20f) }
                SliderItem(
                    "Fade between songs",
                    if (vm.fade == 0) tr("Off") else "${vm.fade} " + tr("sec"),
                    vm.fade.toFloat(), 0f..10f
                ) { vm.updateFade(it.roundToInt()) }
            }
            Section("Playlist") {
                SwitchItem("Play only the tapped song", tr("When off, the whole list keeps playing"), vm.queueSingle) { vm.updateQueueSingle(it) }
            }
            Section("Manage tabs") {
                listOf("playlists" to "Playlists", "artists" to "Artists", "albums" to "Albums").forEach { (key, label) ->
                    SwitchItem(label, null, key !in vm.hiddenTabs) { vm.toggleTab(key) }
                }
            }
            Section("Appearance") {
                RowItem("Change color", onClick = { colors = true })
            }
            Section("General") {
                RowItem("Permissions", onClick = {
                    ctx.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            .setData(Uri.fromParts("package", ctx.packageName, null))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                })
                RowItem("About", onClick = { onOpen("about") })
            }
        }
    }
}

// ---------- equalizer ----------

@Composable
fun EqualizerScreen(vm: PlayerViewModel, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ScreenHeader("Equalizer", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp)) {
            Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().glass(RoundedCornerShape(26.dp), 0.10f)) {
                SwitchItem("Equalizer", null, vm.eqOn) { vm.updateEqOn(it) }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EqPresets.forEach { (name, vals) ->
                    Text(
                        tr(name), color = Ink, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .glass(CircleShape, if (vm.eqPreset == name) 0.34f else 0.12f)
                            .clickable { vm.setEqPreset(name, vals) }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
                if (vm.eqPreset == "Custom") {
                    Text(
                        tr("Custom"), color = Ink, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.glass(CircleShape, 0.34f).padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
            Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().glass(RoundedCornerShape(26.dp), 0.10f)) {
                EqLabels.forEachIndexed { i, label ->
                    SliderItem(label, "${vm.eqVals[i]} dB", vm.eqVals[i].toFloat(), -12f..12f) { vm.setEqBand(i, it.roundToInt()) }
                }
            }
        }
    }
}

// ---------- about ----------

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val version = (try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName } catch (e: Exception) { null }) ?: "1.0"
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        ScreenHeader("About", onBack)
        Column(Modifier.padding(16.dp).fillMaxWidth().glass(RoundedCornerShape(26.dp), 0.10f).padding(24.dp)) {
            Text("Glass Player", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(tr("Version") + " " + version, color = Dim)
            Spacer(Modifier.height(16.dp))
            Text(tr("A music player with a glass design that plays the music stored on your phone."), color = Ink)
            Spacer(Modifier.height(10.dp))
            Text(tr("It only reads your files and never changes them. Lyrics come from LRCLIB when you allow it."), color = Dim)
        }
    }
}
