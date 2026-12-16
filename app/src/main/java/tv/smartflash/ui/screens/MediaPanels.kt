package tv.smartflash.ui.screens

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import tv.smartflash.AppCtx
import tv.smartflash.LocalApp
import tv.smartflash.Screen
import tv.smartflash.data.Catalog
import tv.smartflash.data.KnownApp
import tv.smartflash.data.Title
import tv.smartflash.system.InstalledApp
import tv.smartflash.system.LaunchResult
import tv.smartflash.ui.*

// ---------- shortcuts & launching ----------

/** Shortcut ids are either a [KnownApp] id or "pkg:<packageName>" for any installed app. */
data class Shortcut(val id: String, val name: String, val color: Color, val known: KnownApp?, val pkg: String?)

fun AppCtx.resolveShortcut(id: String): Shortcut? {
    if (id.startsWith("pkg:")) {
        val pkg = id.removePrefix("pkg:")
        return Shortcut(id, launcher.appLabel(pkg), Neon.Blue, null, pkg)
    }
    val k = Catalog.app(id) ?: return null
    return Shortcut(id, k.name, k.color, k, launcher.installedPackageOf(k))
}

fun AppCtx.launchShortcut(s: Shortcut, toast: (String) -> Unit, asGame: Boolean = false) {
    val r = if (s.known != null) launcher.launchKnown(s.known) else launcher.launchPackage(s.pkg!!)
    when (r) {
        LaunchResult.Opened -> { prefs.recordAppLaunch(s.id); if (asGame && s.pkg != null) prefs.recordGameLaunch(s.pkg) }
        LaunchResult.OpenedWeb -> { prefs.recordAppLaunch(s.id); toast("${s.name} is not installed, so it opened on the web.") }
        is LaunchResult.Failed -> toast(r.reason)
    }
}

@Composable
fun rememberInstalledApps(): List<InstalledApp> {
    val app = LocalApp.current
    var list by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    LaunchedEffect(Unit) { list = app.launcher.installedApps() }
    return list
}

