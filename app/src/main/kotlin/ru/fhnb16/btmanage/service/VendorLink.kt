package ru.fhnb16.btmanage.service

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.lsposed.hiddenapibypass.HiddenApiBypass
import ru.fhnb16.btmanage.data.Devices
import ru.fhnb16.btmanage.data.Diagnostics
import ru.fhnb16.btmanage.data.EventLog
import ru.fhnb16.btmanage.quietly
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * The link to headphones over their maker's own protocol: AirPods over Apple's accessory
 * protocol, Beats, Sony, Galaxy Buds, Nothing, Soundcore and whatever else the core knows.
 *
 * The core recognises the device, says which link to open (a serial channel, an L2CAP channel,
 * a GATT service of Bluetooth LE)
 * and what to send; it frames every message and reads every answer. This object only opens
 * the link and carries bytes both ways: what arrives goes to the core, what the core gives
 * back goes out, and once a second the core is asked whether anything is due (a message sent
 * again, a level asked for).
 *
 * Opening a serial channel needs only the connect permission the application already has.
 * AirPods' L2CAP channel needs a constructor of `BluetoothSocket` outside the public interface,
 * as in LibrePods; on most phones a fault in Android's Bluetooth stack keeps it from working,
 * fixed on Pixel phones with Android 16 QPR3 and on recent OnePlus, OPPO and realme phones.
 *
 * Written without a run on a device: no maker's headphones have been tried with it.
 */
object VendorLink {
    enum class State { CONNECTING, READY, FAILED }

    /** How the link to one device stands: the maker, and why it failed, in English. */
    data class Link(val state: State, val brand: String? = null, val reason: String? = null)

    private val links = MutableStateFlow<Map<String, Link>>(emptyMap())

    /** By device address. A device without an entry has not been tried, or has no protocol. */
    val state: StateFlow<Map<String, Link>> = links

    private class Open(val brand: String) {
        lateinit var pipe: VendorPipe
        val writing = Mutex()
        var ticker: Job? = null
        var sent = 0
        var received = 0
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val open = ConcurrentHashMap<String, Open>()
    private val failures = ConcurrentHashMap<String, Int>()
    private val triedAt = ConcurrentHashMap<String, Long>()

    /** Devices the core has no protocol for, so that they are not asked again each poll. */
    private val unknown = ConcurrentHashMap.newKeySet<String>()

    /**
     * Keeps the link open to a connected device whose maker's protocol the core knows, in the
     * background: levels and settings then arrive on their own. A failed attempt is repeated
     * a few times, at long intervals, and then not until the device connects anew.
     */
    fun keep(context: Context, address: String) {
        if (address in unknown || open.containsKey(address) || links.value[address]?.state == State.CONNECTING) return
        val failed = failures[address] ?: 0
        val since = System.currentTimeMillis() - (triedAt[address] ?: 0L)
        if (failed >= MAX_QUIET_TRIES || (failed > 0 && since < RETRY_MS)) return
        val app = context.applicationContext
        set(address, Link(State.CONNECTING))
        scope.launch { connect(app, address) }
    }

    /** The device went away: the link went with it, and the next connection starts afresh. */
    fun forget(address: String) {
        close(address)
        failures.remove(address)
        unknown.remove(address)
        links.value = links.value - address
    }

    private var reconsideredAt = 0L

    /**
     * A broadcast may have taught the core a protocol for a device it knew none for (QCY's
     * earbuds are known by their broadcast, not their name): ask again, at most twice a minute.
     */
    fun reconsider() {
        val now = System.currentTimeMillis()
        if (now - reconsideredAt < RECONSIDER_MS || unknown.isEmpty()) return
        reconsideredAt = now
        unknown.clear()
    }

    /** Whether the link to a device is open. */
    fun isOpen(address: String): Boolean = open.containsKey(address)

    /**
     * Changes a setting of the device: the core gives the bytes. Null when they went out, else
     * why not. The user asked for this, so a link that failed before is tried again at once.
     */
    suspend fun set(context: Context, address: String, key: String, value: Int): String? {
        ensure(context, address)?.let { return it }
        val packets = Devices.vendorSet(address, key, value)
        if (packets.isEmpty()) return "the device does not take this value"
        return write(address, packets)
    }

    /** Sends bytes as they are, for the developer console. Null when they went out, else why not. */
    suspend fun sendRaw(context: Context, address: String, packet: ByteArray): String? {
        ensure(context, address)?.let { return it }
        return write(address, listOf(packet))
    }

    private suspend fun ensure(context: Context, address: String): String? {
        if (open.containsKey(address)) return null
        failures.remove(address)
        unknown.remove(address)
        set(address, Link(State.CONNECTING))
        return connect(context.applicationContext, address)
    }

