package tv.smartflash.system

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.hardware.usb.UsbManager
import android.os.BatteryManager
import android.provider.Settings
import android.view.Display
import androidx.core.content.ContextCompat

enum class LinkStatus { NOT_CONNECTED, CHECKING, CONNECTED, UNSUPPORTED }

data class CheckItem(val label: String, val ok: Boolean?, val detail: String)

data class ConnectionReport(
    val status: LinkStatus,
    val summary: String,
    val items: List<CheckItem>,
)

/**
 * Reads the real USB, HDMI/external display and developer settings state from Android.
 * "Connected" is only reported when Android itself reports a USB data link or an external display.
 */
class ConnectionChecker(private val context: Context) {

    fun check(): ConnectionReport {
        val pm = context.packageManager
        val items = mutableListOf<CheckItem>()

        // 1. USB cable / data link (sticky broadcast sent by the system USB service)
        val usbState = try {
            ContextCompat.registerReceiver(context, null, IntentFilter("android.hardware.usb.action.USB_STATE"), ContextCompat.RECEIVER_EXPORTED)
        } catch (_: Exception) { null }
        val usbConnected = usbState?.getBooleanExtra("connected", false) == true
        val usbConfigured = usbState?.getBooleanExtra("configured", false) == true
        val usbMtp = usbState?.getBooleanExtra("mtp", false) == true
        val usbPtp = usbState?.getBooleanExtra("ptp", false) == true
        val usbAdb = usbState?.getBooleanExtra("adb", false) == true
        val dataMode = usbMtp || usbPtp || usbAdb

        val battery = ContextCompat.registerReceiver(context, null, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_EXPORTED)
        val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val usbPower = plugged == BatteryManager.BATTERY_PLUGGED_USB

        items += CheckItem(
            "USB cable",
            if (usbConnected || usbPower) true else false,
            when {
                usbConnected -> "Android reports a USB cable connected to a host (TV, computer or hub)."
                usbPower -> "Device is charging over USB, but no data link is reported."
                usbState == null -> "This device does not report USB state."
                else -> "No USB cable detected."
            }
        )
        items += CheckItem(
            "USB data transfer",
            if (usbConnected) (usbConfigured && dataMode) else false,
            when {
                usbConnected && usbConfigured && dataMode -> "Data mode active (" +
                    listOfNotNull("File transfer".takeIf { usbMtp }, "PTP".takeIf { usbPtp }, "ADB".takeIf { usbAdb }).joinToString(", ") + ")."
                usbConnected -> "Cable connected in charge-only mode. Pull down notifications → USB → File transfer."
                else -> "Needs a data-capable USB cable, not a charge-only cable."
            }
        )

        // 2. USB host / OTG (this device driving a USB device, e.g. a TV's USB port is not a host for phones)
        val hasHost = pm.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
        val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        val attached = try { usbManager?.deviceList?.values?.toList().orEmpty() } catch (_: Exception) { emptyList() }
        items += CheckItem(
            "USB host (OTG)",
            if (!hasHost) null else attached.isNotEmpty(),
            when {
                !hasHost -> "This device has no USB host support."
                attached.isEmpty() -> "Supported. No USB device attached right now."
                else -> "Attached: " + attached.joinToString { it.productName ?: "USB device ${it.vendorId}:${it.productId}" }
            }
        )

        // 3. HDMI / external display (USB-C DisplayPort adapters, MHL, Miracast)
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val external = dm.displays.filter { it.displayId != Display.DEFAULT_DISPLAY }
        val presentation = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
        items += CheckItem(
            "HDMI / external display",
            external.isNotEmpty(),
            if (external.isNotEmpty()) "Detected: " + external.joinToString { it.name } +
                (if (presentation.isNotEmpty()) " (presentation display)" else "")
            else "No external display. Phones need a USB-C to HDMI adapter (DisplayPort Alt Mode) or screen casting."
        )

        // 4. USB debugging
        val adbEnabled = try { Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1 } catch (_: Exception) { false }
        val devOptions = try { Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1 } catch (_: Exception) { false }
        items += CheckItem(
            "USB debugging",
            adbEnabled,
            when {
                adbEnabled -> "Enabled. Needed only for installing apps from a computer with ADB."
                devOptions -> "Developer options on, USB debugging off."
                else -> "Off. Only needed for ADB installs: Settings → About → tap Build number 7 times."
            }
        )

        // 5. This device itself
        val isTv = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) || pm.hasSystemFeature("amazon.hardware.fire_tv")
        items += CheckItem(
            "Running on a TV",
            isTv,
            if (isTv) "This app is running on an Android TV / Google TV / Fire TV device." else "This app is running on a phone or tablet."
        )

        val status: LinkStatus
        val summary: String
        when {
            isTv -> { status = LinkStatus.CONNECTED; summary = "You're on the TV itself. No cable needed." }
            external.isNotEmpty() -> { status = LinkStatus.CONNECTED; summary = "External display detected over HDMI/USB-C." }
            usbConnected && usbConfigured && dataMode -> { status = LinkStatus.CONNECTED; summary = "USB data link detected." }
            usbConnected -> { status = LinkStatus.UNSUPPORTED; summary = "Cable is connected but in charge-only mode, so no data can be transferred." }
            usbPower -> { status = LinkStatus.UNSUPPORTED; summary = "Power only. The port or cable does not provide a USB data link." }
            else -> { status = LinkStatus.NOT_CONNECTED; summary = "Nothing connected." }
        }
        return ConnectionReport(status, summary, items)
    }
}