@Composable
fun ShortcutTile(s: Shortcut, size: Dp = 120.dp, onClick: () -> Unit) {
    val app = LocalApp.current
    val icon = remember(s.pkg) { s.pkg?.let { app.launcher.appIcon(it) } }
    val installed = s.pkg != null || s.id == "browser" || s.id == "settings"
    GlassCard(Modifier.width(size), onClick = onClick, contentPadding = PaddingValues(10.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.4f), contentAlignment = Alignment.Center) {
            if (icon != null) DrawableImage(icon, Modifier.size(56.dp))
            else LetterTile(s.name, s.color, Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(6.dp))
        Text(s.name, color = Neon.Text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!installed) Text("Not installed · web", color = Neon.Muted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
fun InstalledAppTile(a: InstalledApp, favorite: Boolean, onFavorite: () -> Unit, onClick: () -> Unit) {
    GlassCard(Modifier.width(130.dp), onClick = onClick, contentPadding = PaddingValues(10.dp)) {
        Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) { DrawableImage(a.icon, Modifier.size(56.dp)) }
        Text(a.label, color = Neon.Text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        GlassCard(onClick = onFavorite, shape = RoundedCornerShape(50), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (favorite) Icons.Filled.Star else Icons.Filled.StarBorder, "Favorite", tint = if (favorite) Neon.Yellow else Neon.Muted, modifier = Modifier.size(16.dp))
                Text(if (favorite) " Favorite" else " Add favorite", color = Neon.Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun FlowGrid(minCell: Dp, items: Int, spacing: Dp = 12.dp, cell: @Composable (Int, Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = (maxWidth / (minCell + spacing)).toInt().coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            (0 until items).chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                    row.forEach { i -> cell(i, Modifier.weight(1f)) }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

// ---------- content cards ----------

@Composable
fun PosterCard(t: Title, width: Dp = 170.dp, onClick: () -> Unit) {
    val prefs = LocalApp.current.prefs
    GlassCard(Modifier.width(width), onClick = onClick, contentPadding = PaddingValues(0.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.7f).background(Brush.linearGradient(t.colors))) {
            Text(t.name, color = Color.White, style = MaterialTheme.typography.titleLarge, modifier = Modifier.align(Alignment.BottomStart).padding(12.dp))
            Row(Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                if (t.id in prefs.favorites) Icon(Icons.Filled.Favorite, null, tint = Neon.Red, modifier = Modifier.size(18.dp))
                if (t.id in prefs.watchlist) Icon(Icons.Filled.BookmarkAdded, null, tint = Neon.Cyan, modifier = Modifier.size(18.dp))
            }
        }
        Column(Modifier.padding(10.dp)) {
            Text("${t.genre} · ${t.year}", color = Neon.Muted, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
fun TitleRow(label: String, titles: List<Title>, empty: String? = null) {
    val app = LocalApp.current
    if (titles.isEmpty() && empty == null) return
    SectionTitle(label)
    if (titles.isEmpty()) { EmptyNote(empty!!); return }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)) {
        items(titles, key = { it.id }) { t -> PosterCard(t) { app.nav.go(Screen.Detail(t.id)) } }
    }
}

@Composable
fun ShortcutRow(label: String, ids: List<String>, empty: String? = null) {
    val app = LocalApp.current
    val toast = rememberToast()
    val list = remember(ids) { ids.mapNotNull { app.resolveShortcut(it) } }
    if (list.isEmpty() && empty == null) return
    SectionTitle(label)
    if (list.isEmpty()) { EmptyNote(empty!!); return }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)) {
        items(list, key = { it.id }) { s -> ShortcutTile(s) { app.launchShortcut(s, toast) } }
    }
}

/** Auto-rotating featured carousel. */
@Composable
fun FeaturedHero(titles: List<Title>, height: Dp = 260.dp) {
    val app = LocalApp.current
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(titles) { while (true) { delay(6000); if (titles.isNotEmpty()) index = (index + 1) % titles.size } }
    val t = titles.getOrNull(index) ?: return
    GlassCard(
        Modifier.fillMaxWidth().height(height), onClick = { app.nav.go(Screen.Detail(t.id)) },
        background = Brush.linearGradient(t.colors), contentPadding = PaddingValues(28.dp)
    ) {
        Spacer(Modifier.weight(1f))
        Pill("FEATURED", Color.White)
        Spacer(Modifier.height(8.dp))
        Text(t.name, style = MaterialTheme.typography.displayMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(t.description, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.85f), maxLines = 2)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            titles.indices.forEach { i ->
                Box(Modifier.size(width = if (i == index) 24.dp else 8.dp, height = 8.dp).clip(RoundedCornerShape(50)).background(if (i == index) Color.White else Color.White.copy(alpha = 0.4f)))
            }
        }
    }
}

// ---------- panels used by both Google TV and Fire TV modes ----------

@Composable
fun HomeRows() {
    val app = LocalApp.current
    val p = app.prefs
    var customizing by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.weight(1f))
        NeonButton(if (customizing) "Done" else "Customize rows", Icons.Filled.Tune, primary = false) { customizing = !customizing }
    }
    if (customizing) {
        Catalog.homeRows.forEach { (id, label) -> ToggleRow(label, null, id !in p.hiddenRows) { p.toggleRow(id) } }
    }
    for ((id, label) in Catalog.homeRows) {
        if (id in p.hiddenRows) continue
        when (id) {
            "continue" -> TitleRow(label, p.continueWatching.mapNotNull { Catalog.title(it) })
            "recentApps" -> ShortcutRow(label, p.recentApps, "Apps you open from here will show up in this row.")
            "favApps" -> ShortcutRow(label, p.favoriteApps.map { "pkg:$it" } + p.shortcuts.take(4), null)
            "movies" -> TitleRow(label, Catalog.movies)
            "series" -> TitleRow(label, Catalog.series)
            "popular" -> TitleRow(label, Catalog.titles.sortedBy { it.name.length }.take(8))
        }
    }
}

@Composable
fun ForYouPanel() {
    val p = LocalApp.current.prefs
    val liked = (p.favorites + p.watchlist + p.continueWatching).mapNotNull { Catalog.title(it) }
    val genres = liked.map { it.genre }.toSet()
    val picks = Catalog.titles.filter { it.genre in genres && it.id !in liked.map { l -> l.id } }
    val fallback = remember { Catalog.titles.shuffled().take(6) }
    Column {
        if (liked.isEmpty()) GlassCard(Modifier.fillMaxWidth()) {
            Text("Add titles to your watchlist or favorites and we'll tailor this page to your taste.", color = Neon.Muted)
        }
        TitleRow("Because you like ${genres.take(3).joinToString().ifEmpty { "great stories" }}", picks.ifEmpty { fallback })
        TitleRow("Top picks for you", Catalog.titles.sortedByDescending { it.year })
        ShortcutRow("Your apps", p.shortcuts)
    }
}

@Composable
fun TitlesPanel(titles: List<Title>, kind: String) {
    val p = LocalApp.current.prefs
    val app = LocalApp.current
    var genre by remember { mutableStateOf<String?>(null) }
    val genres = titles.map { it.genre }.distinct()
    Column {
        Text("Demo catalogue: open a streaming app to watch real $kind.", color = Neon.Muted, style = MaterialTheme.typography.bodySmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 10.dp)) {
            item { FilterChipNeon("All", genre == null) { genre = null } }
            items(genres) { g -> FilterChipNeon(g, genre == g) { genre = g } }
        }
        val shown = titles.filter { genre == null || it.genre == genre }
        FlowGrid(160.dp, shown.size) { i, m -> Box(m) { PosterCard(shown[i], width = 600.dp) { app.nav.go(Screen.Detail(shown[i].id)) } } }
        TitleRow("Recommendations", titles.filter { it.year >= 2024 })
        TitleRow("Your watchlist", titles.filter { it.id in p.watchlist }, "Nothing on your watchlist yet.")
        TitleRow("Your favorites", titles.filter { it.id in p.favorites }, "No favorites yet.")
    }
}

@Composable
fun FilterChipNeon(text: String, selected: Boolean, onClick: () -> Unit) {
    GlassCard(onClick = onClick, selected = selected, shape = RoundedCornerShape(50), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        background = if (selected) Brush.linearGradient(listOf(Neon.Blue, Neon.Purple)) else null) {
        Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun AppsPanel() {
    val app = LocalApp.current
    val p = app.prefs
    val toast = rememberToast()
    val installed = rememberInstalledApps()
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Your shortcuts", style = MaterialTheme.typography.titleLarge, color = Neon.Text, modifier = Modifier.weight(1f))
            NeonButton("Add, remove & organize", Icons.Filled.Edit, primary = false) { app.nav.go(Screen.ManageShortcuts) }
        }
        Spacer(Modifier.height(8.dp))
        val shortcuts = p.shortcuts.mapNotNull { app.resolveShortcut(it) }
        if (shortcuts.isEmpty()) EmptyNote("No shortcuts. Add some with \"Add, remove & organize\".")
        FlowGrid(120.dp, shortcuts.size) { i, m -> Box(m) { ShortcutTile(shortcuts[i], 600.dp) { app.launchShortcut(shortcuts[i], toast) } } }
        SectionTitle("All installed apps (${installed.size})")
        if (installed.isEmpty()) EmptyNote("Loading installed apps…")
        FlowGrid(130.dp, installed.size) { i, m ->
            val a = installed[i]
            Box(m) {
                InstalledAppTile(a, a.packageName in p.favoriteApps, onFavorite = { p.toggleFavoriteApp(a.packageName) }) {
                    app.launchShortcut(Shortcut("pkg:${a.packageName}", a.label, Neon.Blue, null, a.packageName), toast, asGame = a.isGame)
                }
            }
        }
    }
}

@Composable
fun GamesPanel() {
    val app = LocalApp.current
    val p = app.prefs
    val toast = rememberToast()
    val installed = rememberInstalledApps()
    val games = installed.filter { it.isGame || it.packageName in p.favoriteGames }
    fun play(a: InstalledApp) = app.launchShortcut(Shortcut("pkg:${a.packageName}", a.label, Neon.Purple, null, a.packageName), toast, asGame = true)
    Column {
        val recent = p.recentGames.mapNotNull { pkg -> installed.firstOrNull { it.packageName == pkg } }
        val favs = installed.filter { it.packageName in p.favoriteGames }
        SectionTitle("Recently played")
        if (recent.isEmpty()) EmptyNote("Games you start from SMART FLASH TV appear here.")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(recent, key = { it.packageName }) { a -> InstalledAppTile(a, a.packageName in p.favoriteGames, { p.toggleFavoriteGame(a.packageName) }) { play(a) } }
        }
        SectionTitle("Game shortcuts & favorites")
        if (favs.isEmpty()) EmptyNote("Star a game to pin it here.")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(favs, key = { it.packageName }) { a -> InstalledAppTile(a, true, { p.toggleFavoriteGame(a.packageName) }) { play(a) } }
        }
        SectionTitle("Installed games (${games.size})")
        if (games.isEmpty()) {
            EmptyNote("No games found on this device.")
            NeonButton("Browse games on Google Play", Icons.Filled.SportsEsports) {
                val r = app.launcher.openUrl("https://play.google.com/store/games")
                if (r is LaunchResult.Failed) toast(r.reason)
            }
        }
        FlowGrid(130.dp, games.size) { i, m ->
            val a = games[i]
            Box(m) { InstalledAppTile(a, a.packageName in p.favoriteGames, { p.toggleFavoriteGame(a.packageName) }) { play(a) } }
        }
    }
}

@Composable
fun LibraryPanel() {
    val p = LocalApp.current.prefs
    Column {
        TitleRow("Continue watching", p.continueWatching.mapNotNull { Catalog.title(it) }, "Titles you start watching appear here.")
        TitleRow("Watchlist", p.watchlist.mapNotNull { Catalog.title(it) }, "Your watchlist is empty.")
        TitleRow("Favorites", p.favorites.mapNotNull { Catalog.title(it) }, "No favorites yet.")
        ShortcutRow("Favorite apps", p.favoriteApps.map { "pkg:$it" }, "Star apps in the Apps tab to keep them here.")
    }
}

@Composable
fun SearchPanel(autoFocus: Boolean = false) {
    val app = LocalApp.current
    val toast = rememberToast()
    var query by remember { mutableStateOf("") }
    val installed = rememberInstalledApps()
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val text = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (text != null) query = text
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Search movies, shows and apps") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Neon.Cyan, unfocusedBorderColor = Neon.GlassBorder),
            )
            Spacer(Modifier.width(10.dp))
            NeonButton("Voice", Icons.Filled.Mic, primary = false) {
                try {
                    voice.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
                } catch (e: Exception) { toast("Voice search is not available on this device.") }
            }
        }
        val q = query.trim()
        if (q.isEmpty()) {
            TitleRow("Trending", Catalog.titles.take(8))
            return@Column
        }
        val titles = Catalog.titles.filter { it.name.contains(q, true) || it.genre.contains(q, true) }
        val apps = installed.filter { it.label.contains(q, true) }
        val known = Catalog.apps.filter { it.name.contains(q, true) && apps.none { a -> a.packageName in it.packages } }
        TitleRow("Movies & shows", titles, "No titles match \"$q\".")
        SectionTitle("Apps")
        if (apps.isEmpty() && known.isEmpty()) EmptyNote("No apps match \"$q\".")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(known, key = { it.id }) { k -> app.resolveShortcut(k.id)?.let { s -> ShortcutTile(s) { app.launchShortcut(s, toast) } } }
            items(apps, key = { it.packageName }) { a ->
                val s = Shortcut("pkg:${a.packageName}", a.label, Neon.Blue, null, a.packageName)
                ShortcutTile(s) { app.launchShortcut(s, toast, asGame = a.isGame) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NeonButton("Search YouTube", Icons.Filled.PlayCircle, primary = false) {
                val r = app.launcher.searchYouTube(q); if (r is LaunchResult.Failed) toast(r.reason)
            }
            NeonButton("Search the web", Icons.Filled.Language, primary = false) {
                val r = app.launcher.openUrl("https://www.google.com/search?q=" + android.net.Uri.encode(q)); if (r is LaunchResult.Failed) toast(r.reason)
            }
        }
    }
}

