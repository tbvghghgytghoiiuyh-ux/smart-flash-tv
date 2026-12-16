package tv.smartflash.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import tv.smartflash.LocalApp
import tv.smartflash.Screen
import tv.smartflash.data.Catalog
import tv.smartflash.ui.*

@Composable
private fun RemoteKey(icon: ImageVector, label: String, size: Dp = 72.dp, accent: Color = Neon.Text, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GlassCard(Modifier.size(size), onClick = onClick, shape = RoundedCornerShape(50), contentPadding = PaddingValues(0.dp)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(icon, label, tint = accent, modifier = Modifier.size(size * 0.45f)) }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = Neon.Muted, style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * Virtual remote. Every key does something real on this device:
 * volume changes the system volume, playback keys control whatever app is playing
 * (YouTube, Netflix, Spotify…), Home opens the Android home screen.
 */
@Composable
fun RemoteScreen() {
    val app = LocalApp.current
    val r = app.remote
    val toast = rememberToast()
    var volume by remember { mutableIntStateOf(r.volumePercent) }
    var muted by remember { mutableStateOf(r.isMuted) }
    var playing by remember { mutableStateOf(r.isMusicActive) }
    LaunchedEffect(Unit) { while (true) { volume = r.volumePercent; muted = r.isMuted; playing = r.isMusicActive; delay(800) } }
    fun refresh() { volume = r.volumePercent; muted = r.isMuted }
    val voice = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { res ->
        val text = res.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (text != null) { val lr = app.launcher.searchYouTube(text); if (lr is tv.smartflash.system.LaunchResult.Failed) toast(lr.reason) }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ScreenHeader("Virtual remote", "Controls this device's volume and the app that's playing", onBack = { app.nav.back() })
        GlassCard(Modifier.widthIn(max = 460.dp).fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(if (playing) Neon.Green else Neon.Muted)
                Spacer(Modifier.width(8.dp))
                Text(if (playing) "Media is playing" else "Nothing playing", color = Neon.Muted, modifier = Modifier.weight(1f))
                Text(if (muted) "Muted" else "Volume $volume%", color = Neon.Text, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(20.dp))
            // Top row
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RemoteKey(Icons.Filled.Home, "Home", accent = Neon.Cyan) { r.goHome() }
                RemoteKey(Icons.Filled.Mic, "Voice") {
                    try {
                        voice.launch(android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
                    } catch (e: Exception) { toast("Voice search is not available on this device.") }
                }
                RemoteKey(Icons.Filled.Settings, "Settings") { app.nav.go(Screen.Settings) }
            }
            Spacer(Modifier.height(20.dp))
            // Playback ring: up/down = volume, left/right = seek, centre = play/pause
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RemoteKey(Icons.Filled.KeyboardArrowUp, "Vol +") { r.volumeUp(); refresh() }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RemoteKey(Icons.Filled.FastRewind, "Rewind") { r.rewind() }
                        Spacer(Modifier.width(16.dp))
                        RemoteKey(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play / Pause", size = 96.dp, accent = Neon.Cyan) { r.playPause() }
                        Spacer(Modifier.width(16.dp))
                        RemoteKey(Icons.Filled.FastForward, "Forward") { r.fastForward() }
                    }
                    RemoteKey(Icons.Filled.KeyboardArrowDown, "Vol −") { r.volumeDown(); refresh() }
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RemoteKey(Icons.Filled.SkipPrevious, "Previous") { r.previous() }
                RemoteKey(Icons.Filled.Stop, "Stop") { r.stop() }
                RemoteKey(Icons.Filled.SkipNext, "Next") { r.next() }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                RemoteKey(Icons.AutoMirrored.Filled.VolumeUp, "Louder") { r.volumeUp(); refresh() }
                RemoteKey(Icons.AutoMirrored.Filled.VolumeOff, if (muted) "Unmute" else "Mute") { r.toggleMute(); refresh() }
                RemoteKey(Icons.Filled.Bluetooth, "Bluetooth") { app.nav.go(Screen.Bluetooth) }
            }
            Spacer(Modifier.height(20.dp))
            Text("Quick launch", color = Neon.Text, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("youtube", "netflix", "disney", "prime").forEach { id ->
                    val s = app.resolveShortcut(id)!!
                    GlassCard(onClick = { app.launchShortcut(s, toast) }, shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        background = androidx.compose.ui.graphics.Brush.linearGradient(listOf(s.color, s.color.copy(alpha = 0.6f)))) {
                        Text(s.name, color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "To control a TV from your phone, install SMART FLASH TV on the TV and pair a Bluetooth remote or keyboard in Bluetooth settings. " +
                "Android does not allow ordinary apps to press keys inside other apps, so arrow navigation inside other apps uses your physical remote.",
            color = Neon.Muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.widthIn(max = 560.dp)
        )
    }
}
