package ru.fhnb16.btmanage.data

import android.content.Context
import btmanage.core.Native
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import ru.fhnb16.btmanage.quietly

enum class Role { LEFT, RIGHT, CASE, MAIN }

/** How headphones treat the sound around the wearer. [code] is the number the core takes. */
enum class NoiseMode(val wire: String, val code: Int) {
    OFF("off", 1),
    NOISE_CANCELLATION("noise_cancellation", 2),
    TRANSPARENCY("transparency", 3),
    ADAPTIVE("adaptive", 4),
    ;

    companion object {
        fun of(wire: String): NoiseMode? = entries.firstOrNull { it.wire == wire }
    }
}

/** One battery: an earbud, a case, or the single battery of a device. */
data class Cell(
    val role: Role,
    val percent: Int,
    val charging: Boolean,
    val inEar: Boolean?,
    val ageMs: Long,
    val source: String,
) {
    /** A level older than two minutes is remembered rather than current. */
    val isFresh: Boolean get() = ageMs < 2 * 60_000

    fun isLow(threshold: Int): Boolean = percent <= threshold && !charging
}

/**
 * A setting of a device over its maker's protocol, described the same way for every maker.
 * [key] and the labels of [options] are words of the core's vocabulary (`noise_mode`,
 * `ear_detection`; `off`, `transparency`), or names the device gave, shown as they are.
 */
data class DeviceSetting(
    val key: String,
    /** "switch", "choice" or "level". */
    val type: String,
    val options: List<Pair<Int, String>> = emptyList(),
    val min: Int = 0,
    val max: Int = 0,
    val step: Int = 1,
    /** What the device reported, or what was last written to it. */
    val value: Int?,
)

data class Device(
    val id: String,
    /** "system", "apple" or "fast_pair". */
    val origin: String,
    val name: String,
    val model: String?,
    /** The core's kind in lower case: "earbuds", "mouse" and so on. */
    val kind: String,
    val address: String?,
    val transport: String?,
    val paired: Boolean,
    val connected: Boolean,
    val nearby: Boolean,
    val cells: List<Cell>,
    val rssi: Int?,
    val estimateMin: Int?,
    val profiles: List<String>,
    /** The noise modes the device offers while connected; empty for most devices. */
    val noiseModes: List<NoiseMode> = emptyList(),
    /** The mode in effect, once the device has said. */
    val noiseMode: NoiseMode? = null,
    /** Whether conversation awareness is on, once the device has said. */
    val awareness: Boolean? = null,
    /** The model number AirPods gave over their accessory protocol, such as A3048. */
    val modelNumber: String? = null,
    /** The firmware AirPods gave over their accessory protocol, such as 7A305. */
    val firmware: String? = null,
    /** The maker whose protocol the device speaks, while its link is open: "sony", "apple". */
    val brand: String? = null,
    /** The settings the device has over that protocol. */
    val settings: List<DeviceSetting> = emptyList(),
) {
    val isActive: Boolean get() = connected || nearby
    val hasEarbudCells: Boolean get() = cells.any { it.role == Role.LEFT || it.role == Role.RIGHT }

    /** The level that runs out first, the case aside. */
    val lowestCell: Cell? get() = cells.filter { it.role != Role.CASE }.minByOrNull { it.percent }

    fun cell(role: Role): Cell? = cells.firstOrNull { it.role == role }
}

data class HistoryPoint(val t: Long, val percent: Int, val charging: Boolean)

data class RoleHistory(val role: Role, val points: List<HistoryPoint>)

/**
 * The device list of the application, kept by the Rust core. The scanning service feeds it;
 * the screens and the widgets read [list]. What the core remembers (levels and their
 * history) is stored in a file between runs, and the last list is cached so that a widget
 * has something to show before the service is up.
 */
object Devices {
    const val ADV_MANUFACTURER = 0
    const val ADV_SERVICE_DATA = 1
    const val SOURCE_SYSTEM = 1
    const val SOURCE_GATT = 2

    private const val STATE_FILE = "state.json"
    private const val SNAPSHOT_FILE = "snapshot.json"

    private val devices = MutableStateFlow<List<Device>>(emptyList())
    val list: StateFlow<List<Device>> = devices

    private var hub = 0L
    private var filesDir: File? = null

    /** Whether the core library is present; without it there is nothing to show. */
    val available: Boolean get() = Native.available

    @Synchronized
    fun open(context: Context) {
        val dir = context.applicationContext.filesDir
        filesDir = dir
        if (devices.value.isEmpty()) {
            // The list as it was when the application last ran, until fresh data arrives.
            runCatching { File(dir, SNAPSHOT_FILE).readText() }.getOrNull()?.let { cached ->
                quietly { devices.value = parse(cached).map { it.copy(connected = false, nearby = false) } }
            }
        }
        if (hub == 0L && Native.available) {
            hub = Native.hubNew()
            runCatching { File(dir, STATE_FILE).readText() }.getOrNull()?.let { Native.hubImport(hub, it) }
        }
    }

