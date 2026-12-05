package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class BgmTheme {
    NONE,
    TITLE,
    VILLAGE,
    EXPLORE,
    BATTLE
}

enum class SfxKind {
    STEP,
    SWING,
    MAGIC,
    HIT,
    HEAL,
    DEFEND,
    CHEST,
    VICTORY,
    EVOLVE,
    UI_CLICK
}

/**
 * Acoustic Media Audio & Low-Latency Foley Engine.
 * Plays bundled stereo Ogg Vorbis acoustic/orchestral RPG tracks via MediaPlayer with smooth
 * crossfades, and renders warm 44.1kHz acoustic/foley sound effects on background workers.
 */
object RpgAudioEngine {
    private const val SAMPLE_RATE = 44100
    private const val TARGET_BGM_VOLUME = 0.72f

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _isMusicMuted = MutableStateFlow(false)
    val isMusicMuted: StateFlow<Boolean> = _isMusicMuted.asStateFlow()

    private val _isSfxMuted = MutableStateFlow(false)
    val isSfxMuted: StateFlow<Boolean> = _isSfxMuted.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var currentTheme: BgmTheme = BgmTheme.NONE

    @Volatile
    private var isPaused: Boolean = false

    @Volatile
    private var lastStepMs: Long = 0L

    private val bgmLock = Any()
    private var activePlayer: MediaPlayer? = null
    private var transitionThread: Thread? = null

    private val sfxExecutor = Executors.newFixedThreadPool(3)
    private val sfxCache = ConcurrentHashMap<SfxKind, ShortArray>()

