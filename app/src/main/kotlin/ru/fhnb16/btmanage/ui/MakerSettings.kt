package ru.fhnb16.btmanage.ui

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import ru.fhnb16.btmanage.R
import ru.fhnb16.btmanage.data.Device
import ru.fhnb16.btmanage.data.DeviceSetting
import ru.fhnb16.btmanage.service.VendorLink

/**
 * The settings a device has over its maker's protocol, whatever the maker: one switch, choice
 * or level per setting, in the order the core gives them. A change is sent at once; the mark
 * moves when the device confirms it or the core takes the value as written.
 */
@Composable
fun MakerSettings(device: Device, address: String) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val links by VendorLink.state.collectAsState()
    var failure by remember(device.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(device.settings) { failure = null }

    fun change(key: String, value: Int) {
        failure = null
        scope.launch {
            VendorLink.set(context, address, key, value)?.let { failure = resources.getString(R.string.maker_failed, it) }
        }
    }

    Section(stringResource(R.string.section_maker_settings)) {
        for (setting in device.settings) {
            val label = keyText(resources, setting.key)
            when (setting.type) {
                "switch" -> SettingToggle(label, setting.value == 1) { on -> change(setting.key, if (on) 1 else 0) }
                "choice" -> if (setting.options.isNotEmpty()) {
                    val options = setting.options.map { (value, word) -> value to optionText(resources, word) }
                    if (setting.value == null || options.none { it.first == setting.value }) {
                        // The device has not said, or said something not offered: rows, none marked.
                        Note(label, Modifier.entry())
                        for ((value, text) in options) {
                            OptionRow(text, null, selected = false, radio = true) { change(setting.key, value) }
                        }
                    } else {
                        SettingChoice(label, options, setting.value) { value ->
                            if (value != setting.value) change(setting.key, value)
                        }
                    }
                }
                "level" -> SettingLevel(label, setting.value, setting.min, setting.max, setting.step) { value ->
                    change(setting.key, value)
                }
            }
        }
        val link = links[address]
        val note = when {
            failure != null -> failure
            link?.state == VendorLink.State.CONNECTING -> stringResource(R.string.maker_connecting)
            else -> null
        }
        if (note != null) Note(note, Modifier.entry())
        Note(stringResource(R.string.maker_untested, brandName(device.brand)), Modifier.entry())
    }
}

/**
 * An option as shown. The core's words carry their number where there is one: `minutes_30`,
 * `db_80`, `percent_50`, `user_2`, or a preset's second variant such as `rock_2`.
 */
private fun optionText(resources: Resources, word: String): String {
    optionLabel(word)?.let { return resources.getString(it) }
    settingLabel(word)?.let { return resources.getString(it) }
    if (word.all { it.isDigit() }) return word
    val split = word.lastIndexOf('_')
    val number = if (split > 0) word.substring(split + 1).toIntOrNull() else null
    if (number != null) {
        when (val stem = word.substring(0, split)) {
            "minutes" -> return resources.getString(R.string.maker_option_minutes, number)
            "db" -> return resources.getString(R.string.maker_option_db, number)
            "percent" -> return resources.getString(R.string.percent_format, number)
            "user" -> return resources.getString(R.string.maker_option_user, number)
            "preset" -> return resources.getString(R.string.maker_option_preset, number)
            else -> optionLabel(stem)?.let { return "${resources.getString(it)} $number" }
        }
    }
    return spelled(word)
}

/**
 * A setting's name: from the vocabulary, or a band of an equalizer by its frequency (q_hz_2500)
 * or its place (q_band_3), or as the core gave it.
 */
private fun keyText(resources: Resources, key: String): String {
    settingLabel(key)?.let { return resources.getString(it) }
    key.removePrefix("eq_hz_").takeIf { it != key }?.toIntOrNull()?.let { hz ->
        if (hz < 1000) return resources.getString(R.string.maker_band_hz, hz)
        val khz = java.text.NumberFormat.getInstance().apply { maximumFractionDigits = 1 }.format(hz / 1000.0)
        return resources.getString(R.string.maker_band_khz, khz)
    }
    key.removePrefix("eq_band_").takeIf { it != key }?.toIntOrNull()?.let { place ->
        return resources.getString(R.string.maker_band_place, place)
    }
    return spelled(key)
}

/** A word the core gave that has no translation: as it is, with spaces and a capital. */
private fun spelled(word: String): String =
    word.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }

