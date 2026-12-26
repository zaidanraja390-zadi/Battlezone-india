package com.example.game.systems

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class AudioManager(
    private val context: Context,
    private val settingsManager: SettingsManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null
    private var inGameplay = false
    private val sampleRate = 22050

    private val shotCache = mutableMapOf<String, ShortArray>()
    private val sfxClick = synthTone(640f, 380f, 0.045f, 0.25f)
    private val sfxPickup = synthChime(floatArrayOf(587f, 880f), 0.14f, 0.30f)
    private val sfxHit = synthTone(1180f, 820f, 0.055f, 0.28f)
    private val sfxKill = synthChime(floatArrayOf(523f, 659f, 1046f), 0.26f, 0.34f)
    private val sfxJump = synthTone(180f, 390f, 0.09f, 0.22f)
    private val sfxStep = synthNoiseBurst(0.05f, 0.12f, 0.45f)
    private val sfxReload = synthChime(floatArrayOf(310f, 440f, 260f), 0.20f, 0.24f)
    private val sfxHeal = synthChime(floatArrayOf(440f, 554f, 659f, 880f), 0.34f, 0.26f)
    private val sfxVictory = synthChime(floatArrayOf(523f, 659f, 784f, 1046f), 0.72f, 0.32f)
    private val sfxDefeat = synthChime(floatArrayOf(392f, 349f, 294f, 220f), 0.68f, 0.30f)
    private val sfxNotify = synthChime(floatArrayOf(740f, 988f), 0.18f, 0.25f)

    init {
        shotCache["rudra_ar"] = synthGunshot(0.11f, 0.50f, 190f)
        shotCache["vajra_smg"] = synthGunshot(0.075f, 0.36f, 280f)
        shotCache["agni_shotgun"] = synthGunshot(0.20f, 0.62f, 110f)
        shotCache["drona_dmr"] = synthGunshot(0.19f, 0.58f, 145f)
        shotCache["shakti_pistol"] = synthGunshot(0.09f, 0.38f, 240f)
        shotCache["abhyas_trainer"] = synthGunshot(0.085f, 0.30f, 320f)
    }

    fun startLobbyMusic() {
        inGameplay = false
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            val bassNotes = floatArrayOf(110f, 110f, 130.8f, 98f, 110f, 110f, 146.8f, 123.5f)
            var step = 0
            while (isActive) {
                val cfg = settingsManager.settings.value
                val vol = cfg.masterVolume * cfg.musicVolume
                if (vol > 0.02f) {
                    val freq = if (inGameplay) bassNotes[step % bassNotes.size] * 0.75f else bassNotes[step % bassNotes.size]
                    val duration = if (inGameplay) 0.42f else 0.34f
                    val samples = synthPulseNote(freq, duration, if (inGameplay) 0.09f else 0.14f)
                    playPcm(samples, vol)
                }
                step++
                delay(if (inGameplay) 680L else 420L)
            }
        }
    }

    fun setGameplayAmbience(active: Boolean) {
        inGameplay = active
    }

    fun stopAll() {
        musicJob?.cancel()
        musicJob = null
    }

    fun playClick() = playSfx(sfxClick)
    fun playPickup() = playSfx(sfxPickup)
    fun playHit() = playSfx(sfxHit)
    fun playKill() = playSfx(sfxKill)
    fun playJump() = playSfx(sfxJump)
    fun playStep() = playSfx(sfxStep)
    fun playReload() = playSfx(sfxReload)
    fun playHeal() = playSfx(sfxHeal)
    fun playVictory() = playSfx(sfxVictory)
    fun playDefeat() = playSfx(sfxDefeat)
    fun playNotification() = playSfx(sfxNotify)

    fun playShot(weaponId: String) {
        val pcm = shotCache[weaponId] ?: shotCache["rudra_ar"] ?: return
        playSfx(pcm)
    }

    fun vibrateShort(durationMs: Long = 22L) {
        if (!settingsManager.settings.value.vibrationEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }

    private fun playSfx(pcm: ShortArray) {
        val cfg = settingsManager.settings.value
        val vol = (cfg.masterVolume * cfg.sfxVolume).coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        scope.launch { playPcm(pcm, vol) }
    }

    private fun playPcm(samples: ShortArray, volume: Float) {
        var track: AudioTrack? = null
        try {
            val byteLen = samples.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(byteLen)
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.setVolume(volume.coerceIn(0f, 1f))
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
        } catch (_: Exception) {
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun synthTone(startHz: Float, endHz: Float, seconds: Float, amp: Float): ShortArray {
        val count = (sampleRate * seconds).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val hz = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * hz / sampleRate
            val env = (1f - t) * exp(-t * 2.5f)
            out[i] = (sin(phase) * env * amp * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthPulseNote(hz: Float, seconds: Float, amp: Float): ShortArray {
        val count = (sampleRate * seconds).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            phase += 2.0 * PI * hz / sampleRate
            val wave = sin(phase) * 0.72 + sin(phase * 2.0) * 0.28
            val env = (if (t < 0.08f) t / 0.08f else 1f) * exp(-t * 3.0f)
            out[i] = (wave * env * amp * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthChime(notes: FloatArray, seconds: Float, amp: Float): ShortArray {
        val count = (sampleRate * seconds).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        val seg = count / notes.size.coerceAtLeast(1)
        var phase = 0.0
        for (i in 0 until count) {
            val noteIdx = (i / seg.coerceAtLeast(1)).coerceIn(0, notes.lastIndex)
            val localT = (i % seg.coerceAtLeast(1)).toFloat() / seg.coerceAtLeast(1)
            phase += 2.0 * PI * notes[noteIdx] / sampleRate
            val env = (1f - localT * 0.65f) * exp(-localT * 1.4f)
            out[i] = (sin(phase) * env * amp * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthGunshot(seconds: Float, amp: Float, punchHz: Float): ShortArray {
        val count = (sampleRate * seconds).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val noise = Random.nextFloat() * 2f - 1f
            phase += 2.0 * PI * (punchHz * (1f - t * 0.7f)) / sampleRate
            val thump = sin(phase).toFloat() * exp(-t * 14f)
            val crack = noise * exp(-t * 9f) * 0.75f
            val v = (thump * 0.7f + crack) * amp
            out[i] = (v * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthNoiseBurst(seconds: Float, amp: Float, decay: Float): ShortArray {
        val count = (sampleRate * seconds).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var last = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val n = Random.nextFloat() * 2f - 1f
            last = last * 0.6f + n * 0.4f
            val env = exp(-t * decay * 5f)
            out[i] = (last * env * amp * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}
