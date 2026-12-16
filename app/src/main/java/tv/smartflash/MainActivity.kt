package tv.smartflash

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.*
import tv.smartflash.data.Prefs
import tv.smartflash.system.AppLauncher
import tv.smartflash.system.BluetoothController
import tv.smartflash.system.ConnectionChecker
import tv.smartflash.system.RemoteControl
import tv.smartflash.ui.NeonBackground
import tv.smartflash.ui.SmartFlashTheme
import tv.smartflash.ui.screens.*

/** Everything a screen needs, shared through [LocalApp]. */
class AppCtx(
    val prefs: Prefs,
    val launcher: AppLauncher,
    val bluetooth: BluetoothController,
    val checker: ConnectionChecker,
    val remote: RemoteControl,
    val nav: Nav,
)

val LocalApp = staticCompositionLocalOf<AppCtx> { error("AppCtx not provided") }

sealed class Screen {
    data object Welcome : Screen()
    data object Connect : Screen()
    data object SystemSelect : Screen()
    data object Home : Screen()
    data object Settings : Screen()
    data object About : Screen()
    data object Bluetooth : Screen()
    data object Remote : Screen()
    data object ManageShortcuts : Screen()
    data object Parental : Screen()
    data object Kids : Screen()
    data class Detail(val titleId: String) : Screen()
}

class Nav(start: Screen) {
    private val stack = mutableStateListOf(start)
    val current: Screen get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1
    fun go(s: Screen) { stack.add(s) }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    fun reset(s: Screen) { stack.clear(); stack.add(s) }
}

class MainActivity : ComponentActivity() {
    private lateinit var ctx: AppCtx

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(applicationContext)
        val start = when {
            prefs.kidsActive -> Screen.Kids
            prefs.setupDone && prefs.system != null -> Screen.Home
            else -> Screen.Welcome
        }
        ctx = AppCtx(
            prefs = prefs,
            launcher = AppLauncher(this),
            bluetooth = BluetoothController(applicationContext),
            checker = ConnectionChecker(applicationContext),
            remote = RemoteControl(this),
            nav = Nav(start),
        )
        setContent {
            CompositionLocalProvider(LocalApp provides ctx) {
                SmartFlashTheme(largeText = prefs.largeText) {
                    NeonBackground {
                        val nav = ctx.nav
                        // Kids mode traps Back: leaving it needs the parental PIN.
                        BackHandler(enabled = nav.canGoBack && nav.current != Screen.Kids) { nav.back() }
                        AnimatedContent(
                            targetState = nav.current,
                            transitionSpec = {
                                if (prefs.animations) fadeIn() togetherWith fadeOut()
                                else fadeIn(androidx.compose.animation.core.snap()) togetherWith fadeOut(androidx.compose.animation.core.snap())
                            },
                            label = "screen",
                        ) { screen ->
                            when (screen) {
                                Screen.Welcome -> WelcomeScreen()
                                Screen.Connect -> ConnectScreen()
                                Screen.SystemSelect -> SystemSelectScreen()
                                Screen.Home -> if (prefs.system == "fire") FireTvScreen() else GoogleTvScreen()
                                Screen.Settings -> SettingsScreen()
                                Screen.About -> AboutScreen()
                                Screen.Bluetooth -> BluetoothScreen()
                                Screen.Remote -> RemoteScreen()
                                Screen.ManageShortcuts -> ManageShortcutsScreen()
                                Screen.Parental -> ParentalScreen()
                                Screen.Kids -> KidsScreen()
                                is Screen.Detail -> DetailScreen(screen.titleId)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() { super.onStart(); ctx.bluetooth.start() }
    override fun onStop() { super.onStop(); ctx.bluetooth.stop() }
}