/** The maker as printed, for the notes. */
internal fun brandName(brand: String?): String = when (brand) {
    "apple" -> "Apple"
    "beats" -> "Beats"
    "sony" -> "Sony"
    "samsung" -> "Samsung"
    "nothing" -> "Nothing"
    "soundcore" -> "Soundcore"
    "google" -> "Google"
    "huawei" -> "Huawei"
    "oneplus" -> "OnePlus"
    "bose" -> "Bose"
    "jbl" -> "JBL"
    "jabra" -> "Jabra"
    "earfun" -> "EarFun"
    "1more" -> "1MORE"
    "soundpeats" -> "SOUNDPEATS"
    "sennheiser" -> "Sennheiser"
    "dell" -> "Dell"
    "fairphone" -> "Fairphone"
    "cambridge" -> "Cambridge Audio"
    "moondrop" -> "Moondrop"
    "baseus" -> "Baseus"
    "qcy" -> "QCY"
    "skullcandy" -> "Skullcandy"
    null -> "?"
    else -> spelled(brand)
}

private fun settingLabel(key: String): Int? = when (key) {
    "noise_mode" -> R.string.maker_key_noise_mode
    "noise_cancellation" -> R.string.maker_key_noise_cancellation
    "ambient_sound" -> R.string.maker_key_ambient_sound
    "ambient_level" -> R.string.maker_key_ambient_level
    "focus_on_voice" -> R.string.maker_key_focus_on_voice
    "eq_preset" -> R.string.maker_key_eq_preset
    "upscaling" -> R.string.maker_key_upscaling
    "auto_pause" -> R.string.maker_key_auto_pause
    "speak_to_chat" -> R.string.maker_key_speak_to_chat
    "connection_mode" -> R.string.maker_key_connection_mode
    "vibration" -> R.string.maker_key_vibration
    "voice_guidance" -> R.string.maker_key_voice_guidance
    "sound_leakage_reduction" -> R.string.maker_key_sound_leakage_reduction
    "voice_content" -> R.string.maker_key_voice_content
    "adaptive_volume" -> R.string.maker_key_adaptive_volume
    "power_saving" -> R.string.maker_key_power_saving
    "ear_detection" -> R.string.maker_key_ear_detection
    "one_bud_anc" -> R.string.maker_key_one_bud_anc
    "microphone" -> R.string.maker_key_microphone
    "case_tones" -> R.string.maker_key_case_tones
    "auto_answer" -> R.string.maker_key_auto_answer
    "conversation_awareness" -> R.string.maker_key_conversation_awareness
    "adaptive_level" -> R.string.maker_key_adaptive_level
    "allow_off" -> R.string.maker_key_allow_off
    "personalized_volume" -> R.string.maker_key_personalized_volume
    "volume_swipe" -> R.string.maker_key_volume_swipe
    "volume_swipe_length" -> R.string.maker_key_volume_swipe_length
    "press_speed" -> R.string.maker_key_press_speed
    "hold_duration" -> R.string.maker_key_hold_duration
    "tone_volume" -> R.string.maker_key_tone_volume
    "sleep_detection" -> R.string.maker_key_sleep_detection
    "crown_reversed" -> R.string.maker_key_crown_reversed
    "double_tap_volume" -> R.string.maker_key_double_tap_volume
    "low_latency" -> R.string.maker_key_low_latency
    "bass_boost" -> R.string.maker_key_bass_boost
    "spatial_audio" -> R.string.maker_key_spatial_audio
    "ldac" -> R.string.maker_key_ldac
    "multipoint" -> R.string.maker_key_multipoint
    "touch_tone" -> R.string.maker_key_touch_tone
    "low_battery_prompt" -> R.string.maker_key_low_battery_prompt
    "sound_leak_compensation" -> R.string.maker_key_sound_leak_compensation
    "surround_sound" -> R.string.maker_key_surround_sound
    "in_ear_tone" -> R.string.maker_key_in_ear_tone
    "conversation_detection" -> R.string.maker_key_conversation_detection
    "volume_eq" -> R.string.maker_key_volume_eq
    "mono_audio" -> R.string.maker_key_mono_audio
    "touch_controls" -> R.string.maker_key_touch_controls
    "tap_to_mute" -> R.string.maker_key_tap_to_mute
    "head_gestures" -> R.string.maker_key_head_gestures
    "volume_notifications" -> R.string.maker_key_volume_notifications
    "adaptive_sound" -> R.string.maker_key_adaptive_sound
    "sharing_detection" -> R.string.maker_key_sharing_detection
    "loudness" -> R.string.maker_key_loudness
    "bass_level" -> R.string.maker_key_bass_level
    "double_tap_left" -> R.string.maker_key_double_tap_left
    "double_tap_right" -> R.string.maker_key_double_tap_right
    "triple_tap_left" -> R.string.maker_key_triple_tap_left
    "triple_tap_right" -> R.string.maker_key_triple_tap_right
    "volume_boost_in_noise" -> R.string.maker_key_volume_boost_in_noise
    "rest_reminder" -> R.string.maker_key_rest_reminder
    "hd_calls" -> R.string.maker_key_hd_calls
    "call_pickup" -> R.string.maker_key_call_pickup
    "wind_noise_reduction" -> R.string.maker_key_wind_noise_reduction
    "voice_control" -> R.string.maker_key_voice_control
    "smart_charging" -> R.string.maker_key_smart_charging
    "drop_detection" -> R.string.maker_key_drop_detection
    "ear_tips" -> R.string.maker_key_ear_tips
    "noise_cancellation_level" -> R.string.maker_key_noise_cancellation_level
    "awareness_mode" -> R.string.maker_key_awareness_mode
    "game_mode" -> R.string.maker_key_game_mode
    "vocal_enhancement" -> R.string.maker_key_vocal_enhancement
    "hearing_enhancement" -> R.string.maker_key_hearing_enhancement
    "high_quality_audio" -> R.string.maker_key_high_quality_audio
    "speech_perception" -> R.string.maker_key_speech_perception
    "long_press_volume" -> R.string.maker_key_long_press_volume
    "sidetone" -> R.string.maker_key_sidetone
    "transparency_level" -> R.string.maker_key_transparency_level
    "eq_custom" -> R.string.maker_key_eq_custom
    "eq_low" -> R.string.maker_key_eq_low
    "eq_middle" -> R.string.maker_key_eq_middle
    "eq_high" -> R.string.maker_key_eq_high
    "eq_low_middle" -> R.string.maker_key_eq_low_middle
    "eq_high_middle" -> R.string.maker_key_eq_high_middle
    "adaptive_noise_cancellation" -> R.string.maker_key_adaptive_noise_cancellation
    "aptx_lossless" -> R.string.maker_key_aptx_lossless
    "auto_mute" -> R.string.maker_key_auto_mute
    "auto_off" -> R.string.maker_key_auto_off
    "balance" -> R.string.maker_key_balance
    "battery_protection" -> R.string.maker_key_battery_protection
    "boom_answer" -> R.string.maker_key_boom_answer
    "busy_light" -> R.string.maker_key_busy_light
    "call_noise_reduction" -> R.string.maker_key_call_noise_reduction
    "comfort_call" -> R.string.maker_key_comfort_call
    "comfort_mode" -> R.string.maker_key_comfort_mode
    "dolby_atmos" -> R.string.maker_key_dolby_atmos
    "double_tap" -> R.string.maker_key_double_tap
    "triple_tap" -> R.string.maker_key_triple_tap
    "single_tap_left" -> R.string.maker_key_single_tap_left
    "single_tap_right" -> R.string.maker_key_single_tap_right
    "hold_left" -> R.string.maker_key_hold_left
    "hold_right" -> R.string.maker_key_hold_right
    "dynamic_eq" -> R.string.maker_key_dynamic_eq
    "eco_mode" -> R.string.maker_key_eco_mode
    "environment_detection" -> R.string.maker_key_environment_detection
    "lights" -> R.string.maker_key_lights
    "mic_noise_reduction" -> R.string.maker_key_mic_noise_reduction
    "movie_mode" -> R.string.maker_key_movie_mode
    "open_ear_tips" -> R.string.maker_key_open_ear_tips
    "podcast_mode" -> R.string.maker_key_podcast_mode
    "privacy_mode" -> R.string.maker_key_privacy_mode
    "sidetone_level" -> R.string.maker_key_sidetone_level
    "sleep_mode" -> R.string.maker_key_sleep_mode
    "tap_sensitivity" -> R.string.maker_key_tap_sensitivity
    "touch_lock" -> R.string.maker_key_touch_lock
    "transparency_pause" -> R.string.maker_key_transparency_pause
    "volume_limit" -> R.string.maker_key_volume_limit
    "head_tracking" -> R.string.maker_key_head_tracking
    "swap_channels" -> R.string.maker_key_swap_channels
    "knock_detection" -> R.string.maker_key_knock_detection
    "auto_sleep" -> R.string.maker_key_auto_sleep
    "long_hold_left" -> R.string.maker_key_long_hold_left
    "long_hold_right" -> R.string.maker_key_long_hold_right
    "hold" -> R.string.maker_key_hold
    "dac_gain" -> R.string.maker_key_dac_gain
    "noise_scene" -> R.string.maker_key_noise_scene
    "cycle_off" -> R.string.maker_key_cycle_off
    "cycle_noise_cancellation" -> R.string.maker_key_cycle_noise_cancellation
    "cycle_transparency" -> R.string.maker_key_cycle_transparency
    "cycle_adaptive" -> R.string.maker_key_cycle_adaptive
    "call_controls" -> R.string.maker_key_call_controls
    "music_mode" -> R.string.maker_key_music_mode
    "button_action" -> R.string.maker_key_button_action
    "sound_effect" -> R.string.maker_key_sound_effect
    "audio_limiter" -> R.string.maker_key_audio_limiter
    "auto_compensation" -> R.string.maker_key_auto_compensation
    "le_audio" -> R.string.maker_key_le_audio
    "rapid_mode" -> R.string.maker_key_rapid_mode
    "clear_bass" -> R.string.maker_key_clear_bass
    "desktop_mode" -> R.string.maker_key_desktop_mode
    "auto_sides" -> R.string.maker_key_auto_sides
    else -> null
}

