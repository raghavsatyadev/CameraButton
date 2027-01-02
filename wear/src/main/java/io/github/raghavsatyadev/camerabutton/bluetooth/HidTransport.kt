package io.github.raghavsatyadev.camerabutton.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.SystemClock
import android.util.Log
import io.github.raghavsatyadev.camerabutton.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal class PairingWindow(
  private val scope: CoroutineScope,
  private val onExpired: () -> Unit,
) {
  private val _active = MutableStateFlow(false)
  val active: StateFlow<Boolean> = _active.asStateFlow()
  private var untilMs = 0L
  private var job: Job? = null

  fun isActive(): Boolean = SystemClock.elapsedRealtime() < untilMs

  fun start(seconds: Int) {
    untilMs = SystemClock.elapsedRealtime() + seconds * 1_000L
    _active.value = true
    job?.cancel()
    job =
      scope.launch {
        delay(seconds * 1_000L)
        _active.value = false
        onExpired()
      }
  }

  fun clear() {
    job?.cancel()
    untilMs = 0L
    _active.value = false
  }
}

internal class BackgroundGraceTimer(
  private val scope: CoroutineScope,
  private val shouldStayAlive: () -> Boolean,
  private val onGraceExpired: () -> Unit,
  private val onFallbackRelease: () -> Unit,
) {
  private var job: Job? = null

  fun schedule() {
    if (job?.isActive == true) return
    job =
      scope.launch {
        delay(HidTimeouts.BACKGROUND_GRACE_MS)
        if (!shouldStayAlive()) {
          onGraceExpired()
          delay(HidTimeouts.UNREGISTER_MS)
          if (!shouldStayAlive()) onFallbackRelease()
        }
      }
  }

  fun cancel() {
    job?.cancel()
    job = null
  }
}

internal fun CoroutineScope.launchTimeout(ms: Long, action: () -> Unit): Job = launch {
  delay(ms)
  action()
}

internal object HidTimeouts {
  const val BIND_MS = 8_000L
  const val UNREGISTER_MS = 1_000L
  const val SWITCH_DISCONNECT_MS = 2_000L
  const val CONNECT_MS = 15_000L
  const val QUICK_DROP_MS = 2_000L
  const val AUTO_RECONNECT_DELAY_MS = 3_000L
  const val BOND_CONNECT_DELAY_MS = 10_000L
  const val BACKGROUND_GRACE_MS = 45_000L
  // Shorter taps can reach the phone ~3 ms apart over Bluetooth, and camera apps ignore them.
  const val KEY_HOLD_MS = 150L
}

internal class DisconnectWaiter(addresses: Collection<String>) {
  private val pending = addresses.toMutableSet()
  private val done = CompletableDeferred<Unit>()

  fun isPending(): Boolean = pending.isNotEmpty()

  fun isWaitingFor(address: String): Boolean = address in pending

  fun pendingAddresses(): Set<String> = pending.toSet()

  fun onDisconnected(address: String) {
    if (pending.remove(address) && pending.isEmpty()) done.complete(Unit)
  }

  suspend fun await(timeoutMs: Long) {
    if (pending.isNotEmpty()) withTimeoutOrNull(timeoutMs) { done.await() }
  }
}

@SuppressLint("MissingPermission")
internal suspend fun disconnectOtherDevices(
  hid: BluetoothHidDevice,
  bt: BluetoothAdapter,
  targetAddress: String,
  pendingAddresses: Collection<String>,
): DisconnectWaiter? {
  val connected =
    withContext(Dispatchers.IO) { runCatching { hid.connectedDevices }.getOrDefault(emptyList()) }
  val others =
    (connected + pendingAddresses.map(bt::getRemoteDevice))
      .distinctBy { it.address }
      .filter { it.address != targetAddress }
  if (others.isEmpty()) return null
  val waiter = DisconnectWaiter(others.map { it.address })
  others.forEach { device ->
    val started =
      withContext(Dispatchers.IO) { runCatching { hid.disconnect(device) }.getOrDefault(false) }
    if (!started) waiter.onDisconnected(device.address)
  }
  return waiter.takeIf { it.isPending() }
}

internal class SwitchController(private val scope: CoroutineScope) {
  private var job: Job? = null
  private var waiter: DisconnectWaiter? = null

  fun pendingAddresses(): Set<String> = waiter?.pendingAddresses().orEmpty()

  fun isWaitingFor(address: String): Boolean = waiter?.isWaitingFor(address) == true

  fun cancel() {
    job?.cancel()
    job = null
    waiter = null
  }

  fun onDisconnected(address: String) {
    waiter?.onDisconnected(address)
  }

