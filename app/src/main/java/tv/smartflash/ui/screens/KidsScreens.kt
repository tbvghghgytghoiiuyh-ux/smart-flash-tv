package tv.smartflash.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import tv.smartflash.LocalApp
import tv.smartflash.Screen
import tv.smartflash.data.Catalog
import tv.smartflash.ui.*

private val kidsColors = listOf(Color(0xFFFF6B6B), Color(0xFFFFD93D), Color(0xFF6BCB77), Color(0xFF4D96FF), Color(0xFFC77DFF), Color(0xFFFF9F45))

@Composable
fun KidsEntryPanel() {
    val app = LocalApp.current
    val p = app.prefs
    GlassCard(Modifier.fillMaxWidth(), background = Brush.linearGradient(listOf(Color(0xFFFF6B6B), Color(0xFF4D96FF))), contentPadding = PaddingValues(28.dp)) {
        Text("Kids Mode", style = MaterialTheme.typography.displayMedium, color = Color.White)
        Text("A colorful space with only kids' shows and the apps you allow. Leaving it needs your parental PIN.", color = Color.White, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NeonButton("Start Kids Mode", Icons.Filled.ChildCare, enabled = p.kidsPin != null) { p.updateKidsActive(true); app.nav.reset(Screen.Kids) }
            NeonButton("Parental settings", Icons.Filled.Lock, primary = false) { app.nav.go(Screen.Parental) }
        }
        if (p.kidsPin == null) Text("Create a parental PIN in Parental settings first.", color = Color.White, modifier = Modifier.padding(top = 8.dp))
    }
    TitleRow("What kids will see", Catalog.titles.filter { it.kids })
}

@Composable
fun KidsScreen() {
    val app = LocalApp.current
    val p = app.prefs
    val toast = rememberToast()
    var askPin by remember { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler { askPin = true }

    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1B1464), Color(0xFF3A0CA3), Color(0xFF7209B7))))
            .verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🌈 Kids Zone", style = MaterialTheme.typography.displayMedium, color = Color.White, modifier = Modifier.weight(1f))
            NeonButton("Grown-ups", Icons.Filled.Lock, primary = false) { askPin = true }
        }
        Spacer(Modifier.height(16.dp))
        Text("Shows & movies", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Spacer(Modifier.height(10.dp))
        val kidsTitles = Catalog.titles.filter { it.kids }
        FlowGrid(180.dp, kidsTitles.size) { i, m ->
            val t = kidsTitles[i]
            GlassCard(m.height(170.dp), onClick = { selected = t.id }, shape = RoundedCornerShape(32.dp),
                background = Brush.linearGradient(listOf(kidsColors[i % kidsColors.size], kidsColors[(i + 2) % kidsColors.size])), contentPadding = PaddingValues(18.dp)) {
                Spacer(Modifier.weight(1f))
                Text(t.name, color = Color.White, style = MaterialTheme.typography.headlineSmall)
                Text(t.genre, color = Color.White.copy(alpha = 0.85f))
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("Apps", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Spacer(Modifier.height(10.dp))
        val apps = p.kidsAllowedApps.mapNotNull { app.resolveShortcut(it) }
        if (apps.isEmpty()) Text("A grown-up can add apps in Parental settings.", color = Color.White)
        FlowGrid(160.dp, apps.size) { i, m ->
            val s = apps[i]
            GlassCard(m.height(120.dp), onClick = { app.launchShortcut(s, toast) }, shape = RoundedCornerShape(32.dp),
                background = Brush.linearGradient(listOf(kidsColors[(i + 3) % kidsColors.size], kidsColors[(i + 4) % kidsColors.size])), contentPadding = PaddingValues(18.dp)) {
                Spacer(Modifier.weight(1f))
                Text(s.name, color = Color.White, style = MaterialTheme.typography.titleLarge)
            }
        }
    }

    selected?.let { id ->
        val t = Catalog.title(id)!!
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(t.name) },
            text = { Text(t.description + "\n\n(Demo title)") },
            confirmButton = { TextButton({ p.recordWatch(t.id); selected = null; toast("Added to Continue watching.") }) { Text("Watch later") } },
            dismissButton = { TextButton({ selected = null }) { Text("Close") } },
        )
    }

    if (askPin) {
        AlertDialog(
            onDismissRequest = { askPin = false; pin = "" },
            title = { Text("Grown-ups only") },
            text = {
                Column {
                    Text("Enter the parental PIN to leave Kids Mode.")
                    Spacer(Modifier.height(8.dp))
                    PinField(pin, "PIN") { pin = it }
                }
            },
            confirmButton = {
                TextButton({
                    if (p.kidsPin == null || pin == p.kidsPin) {
                        askPin = false; pin = ""
                        p.updateKidsActive(false)
                        app.nav.reset(if (p.setupDone && p.system != null) Screen.Home else Screen.Welcome)
                    } else { toast("Wrong PIN."); pin = "" }
                }) { Text("Unlock") }
            },
            dismissButton = { TextButton({ askPin = false; pin = "" }) { Text("Cancel") } },
        )
    }
}
