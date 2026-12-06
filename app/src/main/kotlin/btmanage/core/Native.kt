package btmanage.core

/**
 * JNI bridge to the Rust core (libbtmanage_ffi.so). The package and the names here are part
 * of the contract with `crates/btmanage-ffi/src/android.rs` in btManage-core: renaming
 * either side breaks the link.
 *
 * Handles travel as `Long`; every time is Unix time in milliseconds. Functions that take in
 * new information return the device list as JSON when what the user sees has changed, and
 * null otherwise.
 */
object Native {
    /** False when the application was packaged without the core library. */
    val available: Boolean = try {
        System.loadLibrary("btmanage_ffi")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    external fun version(): String

    external fun hubNew(): Long

    external fun hubFree(handle: Long)

    /** [kind] 0: manufacturer data, [id] is the company. 1: 16-bit service data, [id] is the UUID. */
    external fun hubAdvertisement(
        handle: Long,
        address: Long,
        rssi: Int,
        kind: Int,
        id: Int,
        data: ByteArray,
        nowMs: Long,
    ): String?

    /** [devicesJson] is an array of the core's `SystemDevice`. */
    external fun hubSetSystemDevices(handle: Long, devicesJson: String, nowMs: Long): String?

    /** [source] 2: GATT, 3: HID, 4: game controller interface. */
    external fun hubBattery(
        handle: Long,
        deviceId: String,
        source: Int,
        percent: Int,
        charging: Boolean,
        nowMs: Long,
    ): String?

    /**
     * One battery of a device. [role] 0: left earbud, 1: right, 2: case, 3: the single
     * battery. [source] 1: Android's own record, otherwise as in [hubBattery].
     */
    external fun hubCell(
        handle: Long,
        deviceId: String,
        role: Int,
        source: Int,
        percent: Int,
        charging: Boolean,
        nowMs: Long,
    ): String?

    /** A packet AirPods sent over their accessory protocol. */
    external fun hubAap(handle: Long, deviceId: String, packet: ByteArray, nowMs: Long): String?

    /**
     * A packet to send to AirPods, in hexadecimal. [kind] 0: the handshake, 1: the features,
     * 2: the request for notifications, 3: the noise mode [value] (1 off, 2 noise
     * cancellation, 3 transparency, 4 adaptive), 4: conversation awareness, on when [value]
     * is 1.
     */
    external fun aapPacket(kind: Int, value: Int): String?

    // The makers' own protocols: the core recognises the device, frames every message and
    // reads every answer; the application only opens the link and carries bytes.

    /**
     * Starts a session with the maker's protocol of a paired device: `{"brand", "transport",
     * "send"}`, where `transport` is `{"kind": "rfcomm", "uuid", "channel"?, "secure"}`,
     * `{"kind": "l2cap", "psm", "uuid"}` or `{"kind": "gatt", "service", "write", "notify"}`
     * and `send` the packets for the open link, in hexadecimal. Null when no protocol fits.
     */
    external fun hubVendorOpen(handle: Long, deviceId: String, nowMs: Long): String?

    /** Bytes from the link, in any pieces: `{"send": [hex…], "snapshot": {…} or null}`. */
    external fun hubVendorReceive(handle: Long, deviceId: String, data: ByteArray, nowMs: Long): String?

    /** Called about once a second while the link is open: a JSON array of packets, in hexadecimal. */
    external fun hubVendorTick(handle: Long, deviceId: String, nowMs: Long): String?

    /** Changes a setting: `{"send": [hex…], "snapshot": {…} or null}`. A switch is 1 on, 0 off. */
    external fun hubVendorSet(handle: Long, deviceId: String, key: String, value: Int, nowMs: Long): String?

    /** The link closed; the list when it changed. */
    external fun hubVendorClose(handle: Long, deviceId: String, nowMs: Long): String?

    // Sharing with other btManage applications on the local network.

    /** Zero when it could not start. [platform] is "android". */
    external fun shareStart(id: String, name: String, platform: String, inbox: String, discovery: Boolean): Long

    external fun shareFree(handle: Long)

    external fun sharePort(handle: Long): Int

    external fun shareSetReceiving(handle: Long, on: Boolean)

    /** JSON array of `{"id", "name", "platform", "address"}`. */
    external fun sharePeers(handle: Long): String?

    /** JSON array of the events since the last call. */
    external fun shareEvents(handle: Long): String?

    /** [to] is "ip:port"; the outcome comes as an event. */
    external fun shareSendText(handle: Long, to: String, text: String): Boolean

    external fun shareSendFile(handle: Long, to: String, path: String): Boolean

    /** The code another device types in to pair with this one, six digits. */
    external fun shareCode(handle: Long): String?

    /** JSON array of the identifiers of the paired devices, to keep. */
    external fun shareTrusted(handle: Long): String?

    /** Restores a paired device kept from an earlier run. */
    external fun shareTrust(handle: Long, id: String)

    external fun shareForget(handle: Long, id: String)

    /** Asks the device at [to] to pair, with the code its user reads out. */
    external fun sharePair(handle: Long, to: String, code: String): Boolean

    external fun hubSnapshot(handle: Long, nowMs: Long): String?

    external fun hubHistory(handle: Long, deviceId: String, sinceMs: Long): String?

    external fun hubForget(handle: Long, deviceId: String)

    external fun hubExport(handle: Long): String?

    external fun hubImport(handle: Long, state: String): Boolean

    /** Describes the GitHub release in [releaseJson] if it is newer than [current]. */
    external fun updateCheck(current: String, releaseJson: String, assetHint: String): String?

    // The single-model tracker the first version of this application used. Kept because the
    // core still exports it.
    external fun trackerNew(): Long

    external fun trackerFree(handle: Long)

    external fun trackerIngest(
        handle: Long,
        address: Long,
        rssi: Int,
        companyId: Int,
        data: ByteArray,
        nowMs: Long,
    ): String?

    external fun trackerSnapshot(handle: Long, nowMs: Long): String?
}