    /** Opens the link the core names and starts the conversation. Null on success, else why not. */
    @SuppressLint("MissingPermission")
    private suspend fun connect(context: Context, address: String): String? = withContext(Dispatchers.IO) {
        triedAt[address] = System.currentTimeMillis()
        val opening = Devices.vendorOpen(address)
        if (opening == null) {
            unknown.add(address)
            links.value = links.value - address
            return@withContext "no protocol known for this device"
        }
        val json = runCatching { JSONObject(opening) }.getOrNull()
        val brand = json?.optString("brand").orEmpty()
        val transport = json?.optJSONObject("transport")
        val first = json?.optJSONArray("send")?.let { array -> List(array.length()) { bytes(array.getString(it)) } }.orEmpty()
        set(address, Link(State.CONNECTING, brand))
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        val failure = when {
            adapter == null -> "no Bluetooth adapter"
            transport == null -> "the core named no link"
            else -> try {
                val device = adapter.getRemoteDevice(address)
                val link = Open(brand)
                if (transport.optString("kind") == "gatt") {
                    // QCY's earbuds take settings on an LE address of their own, from their broadcast.
                    val target = transport.optString("address").takeIf { it.isNotEmpty() }
                        ?.let { adapter.getRemoteDevice(it) } ?: device
                    link.pipe = GattPipe.open(
                        context,
                        target,
                        UUID.fromString(transport.getString("service")),
                        UUID.fromString(transport.getString("write")),
                        UUID.fromString(transport.getString("notify")),
                        onBytes = { bytes -> received(address, link, bytes) },
                        onClosed = { ended(address, link) },
                    )
                    open[address] = link
                } else {
                    val socket = socket(adapter, device, transport)
                    link.pipe = SocketPipe(socket)
                    open[address] = link
                    read(address, link, socket)
                }
                write(address, first)?.let { throw IOException(it) }
                link.ticker = scope.launch { tick(address, link) }
                null
            } catch (error: Throwable) {
                describe(error)
            }
        }
        EventLog.note("vendor", "$address $brand ${transport?.optString("kind")} open: ${failure ?: "ok"}")
        if (failure == null) {
            failures.remove(address)
            set(address, Link(State.READY, brand))
        } else {
            close(address)
            failures[address] = (failures[address] ?: 0) + 1
            set(address, Link(State.FAILED, brand, failure))
        }
        noteDiagnostics()
        failure
    }

    /** Connects the socket of the link the core named; throws when it cannot. */
    @SuppressLint("MissingPermission")
    private suspend fun socket(adapter: BluetoothAdapter, device: BluetoothDevice, transport: JSONObject): BluetoothSocket {
        val uuid = UUID.fromString(transport.getString("uuid"))
        return when (transport.getString("kind")) {
            "l2cap" -> connected(l2cap(adapter, device, transport.getInt("psm"), uuid))
            "rfcomm" -> {
                val secure = transport.optBoolean("secure", false)
                try {
                    connected(
                        if (secure) device.createRfcommSocketToServiceRecord(uuid) else device.createInsecureRfcommSocketToServiceRecord(uuid),
                    )
                } catch (error: IOException) {
                    // The service record was not found: the channel the maker's application
                    // opens directly, through a call outside the public interface.
                    if (!transport.has("channel")) throw error
                    val channel = transport.getInt("channel")
                    EventLog.note("vendor", "${device.address} service record failed (${describe(error)}), channel $channel")
                    val name = if (secure) "createRfcommSocket" else "createInsecureRfcommSocket"
                    val direct = BluetoothDevice::class.java.getMethod(name, Int::class.javaPrimitiveType).invoke(device, channel) as BluetoothSocket
                    connected(direct)
                }
            }
            else -> throw IOException("links of kind ${transport.getString("kind")} are not built yet")
        }
    }

    /** Connects a socket; one that does not connect is closed after a while, which ends the wait. */
    @SuppressLint("MissingPermission")
    private suspend fun connected(socket: BluetoothSocket): BluetoothSocket {
        val watchdog = scope.launch {
            delay(CONNECT_TIMEOUT_MS)
            quietly { socket.close() }
        }
        try {
            socket.connect()
        } catch (error: Throwable) {
            quietly { socket.close() }
            throw error
        } finally {
            watchdog.cancel()
        }
        return socket
    }

