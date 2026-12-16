package tv.smartflash.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import tv.smartflash.LocalApp
import tv.smartflash.Screen
import tv.smartflash.data.Catalog
import tv.smartflash.system.LaunchResult
import tv.smartflash.ui.*

@Composable
fun SettingsScreen() {
    val app = LocalApp.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        ScreenHeader("Settings", null, onBack = { app.nav.back() })
        SettingsContent()
    }
}

@Composable
private fun SettingLink(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth().padding(vertical = 5.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Neon.Cyan, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Neon.Text)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Neon.Muted)
            }
            Icon(Icons.Filled.ChevronRight, null, tint = Neon.Muted)
        }
    }
}

@Composable
fun SettingsContent() {
    val app = LocalApp.current
    val p = app.prefs
    val toast = rememberToast()
    var confirmReset by remember { mutableStateOf(false) }
    fun sys(action: String) { val r = app.launcher.start(Intent(action)); if (r is LaunchResult.Failed) toast(r.reason) }

    SectionTitle("TV system")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FilterChipNeon("Google TV mode", p.system == "google") { p.updateSystem("google"); if (!p.setupDone) p.completeSetup(true) }
        FilterChipNeon("Fire TV mode", p.system == "fire") { p.updateSystem("fire"); if (!p.setupDone) p.completeSetup(true) }
    }
    if (p.system != null && app.nav.current == Screen.Settings) {
        Spacer(Modifier.height(8.dp))
        NeonButton("Open my TV home", Icons.Filled.Home, primary = false) { app.nav.reset(Screen.Home) }
    }

    SectionTitle("Television")
    SettingLink(Icons.Filled.Tv, "TV brand", p.brand ?: "Not selected") { app.nav.go(Screen.Connect) }
    SettingLink(Icons.Filled.Usb, "USB & HDMI compatibility check", "Check cable, data mode, HDMI and USB debugging") { app.nav.go(Screen.Connect) }

    SectionTitle("Devices")
    SettingLink(Icons.Filled.Bluetooth, "Bluetooth", "Scan, pair and manage devices") { app.nav.go(Screen.Bluetooth) }
    SettingLink(Icons.Filled.SettingsRemote, "Virtual remote", "Volume, playback and quick launch") { app.nav.go(Screen.Remote) }

    SectionTitle("Home screen")
    SettingLink(Icons.Filled.Apps, "App shortcuts", "${p.shortcuts.size} shortcuts · add, remove and reorder") { app.nav.go(Screen.ManageShortcuts) }
    Catalog.homeRows.forEach { (id, label) -> ToggleRow("Show \"$label\"", null, id !in p.hiddenRows) { p.toggleRow(id) } }

    SectionTitle("Display & accessibility")
    ToggleRow("Animations", "Focus zoom and screen transitions", p.animations) { p.updateAnimations(it) }
    ToggleRow("Large text", "Bigger text for viewing from the sofa", p.largeText) { p.updateLargeText(it) }

    SectionTitle("Kids")
    SettingLink(Icons.Filled.ChildCare, "Parental controls & Kids Mode", if (p.kidsPin == null) "PIN not set" else "PIN set · ${p.kidsAllowedApps.size} apps allowed") { app.nav.go(Screen.Parental) }

    SectionTitle("Android system settings")
    SettingLink(Icons.Filled.Wifi, "Network & Wi-Fi", "Opens Android settings") { sys(Settings.ACTION_WIFI_SETTINGS) }
    SettingLink(Icons.Filled.DisplaySettings, "Display", "Resolution, brightness, screen saver") { sys(Settings.ACTION_DISPLAY_SETTINGS) }
    SettingLink(Icons.Filled.VolumeUp, "Sound", "Opens Android sound settings") { sys(Settings.ACTION_SOUND_SETTINGS) }
    SettingLink(Icons.Filled.DeveloperMode, "Developer options", "USB debugging (if enabled on this device)") { sys(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS) }
    SettingLink(Icons.Filled.Settings, "All Android settings", "Opens the full Android settings app") { sys(Settings.ACTION_SETTINGS) }

    SectionTitle("App")
    SettingLink(Icons.Filled.Info, "About SMART FLASH TV", "Version 1.0.0") { app.nav.go(Screen.About) }
    SettingLink(Icons.Filled.RestartAlt, "Run setup again", "Pick brand and TV system again") { app.nav.reset(Screen.Welcome) }
    SettingLink(Icons.Filled.DeleteForever, "Reset all preferences", "Clears favorites, shortcuts, PIN and setup") { confirmReset = true }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset everything?") },
            text = { Text("This clears your shortcuts, favorites, watchlist, parental PIN and setup choices.") },
            confirmButton = { TextButton({ confirmReset = false; p.resetAll(); app.nav.reset(Screen.Welcome) }) { Text("Reset") } },
            dismissButton = { TextButton({ confirmReset = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun ManageShortcutsScreen() {
    val app = LocalApp.current
    val p = app.prefs
    val installed = rememberInstalledApps()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        ScreenHeader("App shortcuts", "Add, remove and organize your launcher", onBack = { app.nav.back() })
        SectionTitle("Current order")
        if (p.shortcuts.isEmpty()) EmptyNote("No shortcuts yet. Add some below.")
        p.shortcuts.forEachIndexed { i, id ->
            val s = app.resolveShortcut(id) ?: return@forEachIndexed
            GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", color = Neon.Cyan, style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(32.dp))
                    Text(s.name, color = Neon.Text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconBtn(Icons.Filled.ArrowUpward, "Move up", i > 0) { p.moveShortcut(id, -1) }
                    IconBtn(Icons.Filled.ArrowDownward, "Move down", i < p.shortcuts.lastIndex) { p.moveShortcut(id, 1) }
                    IconBtn(Icons.Filled.RemoveCircle, "Remove", true) { p.toggleShortcut(id) }
                }
            }
        }
        SectionTitle("Streaming & system apps")
        Catalog.apps.filter { it.id !in p.shortcuts }.forEach { k ->
            AddRow(k.name, if (app.launcher.isAvailable(k)) "Installed" else "Not installed · opens on the web") { p.toggleShortcut(k.id) }
        }
        SectionTitle("Installed apps")
        if (installed.isEmpty()) EmptyNote("Loading installed apps…")
        installed.filter { "pkg:${it.packageName}" !in p.shortcuts }.forEach { a ->
            AddRow(a.label, a.packageName) { p.toggleShortcut("pkg:${a.packageName}") }
        }
    }
}

@Composable
private fun IconBtn(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    GlassCard(Modifier.padding(start = 8.dp), onClick = if (enabled) onClick else null, shape = RoundedCornerShape(50), contentPadding = PaddingValues(10.dp)) {
        Icon(icon, label, tint = if (enabled) Neon.Text else Neon.Muted.copy(alpha = 0.4f))
    }
}

@Composable
private fun AddRow(title: String, subtitle: String, onAdd: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp), onClick = onAdd) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Neon.Text, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, color = Neon.Muted, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Filled.AddCircle, "Add", tint = Neon.Green)
        }
    }
}

