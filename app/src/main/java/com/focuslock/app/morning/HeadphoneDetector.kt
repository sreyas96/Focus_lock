package com.focuslock.app.morning

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager

// True if wired OR bluetooth headphones are currently connected as an output.
object HeadphoneDetector {
    fun isConnected(context: Context): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val headphoneTypes = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLE_HEADSET
        )
        return devices.any { it.type in headphoneTypes }
    }
}