    fun advertisement(address: Long, rssi: Int, kind: Int, id: Int, data: ByteArray) =
        update { Native.hubAdvertisement(it, address, rssi, kind, id, data, now()) }

    fun setSystemDevices(devicesJson: String) =
        update { Native.hubSetSystemDevices(it, devicesJson, now()) }

    /** A level read from the device itself; [source] is one of the core's, such as [SOURCE_GATT]. */
    fun battery(deviceId: String, source: Int, percent: Int, charging: Boolean) =
        update { Native.hubBattery(it, deviceId, source, percent, charging, now()) }

    /**
     * The level of one battery of a device, learned from somewhere other than an
     * advertisement. The order of [Role] is the numbering the core uses.
     */
    fun cell(deviceId: String, role: Role, source: Int, percent: Int, charging: Boolean) =
        update {
            try {
                Native.hubCell(it, deviceId, role.ordinal, source, percent, charging, now())
            } catch (_: UnsatisfiedLinkError) {
                // A core library older than this call.
                null
            }
        }

    /** A packet AirPods sent over their accessory protocol: levels, noise mode, conversation awareness. */
    fun aap(deviceId: String, packet: ByteArray) =
        update {
            try {
                Native.hubAap(it, deviceId, packet, now())
            } catch (_: UnsatisfiedLinkError) {
                null
            }
        }

    /** Starts a session with the maker's protocol of a paired device; null when none fits. */
    fun vendorOpen(deviceId: String): String? = native { Native.hubVendorOpen(it, deviceId, now()) }

    /** Bytes from a device's link; gives what to send back. */
    fun vendorReceive(deviceId: String, data: ByteArray): List<ByteArray> =
        exchange { Native.hubVendorReceive(it, deviceId, data, now()) }

    /** Gives what is due on a device's link now. */
    fun vendorTick(deviceId: String): List<ByteArray> =
        packets(native { Native.hubVendorTick(it, deviceId, now()) })

    /** Changes a setting; gives what to send. */
    fun vendorSet(deviceId: String, key: String, value: Int): List<ByteArray> =
        exchange { Native.hubVendorSet(it, deviceId, key, value, now()) }

    /** The link to a device closed. */
    fun vendorClose(deviceId: String) {
        update {
            try {
                Native.hubVendorClose(it, deviceId, now())
            } catch (_: UnsatisfiedLinkError) {
                null
            }
        }
    }

    /** Calls the core, as long as it is there and new enough to have the call. */
    @Synchronized
    private fun native(block: (Long) -> String?): String? {
        val handle = hub
        if (handle == 0L) return null
        return try {
            block(handle)
        } catch (_: UnsatisfiedLinkError) {
            null
        }
    }

    /** A call that gives `{"send": [hex…], "snapshot": {…} or null}`: publishes the list, gives the packets. */
    private fun exchange(block: (Long) -> String?): List<ByteArray> {
        var send: List<ByteArray> = emptyList()
        update { handle ->
            val json = try {
                block(handle)
            } catch (_: UnsatisfiedLinkError) {
                null
            } ?: return@update null
            val answer = runCatching { JSONObject(json) }.getOrNull() ?: return@update null
            send = packets(answer.optJSONArray("send")?.toString())
            if (answer.isNull("snapshot")) null else answer.getJSONObject("snapshot").toString()
        }
        return send
    }

    private fun packets(json: String?): List<ByteArray> {
        val array = json?.let { runCatching { JSONArray(it) }.getOrNull() } ?: return emptyList()
        return List(array.length()) { index ->
            val hex = array.getString(index)
            ByteArray(hex.length / 2) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
        }
    }

    /** Re-reads the list, so ages move on and devices that left drop out. */
    fun refresh() = update { Native.hubSnapshot(it, now()) }

    fun history(deviceId: String, windowMs: Long): List<RoleHistory> {
        val json = call { Native.hubHistory(it, deviceId, now() - windowMs) } ?: return emptyList()
        return runCatching {
            val series = JSONArray(json)
            List(series.length()) { index ->
                val entry = series.getJSONObject(index)
                val points = entry.getJSONArray("points")
                RoleHistory(
                    role = role(entry.getString("role")),
                    points = List(points.length()) { i ->
                        val point = points.getJSONObject(i)
                        HistoryPoint(point.getLong("t"), point.getInt("percent"), point.getBoolean("charging"))
                    },
                )
            }
        }.getOrDefault(emptyList())
    }

