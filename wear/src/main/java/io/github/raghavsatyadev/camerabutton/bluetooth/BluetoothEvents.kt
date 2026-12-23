package io.github.raghavsatyadev.camerabutton.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat

internal fun Context.hasConnectPermission(): Boolean =
  Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
    ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) ==
      PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
internal fun removeDeviceBond(target: BluetoothDevice, tag: String): Boolean =
  runCatching { target.javaClass.getMethod("removeBond").invoke(target) as Boolean }
    .onFailure { Log.w(tag, "removeBond is not available", it) }
    .getOrDefault(false)

/**
 * Registers the Bluetooth adapter/bond state receiver. Bluetooth broadcasts come from the
 * Bluetooth app, not the system, so a non-exported receiver never gets them. Both actions are
 * protected broadcasts, so other apps can't fake them.
 */
internal fun Context.registerBluetoothReceiver(
  onBonded: (BluetoothDevice) -> Unit,
  onHostsChanged: () -> Unit,
  onBluetoothOn: () -> Unit,
  onBluetoothOff: () -> Unit,
) {
  val receiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
          BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
            onHostsChanged()
            val bonded =
              intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE) ==
                BluetoothDevice.BOND_BONDED
            val device =
              IntentCompat.getParcelableExtra(
                intent,
                BluetoothDevice.EXTRA_DEVICE,
                BluetoothDevice::class.java,
              )
            if (bonded && device != null) onBonded(device)
          }
          BluetoothAdapter.ACTION_STATE_CHANGED ->
            when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
              BluetoothAdapter.STATE_ON -> onBluetoothOn()
              BluetoothAdapter.STATE_TURNING_OFF,
              BluetoothAdapter.STATE_OFF -> onBluetoothOff()
            }
        }
      }
    }
  val filter =
    IntentFilter().apply {
      addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
      addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
    }
  ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
}
