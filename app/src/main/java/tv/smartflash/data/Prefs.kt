package tv.smartflash.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Permanent user preferences, stored in SharedPreferences and mirrored into Compose state
 * so every screen updates as soon as a value changes. Survives app restarts and reboots.
 */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("smart_flash_tv", Context.MODE_PRIVATE)

    private fun list(key: String): List<String> =
        sp.getString(key, null)?.split("\u001F")?.filter { it.isNotEmpty() } ?: emptyList()

    private fun putList(key: String, value: List<String>) {
        sp.edit().putString(key, value.joinToString("\u001F")).apply()
    }

    var setupDone by mutableStateOf(sp.getBoolean("setupDone", false)); private set
    var brand by mutableStateOf(sp.getString("brand", null)); private set
    var system by mutableStateOf(sp.getString("system", null)); private set // "google" | "fire"
    var shortcuts by mutableStateOf(
        if (sp.contains("shortcuts")) list("shortcuts") else Catalog.defaultShortcutIds
    ); private set
    var favoriteApps by mutableStateOf(list("favoriteApps")); private set
    var recentApps by mutableStateOf(list("recentApps")); private set
    var favoriteGames by mutableStateOf(list("favoriteGames")); private set
    var recentGames by mutableStateOf(list("recentGames")); private set
    var watchlist by mutableStateOf(list("watchlist")); private set
    var favorites by mutableStateOf(list("favorites")); private set
    var continueWatching by mutableStateOf(list("continueWatching")); private set
    var hiddenRows by mutableStateOf(list("hiddenRows")); private set
    var kidsPin by mutableStateOf(sp.getString("kidsPin", null)); private set
    var kidsAllowedApps by mutableStateOf(
        if (sp.contains("kidsAllowedApps")) list("kidsAllowedApps") else listOf("youtube_kids", "youtube")
    ); private set
    var kidsActive by mutableStateOf(sp.getBoolean("kidsActive", false)); private set
    var animations by mutableStateOf(sp.getBoolean("animations", true)); private set
    var largeText by mutableStateOf(sp.getBoolean("largeText", false)); private set

    fun completeSetup(done: Boolean) { setupDone = done; sp.edit().putBoolean("setupDone", done).apply() }
    fun updateBrand(v: String) { brand = v; sp.edit().putString("brand", v).apply() }
    fun updateSystem(v: String) { system = v; sp.edit().putString("system", v).apply() }
    fun updateAnimations(v: Boolean) { animations = v; sp.edit().putBoolean("animations", v).apply() }
    fun updateLargeText(v: Boolean) { largeText = v; sp.edit().putBoolean("largeText", v).apply() }
    fun updateKidsPin(v: String?) {
        kidsPin = v
        if (v == null) sp.edit().remove("kidsPin").apply() else sp.edit().putString("kidsPin", v).apply()
    }
    fun updateKidsActive(v: Boolean) { kidsActive = v; sp.edit().putBoolean("kidsActive", v).apply() }

    private fun toggled(current: List<String>, id: String) =
        if (id in current) current - id else current + id

    fun toggleShortcut(id: String) { shortcuts = toggled(shortcuts, id); putList("shortcuts", shortcuts) }
    fun moveShortcut(id: String, delta: Int) {
        val l = shortcuts.toMutableList()
        val i = l.indexOf(id); val j = i + delta
        if (i < 0 || j < 0 || j >= l.size) return
        l.removeAt(i); l.add(j, id)
        shortcuts = l; putList("shortcuts", l)
    }
    fun toggleFavoriteApp(id: String) { favoriteApps = toggled(favoriteApps, id); putList("favoriteApps", favoriteApps) }
    fun toggleFavoriteGame(id: String) { favoriteGames = toggled(favoriteGames, id); putList("favoriteGames", favoriteGames) }
    fun toggleWatchlist(id: String) { watchlist = toggled(watchlist, id); putList("watchlist", watchlist) }
    fun toggleFavorite(id: String) { favorites = toggled(favorites, id); putList("favorites", favorites) }
    fun toggleRow(id: String) { hiddenRows = toggled(hiddenRows, id); putList("hiddenRows", hiddenRows) }
    fun toggleKidsApp(id: String) { kidsAllowedApps = toggled(kidsAllowedApps, id); putList("kidsAllowedApps", kidsAllowedApps) }

    private fun pushRecent(current: List<String>, id: String) = (listOf(id) + (current - id)).take(12)
    fun recordAppLaunch(id: String) { recentApps = pushRecent(recentApps, id); putList("recentApps", recentApps) }
    fun recordGameLaunch(id: String) { recentGames = pushRecent(recentGames, id); putList("recentGames", recentGames) }
    fun recordWatch(id: String) { continueWatching = pushRecent(continueWatching, id); putList("continueWatching", continueWatching) }
    fun removeContinue(id: String) { continueWatching = continueWatching - id; putList("continueWatching", continueWatching) }

    fun resetAll() {
        sp.edit().clear().apply()
        setupDone = false; brand = null; system = null
        shortcuts = Catalog.defaultShortcutIds; favoriteApps = emptyList(); recentApps = emptyList()
        favoriteGames = emptyList(); recentGames = emptyList(); watchlist = emptyList(); favorites = emptyList()
        continueWatching = emptyList(); hiddenRows = emptyList(); kidsPin = null
        kidsAllowedApps = listOf("youtube_kids", "youtube"); kidsActive = false; animations = true; largeText = false
    }
}