private fun optionLabel(word: String): Int? = when (word) {
    "off" -> R.string.noise_off
    "noise_cancellation" -> R.string.noise_cancellation
    "transparency" -> R.string.noise_transparency
    "adaptive" -> R.string.noise_adaptive
    "ambient" -> R.string.maker_option_ambient
    "noise_cancellation_high" -> R.string.maker_option_nc_high
    "noise_cancellation_mid" -> R.string.maker_option_nc_mid
    "noise_cancellation_low" -> R.string.maker_option_nc_low
    "automatic" -> R.string.maker_option_automatic
    "left" -> R.string.maker_option_left
    "right" -> R.string.maker_option_right
    "default" -> R.string.maker_option_default
    "slower" -> R.string.maker_option_slower
    "slowest" -> R.string.maker_option_slowest
    "shorter" -> R.string.maker_option_shorter
    "shortest" -> R.string.maker_option_shortest
    "longer" -> R.string.maker_option_longer
    "longest" -> R.string.maker_option_longest
    "sound_quality" -> R.string.maker_option_sound_quality
    "stable_connection" -> R.string.maker_option_stable_connection
    "low_latency" -> R.string.maker_option_low_latency
    "normal" -> R.string.maker_option_normal
    "balanced" -> R.string.maker_option_balanced
    "bass_boost" -> R.string.maker_option_bass_boost
    "treble_boost" -> R.string.maker_option_treble_boost
    "more_bass" -> R.string.maker_option_more_bass
    "more_treble" -> R.string.maker_option_more_treble
    "soft" -> R.string.maker_option_soft
    "dynamic" -> R.string.maker_option_dynamic
    "clear" -> R.string.maker_option_clear
    "voice" -> R.string.maker_option_voice
    "vocal" -> R.string.maker_option_vocal
    "speech" -> R.string.maker_option_speech
    "bright" -> R.string.maker_option_bright
    "excited" -> R.string.maker_option_excited
    "mellow" -> R.string.maker_option_mellow
    "relaxed" -> R.string.maker_option_relaxed
    "heavy" -> R.string.maker_option_heavy
    "hard" -> R.string.maker_option_hard
    "custom" -> R.string.maker_option_custom
    "heavy_bass" -> R.string.maker_option_heavy_bass
    "light_bass" -> R.string.maker_option_light_bass
    "vocal_boost" -> R.string.maker_option_vocal_boost
    "clarity" -> R.string.maker_option_clarity
    "surroundings" -> R.string.maker_option_surroundings
    "play_pause" -> R.string.maker_option_play_pause
    "next_track" -> R.string.maker_option_next_track
    "previous_track" -> R.string.maker_option_previous_track
    "voice_assistant" -> R.string.maker_option_voice_assistant
    "silicone" -> R.string.maker_option_silicone
    "memory_foam" -> R.string.maker_option_memory_foam
    "fixed" -> R.string.maker_option_fixed
    "head_tracking" -> R.string.maker_option_head_tracking
    "comfort" -> R.string.maker_option_comfort
    "ultra" -> R.string.maker_option_ultra
    "voice_boost" -> R.string.maker_option_voice_boost
    "lively" -> R.string.maker_option_lively
    "classical" -> R.string.maker_option_classical
    "movie" -> R.string.maker_option_movie
    "podcast" -> R.string.maker_option_podcast
    "gaming" -> R.string.maker_option_gaming
    "punchy" -> R.string.maker_option_punchy
    "natural" -> R.string.maker_option_natural
    "concert_hall" -> R.string.maker_option_concert_hall
    "shooter_games" -> R.string.maker_option_shooter_games
    "smart" -> R.string.maker_option_smart
    "light" -> R.string.maker_option_light
    "moderate" -> R.string.maker_option_moderate
    "strong" -> R.string.maker_option_strong
    "voice_focus" -> R.string.maker_option_voice_focus
    "less_noise" -> R.string.maker_option_less_noise
    "more_noise" -> R.string.maker_option_more_noise
    "bold" -> R.string.maker_option_bold
    "wind" -> R.string.maker_option_wind
    "low" -> R.string.maker_option_low
    "medium" -> R.string.maker_option_medium
    "high" -> R.string.maker_option_high
    "talk_thru" -> R.string.maker_option_talk_thru
    "acoustic" -> R.string.maker_option_acoustic
    "bass_reducer" -> R.string.maker_option_bass_reducer
    "bass_booster" -> R.string.maker_option_bass_boost
    "vocal_booster" -> R.string.maker_option_vocal_boost
    "dance" -> R.string.maker_option_dance
    "deep" -> R.string.maker_option_deep
    "edm" -> R.string.maker_option_edm
    "electronic" -> R.string.maker_option_electronic
    "hip_hop", "hiphop" -> R.string.maker_option_hip_hop
    "jazz" -> R.string.maker_option_jazz
    "lounge" -> R.string.maker_option_lounge
    "pop" -> R.string.maker_option_pop
    "rock" -> R.string.maker_option_rock
    "r_and_b", "rnb" -> R.string.maker_option_r_and_b
    "latin" -> R.string.maker_option_latin
    "piano" -> R.string.maker_option_piano
    "small_speakers" -> R.string.maker_option_small_speakers
    "soundcore_signature" -> R.string.maker_option_soundcore_signature
    "spoken_word" -> R.string.maker_option_spoken_word
    "treble_booster" -> R.string.maker_option_treble_boost
    "treble_reducer" -> R.string.maker_option_treble_reducer
    "studio" -> R.string.maker_option_studio
    "neutral" -> R.string.maker_option_neutral
    "immersive" -> R.string.maker_option_immersive
    "flat" -> R.string.maker_option_flat
    "main" -> R.string.maker_option_main
    "detail_clarity" -> R.string.maker_option_detail_clarity
    "sound_by_luca" -> R.string.maker_option_sound_by_luca
    "music" -> R.string.maker_option_music
    "indoor" -> R.string.maker_option_indoor
    "outdoor" -> R.string.maker_option_outdoor
    "traffic" -> R.string.maker_option_traffic
    "full" -> R.string.maker_option_full
    "ear_adaptive" -> R.string.maker_option_ear_adaptive
    "noise_cancellation_off" -> R.string.maker_option_noise_cancellation_off
    "transparency_high" -> R.string.maker_option_transparency_high
    "transparency_low" -> R.string.maker_option_transparency_low
    "pass_through" -> R.string.maker_option_pass_through
    "noise_control" -> R.string.maker_option_noise_control
    "none" -> R.string.maker_option_none
    "volume_up" -> R.string.maker_option_volume_up
    "volume_down" -> R.string.maker_option_volume_down
    "volume_control" -> R.string.maker_option_volume_control
    "track_control" -> R.string.maker_option_track_control
    "pause" -> R.string.maker_option_pause
    "pause_and_resume" -> R.string.maker_option_pause_and_resume
    "tones" -> R.string.maker_option_tones
    "tones_and_voice" -> R.string.maker_option_tones_and_voice
    "never" -> R.string.maker_option_never
    "commuting" -> R.string.maker_option_commuting
    "traveling" -> R.string.maker_option_traveling
    "press_once_to_mute" -> R.string.maker_option_press_once_to_mute
    "press_twice_to_mute" -> R.string.maker_option_press_twice_to_mute
    "noisy" -> R.string.maker_option_noisy
    "spotify" -> R.string.maker_option_spotify
    "airplane" -> R.string.maker_option_airplane
    "home" -> R.string.maker_option_home
    "club" -> R.string.maker_option_club
    "director" -> R.string.maker_option_director
    else -> null
}
