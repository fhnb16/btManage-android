package ru.fhnb16.btmanage.service

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppleProximityTest {
    /** A proximity pairing message of AirPods Pro 2: type 07, length 19, 25 bytes after it. */
    private val proximity = byteArrayOf(0x07, 0x19, 0x01, 0x14, 0x20, 0x2B, 0x99.toByte(), 0x8F.toByte()) +
        ByteArray(19) { 0x11 }

    private fun block(type: Int, vararg data: Byte) = byteArrayOf((data.size + 1).toByte(), type.toByte()) + data

    private fun apple(vararg messages: ByteArray) =
        block(0xFF, 0x4C, 0x00, *messages.fold(ByteArray(0)) { all, message -> all + message })

    @Test
    fun findsTheMessageAfterTheFlags() {
        val packet = block(0x01, 0x06) + apple(proximity)
        assertContentEquals(proximity, appleProximity(packet))
    }

    @Test
    fun findsTheMessageBehindAnotherAppleMessage() {
        val nearby = byteArrayOf(0x10, 0x02, 0x0B, 0x1C)
        val seen = mutableListOf<Int>()
        val found = appleProximity(apple(nearby, proximity)) { seen += it }
        assertContentEquals(proximity, found)
        assertEquals(listOf(0x10, 0x07), seen)
    }

    @Test
    fun reportsOtherAppleTypesAndFindsNothing() {
        val seen = mutableListOf<Int>()
        assertNull(appleProximity(apple(byteArrayOf(0x10, 0x02, 0x0B, 0x1C))) { seen += it })
        assertEquals(listOf(0x10), seen)
    }

    @Test
    fun ignoresOtherCompanies() {
        val microsoft = block(0xFF, 0x06, 0x00, *proximity)
        assertNull(appleProximity(microsoft))
    }

    @Test
    fun handsOnAShortenedMessageAsItIs() {
        val cut = proximity.copyOf(10)
        assertContentEquals(cut, appleProximity(apple(cut)))
    }

    @Test
    fun survivesBrokenLengths() {
        // A block that claims more bytes than the packet has, and an empty packet.
        assertNull(appleProximity(byteArrayOf(0x30, 0xFF.toByte(), 0x4C, 0x00, 0x07)))
        assertNull(appleProximity(ByteArray(0)))
        assertNull(appleProximity(ByteArray(31)))
    }
}