    fun forget(deviceId: String) {
        call { Native.hubForget(it, deviceId); null }
        refresh()
    }

    /** Writes what the core remembers and the current list to disk. */
    fun save() {
        val dir = filesDir ?: return
        call { Native.hubExport(it) }?.let { state -> quietly { File(dir, STATE_FILE).writeText(state) } }
        quietly { File(dir, SNAPSHOT_FILE).writeText(lastJson ?: return) }
    }

    @Volatile
    private var lastJson: String? = null

    private fun now() = System.currentTimeMillis()

    private inline fun call(block: (Long) -> String?): String? {
        val handle = hub
        return if (handle == 0L) null else block(handle)
    }

    // BLE callbacks and the service poll run on different threads. Publish each snapshot
    // before another caller can read a newer one from the hub.
    @Synchronized
    private fun update(block: (Long) -> String?): String {
        if (hub == 0L) return "core unavailable"
        val json = block(hub) ?: return "no list change"
        val list = try {
            parse(json)
        } catch (error: org.json.JSONException) {
            val reason = error.message.orEmpty().take(160)
            if (Diagnostics.lastSnapshotError != reason) EventLog.note("devices", "list decoding failed: $reason")
            Diagnostics.lastSnapshotError = reason
            return "list decoding failed"
        }
        lastJson = json
        devices.value = list
        list.filter { it.modelNumber != null || it.firmware != null }
            .joinToString("; ") { "…${it.address?.takeLast(5).orEmpty()} model ${it.modelNumber ?: "?"}, firmware ${it.firmware ?: "?"}" }
            .takeIf { it.isNotEmpty() }
            ?.let { Diagnostics.aapInfo = it }
        return "list published"
    }

    private fun parse(json: String): List<Device> {
        val array = JSONObject(json).getJSONArray("devices")
        return List(array.length()) { index ->
            val device = array.getJSONObject(index)
            val cells = device.getJSONArray("cells")
            val profiles = device.getJSONArray("profiles")
            Device(
                id = device.getString("id"),
                origin = device.getString("origin"),
                name = device.getString("name"),
                model = device.stringOrNull("model"),
                kind = device.getString("kind"),
                address = device.stringOrNull("address"),
                transport = device.stringOrNull("transport"),
                paired = device.getBoolean("paired"),
                connected = device.getBoolean("connected"),
                nearby = device.getBoolean("nearby"),
                cells = List(cells.length()) { i ->
                    val cell = cells.getJSONObject(i)
                    Cell(
                        role = role(cell.getString("role")),
                        percent = cell.getInt("percent"),
                        charging = cell.getBoolean("charging"),
                        inEar = if (cell.has("in_ear")) cell.getBoolean("in_ear") else null,
                        ageMs = cell.getLong("age_ms"),
                        source = cell.getString("source"),
                    )
                },
                rssi = if (device.isNull("rssi")) null else device.getInt("rssi"),
                estimateMin = if (device.isNull("estimate_min")) null else device.getInt("estimate_min"),
                profiles = List(profiles.length()) { i -> profiles.getString(i) },
                noiseModes = device.optJSONArray("noise_modes")?.let { modes ->
                    List(modes.length()) { i -> NoiseMode.of(modes.getString(i)) }.filterNotNull()
                }.orEmpty(),
                noiseMode = device.optString("noise_mode").let(NoiseMode::of),
                awareness = if (device.has("awareness")) device.getBoolean("awareness") else null,
                modelNumber = device.stringOrNull("model_number"),
                firmware = device.stringOrNull("firmware"),
                brand = if (device.has("brand")) device.stringOrNull("brand") else null,
                settings = device.optJSONArray("settings")?.let(::settings).orEmpty(),
            )
        }
    }

    private fun settings(array: JSONArray): List<DeviceSetting> = List(array.length()) { index ->
        val setting = array.getJSONObject(index)
        val options = setting.optJSONArray("options")
        DeviceSetting(
            key = setting.getString("key"),
            type = setting.getString("type"),
            options = options?.let { List(it.length()) { i -> it.getJSONObject(i).let { o -> o.getInt("value") to o.getString("label") } } }.orEmpty(),
            min = setting.optInt("min"),
            max = setting.optInt("max"),
            step = setting.optInt("step", 1).coerceAtLeast(1),
            value = if (setting.has("value") && !setting.isNull("value")) setting.getInt("value") else null,
        )
    }

    private fun JSONObject.stringOrNull(name: String): String? = if (isNull(name)) null else getString(name)

    private fun role(name: String): Role = when (name) {
        "left" -> Role.LEFT
        "right" -> Role.RIGHT
        "case" -> Role.CASE
        else -> Role.MAIN
    }
}
