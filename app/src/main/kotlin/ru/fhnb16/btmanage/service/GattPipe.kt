package ru.fhnb16.btmanage.service

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import ru.fhnb16.btmanage.data.EventLog
import ru.fhnb16.btmanage.quietly
import java.io.IOException
import java.util.UUID
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** Where the bytes of a maker's protocol travel: a serial or L2CAP socket, or a GATT service. */
internal interface VendorPipe {
    /** Sends one message; throws when it cannot. */
    @Throws(IOException::class)
    fun send(packet: ByteArray)

    fun close()
}

/** A connected socket. Reading is the caller's: [socket]'s input stream. */
internal class SocketPipe(val socket: BluetoothSocket) : VendorPipe {
    override fun send(packet: ByteArray) {
        socket.outputStream.write(packet)
        socket.outputStream.flush()
    }

    override fun close() {
        quietly { socket.close() }
    }
}

/**
 * A GATT service of Bluetooth LE that carries a maker's protocol: messages are written to one
 * characteristic, answers come as notifications of another. Opened on the device's classic
 * address with the LE transport, which reaches the LE side of most earbuds that have one under
 * the same address (JblTray saw this on a Tune Flex 2); earbuds whose LE side has an address of
 * its own need a scan first, which is not built.
 *
 * As the makers' applications do: services discovered, notifications switched on, then a larger
 * MTU asked for. One write at a time, each waiting for Android's confirmation.
 *
 * Written without a run on a device.
 */
@SuppressLint("MissingPermission")
internal class GattPipe private constructor(
    private val address: String,
    private val serviceUuid: UUID,
    private val writeUuid: UUID,
    private val notifyUuid: UUID,
    private val onBytes: (ByteArray) -> Unit,
    private val onClosed: () -> Unit,
) : VendorPipe {
    private var gatt: BluetoothGatt? = null
    private var writer: BluetoothGattCharacteristic? = null
    private val ready = CompletableDeferred<Unit>()
    private val written = LinkedBlockingQueue<Int>()

    @Volatile
    private var closed = false

    @Volatile
    private var opened = false

    private fun markReady() {
        opened = true
        ready.complete(Unit)
    }

    override fun send(packet: ByteArray) {
        val gatt = gatt ?: throw IOException("not connected")
        val characteristic = writer ?: throw IOException("no characteristic to write")
        synchronized(this) {
            if (closed) throw IOException("closed")
            written.clear()
            val type = if (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) {
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            } else {
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            }
            val started = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(characteristic, packet, type) == BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                run {
                    characteristic.writeType = type
                    characteristic.value = packet
                    gatt.writeCharacteristic(characteristic)
                }
            }
            if (!started) throw IOException("write refused")
            val status = written.poll(WRITE_TIMEOUT_MS, TimeUnit.MILLISECONDS) ?: throw IOException("write not confirmed")
            if (status != BluetoothGatt.GATT_SUCCESS) throw IOException("write failed, status $status")
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        val gatt = gatt ?: return
        quietly { gatt.disconnect() }
        quietly { gatt.close() }
    }

    private fun fail(reason: String) {
        EventLog.note("vendor", "$address gatt: $reason")
        if (!ready.isCompleted) ready.completeExceptionally(IOException(reason))
        close()
    }

    private fun enableNotifications(gatt: BluetoothGatt) {
        val service = gatt.getService(serviceUuid) ?: return fail("service $serviceUuid absent")
        writer = service.getCharacteristic(writeUuid) ?: return fail("characteristic $writeUuid absent")
        val notify = service.getCharacteristic(notifyUuid) ?: return fail("characteristic $notifyUuid absent")
        if (!gatt.setCharacteristicNotification(notify, true)) return fail("notifications refused")
        val descriptor = notify.getDescriptor(CLIENT_CONFIG)
        if (descriptor == null) {
            // No configuration descriptor: notifications come without one, or not at all.
            askMtu(gatt)
            return
        }
        val value = if (notify.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) {
            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        } else {
            BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
        }
        val started = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, value) == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            run {
                descriptor.value = value
                gatt.writeDescriptor(descriptor)
            }
        }
        if (!started) fail("notification descriptor not written")
    }

    private fun askMtu(gatt: BluetoothGatt) {
        if (!gatt.requestMtu(MTU)) markReady()
    }

    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            EventLog.note("vendor", "$address gatt: state $newState, status $status")
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                if (!gatt.discoverServices()) fail("discovery refused")
                return
            }
            if (newState == BluetoothProfile.STATE_DISCONNECTED || status != BluetoothGatt.GATT_SUCCESS) {
                val wasReady = opened && !closed
                fail("disconnected, status $status")
                if (wasReady) onClosed()
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return fail("discovery failed, status $status")
            enableNotifications(gatt)
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (descriptor.uuid != CLIENT_CONFIG) return
            if (status != BluetoothGatt.GATT_SUCCESS) return fail("notifications not switched on, status $status")
            askMtu(gatt)
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            EventLog.note("vendor", "$address gatt: mtu $mtu, status $status")
            markReady()
        }

        override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            written.offer(status)
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            if (characteristic.uuid == notifyUuid) onBytes(value)
        }

        // Before Android 13 only this form is called; from 13 the form above is.
        @Deprecated("Deprecated in Java")
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
            val value = characteristic.value ?: return
            if (characteristic.uuid == notifyUuid) onBytes(value.copyOf())
        }
    }

    companion object {
        /** Opens the service; throws when it cannot be reached in time. */
        suspend fun open(
            context: Context,
            device: BluetoothDevice,
            service: UUID,
            write: UUID,
            notify: UUID,
            onBytes: (ByteArray) -> Unit,
            onClosed: () -> Unit,
        ): GattPipe {
            val pipe = GattPipe(device.address, service, write, notify, onBytes, onClosed)
            val gatt = try {
                // Deprecated in Android 17 for a form only Android 17 has.
                @Suppress("DEPRECATION")
                device.connectGatt(context, false, pipe.callback, BluetoothDevice.TRANSPORT_LE)
            } catch (error: Throwable) {
                throw IOException("connectGatt: ${error.message}")
            } ?: throw IOException("connectGatt gave nothing")
            pipe.gatt = gatt
            try {
                withTimeout(OPEN_TIMEOUT_MS) { pipe.ready.await() }
            } catch (error: TimeoutCancellationException) {
                pipe.close()
                throw IOException("no answer over Bluetooth LE in ${OPEN_TIMEOUT_MS / 1000} s")
            } catch (error: Throwable) {
                pipe.close()
                throw error
            }
            return pipe
        }

        private const val MTU = 512
        private const val OPEN_TIMEOUT_MS = 20_000L
        private const val WRITE_TIMEOUT_MS = 2_000L
        private val CLIENT_CONFIG: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
