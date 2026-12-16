package tv.smartflash.system

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent

/**
 * Real controls for the device the app runs on: system volume, media keys sent to whatever app
 * is playing (YouTube, Netflix, Spotify…), and the Home screen.
 * Direction/OK keys move focus inside SMART FLASH TV. Android does not let ordinary apps inject
 * keys into other apps, so the remote never claims to do that.
 */
class RemoteControl(private val context: Context) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun volumeUp() = audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
    fun volumeDown() = audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
    fun toggleMute() = audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI)

    val volumePercent: Int
        get() {
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            return audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / max
        }
    val isMuted: Boolean get() = audio.isStreamMute(AudioManager.STREAM_MUSIC)
    val isMusicActive: Boolean get() = audio.isMusicActive

    private fun media(code: Int) {
        val t = SystemClock.uptimeMillis()
        audio.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0))
        audio.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0))
    }
    fun playPause() = media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    fun next() = media(KeyEvent.KEYCODE_MEDIA_NEXT)
    fun previous() = media(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    fun rewind() = media(KeyEvent.KEYCODE_MEDIA_REWIND)
    fun fastForward() = media(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)
    fun stop() = media(KeyEvent.KEYCODE_MEDIA_STOP)

    fun goHome() {
        context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
