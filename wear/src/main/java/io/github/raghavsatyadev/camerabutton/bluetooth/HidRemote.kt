package io.github.raghavsatyadev.camerabutton.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import io.github.raghavsatyadev.camerabutton.R
import io.github.raghavsatyadev.camerabutton.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Turns the watch into a Bluetooth HID remote (keyboard plus media keys) for a paired phone.
 *
 * One instance lives for the whole process so a connection survives brief screen-offs or activity
 * recreation, then disconnects after [HidTimeouts.BACKGROUND_GRACE_MS] in the background.
 * Bluetooth callbacks arrive on the main thread and [scope] must be a main-thread scope.
 */
@SuppressLint("MissingPermission") // Every entry point checks hasConnectPermission() first.
class HidRemote(
  context: Context,
  private val settings: SettingsRepository,
  private val scope: CoroutineScope,
) {
  private val app = context.applicationContext
  private val adapter: BluetoothAdapter? =
    app.getSystemService(BluetoothManager::class.java)?.adapter
  private val executor = ContextCompat.getMainExecutor(app)

  private val _state = MutableStateFlow<RemoteState>(RemoteState.Starting)
  val state: StateFlow<RemoteState> = _state.asStateFlow()

  private val _hosts = MutableStateFlow<List<Host>>(emptyList())

  /** Bonded devices, phones first. */
  val hosts: StateFlow<List<Host>> = _hosts.asStateFlow()

  private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = 4)

  /** One-off problems worth telling the user about, as string resources. */
  val messages: SharedFlow<Int> = _messages.asSharedFlow()

  private val pairingWindow = PairingWindow(scope, ::releaseIfIdle)
  private val backgroundGrace =
    BackgroundGraceTimer(
      scope = scope,
      shouldStayAlive = { uiVisible || isPairing() || shotActive },
      onGraceExpired = {
        Log.i(TAG, "Background grace expired; disconnecting remote")
        disconnect()
      },
      onFallbackRelease = { releaseIfIdle(force = true) },
    )

  /** True while the watch is discoverable for a new phone to pair. */
  val pairing: StateFlow<Boolean> = pairingWindow.active

  private enum class RegState {
    Idle,
    Registering,
    Registered,
    Unregistering,
  }

  private var hid: BluetoothHidDevice? = null
  private var regState = RegState.Idle
  private var uiVisible = false
  private var shotActive = false
  private var bindTimeout: Job? = null
  private var unregisterTimeout: Job? = null
  private var connectTimeout: Job? = null
  private val switcher = SwitchController(scope)
  private var reconnectJob: Job? = null
  private var connectedAtMs = 0L

  /** True while an automatic reconnect runs; its failure is not worth an error dialog. */
  private var quietConnect = false

  /** True when the user asked to disconnect, so a quick drop is not treated as a phone refusal. */
  private var userDisconnect = false

  /** A phone that paired while the remote was not registered; connect to it next. */
  private var newlyBonded: String? = null

  init {
    app.registerBluetoothReceiver(
      onBonded = ::onBonded,
      onHostsChanged = ::refreshHosts,
      onBluetoothOn = { if (uiVisible) refresh() },
      onBluetoothOff = {
        dropProxy()
        _state.value = RemoteState.BluetoothOff
        refreshHosts()
      },
    )
  }

  fun setUiVisible(visible: Boolean) {
    uiVisible = visible
    if (visible) { backgroundGrace.cancel(); refresh() } else releaseIfIdle()
  }

  /** Keeps the link alive while a self-timer countdown is running in the background. */
  fun setShotActive(active: Boolean) {
    shotActive = active
    if (active) backgroundGrace.cancel() else releaseIfIdle()
  }

  /** Re-evaluates permissions and Bluetooth, then binds and registers as needed. */
  fun refresh() {
    val bt = adapter
    when {
      bt == null -> _state.value = RemoteState.Unsupported
      !app.hasConnectPermission() -> _state.value = RemoteState.NeedsPermission
      !bt.isEnabled -> _state.value = RemoteState.BluetoothOff
      hid == null -> bindProxy(bt)
      regState == RegState.Idle -> register()
    }
    refreshHosts()
  }

  /** The watch is discoverable for [seconds]; keep the remote ready for a new phone until then. */
  fun startPairing(seconds: Int) = pairingWindow.start(seconds)

  private fun isPairing() = pairingWindow.isActive()

  /** Connects to [address]. A [quiet] attempt fails without telling the user. */
  fun connect(address: String, quiet: Boolean = false) {
    val device = hid ?: return
    val bt = adapter ?: return
    if (regState != RegState.Registered || !app.hasConnectPermission()) return
    quietConnect = quiet
    userDisconnect = false
    val prevPending =
      switcher.pendingAddresses().ifEmpty {
        listOfNotNull((_state.value as? RemoteState.Connecting)?.host?.address)
      }
    reconnectJob?.cancel()
    connectTimeout?.cancel()
    val target = bt.getRemoteDevice(address)
    _state.value = RemoteState.Connecting(target.toHost())
    val waiting =
      switcher.switchFrom(device, bt, address, prevPending) {
        val current = _state.value as? RemoteState.Connecting
        if (current?.host?.address == target.address && hid === device && regState == RegState.Registered) {
          startConnect(device, target, quiet)
        }
      }
    if (!waiting) startConnect(device, target, quiet)
  }

  private fun startConnect(device: BluetoothHidDevice, target: BluetoothDevice, quiet: Boolean) {
    if (!device.connect(target)) {
      _state.value = RemoteState.Ready
      if (!quiet) _messages.tryEmit(R.string.error_connect)
      releaseIfIdle()
      return
    }
    connectTimeout?.cancel()
    connectTimeout =
      scope.launchTimeout(HidTimeouts.CONNECT_MS) {
        val current = _state.value as? RemoteState.Connecting
        if (current?.host?.address == target.address) {
          // Cancel the pending attempt so it doesn't block the next one.
          runCatching { device.disconnect(target) }
          _state.value = RemoteState.Ready
          if (!quiet) _messages.tryEmit(R.string.error_connect)
          releaseIfIdle()
        }
      }
  }

  fun disconnect() {
    userDisconnect = true
    reconnectJob?.cancel()
    val pending = switcher.pendingAddresses()
    switcher.cancel()
    connectTimeout?.cancel()
    val device = hid ?: return
    if (!app.hasConnectPermission()) return
    val connecting = _state.value as? RemoteState.Connecting
    if (connecting != null) _state.value = RemoteState.Ready
    val toClose = pending.ifEmpty { listOfNotNull(connecting?.host?.address) }
    disconnectAllDevices(device, adapter, toClose)
  }

  /**
   * Forgets the pairing with [address] so the phone has to pair again. Android keeps this call
   * from ordinary apps on some watches; it returns false then and the caller sends the user to the
   * system Bluetooth settings.
   */
  fun unpair(address: String): Boolean {
    val bt = adapter ?: return false
    if (!app.hasConnectPermission()) return false
    val target = bt.getRemoteDevice(address)
    hid?.takeIf { target in it.connectedDevices }?.let {
      userDisconnect = true
      it.disconnect(target)
    }
    val removed = removeDeviceBond(target, TAG)
    if (removed) scope.launch { settings.clearLastHost(address) }
    Log.i(TAG, "unpair $address removed=$removed")
    refreshHosts()
    return removed
  }

  /** Presses and releases [key] on the connected phone. Returns false if nothing was sent. */
  suspend fun press(key: ShutterKey): Boolean {
    val connected = _state.value as? RemoteState.Connected ?: return false
    val device = hid ?: return false
    val bt = adapter ?: return false
    if (!app.hasConnectPermission()) return false
    return sendShutterPress(
      device,
      bt.getRemoteDevice(connected.host.address),
      key,
      HidTimeouts.KEY_HOLD_MS,
      TAG,
    )
  }

  private fun startBindTimeout(onTimeout: () -> Boolean) {
    bindTimeout?.cancel()
    bindTimeout = scope.launchTimeout(HidTimeouts.BIND_MS) { if (onTimeout()) _state.value = RemoteState.Unsupported }
  }

  private fun bindProxy(bt: BluetoothAdapter) {
    _state.value = RemoteState.Starting
    if (bindTimeout?.isActive == true) return
    if (!bt.getProfileProxy(app, proxyListener, BluetoothProfile.HID_DEVICE)) {
      Log.w(TAG, "HID Device profile proxy is not available")
      _state.value = RemoteState.Unsupported
      return
    }
    startBindTimeout {
      val timedOut = regState != RegState.Registered && _state.value == RemoteState.Starting
      if (timedOut) {
        Log.w(TAG, "HID Device profile did not come up in time")
        if (regState == RegState.Registering) regState = RegState.Idle
      }
      timedOut
    }
  }

  private fun register() {
    val device = hid ?: return
    if (regState != RegState.Idle) return
    regState = RegState.Registering
    _state.value = RemoteState.Starting
    startBindTimeout {
      val timedOut = regState == RegState.Registering && _state.value == RemoteState.Starting
      if (timedOut) {
        Log.w(TAG, "HID Device registration did not complete in time")
        regState = RegState.Idle
      }
      timedOut
    }
    val sdp = createHidSdpSettings(app)
    if (!device.registerApp(sdp, null, null, executor, hidCallback)) {
      // Also refused while the app is not in the foreground; MainActivity retries from onResume.
      Log.w(TAG, "registerApp refused; app in background or another app holds the HID slot")
      regState = RegState.Idle
      bindTimeout?.cancel()
      _state.value = RemoteState.Busy
    }
  }

  private fun onRegistered(plugged: BluetoothDevice?) {
    bindTimeout?.cancel()
    val device = hid ?: return
    val already = device.connectedDevices.firstOrNull()
    if (already != null) {
      onConnected(already)
      return
    }
    if (_state.value !is RemoteState.Connecting) _state.value = RemoteState.Ready
    scope.launch {
      val bt = adapter ?: return@launch
      val fresh = newlyBonded
      newlyBonded = null
      if (fresh != null && plugged == null) {
        connectAfterBond(fresh)
        return@launch
      }
      // While pairing, don't keep the radio busy calling an old phone that may not be around.
      val last =
        if (isPairing()) null
        else
          settings.current().lastHostAddress?.let { bt.getRemoteDevice(it) }?.takeIf {
            it.bondState == BluetoothDevice.BOND_BONDED
          }
      val target = plugged ?: last
      if (target != null && _state.value == RemoteState.Ready) {
        connect(target.address, quiet = target == last)
      }
    }
  }

  /** A phone that just paired with the watch usually wants the remote, so connect to it. */
  private fun onBonded(device: BluetoothDevice) {
    if (!uiVisible && !isPairing()) return
    if (regState != RegState.Registered) {
      // The system pairing screen covered the app; connect once the remote is back.
      newlyBonded = device.address
      return
    }
    connectAfterBond(device.address)
  }

  /**
   * Right after pairing the phone looks up the watch's services and then opens the remote link
   * itself. Calling it during that lookup stalls it, and the phone drops the pairing, so only
   * step in if the phone hasn't connected by itself after a while.
   */
  private fun connectAfterBond(address: String) {
    scope.launchTimeout(HidTimeouts.BOND_CONNECT_DELAY_MS) {
      if (_state.value == RemoteState.Ready) connect(address, quiet = true)
    }
  }

  private fun onConnected(device: BluetoothDevice) {
    connectTimeout?.cancel()
    reconnectJob?.cancel()
    switcher.cancel()
    pairingWindow.clear()
    userDisconnect = false
    connectedAtMs = SystemClock.elapsedRealtime()
    _state.value = RemoteState.Connected(device.toHost())
    scope.launch { settings.setLastHost(device.address) }
    if (!uiVisible) releaseIfIdle()
  }

  private fun cancelPendingJobs() {
    bindTimeout?.cancel()
    reconnectJob?.cancel()
    switcher.cancel()
    connectTimeout?.cancel()
    backgroundGrace.cancel()
  }

  private fun releaseIfIdle(force: Boolean = false) {
    val current = _state.value
    if (uiVisible || isPairing() || shotActive) return
    if (!force && (current is RemoteState.Connected || current is RemoteState.Connecting)) {
      backgroundGrace.schedule()
      return
    }
    cancelPendingJobs()
    val device = hid
    if (device != null && app.hasConnectPermission()) {
      if (regState == RegState.Registering || regState == RegState.Registered) {
        regState = RegState.Unregistering
        device.unregisterApp()
        unregisterTimeout?.cancel()
        unregisterTimeout =
          scope.launchTimeout(HidTimeouts.UNREGISTER_MS) {
            if (regState == RegState.Unregistering) { regState = RegState.Idle; if (uiVisible) refresh() }
          }
      }
      adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, device)
    }
    hid = null
    _state.value = RemoteState.Starting
  }

  private fun dropProxy() {
    cancelPendingJobs()
    unregisterTimeout?.cancel()
    pairingWindow.clear()
    val old = hid
    hid = null
    regState = RegState.Idle
    if (old != null) runCatching { adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, old) }
  }

  private fun refreshHosts() {
    val bt = adapter
    _hosts.value = if (bt != null && app.hasConnectPermission() && bt.isEnabled) bt.bondedHosts() else emptyList()
  }

  private val proxyListener =
    hidProxyListener(
      onConnected = { newHid ->
        if (hid != null) {
          if (hid !== newHid) {
            runCatching { adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, newHid) }
          }
          return@hidProxyListener
        }
        Log.i(TAG, "HID Device proxy connected")
        hid = newHid
        if (uiVisible) register() else releaseIfIdle()
      },
      onDisconnected = {
        Log.i(TAG, "HID Device proxy disconnected")
        val wasActive =
          _state.value is RemoteState.Connected || _state.value is RemoteState.Connecting
        dropProxy()
        if (wasActive) _state.value = RemoteState.Starting
        if (uiVisible) refresh()
      },
    )

  private val hidCallback =
    hidDeviceCallback(
      onAppStatus = { pluggedDevice, registered ->
        Log.i(TAG, "onAppStatusChanged registered=$registered plugged=${pluggedDevice?.address}")
        if (registered) {
          if (regState == RegState.Unregistering) return@hidDeviceCallback
          regState = RegState.Registered
          onRegistered(pluggedDevice)
        } else {
          val wasUnregistering = regState == RegState.Unregistering
          unregisterTimeout?.cancel()
          regState = RegState.Idle
          if (wasUnregistering) {
            if (uiVisible) refresh()
          } else if (hid != null && uiVisible) {
            _state.value = RemoteState.Busy
          } else if (
            _state.value is RemoteState.Connected || _state.value is RemoteState.Connecting
          ) {
            _state.value = RemoteState.Starting
            releaseIfIdle()
          }
        }
      },
      onConnectionState = { device, state ->
        Log.i(TAG, "onConnectionStateChanged ${device.address} state=$state")
        when (state) {
          BluetoothProfile.STATE_CONNECTING -> {
            if (switcher.isWaitingFor(device.address)) return@hidDeviceCallback
            if (_state.value !is RemoteState.Connecting) quietConnect = false
            _state.value = RemoteState.Connecting(device.toHost())
          }
          BluetoothProfile.STATE_CONNECTED -> {
            if (!switcher.onLateConnected(device, hid, app.hasConnectPermission())) {
              onConnected(device)
            }
          }
          BluetoothProfile.STATE_DISCONNECTED -> {
            switcher.onDisconnected(device.address)
            onDisconnected(device)
          }
        }
      },
      onGetReport = { device, type, id ->
        val current = hid ?: return@hidDeviceCallback
        if (app.hasConnectPermission()) replyEmptyHidReport(current, device, type, id)
      },
    )

  private fun onDisconnected(device: BluetoothDevice) {
    val current = _state.value
    val host =
      (current as? RemoteState.Connected)?.host ?: (current as? RemoteState.Connecting)?.host
    if (host?.address != device.address) return
    val manual = userDisconnect
    userDisconnect = false
    connectTimeout?.cancel()
    _state.value = RemoteState.Ready
    if (current is RemoteState.Connecting) {
      if (!quietConnect) _messages.tryEmit(R.string.error_connect)
    } else if (!manual && SystemClock.elapsedRealtime() - connectedAtMs < HidTimeouts.QUICK_DROP_MS) {
      // A phone that bonded before the watch offered a keyboard accepts the link, then drops it at once.
      Log.w(TAG, "${device.address} dropped the link right away; it needs a fresh pairing")
      _messages.tryEmit(R.string.error_rejected)
    } else if (!manual && uiVisible && !isPairing()) {
      reconnectJob?.cancel()
      reconnectJob =
        scope.launchTimeout(HidTimeouts.AUTO_RECONNECT_DELAY_MS) {
          if (uiVisible && _state.value == RemoteState.Ready && regState == RegState.Registered) {
            connect(device.address, quiet = true)
          }
        }
    }
    releaseIfIdle()
  }

  private companion object {
    const val TAG = "HidRemote"
  }
}