    /**
     * Makes a socket for an L2CAP channel of Bluetooth Classic, not yet connected. The
     * constructor has changed between versions of Android; each known form is tried in turn,
     * newest first, as LibrePods does.
     */
    private fun l2cap(adapter: BluetoothAdapter, device: BluetoothDevice, psm: Int, uuid: UUID): BluetoothSocket {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                HiddenApiBypass.addHiddenApiExemptions("Landroid/bluetooth/BluetoothSocket;", "Landroid/bluetooth/BluetoothDevice;")
            } catch (_: Throwable) {
            }
        }
        val parcel = ParcelUuid(uuid)
        val forms = listOf(
            arrayOf<Any>(adapter, device, TYPE_L2CAP, true, true, psm, parcel),
            arrayOf<Any>(device, TYPE_L2CAP, true, true, psm, parcel),
            arrayOf<Any>(device, TYPE_L2CAP, 1, true, true, psm, parcel),
            arrayOf<Any>(TYPE_L2CAP, 1, true, true, device, psm, parcel),
            arrayOf<Any>(TYPE_L2CAP, true, true, device, psm, parcel),
        )
        var last: Throwable? = null
        for (arguments in forms) {
            try {
                val types = arguments.map { it.javaClass.kotlin.javaPrimitiveType ?: it.javaClass }.toTypedArray()
                val constructor = BluetoothSocket::class.java.getDeclaredConstructor(*types)
                constructor.isAccessible = true
                return constructor.newInstance(*arguments) as BluetoothSocket
            } catch (error: Throwable) {
                last = error
            }
        }
        throw last ?: IllegalStateException("no constructor fits")
    }

    /** Hands everything that arrives on a socket to the core until the socket closes. */
    private fun read(address: String, link: Open, socket: BluetoothSocket) {
        Thread {
            val buffer = ByteArray(BUFFER)
            try {
                val input = socket.inputStream
                while (true) {
                    val length = input.read(buffer)
                    if (length < 0) break
                    if (length == 0) continue
                    received(address, link, buffer.copyOf(length))
                }
            } catch (_: IOException) {
            }
            ended(address, link)
        }.apply {
            isDaemon = true
            name = "vendor-$address"
            start()
        }
    }

    /** Bytes from the device: to the core, and what it answers back out. */
    private fun received(address: String, link: Open, bytes: ByteArray) {
        link.received++
        if (link.brand == "apple") {
            Diagnostics.aapPackets = link.received
            Diagnostics.notePacket(bytes)
        }
        EventLog.note("vendor", "$address <- ${EventLog.hex(bytes)}")
        val answer = Devices.vendorReceive(address, bytes)
        if (answer.isNotEmpty()) scope.launch { write(address, answer) }
    }

    /** The device closed the link. */
    private fun ended(address: String, link: Open) {
        if (open.remove(address, link)) {
            link.ticker?.cancel()
            link.pipe.close()
            Devices.vendorClose(address)
            links.value = links.value - address
            EventLog.note("vendor", "$address closed")
            noteDiagnostics()
        }
    }

    private suspend fun tick(address: String, link: Open) {
        while (scope.isActive && open[address] === link) {
            delay(TICK_MS)
            val due = Devices.vendorTick(address)
            if (due.isNotEmpty()) write(address, due)
        }
    }

    /** Writes packets in order, a little apart, one caller at a time. Null when they went out. */
    private suspend fun write(address: String, packets: List<ByteArray>): String? {
        if (packets.isEmpty()) return null
        val link = open[address] ?: return links.value[address]?.reason ?: "not connected"
        return withContext(Dispatchers.IO) {
            link.writing.withLock {
                try {
                    packets.forEachIndexed { index, packet ->
                        if (index > 0) delay(PACKET_GAP_MS)
                        link.pipe.send(packet)
                        link.sent++
                        EventLog.note("vendor", "$address -> ${EventLog.hex(packet)}")
                    }
                    null
                } catch (error: IOException) {
                    close(address)
                    "write failed: ${error.message}"
                }
            }
        }
    }

    private fun close(address: String) {
        val link = open.remove(address) ?: return
        link.ticker?.cancel()
        link.pipe.close()
        Devices.vendorClose(address)
        noteDiagnostics()
    }

    private fun set(address: String, link: Link) {
        links.value = links.value + (address to link)
    }

    private fun noteDiagnostics() {
        val lines = links.value.map { (address, link) ->
            val counts = open[address]?.let { ", ${it.sent} sent, ${it.received} received" }.orEmpty()
            "…${address.takeLast(5)} ${link.brand ?: "?"}: ${link.state.name.lowercase()}${link.reason?.let { " ($it)" }.orEmpty()}$counts"
        }
        Diagnostics.vendorLinks = lines.joinToString("; ").ifEmpty { "none" }
        links.value.entries.firstOrNull { it.value.brand == "apple" }?.let { (address, link) ->
            Diagnostics.aap = when (link.state) {
                State.READY -> "open to …${address.takeLast(5)}"
                State.FAILED -> "failed: ${link.reason}"
                State.CONNECTING -> "opening"
            }
        }
    }

    private fun describe(error: Throwable): String {
        val cause = (error as? java.lang.reflect.InvocationTargetException)?.targetException ?: error
        val message = cause.message
        return if (message.isNullOrEmpty()) cause.javaClass.simpleName else "${cause.javaClass.simpleName}: $message"
    }

    private fun bytes(hex: String): ByteArray = ByteArray(hex.length / 2) { index ->
        hex.substring(index * 2, index * 2 + 2).toInt(16).toByte()
    }

    private const val TYPE_L2CAP = 3
    private const val CONNECT_TIMEOUT_MS = 15_000L
    private const val PACKET_GAP_MS = 150L
    private const val TICK_MS = 1_000L
    private const val RETRY_MS = 10 * 60 * 1000L
    private const val MAX_QUIET_TRIES = 3
    private const val RECONSIDER_MS = 30 * 1000L
    private const val BUFFER = 4096
}