    fun init(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            val pendingTheme = currentTheme
            if (pendingTheme != BgmTheme.NONE) {
                switchTrack(pendingTheme)
            }
        }
    }

    private fun isMusicSilenced(): Boolean = _isMuted.value || _isMusicMuted.value || isPaused
    private fun isSfxSilenced(): Boolean = _isMuted.value || _isSfxMuted.value || isPaused

    fun toggleMute() {
        val muted = !_isMuted.value
        _isMuted.value = muted
        syncMusicPlayback()
    }

    fun setMusicMuted(muted: Boolean) {
        _isMusicMuted.value = muted
        syncMusicPlayback()
    }

    fun setSfxMuted(muted: Boolean) {
        _isSfxMuted.value = muted
    }

    private fun syncMusicPlayback() {
        synchronized(bgmLock) {
            val player = activePlayer ?: return
            runCatching {
                val silenced = isMusicSilenced()
                val vol = if (silenced) 0f else TARGET_BGM_VOLUME
                player.setVolume(vol, vol)
                if (!silenced && !player.isPlaying && currentTheme != BgmTheme.NONE) {
                    player.start()
                } else if (silenced && player.isPlaying) {
                    player.pause()
                }
            }
        }
    }

    fun setPaused(paused: Boolean) {
        isPaused = paused
        syncMusicPlayback()
    }

    fun setTheme(theme: BgmTheme) {
        if (currentTheme == theme && activePlayer != null) return
        currentTheme = theme
        switchTrack(theme)
    }

    private fun rawResFor(theme: BgmTheme): Int? = when (theme) {
        BgmTheme.TITLE -> R.raw.bgm_title
        BgmTheme.VILLAGE -> R.raw.bgm_village
        BgmTheme.EXPLORE -> R.raw.bgm_explore
        BgmTheme.BATTLE -> R.raw.bgm_battle
        BgmTheme.NONE -> null
    }

    private fun switchTrack(theme: BgmTheme) {
        val ctx = appContext ?: return
        val resId = rawResFor(theme)

        val outgoing: MediaPlayer?
        synchronized(bgmLock) {
            outgoing = activePlayer
            activePlayer = null
        }

        transitionThread = thread(isDaemon = true, name = "RpgBgmCrossfade") {
            // Smooth fade-out of previous track
            if (outgoing != null) {
                runCatching {
                    if (outgoing.isPlaying) {
                        for (step in 7 downTo 0) {
                            val v = (step / 7f) * TARGET_BGM_VOLUME
                            outgoing.setVolume(v, v)
                            Thread.sleep(32L)
                        }
                        outgoing.stop()
                    }
                    outgoing.release()
                }
            }

            if (resId == null || currentTheme != theme) return@thread

            runCatching {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val next = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                }
                val prepared = runCatching {
                    ctx.resources.openRawResourceFd(resId).use { afd ->
                        next.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                    next.prepare()
                    next.isLooping = true
                }.isSuccess
                if (!prepared) {
                    next.release()
                    return@thread
                }
                val mutedOrPaused = isMusicSilenced()
                next.setVolume(if (mutedOrPaused) 0f else 0.05f, if (mutedOrPaused) 0f else 0.05f)
                synchronized(bgmLock) {
                    if (currentTheme != theme) {
                        next.release()
                        return@thread
                    }
                    activePlayer = next
                }
                if (!mutedOrPaused) {
                    next.start()
                    for (step in 1..10) {
                        if (currentTheme != theme || isMusicSilenced()) break
                        val v = (step / 10f) * TARGET_BGM_VOLUME
                        next.setVolume(v, v)
                        Thread.sleep(40L)
                    }
                }
            }
        }
    }

    fun playSfx(kind: SfxKind) {
        if (isSfxSilenced()) return
        if (kind == SfxKind.STEP) {
            val now = System.currentTimeMillis()
            if (now - lastStepMs < 200L) return
            lastStepMs = now
        }
        sfxExecutor.execute {
            runCatching {
                val pcm = sfxCache.getOrPut(kind) { synthesizeSfx(kind) }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / SAMPLE_RATE + 40L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthesizeSfx(kind: SfxKind): ShortArray = when (kind) {
        SfxKind.STEP -> renderTone(0.065) { t, n, lp ->
            // Warm cobblestone/grass footstep foley (filtered brush + soft heel tap)
            val env = exp(-t * 48.0) * (1.0 - exp(-t * 280.0))
            val heel = sin(2.0 * PI * (95.0 - t * 300.0).coerceAtLeast(45.0) * t) * 0.35
            val brush = (n - lp * 0.65) * 0.40
            (heel + brush) * env * 0.42
        }
        SfxKind.SWING -> renderTone(0.18) { t, n, lp ->
            // Crisp air swoosh + subtle steel blade shimmer
            val env = exp(-t * 17.0) * (1.0 - exp(-t * 120.0))
            val air = (n - lp * 0.4) * 0.55
            val steel = sin(2.0 * PI * 1480.0 * t) * exp(-t * 26.0) * 0.22
            (air + steel) * env * 0.52
        }
        SfxKind.MAGIC -> renderHarpChord(listOf(587.33, 880.0, 1174.66, 1479.98), 0.045, 0.55)
        SfxKind.HIT -> renderTone(0.19) { t, n, _ ->
            // Deep tactile strike thud + leather crunch
            val env = exp(-t * 22.0)
            val thump = sin(2.0 * PI * (150.0 - t * 620.0).coerceAtLeast(48.0) * t) * 0.72
            val impact = n * exp(-t * 45.0) * 0.50
            (thump + impact) * env * 0.68
        }
        SfxKind.DEFEND -> renderTone(0.24) { t, _, _ ->
            // Resonant metallic shield chime
            val env = exp(-t * 12.0) * (1.0 - exp(-t * 240.0))
            (sin(2.0 * PI * 440.0 * t) * 0.45 +
                sin(2.0 * PI * 882.0 * t) * 0.35 +
                sin(2.0 * PI * 1325.0 * t) * 0.20) * env * 0.48
        }
        SfxKind.HEAL -> renderHarpChord(listOf(523.25, 659.25, 783.99, 1046.5), 0.075, 0.65)
        SfxKind.CHEST -> renderHarpChord(listOf(392.0, 493.88, 587.33, 783.99, 987.77), 0.07, 0.62)
        SfxKind.VICTORY -> renderHarpChord(listOf(523.25, 659.25, 783.99, 1046.5, 987.77, 1046.5), 0.11, 0.85)
        SfxKind.EVOLVE -> renderHarpChord(listOf(440.0, 554.37, 659.25, 880.0, 1108.73, 1318.51), 0.11, 0.95)
        SfxKind.UI_CLICK -> renderTone(0.05) { t, _, _ ->
            // Warm wooden marimba-like UI tap
            val env = exp(-t * 58.0) * (1.0 - exp(-t * 450.0))
            (sin(2.0 * PI * 680.0 * t) * 0.7 + sin(2.0 * PI * 1360.0 * t) * 0.25) * env * 0.32
        }
    }

    private fun renderTone(
        durationSec: Double,
        sampleFn: (t: Double, noise: Double, lowPassNoise: Double) -> Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var seed = 4242
        var lp = 0.0
        for (i in 0 until count) {
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val noise = (seed / 1073741824.0) - 1.0
            lp = 0.82 * lp + 0.18 * noise
            val t = i.toDouble() / SAMPLE_RATE
            val v = sampleFn(t, noise, lp).coerceIn(-0.9, 0.9)
            out[i] = (v * 25000.0).toInt().toShort()
        }
        return out
    }

    private fun renderHarpChord(freqs: List<Double>, staggerSec: Double, totalSec: Double): ShortArray {
        val count = (SAMPLE_RATE * totalSec).toInt().coerceAtLeast(1)
        val acc = DoubleArray(count)
        freqs.forEachIndexed { idx, freq ->
            val startIdx = (idx * staggerSec * SAMPLE_RATE).toInt()
            for (i in startIdx until count) {
                val t = (i - startIdx).toDouble() / SAMPLE_RATE
                val atk = 1.0 - exp(-t * 220.0)
                val dec = exp(-t * 5.2)
                val tone = sin(2.0 * PI * freq * t) * 0.72 +
                    sin(4.0 * PI * freq * t) * 0.22 * exp(-t * 4.0) +
                    sin(6.0 * PI * freq * t) * 0.06 * exp(-t * 8.0)
                acc[i] += tone * atk * dec * 0.28
            }
        }
        return ShortArray(count) { i ->
            (acc[i].coerceIn(-0.9, 0.9) * 25000.0).toInt().toShort()
        }
    }
}
