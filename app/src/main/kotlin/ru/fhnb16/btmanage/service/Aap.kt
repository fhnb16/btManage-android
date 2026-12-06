package ru.fhnb16.btmanage.service

import android.content.Context
import kotlinx.coroutines.flow.StateFlow
import ru.fhnb16.btmanage.data.NoiseMode

/**
 * AirPods and Beats over Apple's accessory protocol (AAP), an L2CAP channel of Bluetooth
 * Classic. The link itself is [VendorLink], as for every maker's protocol; the core's session
 * for Apple says hello, asks for the keys and notifications, and reads the levels in steps of
 * 1 % and the settings. This object keeps the calls the noise controls of the widget, the
 * panel and the console make.
 *
 * Written without a run on a device.
 */
object Aap {
    /** By device address, as for every link. */
    val state: StateFlow<Map<String, VendorLink.Link>> get() = VendorLink.state

    fun keep(context: Context, address: String) = VendorLink.keep(context, address)

    fun forget(address: String) = VendorLink.forget(address)

    /** Switches the noise mode. Null when the headphones took the command, else why not. */
    suspend fun setNoise(context: Context, address: String, mode: NoiseMode): String? =
        VendorLink.set(context, address, "noise_mode", mode.code)

    /** Switches conversation awareness. Null when the headphones took the command, else why not. */
    suspend fun setAwareness(context: Context, address: String, on: Boolean): String? =
        VendorLink.set(context, address, "conversation_awareness", if (on) 1 else 0)

    /** Sends bytes as they are, for the developer console. Null when they went out, else why not. */
    suspend fun sendRaw(context: Context, address: String, packet: ByteArray): String? =
        VendorLink.sendRaw(context, address, packet)

    /** The service Apple's accessories offer. */
    const val ACCESSORY_UUID = "74ec2172-0bad-4d01-8f77-997b2be0722a"
}