@Composable
fun PinField(value: String, label: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(4)) },
        label = { Text(label) }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Neon.Cyan, unfocusedBorderColor = Neon.GlassBorder),
        modifier = Modifier.width(220.dp),
    )
}

@Composable
fun ParentalScreen() {
    val app = LocalApp.current
    val p = app.prefs
    val toast = rememberToast()
    var unlocked by remember { mutableStateOf(p.kidsPin == null) }
    var current by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        ScreenHeader("Parental controls", "PIN and Kids Mode apps", onBack = { app.nav.back() })
        if (!unlocked) {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Enter your parental PIN", style = MaterialTheme.typography.titleMedium, color = Neon.Text)
                Spacer(Modifier.height(8.dp))
                PinField(current, "PIN") { current = it }
                Spacer(Modifier.height(8.dp))
                NeonButton("Unlock", Icons.Filled.LockOpen) {
                    if (current == p.kidsPin) unlocked = true else { toast("Wrong PIN."); current = "" }
                }
            }
            return@Column
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Text(if (p.kidsPin == null) "Create a 4-digit PIN" else "Change PIN", style = MaterialTheme.typography.titleMedium, color = Neon.Text)
            Text("The PIN is needed to leave Kids Mode and to change these settings.", color = Neon.Muted, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PinField(newPin, "New PIN") { newPin = it }
                PinField(confirm, "Confirm PIN") { confirm = it }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NeonButton("Save PIN", Icons.Filled.Save) {
                    when {
                        newPin.length != 4 -> toast("PIN must be 4 digits.")
                        newPin != confirm -> toast("PINs don't match.")
                        else -> { p.updateKidsPin(newPin); newPin = ""; confirm = ""; toast("PIN saved.") }
                    }
                }
                if (p.kidsPin != null) NeonButton("Remove PIN", Icons.Filled.LockReset, primary = false) { p.updateKidsPin(null); toast("PIN removed.") }
            }
        }
        SectionTitle("Apps allowed in Kids Mode")
        Catalog.apps.filter { it.id != "settings" }.forEach { k ->
            ToggleRow(k.name, if (k.kidsSafe) "Made for kids" else "General audience", k.id in p.kidsAllowedApps) { p.toggleKidsApp(k.id) }
        }
        Spacer(Modifier.height(16.dp))
        NeonButton("Start Kids Mode", Icons.Filled.ChildCare, Modifier.fillMaxWidth(), enabled = p.kidsPin != null) {
            p.updateKidsActive(true); app.nav.reset(Screen.Kids)
        }
        if (p.kidsPin == null) Text("Set a PIN first so kids can't leave Kids Mode on their own.", color = Neon.Muted, modifier = Modifier.padding(top = 8.dp))
    }
}
