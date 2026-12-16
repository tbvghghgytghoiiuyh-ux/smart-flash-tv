package tv.smartflash.system

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

enum class DeviceKind { AUDIO, INPUT, GAMEPAD, PHONE, COMPUTER, TV, WEARABLE, OTHER }

data class BtDevice(
    val address: String,
    val name: String,
    val kind: DeviceKind,
    val bondState: Int,
    val connected: Boolean,
    val rssi: Int?,
) {
    val paired get() = bondState == BluetoothDevice.BOND_BONDED
    val pairing get() = bondState == BluetoothDevice.BOND_BONDING
}

/**
 * Real Bluetooth: uses the Android Bluetooth stack for discovery, pairing, unpairing and
 * connection status. Every state shown comes from Android broadcasts, never from timers.
 */
@SuppressLint("MissingPermission")
class BluetoothController(private val context: Context) {
    private val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = manager?.adapter

    val isSupported: Boolean get() = adapter != null
    var isEnabled by mutableStateOf(false); private set
    var isScanning by mutableStateOf(false); private set
    var adapterName by mutableStateOf<String?>(null); private set
    var lastMessage by mutableStateOf<String?>(null)
    val devices = mutableStateMapOf<String, BtDevice>()

    private val connectedAddresses = mutableSetOf<String>()
    private val profileProxies = mutableMapOf<Int, BluetoothProfile>()
    private var registered = false

    fun requiredPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

