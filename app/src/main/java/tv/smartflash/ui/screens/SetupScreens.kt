package tv.smartflash.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import tv.smartflash.LocalApp
import tv.smartflash.Screen
import tv.smartflash.data.Catalog
import tv.smartflash.system.ConnectionReport
import tv.smartflash.system.LinkStatus
import tv.smartflash.ui.*

@Composable
fun WelcomeScreen() {
    val app = LocalApp.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Logo(140.dp)
        Spacer(Modifier.height(16.dp))
        Text("SMART FLASH TV", style = MaterialTheme.typography.displayMedium, color = Neon.Text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("Turn your television into a smarter experience.", style = MaterialTheme.typography.titleLarge, color = Neon.Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(36.dp))
        NeonButton("START NOW", Icons.Filled.Bolt, Modifier.widthIn(min = 260.dp).focusRequester(focus)) { app.nav.go(Screen.Connect) }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            NeonButton("Settings", Icons.Filled.Settings, primary = false) { app.nav.go(Screen.Settings) }
            NeonButton("About", Icons.Filled.Info, primary = false) { app.nav.go(Screen.About) }
        }
        if (app.prefs.setupDone && app.prefs.system != null) {
            Spacer(Modifier.height(16.dp))
            NeonButton("Go to my TV home", Icons.Filled.Home, primary = false) { app.nav.reset(Screen.Home) }
        }
    }
}

@Composable
fun statusColor(s: LinkStatus) = when (s) {
    LinkStatus.NOT_CONNECTED -> Neon.Muted
    LinkStatus.CHECKING -> Neon.Yellow
    LinkStatus.CONNECTED -> Neon.Green
    LinkStatus.UNSUPPORTED -> Neon.Red
}

fun statusLabel(s: LinkStatus) = when (s) {
    LinkStatus.NOT_CONNECTED -> "Not connected"
    LinkStatus.CHECKING -> "Checking connection…"
    LinkStatus.CONNECTED -> "Connected"
    LinkStatus.UNSUPPORTED -> "Unsupported connection"
}

