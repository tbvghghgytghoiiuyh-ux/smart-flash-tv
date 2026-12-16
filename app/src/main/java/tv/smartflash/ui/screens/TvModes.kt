package tv.smartflash.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import tv.smartflash.LocalApp
import tv.smartflash.Screen
import tv.smartflash.data.Catalog
import tv.smartflash.ui.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Tab(val id: String, val label: String, val icon: ImageVector)

@Composable
fun Clock() {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(15_000) } }
    Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(now), color = Neon.Text, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun TabBar(tabs: List<Tab>, selected: String, accent: Color, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        tabs.forEach { t ->
            val sel = t.id == selected
            GlassCard(
                onClick = { onSelect(t.id) }, selected = sel, shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                background = if (sel) Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.6f))) else null,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(t.icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(t.label, color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun GoogleTvScreen() {
    val app = LocalApp.current
    val tabs = listOf(
        Tab("home", "Home", Icons.Filled.Home), Tab("foryou", "For You", Icons.Filled.AutoAwesome),
        Tab("movies", "Movies", Icons.Filled.Movie), Tab("shows", "TV Shows", Icons.Filled.LiveTv),
        Tab("apps", "Apps", Icons.Filled.Apps), Tab("games", "Games", Icons.Filled.SportsEsports),
        Tab("library", "Library", Icons.Filled.VideoLibrary), Tab("kids", "Kids Mode", Icons.Filled.ChildCare),
        Tab("search", "Search", Icons.Filled.Search), Tab("settings", "Settings", Icons.Filled.Settings),
        Tab("bluetooth", "Bluetooth", Icons.Filled.Bluetooth),
    )
    var tab by rememberSaveable { mutableStateOf("home") }
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(44.dp); Spacer(Modifier.width(10.dp))
            Text("SMART FLASH TV", style = MaterialTheme.typography.titleLarge, color = Neon.Text)
            Spacer(Modifier.width(10.dp)); Pill("Google TV mode", Neon.Blue)
            Spacer(Modifier.weight(1f))
            GlassCard(onClick = { app.nav.go(Screen.Remote) }, shape = RoundedCornerShape(50), contentPadding = PaddingValues(10.dp)) { Icon(Icons.Filled.SettingsRemote, "Remote", tint = Color.White) }
            Spacer(Modifier.width(12.dp)); Clock()
        }
        Spacer(Modifier.height(12.dp))
        TabBar(tabs, tab, Neon.Blue) { tab = it }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            when (tab) {
                "home" -> {
                    SearchBarButton { tab = "search" }
                    Spacer(Modifier.height(14.dp))
                    FeaturedHero(Catalog.titles.filter { it.year >= 2024 }.take(5))
                    HomeRows()
                }
                "foryou" -> ForYouPanel()
                "movies" -> TitlesPanel(Catalog.movies, "movies")
                "shows" -> TitlesPanel(Catalog.series, "TV shows")
                "apps" -> AppsPanel()
                "games" -> GamesPanel()
                "library" -> LibraryPanel()
                "kids" -> KidsEntryPanel()
                "search" -> SearchPanel()
                "settings" -> SettingsContent()
                "bluetooth" -> BluetoothContent()
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
fun SearchBarButton(onClick: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(50), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Search, null, tint = Neon.Muted); Spacer(Modifier.width(10.dp))
            Text("Search movies, shows and apps", color = Neon.Muted, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Icon(Icons.Filled.Mic, null, tint = Neon.Muted)
        }
    }
}

@Composable
fun FireTvScreen() {
    val app = LocalApp.current
    val fire = Color(0xFFFF9900)
    val tabs = listOf(
        Tab("home", "Home", Icons.Filled.Home), Tab("apps", "Apps", Icons.Filled.Apps),
        Tab("movies", "Movies", Icons.Filled.Movie), Tab("series", "Series", Icons.Filled.LiveTv),
        Tab("search", "Search", Icons.Filled.Search), Tab("settings", "Settings", Icons.Filled.Settings),
    )
    var tab by rememberSaveable { mutableStateOf("home") }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0E1726), Color.Transparent))).padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(44.dp); Spacer(Modifier.width(10.dp))
            Pill("Fire TV mode", fire); Spacer(Modifier.width(16.dp))
            Box(Modifier.weight(1f)) { TabBar(tabs, tab, fire) { tab = it } }
            Spacer(Modifier.width(12.dp))
            GlassCard(onClick = { app.nav.go(Screen.Remote) }, shape = RoundedCornerShape(50), contentPadding = PaddingValues(10.dp)) { Icon(Icons.Filled.SettingsRemote, "Remote", tint = Color.White) }
            Spacer(Modifier.width(12.dp)); Clock()
        }
        Spacer(Modifier.height(14.dp))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            when (tab) {
                "home" -> {
                    FeaturedHero(Catalog.titles.filter { it.type.name == "MOVIE" }.take(4), height = 300.dp)
                    ShortcutRow("Your Apps & Channels", app.prefs.shortcuts, "Add apps from the Apps tab.")
                    TitleRow("Continue watching", app.prefs.continueWatching.mapNotNull { Catalog.title(it) })
                    TitleRow("Recommended movies", Catalog.movies)
                    TitleRow("Recommended series", Catalog.series)
                    ShortcutRow("Recent", app.prefs.recentApps)
                    TitleRow("Your watchlist", app.prefs.watchlist.mapNotNull { Catalog.title(it) })
                }
                "apps" -> AppsPanel()
                "movies" -> TitlesPanel(Catalog.movies, "movies")
                "series" -> TitlesPanel(Catalog.series, "series")
                "search" -> SearchPanel()
                "settings" -> SettingsContent()
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}
