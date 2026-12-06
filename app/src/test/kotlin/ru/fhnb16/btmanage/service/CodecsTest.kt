package ru.fhnb16.btmanage.service

import kotlin.test.Test
import kotlin.test.assertEquals

class CodecsTest {
    @Test
    fun writesTheRate() {
        assertEquals("AAC, 44.1 kHz", codecText("AAC", 44100))
        assertEquals("LDAC, 96 kHz", codecText("LDAC", 96000))
        assertEquals("SBC", codecText("SBC", null))
        assertEquals("SBC", codecText("SBC", 0))
    }

    @Test
    fun readsEachLinkOfTheDump() {
        val dump = """
            A2DP State:
              StateMachine for XX:XX:XX:XX:B4:77 state Connected
                mCodecConfig: {codecName:AAC, mCodecType:1, mSampleRate:0x1(44100), mBitsPerSample:0x2(16)}
                mCodecConfig: {codecName:SBC, mSampleRate:0x2(48000)}
              StateMachine for 11:22:33:44:a1:b2 state Connected
                mCodecConfig: codecName:LDAC, mSampleRate:0x8(96000)
              StateMachine for 11:22:33:44:55:66 state Disconnected
                mCodecConfig: {codecName:null}
        """.trimIndent()
        assertEquals(
            mapOf("B4:77" to "AAC, 44.1 kHz", "A1:B2" to "LDAC, 96 kHz"),
            parseCodecs(dump),
        )
    }

    @Test
    fun leavesOutWhatItDoesNotUnderstand() {
        assertEquals(emptyMap(), parseCodecs("mCodecConfig: {codecName:AAC}"))
        assertEquals(emptyMap(), parseCodecs(""))
    }
}