@Composable
fun ConnectionPanel() {
    val app = LocalApp.current
    var checking by remember { mutableStateOf(true) }
    var report by remember { mutableStateOf<ConnectionReport?>(null) }
    var trigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(trigger) {
        checking = true
        delay(500) // lets the "Checking" state be visible; the result below is the real reading
        report = app.checker.check()
        checking = false
    }
    val status = if (checking) LinkStatus.CHECKING else report?.status ?: LinkStatus.NOT_CONNECTED
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusDot(statusColor(status), 16.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(statusLabel(status), style = MaterialTheme.typography.titleLarge, color = statusColor(status))
                if (!checking && report != null) Text(report!!.summary, color = Neon.Muted, style = MaterialTheme.typography.bodyMedium)
            }
            NeonButton("Check again", Icons.Filled.Refresh, primary = false, enabled = !checking) { trigger++ }
        }
        if (!checking) report?.items?.forEach { item ->
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    when (item.ok) { true -> Icons.Filled.CheckCircle; false -> Icons.Filled.Cancel; null -> Icons.Filled.RemoveCircle },
                    null, tint = when (item.ok) { true -> Neon.Green; false -> Neon.Red; null -> Neon.Muted }
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(item.label, color = Neon.Text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(item.detail, color = Neon.Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun ConnectScreen() {
    val app = LocalApp.current
    val prefs = app.prefs
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        ScreenHeader("Connect your television", "Step 1 of 2", onBack = { app.nav.back() })
        GlassCard(Modifier.fillMaxWidth()) {
            listOf(
                "Connect your phone to your television using a compatible USB data cable.",
                "Make sure the TV supports the required connection.",
                "Select your television brand.",
            ).forEachIndexed { i, s ->
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", color = Neon.Cyan, style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(32.dp))
                    Text(s, color = Neon.Text, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        SectionTitle("Connection status")
        ConnectionPanel()

        SectionTitle("Your TV brand")
        BrandGrid(selected = prefs.brand) { prefs.updateBrand(it) }
        val brand = Catalog.brands.firstOrNull { it.name == prefs.brand }
        if (brand != null) {
            Spacer(Modifier.height(12.dp))
            GlassCard(Modifier.fillMaxWidth(), selected = true) {
                Text("${brand.name}: ${brand.os}", style = MaterialTheme.typography.titleMedium, color = Neon.Text)
                Spacer(Modifier.height(4.dp))
                Text(brand.notes, color = Neon.Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }

        SectionTitle("What each connection does")
        RequirementCard(Icons.Filled.Usb, "USB data transfer", "Copies files (like this APK) between your phone and the TV's USB port. Needs a data cable and \"File transfer\" mode on the phone. A USB cable alone cannot change the TV's operating system.")
        RequirementCard(Icons.Filled.Tv, "HDMI", "Shows your phone screen on the TV. Phones need a USB-C to HDMI adapter with DisplayPort Alt Mode. Streaming sticks (Google TV, Fire TV) plug straight into HDMI.")
        RequirementCard(Icons.Filled.DeveloperMode, "USB debugging", "Only needed to install apps from a computer with ADB. Turn on Developer options, then USB debugging.")
        RequirementCard(Icons.Filled.Cast, "External hardware", "TVs running Tizen (Samsung), webOS (LG), VIDAA or Roku cannot run Android apps. Add a Google TV / Fire TV streaming device over HDMI to get this experience.")

        Spacer(Modifier.height(20.dp))
        NeonButton("NEXT", Icons.Filled.ArrowForward, Modifier.fillMaxWidth(), enabled = prefs.brand != null) { app.nav.go(Screen.SystemSelect) }
        if (prefs.brand == null) Text("Select your TV brand to continue.", color = Neon.Muted, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun BrandGrid(selected: String?, onSelect: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = when { maxWidth > 1000.dp -> 5; maxWidth > 600.dp -> 4; else -> 2 }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Catalog.brands.chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { b ->
                        GlassCard(Modifier.weight(1f).height(72.dp), onClick = { onSelect(b.name) }, selected = b.name == selected) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(b.name, style = MaterialTheme.typography.titleMedium, color = if (b.name == selected) Neon.Cyan else Neon.Text)
                            }
                        }
                    }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
fun RequirementCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    GlassCard(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row {
            Icon(icon, null, tint = Neon.Cyan, modifier = Modifier.size(32.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Neon.Text)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = Neon.Muted)
            }
        }
    }
}

@Composable
fun SystemSelectScreen() {
    val app = LocalApp.current
    var choice by remember { mutableStateOf(app.prefs.system) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        ScreenHeader("Select your TV system", "Step 2 of 2", onBack = { app.nav.back() })
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth > 700.dp
            val fire: @Composable (Modifier) -> Unit = { m ->
                SystemCard(m, "FIRE TV MODE", Color(0xFFFF9900), Icons.Filled.LocalFireDepartment,
                    listOf("Fire TV-style interface", "Apps", "Movies", "Series", "Search", "Settings", "Home screen"),
                    choice == "fire") { choice = "fire" }
            }
            val google: @Composable (Modifier) -> Unit = { m ->
                SystemCard(m, "GOOGLE TV MODE", Neon.Blue, Icons.Filled.Tv,
                    listOf("Complete Google TV-style interface", "Home", "For You", "Movies", "TV Shows", "Apps", "Games", "Library", "Kids Mode", "Search", "Settings", "Bluetooth"),
                    choice == "google") { choice = "google" }
            }
            if (wide) Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { fire(Modifier.weight(1f)); google(Modifier.weight(1f)) }
            else Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { fire(Modifier.fillMaxWidth()); google(Modifier.fillMaxWidth()) }
        }
        Spacer(Modifier.height(24.dp))
        NeonButton("NEXT", Icons.Filled.ArrowForward, Modifier.fillMaxWidth(), enabled = choice != null) {
            app.prefs.updateSystem(choice!!)
            app.prefs.completeSetup(true)
            app.nav.reset(Screen.Home)
        }
    }
}

@Composable
private fun SystemCard(modifier: Modifier, title: String, accent: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, features: List<String>, selected: Boolean, onClick: () -> Unit) {
    GlassCard(
        modifier, onClick = onClick, selected = selected,
        background = Brush.linearGradient(listOf(accent.copy(alpha = if (selected) 0.35f else 0.15f), Color(0x0DFFFFFF))),
        contentPadding = PaddingValues(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(48.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Neon.Text, modifier = Modifier.weight(1f))
            if (selected) Icon(Icons.Filled.CheckCircle, "Selected", tint = Neon.Green, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(12.dp))
        features.forEach {
            Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusDot(accent, 8.dp); Spacer(Modifier.width(10.dp))
                Text(it, color = Neon.Text, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
fun AboutScreen() {
    val app = LocalApp.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        ScreenHeader("About", null, onBack = { app.nav.back() })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(96.dp); Spacer(Modifier.width(16.dp))
            Column {
                Text("SMART FLASH TV", style = MaterialTheme.typography.headlineMedium, color = Neon.Text)
                Text("Ultimate Edition · version 1.0.0", color = Neon.Muted)
            }
        }
        Spacer(Modifier.height(16.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Text(
                "SMART FLASH TV is a TV launcher for Android TV, Google TV, Fire TV, phones and tablets. " +
                    "It gives you a Google TV-style or Fire TV-style home screen, opens your installed streaming apps, " +
                    "manages Bluetooth devices, works as a remote for volume and playback, and has a Kids Mode with a parental PIN.",
                color = Neon.Text, style = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(12.dp))
            Text("What it does not do", style = MaterialTheme.typography.titleMedium, color = Neon.Yellow)
            Text(
                "It does not replace or flash your TV's operating system. Movie and series titles are demo content: " +
                    "real catalogues live inside each streaming app, which this launcher opens for you. " +
                    "Fire TV and Google TV are trademarks of Amazon and Google; this app is not affiliated with them.",
                color = Neon.Muted, style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