@Composable
fun DetailScreen(id: String) {
    val app = LocalApp.current
    val p = app.prefs
    val toast = rememberToast()
    val t = Catalog.title(id) ?: run { app.nav.back(); return }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
        ScreenHeader(t.name, "${t.genre} · ${t.year} · ${t.rating}", onBack = { app.nav.back() })
        Box(Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(t.colors))) {
            Text(t.name, style = MaterialTheme.typography.displayMedium, color = Color.White, modifier = Modifier.align(Alignment.BottomStart).padding(24.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(t.description, style = MaterialTheme.typography.titleMedium, color = Neon.Text)
        Text("Demo title. Real movies and series play inside their streaming apps.", color = Neon.Muted, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))
        FlowGrid(220.dp, 4) { i, m ->
            when (i) {
                0 -> NeonButton(if (t.id in p.watchlist) "On watchlist" else "Add to watchlist", if (t.id in p.watchlist) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkAdd, m) { p.toggleWatchlist(t.id) }
                1 -> NeonButton(if (t.id in p.favorites) "Favorited" else "Favorite", if (t.id in p.favorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, m, primary = false) { p.toggleFavorite(t.id) }
                2 -> NeonButton(if (t.id in p.continueWatching) "Remove from Continue" else "Mark as watching", Icons.Filled.History, m, primary = false) {
                    if (t.id in p.continueWatching) p.removeContinue(t.id) else p.recordWatch(t.id)
                }
                else -> NeonButton("Search on YouTube", Icons.Filled.PlayCircle, m, primary = false) {
                    val r = app.launcher.searchYouTube(t.name); if (r is LaunchResult.Failed) toast(r.reason)
                }
            }
        }
        TitleRow("More like this", Catalog.titles.filter { it.id != t.id && (it.genre == t.genre || it.type == t.type) }.take(8))
    }
}
