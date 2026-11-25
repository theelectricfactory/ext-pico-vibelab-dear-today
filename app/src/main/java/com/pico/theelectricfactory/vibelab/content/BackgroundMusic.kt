package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.pico.theelectricfactory.vibelab.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * The music under everything, looping — which piece, whether it plays and how loud all set on the
 * Settings page. The interaction sounds are [SoundEffects]'.
 *
 * The pieces are in `res/raw`; a real recording can take any one's place under the same name. They need no head tracking or position, so they
 * play through plain Android `MediaPlayer`, which the Spatial SDK's own audio guide recommends for
 * background music.
 *
 * Everything below is state, so Settings can change it while it plays: [play] follows every change,
 * fading rather than cutting.
 */
@Stable
internal class BackgroundMusic(context: Context) {
    private val context = context.applicationContext

    var on by mutableStateOf(true)
    var track by mutableStateOf(Music.Box)
    var volume by mutableFloatStateOf(0.3f)

    private var loop: Loop? = null

    /**
     * Plays until cancelled, then lets the player go. Run it only while the app is in view: each run
     * starts the music afresh, faded in.
     */
    suspend fun play() {
        val loop = Loop(context).also { loop = it }
        try {
            snapshotFlow { (if (on) track else null) to gain(volume) }
                .collectLatest { (music, level) -> loop.play(music, level) }
        } finally {
            this.loop = null
            loop.release()
        }
    }

    /**
     * The chord the music is on at this moment — what [SoundEffects] plays its sounds over — or null
     * while none is playing.
     */
    fun harmony(): Harmony? = loop?.harmony()
}

/**
 * The music, picked on the Settings page. Every piece is in D major and moves through the same four
 * chords, sixteen seconds each — [chords] is the order the piece plays them in.
 */
internal enum class Music(@StringRes val label: Int, @RawRes val sound: Int, val chords: List<Harmony>) {
    Pad(R.string.music_pad, R.raw.mus_pad, listOf(Harmony.D, Harmony.G, Harmony.Bm, Harmony.A)),
    Box(R.string.music_box, R.raw.mus_box, listOf(Harmony.D, Harmony.G, Harmony.Bm, Harmony.A)),
    Piano(R.string.music_piano, R.raw.mus_piano, listOf(Harmony.D, Harmony.Bm, Harmony.G, Harmony.A)),
    Kalimba(R.string.music_kalimba, R.raw.mus_kalimba, listOf(Harmony.Bm, Harmony.G, Harmony.D, Harmony.A)),
    Rhodes(R.string.music_rhodes, R.raw.mus_rhodes, listOf(Harmony.D, Harmony.Bm, Harmony.G, Harmony.A)),
}

/** How long each chord lasts in every piece. */
private const val CHORD_MS = 16_000

/** Slider position to gain: squared, so equal steps sound like equal steps. */
internal fun gain(volume: Float) = volume.coerceIn(0f, 1f).let { it * it }

/** The choice after (or [before]) [current], wrapping round — for the Settings page's selectors. */
internal fun <E : Enum<E>> List<E>.after(current: E): E = this[(current.ordinal + 1) % size]

internal fun <E : Enum<E>> List<E>.before(current: E): E = this[(current.ordinal - 1).mod(size)]

/** A change of piece, or turning it on or off, fades out and in this fast; a level just follows. */
private const val FADE_MS = 300L
private const val LEVEL_MS = 150L
private const val FADE_STEP_MS = 30L

private val ATTRIBUTES =
    AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

/** The looping player. A change of piece fades the old one out before the new one fades in. */
private class Loop(private val context: Context) {
    private var player: MediaPlayer? = null
    private var music: Music? = null
    private var level = 0f

    /** The chord of the piece playing, from how far into its loop it is. */
    fun harmony(): Harmony? {
        val music = music ?: return null
        val at = player?.currentPosition ?: return null
        return music.chords[(at / CHORD_MS) % music.chords.size]
    }

    suspend fun play(next: Music?, target: Float) {
        if (next != music) {
            if (player != null) fadeTo(0f, FADE_MS)
            player?.release()
            player = null
            music = next
            if (next != null) {
                player =
                    MediaPlayer.create(
                            context,
                            next.sound,
                            ATTRIBUTES,
                            AudioManager.AUDIO_SESSION_ID_GENERATE,
                        )
                        ?.apply {
                            isLooping = true
                            setVolume(0f, 0f)
                            start()
                        }
            }
            fadeTo(if (next == null) 0f else target, FADE_MS)
        } else {
            fadeTo(if (next == null) 0f else target, LEVEL_MS)
        }
    }

    private suspend fun fadeTo(target: Float, millis: Long) {
        val from = level
        val steps = (millis / FADE_STEP_MS).toInt().coerceAtLeast(1)
        for (i in 1..steps) {
            level = from + (target - from) * i / steps
            player?.setVolume(level, level)
            delay(FADE_STEP_MS)
        }
    }

    fun release() {
        player?.release()
        player = null
    }
}
