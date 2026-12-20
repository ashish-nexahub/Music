package com.aurawave.music.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.Spatializer
import android.media.audiofx.AudioEffect
import android.os.Build
import com.aurawave.music.model.DolbyAtmosStatus
import java.util.UUID

/**
 * Inspects real device audio capabilities, Android AudioEffect descriptors,
 * Spatializer availability, and output hardware without faking Dolby Atmos support.
 */
object DolbyAtmosInspector {

    // Known Dolby Audio Processing / DS effect type UUID used on licensed OEM ROMs
    private val dolbyEffectUuid = UUID.fromString("9d4921da-8225-4f29-aefa-39537a04b337")

    fun inspect(context: Context): DolbyAtmosStatus {
        val effects = try {
            AudioEffect.queryEffects()?.toList().orEmpty()
        } catch (_: Throwable) {
            emptyList()
        }

        val dolbyDescriptor = effects.firstOrNull { desc ->
            desc.type == dolbyEffectUuid ||
                desc.uuid == dolbyEffectUuid ||
                desc.name.contains("dolby", ignoreCase = true) ||
                desc.name.contains("atmos", ignoreCase = true) ||
                desc.implementor.contains("dolby", ignoreCase = true)
        }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

        var spatialAvailable = false
        var spatialEnabled = false
        var spatialLevel = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && audioManager != null) {
            try {
                val spatializer = audioManager.spatializer
                spatialAvailable = spatializer.isAvailable
                spatialEnabled = spatializer.isEnabled
                spatialLevel = spatializer.immersiveAudioLevel
            } catch (_: Throwable) {
            }
        }

        val outputDevices = try {
            audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.toList().orEmpty()
        } catch (_: Throwable) {
            emptyList()
        }

        val activeDeviceLabel = outputDevices
            .firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_HDMI
            }?.let { dev ->
                val typeName = when (dev.type) {
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Audio"
                    AudioDeviceInfo.TYPE_BLE_HEADSET -> "LE Audio Headset"
                    AudioDeviceInfo.TYPE_USB_HEADSET -> "USB-C DAC / Headset"
                    AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired Headphones"
                    AudioDeviceInfo.TYPE_HDMI -> "HDMI Audio"
                    else -> "External Output"
                }
                val product = dev.productName?.toString()?.takeIf { it.isNotBlank() }
                if (product != null) "$typeName ($product)" else typeName
            } ?: "Device Speaker"

        val supportsEac3Joc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_E_AC3_JOC)
                    .setSampleRate(48000)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_5POINT1)
                    .build()
                @Suppress("DEPRECATION")
                android.media.AudioTrack.isDirectPlaybackSupported(
                    format,
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
            } catch (_: Throwable) {
                false
            }
        } else {
            false
        }

        val nativeDolby = dolbyDescriptor != null
        val detail = buildString {
            if (nativeDolby) {
                append("Licensed Dolby audio effect detected: ${dolbyDescriptor?.name} (${dolbyDescriptor?.implementor}).")
            } else {
                append("Native Dolby Atmos DSP is not present on this device or ROM. ")
                append("Standard Android AudioEffects (EQ, Bass Boost, Reverb) remain available.")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (spatialAvailable) {
                    val levelLabel = when (spatialLevel) {
                        Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_MULTICHANNEL -> "Multi-channel"
                        Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE -> "None"
                        else -> "Supported"
                    }
                    append(" Android Spatializer: $levelLabel (${if (spatialEnabled) "Enabled in system" else "Off in system"}). ")
                } else {
                    append(" Android Spatializer is unavailable for current output.")
                }
            }
            if (supportsEac3Joc) {
                append(" Direct E-AC3 JOC passthrough supported.")
            }
        }

        return DolbyAtmosStatus(
            isNativeDolbySupported = nativeDolby,
            isSpatializerAvailable = spatialAvailable,
            isSpatializerEnabled = spatialEnabled,
            detectedOutputSummary = activeDeviceLabel,
            detailMessage = detail.trim()
        )
    }
}
