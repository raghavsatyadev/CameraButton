package io.github.raghavsatyadev.camerabutton.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@SuppressLint("MissingPermission")
internal fun BluetoothAdapter.bondedHosts(): List<Host> =
  bondedDevices
    .orEmpty()
    .map { it.toHost() }
    .sortedWith(compareBy({ !it.isPhone }, { it.name.lowercase() }))

@SuppressLint("MissingPermission")
internal fun BluetoothDevice.toHost(): Host =
  Host(
    name = name?.takeIf { it.isNotBlank() } ?: address,
    address = address,
    isPhone = bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.PHONE,
  )

@SuppressLint("MissingPermission")
internal suspend fun BluetoothHidDevice.firstConnectedDeviceIo(
  canQuery: () -> Boolean
): BluetoothDevice? =
  withContext(Dispatchers.IO) {
    runCatching { if (canQuery()) connectedDevices.firstOrNull() else null }.getOrNull()
  }

@SuppressLint("MissingPermission")
internal suspend fun BluetoothDevice.isBondedIo(): Boolean =
  withContext(Dispatchers.IO) {
    runCatching { bondState == BluetoothDevice.BOND_BONDED }.getOrDefault(false)
  }

@SuppressLint("MissingPermission")
internal suspend fun BluetoothAdapter.bondedHostsIo(canQuery: () -> Boolean): List<Host> =
  withContext(Dispatchers.IO) {
    runCatching { if (canQuery()) bondedHosts() else emptyList() }.getOrDefault(emptyList())
  }

@SuppressLint("MissingPermission")
internal suspend fun closeHidProxyIo(
  bt: BluetoothAdapter?,
  device: BluetoothHidDevice,
  unregisterFirst: Boolean,
) =
  withContext(Dispatchers.IO) {
    if (unregisterFirst) runCatching { device.unregisterApp() }
    runCatching { bt?.closeProfileProxy(BluetoothProfile.HID_DEVICE, device) }
  }
