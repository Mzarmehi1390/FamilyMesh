package com.familymesh.app.mesh

import android.bluetooth.BluetoothManager
import android.content.Context

/**
 * Whether this device's Bluetooth adapter is on. The radio fails with a
 * generic error when it is not, so every path that starts it checks here
 * first and can say plainly that Bluetooth is off.
 */
fun isBluetoothEnabled(context: Context): Boolean {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    return manager?.adapter?.isEnabled == true
}