    fun hasPermissions(): Boolean = requiredPermissions().all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            when (intent.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    refreshAdapter()
                    if (!isEnabled) { isScanning = false }
                    else loadBonded()
                }
                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> isScanning = true
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> isScanning = false
                BluetoothDevice.ACTION_FOUND -> {
                    val d = deviceExtra(intent) ?: return
                    val rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE)
                    upsert(d, if (rssi == Short.MIN_VALUE) null else rssi.toInt())
                }
                BluetoothDevice.ACTION_NAME_CHANGED, BluetoothDevice.ACTION_CLASS_CHANGED -> {
                    deviceExtra(intent)?.let { upsert(it) }
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val d = deviceExtra(intent) ?: return
                    val state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)
                    val prev = intent.getIntExtra(BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE, BluetoothDevice.BOND_NONE)
                    upsert(d)
                    val name = safeName(d)
                    lastMessage = when {
                        state == BluetoothDevice.BOND_BONDED -> "Paired with $name."
                        state == BluetoothDevice.BOND_NONE && prev == BluetoothDevice.BOND_BONDING -> "Pairing with $name failed or was cancelled."
                        state == BluetoothDevice.BOND_NONE && prev == BluetoothDevice.BOND_BONDED -> "$name was removed."
                        else -> lastMessage
                    }
                }
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val d = deviceExtra(intent) ?: return
                    connectedAddresses.add(d.address); upsert(d)
                    lastMessage = "${safeName(d)} connected."
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val d = deviceExtra(intent) ?: return
                    connectedAddresses.remove(d.address); upsert(d)
                    lastMessage = "${safeName(d)} disconnected."
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun deviceExtra(intent: Intent): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        else intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)

    fun start() {
        if (adapter == null) return
        if (!registered) {
            val f = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothDevice.ACTION_NAME_CHANGED)
                addAction(BluetoothDevice.ACTION_CLASS_CHANGED)
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            }
            ContextCompat.registerReceiver(context, receiver, f, ContextCompat.RECEIVER_EXPORTED)
            registered = true
        }
        refreshAdapter()
        if (hasPermissions() && isEnabled) {
            loadBonded()
            bindProfiles()
        }
    }

    fun stop() {
        if (registered) {
            try { context.unregisterReceiver(receiver) } catch (_: Exception) {}
            registered = false
        }
        stopScan()
        profileProxies.forEach { (p, proxy) -> try { adapter?.closeProfileProxy(p, proxy) } catch (_: Exception) {} }
        profileProxies.clear()
    }

    private fun refreshAdapter() {
        isEnabled = try { adapter?.isEnabled == true } catch (_: SecurityException) { false }
        adapterName = try { if (hasPermissions()) adapter?.name else null } catch (_: SecurityException) { null }
    }

    /** Intent the UI launches to ask the user to turn Bluetooth on (Android shows its own dialog). */
    fun enableIntent(): Intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)

    fun loadBonded() {
        if (!hasPermissions()) return
        try { adapter?.bondedDevices?.forEach { upsert(it) } } catch (_: SecurityException) {}
    }

    private fun bindProfiles() {
        val a = adapter ?: return
        // A2DP (speakers/headphones), HEADSET, HID host (4: keyboards, mice, remotes, gamepads)
        for (profile in listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET, 4)) {
            if (profileProxies.containsKey(profile)) continue
            try {
                a.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(p: Int, proxy: BluetoothProfile) {
                        profileProxies[p] = proxy
                        try {
                            proxy.connectedDevices.forEach { connectedAddresses.add(it.address); upsert(it) }
                        } catch (_: SecurityException) {}
                    }
                    override fun onServiceDisconnected(p: Int) { profileProxies.remove(p) }
                }, profile)
            } catch (_: Exception) {}
        }
    }

    fun startScan(): Boolean {
        val a = adapter ?: return false
        if (!hasPermissions()) { lastMessage = "Bluetooth permission is needed to scan."; return false }
        if (!isEnabled) { lastMessage = "Turn Bluetooth on first."; return false }
        return try {
            if (a.isDiscovering) a.cancelDiscovery()
            // Keep paired devices, clear old scan results.
            devices.keys.toList().forEach { k -> if (devices[k]?.paired != true) devices.remove(k) }
            val ok = a.startDiscovery()
            if (!ok) lastMessage = "Android refused to start scanning. On Android 6–11, turn on Location."
            ok
        } catch (e: SecurityException) { lastMessage = "Bluetooth permission was denied."; false }
    }

    fun stopScan() {
        try { if (hasPermissions()) adapter?.cancelDiscovery() } catch (_: SecurityException) {}
    }

    fun pair(address: String): Boolean {
        val a = adapter ?: return false
        return try {
            a.cancelDiscovery()
            val d = a.getRemoteDevice(address)
            val ok = d.createBond()
            lastMessage = if (ok) "Pairing with ${safeName(d)}… confirm on both devices if asked." else "Could not start pairing with ${safeName(d)}."
            ok
        } catch (e: Exception) { lastMessage = "Pairing failed: ${e.message}"; false }
    }

    /** Uses BluetoothDevice.removeBond (system API reachable via reflection on most devices). */
    fun unpair(address: String): Boolean {
        val a = adapter ?: return false
        return try {
            val d = a.getRemoteDevice(address)
            val ok = d.javaClass.getMethod("removeBond").invoke(d) as? Boolean ?: false
            if (!ok) lastMessage = "This device does not allow apps to remove pairings. Use Android Bluetooth settings."
            ok
        } catch (e: Exception) {
            lastMessage = "This device does not allow apps to remove pairings. Use Android Bluetooth settings."
            false
        }
    }

    /**
     * Connect/disconnect an audio device through the A2DP/Headset profile.
     * Android only exposes this to system apps on newer versions, so the result is reported honestly.
     */
    fun setAudioConnection(address: String, connect: Boolean): Boolean {
        val a = adapter ?: return false
        val d = try { a.getRemoteDevice(address) } catch (_: Exception) { return false }
        var any = false
        for (p in listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)) {
            val proxy = profileProxies[p] ?: continue
            try {
                val m = proxy.javaClass.getMethod(if (connect) "connect" else "disconnect", BluetoothDevice::class.java)
                if (m.invoke(proxy, d) as? Boolean == true) any = true
            } catch (_: Exception) {}
        }
        lastMessage = if (any) (if (connect) "Connecting to ${safeName(d)}…" else "Disconnecting ${safeName(d)}…")
        else "Android does not let apps ${if (connect) "connect" else "disconnect"} this device directly. Open Android Bluetooth settings to do it."
        return any
    }

    private fun safeName(d: BluetoothDevice): String =
        try { d.name ?: d.address } catch (_: SecurityException) { d.address }

    private fun upsert(d: BluetoothDevice, rssi: Int? = null) {
        val name = safeName(d)
        val bond = try { d.bondState } catch (_: SecurityException) { BluetoothDevice.BOND_NONE }
        val cls = try { d.bluetoothClass } catch (_: SecurityException) { null }
        val connected = d.address in connectedAddresses || isConnectedReflect(d)
        val old = devices[d.address]
        devices[d.address] = BtDevice(d.address, name, kindOf(cls), bond, connected, rssi ?: old?.rssi)
    }

    private fun isConnectedReflect(d: BluetoothDevice): Boolean = try {
        d.javaClass.getMethod("isConnected").invoke(d) as? Boolean ?: false
    } catch (_: Exception) { false }

    private fun kindOf(cls: BluetoothClass?): DeviceKind {
        cls ?: return DeviceKind.OTHER
        return when (cls.majorDeviceClass) {
            BluetoothClass.Device.Major.AUDIO_VIDEO ->
                if (cls.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_VIDEO_DISPLAY_AND_LOUDSPEAKER ||
                    cls.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_VIDEO_MONITOR) DeviceKind.TV else DeviceKind.AUDIO
            BluetoothClass.Device.Major.PERIPHERAL ->
                if ((cls.deviceClass and 0x0F) in listOf(0x04, 0x08)) DeviceKind.GAMEPAD else DeviceKind.INPUT
            BluetoothClass.Device.Major.PHONE -> DeviceKind.PHONE
            BluetoothClass.Device.Major.COMPUTER -> DeviceKind.COMPUTER
            BluetoothClass.Device.Major.WEARABLE -> DeviceKind.WEARABLE
            else -> DeviceKind.OTHER
        }
    }
}
