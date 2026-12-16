package tv.smartflash.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import tv.smartflash.LocalApp
import tv.smartflash.system.BtDevice
import tv.smartflash.system.DeviceKind
import tv.smartflash.system.LaunchResult
import tv.smartflash.ui.*

@Composable
fun BluetoothScreen() {
    val app = LocalApp.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        ScreenHeader("Bluetooth", "Scan, pair and manage devices", onBack = { app.nav.back() })
        BluetoothContent()
    }
}

fun kindIcon(k: DeviceKind) = when (k) {
    DeviceKind.AUDIO -> Icons.Filled.Headphones
    DeviceKind.INPUT -> Icons.Filled.Keyboard
    DeviceKind.GAMEPAD -> Icons.Filled.SportsEsports
    DeviceKind.PHONE -> Icons.Filled.Smartphone
    DeviceKind.COMPUTER -> Icons.Filled.Computer
    DeviceKind.TV -> Icons.Filled.Tv
    DeviceKind.WEARABLE -> Icons.Filled.Watch
    DeviceKind.OTHER -> Icons.Filled.Bluetooth
}

@Composable
fun BluetoothContent() {
    val app = LocalApp.current
    val bt = app.bluetooth
    val toast = rememberToast()
    var permissionTick by remember { mutableIntStateOf(0) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        permissionTick++
        if (res.values.all { it }) bt.start() else toast("Bluetooth permission was denied. You can allow it in Android Settings → Apps → SMART FLASH TV.")
    }
    val enableLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { bt.start() }
    val hasPerm = remember(permissionTick, bt.isEnabled) { bt.hasPermissions() }

    LaunchedEffect(bt.lastMessage) { bt.lastMessage?.let { toast(it); bt.lastMessage = null } }

    fun openSystemBt() {
        val r = app.launcher.start(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        if (r is LaunchResult.Failed) toast(r.reason)
    }

    if (!bt.isSupported) {
        GlassCard(Modifier.fillMaxWidth()) {
            Text("This device has no Bluetooth hardware.", color = Neon.Red, style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    // Status card
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (bt.isEnabled) Icons.Filled.BluetoothConnected else Icons.Filled.BluetoothDisabled, null,
                tint = if (bt.isEnabled) Neon.Blue else Neon.Muted, modifier = Modifier.size(40.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(if (bt.isEnabled) "Bluetooth is on" else "Bluetooth is off", style = MaterialTheme.typography.titleLarge, color = Neon.Text)
                Text(
                    when {
                        !hasPerm -> "Permission needed to see and pair devices."
                        bt.adapterName != null -> "Visible to paired devices as \"${bt.adapterName}\""
                        else -> "Ready"
                    }, color = Neon.Muted
                )
            }
            when {
                !hasPerm -> NeonButton("Allow", Icons.Filled.Lock) { permLauncher.launch(bt.requiredPermissions()) }
                !bt.isEnabled -> NeonButton("Turn on", Icons.Filled.Bluetooth) {
                    try { enableLauncher.launch(bt.enableIntent()) } catch (e: Exception) { openSystemBt() }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (bt.isScanning) {
            NeonButton("Stop scanning", Icons.Filled.Stop) { bt.stopScan() }
            CircularProgressIndicator(Modifier.size(28.dp), color = Neon.Cyan, strokeWidth = 3.dp)
            Text("Scanning for nearby devices…", color = Neon.Muted)
        } else {
            NeonButton("Scan for devices", Icons.Filled.BluetoothSearching, enabled = hasPerm && bt.isEnabled) { bt.startScan() }
        }
        NeonButton("Android Bluetooth settings", Icons.Filled.OpenInNew, primary = false) { openSystemBt() }
    }

    val all = bt.devices.values.toList()
    val paired = all.filter { it.paired }.sortedWith(compareByDescending<BtDevice> { it.connected }.thenBy { it.name })
    val available = all.filter { !it.paired }.sortedWith(compareByDescending<BtDevice> { it.rssi ?: -200 }.thenBy { it.name })

    SectionTitle("Paired devices (${paired.size})")
    if (paired.isEmpty()) EmptyNote(if (hasPerm) "No paired devices yet." else "Allow Bluetooth permission to see paired devices.")
    paired.forEach { d -> DeviceRow(d) }

    SectionTitle("Available devices (${available.size})")
    if (available.isEmpty()) EmptyNote(if (bt.isScanning) "Looking… make sure the device is in pairing mode." else "Press Scan to find devices in pairing mode.")
    available.forEach { d -> DeviceRow(d) }

    SectionTitle("Tips")
    RequirementCard(Icons.Filled.SettingsRemote, "Remotes, keyboards & game controllers", "Put the device in pairing mode, scan, then pair. Once paired, Android uses it as an input device across every app.")
    RequirementCard(Icons.Filled.Speaker, "Speakers & headphones", "After pairing, audio switches automatically. If it doesn't, use Connect, or Android Bluetooth settings on devices that block apps from connecting audio.")
}

@Composable
private fun DeviceRow(d: BtDevice) {
    val bt = LocalApp.current.bluetooth
    GlassCard(Modifier.fillMaxWidth().padding(vertical = 5.dp), selected = d.connected) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(kindIcon(d.kind), null, tint = if (d.connected) Neon.Green else Neon.Cyan, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(d.name, style = MaterialTheme.typography.titleMedium, color = Neon.Text)
                val status = when {
                    d.pairing -> "Pairing…"
                    d.connected -> "Connected"
                    d.paired -> "Paired · not connected"
                    else -> "Not paired"
                }
                Text(status + (d.rssi?.let { " · signal $it dBm" } ?: "") + " · ${d.address}", color = if (d.connected) Neon.Green else Neon.Muted, style = MaterialTheme.typography.bodySmall)
            }
            if (d.pairing) {
                val t = rememberInfiniteTransition(label = "pair")
                val r by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "rot")
                Icon(Icons.Filled.Sync, null, tint = Neon.Yellow, modifier = Modifier.rotate(r))
            } else if (!d.paired) {
                NeonButton("Pair", Icons.Filled.Link) { bt.pair(d.address) }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (d.kind == DeviceKind.AUDIO || d.kind == DeviceKind.OTHER) {
                        NeonButton(if (d.connected) "Disconnect" else "Connect", if (d.connected) Icons.Filled.LinkOff else Icons.Filled.Link, primary = !d.connected) {
                            bt.setAudioConnection(d.address, !d.connected)
                        }
                    }
                    NeonButton("Forget", Icons.Filled.Delete, primary = false) { bt.unpair(d.address) }
                }
            }
        }
    }
}
