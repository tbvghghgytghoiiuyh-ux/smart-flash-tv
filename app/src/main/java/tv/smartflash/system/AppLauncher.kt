package tv.smartflash.system

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import tv.smartflash.data.KnownApp

/** An app actually installed on this device. */
data class InstalledApp(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val isGame: Boolean,
)

sealed class LaunchResult {
    data object Opened : LaunchResult()
    data object OpenedWeb : LaunchResult()
    data class Failed(val reason: String) : LaunchResult()
}

/** Finds and opens real installed apps. Never pretends an app opened. */
class AppLauncher(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    val isTv: Boolean
        get() = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            pm.hasSystemFeature("amazon.hardware.fire_tv")

    private fun launchIntentFor(pkg: String): Intent? =
        pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)

    fun installedPackageOf(app: KnownApp): String? =
        app.packages.firstOrNull { launchIntentFor(it) != null }

    fun isAvailable(app: KnownApp): Boolean = when (app.id) {
        "settings", "browser" -> true
        else -> installedPackageOf(app) != null
    }

    fun launchKnown(app: KnownApp): LaunchResult {
        if (app.id == "settings") return start(Intent(Settings.ACTION_SETTINGS))
        if (app.id == "browser") return openUrl(app.webUrl ?: "https://www.google.com")
        val pkg = installedPackageOf(app)
        if (pkg != null) return launchPackage(pkg)
        val url = app.webUrl ?: return LaunchResult.Failed("${app.name} is not installed on this device.")
        return when (val r = openUrl(url)) {
            LaunchResult.Opened -> LaunchResult.OpenedWeb
            else -> r
        }
    }

    fun launchPackage(pkg: String): LaunchResult {
        val intent = launchIntentFor(pkg) ?: return LaunchResult.Failed("This app is not installed.")
        return start(intent)
    }

    fun openUrl(url: String): LaunchResult = start(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    fun openStore(pkg: String): LaunchResult {
        val r = start(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")))
        return if (r is LaunchResult.Failed) openUrl("https://play.google.com/store/apps/details?id=$pkg") else r
    }

    fun searchYouTube(query: String): LaunchResult {
        val pkg = installedYoutube()
        if (pkg != null) {
            val r = start(Intent(Intent.ACTION_SEARCH).setPackage(pkg).putExtra("query", query))
            if (r !is LaunchResult.Failed) return r
        }
        return openUrl("https://www.youtube.com/results?search_query=" + Uri.encode(query))
    }

    private fun installedYoutube(): String? =
        listOf("com.google.android.youtube.tv", "com.google.android.youtube").firstOrNull { launchIntentFor(it) != null }

    fun start(intent: Intent): LaunchResult = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        LaunchResult.Opened
    } catch (e: ActivityNotFoundException) {
        LaunchResult.Failed("No app on this device can open that.")
    } catch (e: SecurityException) {
        LaunchResult.Failed("Android blocked opening that app.")
    }

    /** All launchable apps installed on this device (phone + TV launchers). */
    fun installedApps(): List<InstalledApp> {
        val result = linkedMapOf<String, InstalledApp>()
        for (category in listOf(Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_LEANBACK_LAUNCHER)) {
            val q = Intent(Intent.ACTION_MAIN).addCategory(category)
            val infos = try { pm.queryIntentActivities(q, 0) } catch (e: Exception) { emptyList() }
            for (ri in infos) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == context.packageName || result.containsKey(pkg)) continue
                val ai = ri.activityInfo.applicationInfo
                result[pkg] = InstalledApp(
                    packageName = pkg,
                    label = ri.loadLabel(pm).toString(),
                    icon = try { ri.loadIcon(pm) } catch (e: Exception) { null },
                    isGame = isGame(ai),
                )
            }
        }
        return result.values.sortedBy { it.label.lowercase() }
    }

    @Suppress("DEPRECATION")
    private fun isGame(ai: ApplicationInfo): Boolean =
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && ai.category == ApplicationInfo.CATEGORY_GAME) ||
            (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0

    fun appLabel(pkg: String): String = try {
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) { pkg }

    fun appIcon(pkg: String): Drawable? = try { pm.getApplicationIcon(pkg) } catch (e: Exception) { null }
}
