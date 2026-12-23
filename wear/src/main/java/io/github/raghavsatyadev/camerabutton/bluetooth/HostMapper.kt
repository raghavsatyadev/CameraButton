package io.github.raghavsatyadev.camerabutton.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice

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