  /**
   * Handles a late [BluetoothProfile.STATE_CONNECTED] for a phone we are switching away from.
   * Returns true if the event was consumed so the caller should not treat the phone as connected.
   */
  @SuppressLint("MissingPermission")
  fun onLateConnected(
    device: BluetoothDevice,
    hid: BluetoothHidDevice?,
    hasPermission: Boolean,
  ): Boolean {
    val active = waiter ?: return false
    if (!active.isWaitingFor(device.address)) return false
    val disconnected = hid?.takeIf { hasPermission }?.disconnect(device) == true
    if (!disconnected) active.onDisconnected(device.address)
    return true
  }

  /**
   * Disconnects any connected or pending devices other than [targetAddress] off the main thread,
   * then invokes [onReady] on [scope].
   */
  @SuppressLint("MissingPermission")
  fun switchFrom(
    hid: BluetoothHidDevice,
    bt: BluetoothAdapter,
    targetAddress: String,
    pendingAddresses: Collection<String>,
    onReady: () -> Unit,
  ) {
    cancel()
    job =
      scope.launch {
        val next = disconnectOtherDevices(hid, bt, targetAddress, pendingAddresses)
        if (next != null) {
          waiter = next
          next.await(HidTimeouts.SWITCH_DISCONNECT_MS)
          if (waiter === next) waiter = null
        }
        onReady()
      }
  }
}

internal fun hidProxyListener(
  onConnected: (BluetoothHidDevice) -> Unit,
  onDisconnected: () -> Unit,
): BluetoothProfile.ServiceListener =
  object : BluetoothProfile.ServiceListener {
    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
      if (profile == BluetoothProfile.HID_DEVICE) onConnected(proxy as BluetoothHidDevice)
    }

    override fun onServiceDisconnected(profile: Int) {
      if (profile == BluetoothProfile.HID_DEVICE) onDisconnected()
    }
  }

internal fun hidDeviceCallback(
  onAppStatus: (BluetoothDevice?, Boolean) -> Unit,
  onConnectionState: (BluetoothDevice, Int) -> Unit,
  onGetReport: (BluetoothDevice, Byte, Byte) -> Unit,
): BluetoothHidDevice.Callback =
  object : BluetoothHidDevice.Callback() {
    override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) =
      onAppStatus(pluggedDevice, registered)

    override fun onConnectionStateChanged(device: BluetoothDevice, state: Int) =
      onConnectionState(device, state)

    override fun onGetReport(device: BluetoothDevice, type: Byte, id: Byte, bufferSize: Int) =
      onGetReport(device, type, id)
  }

internal fun createHidSdpSettings(app: Context): BluetoothHidDeviceAppSdpSettings =
  BluetoothHidDeviceAppSdpSettings(
    app.getString(R.string.hid_name),
    app.getString(R.string.hid_description),
    app.getString(R.string.hid_provider),
    BluetoothHidDevice.SUBCLASS1_KEYBOARD,
    HidDescriptor.BYTES,
  )

@SuppressLint("MissingPermission")
internal suspend fun sendShutterPress(
  device: BluetoothHidDevice,
  target: BluetoothDevice,
  key: ShutterKey,
  holdMs: Long,
  tag: String,
): Boolean {
  val sent = device.sendReport(target, key.reportId, key.pressReport())
  try {
    delay(holdMs)
  } finally {
    // Also runs when a second tap cancels this press, so the phone never keeps the key held.
    val release = key.releaseReport()
    if (!device.sendReport(target, key.reportId, release)) {
      if (!device.sendReport(target, key.reportId, release)) {
        Log.w(tag, "release sendReport failed twice for $key")
      }
    }
  }
  if (!sent) Log.w(tag, "sendReport failed for $key")
  return sent
}

@SuppressLint("MissingPermission")
internal fun disconnectAllDevices(
  device: BluetoothHidDevice,
  bt: BluetoothAdapter?,
  pendingAddresses: Collection<String>,
) {
  bt?.let { adapter ->
    pendingAddresses.forEach { runCatching { device.disconnect(adapter.getRemoteDevice(it)) } }
  }
  runCatching { device.connectedDevices }
    .getOrDefault(emptyList())
    .forEach { runCatching { device.disconnect(it) } }
}

@SuppressLint("MissingPermission")
internal fun replyEmptyHidReport(
  device: BluetoothHidDevice,
  target: BluetoothDevice,
  type: Byte,
  id: Byte,
) {
  val size = if (id.toInt() == HidDescriptor.CONSUMER_REPORT_ID) 2 else 8
  device.replyReport(target, type, id, ByteArray(size))
}
