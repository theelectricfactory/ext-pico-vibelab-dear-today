package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.annotation.StringRes
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import com.pico.theelectricfactory.vibelab.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.coroutineContext

/**
 * The interaction sounds: one short sound per [Sfx] cue, in the [SfxTheme] picked on the Settings
 * page, at its Effects volume. Controls play theirs through [LocalSoundEffects] (see `tappable` in
 * PanelStyle.kt); what happens on the pages plays through [JournalState.onSound]; the book's own
 * moments — picking, opening, a tab — and the title's entrance play from HomeVolume.
 *
 * Every sound comes made over each of the music's four chords, in two takes, as
 * `assets/sfx/<theme>/<cue>_<chord>_<take>.ogg`.
 * A cue plays over the chord the music is on ([harmony]), so it always belongs to it, and the
 * takes alternate, so the same action twice is not the same sound twice. Only the chosen theme's
 * sounds are loaded; switching themes swaps them. The book's own moments — opening, closing, erased
 * — and the title's entrance have a [Sfx.folder] of their own: the same in every theme, from
 * `assets/sfx/book/` and `assets/sfx/title/`, loaded once.
 *
 * Nothing is loaded on the main thread: [selectTheme] loads off it — the first time, the fixed
 * sounds before the theme's, the title's first of all, as they are heard first. `SoundPool.load`
 * blocks once its decoder's queue is full, which on the main thread would hold the first frame
 * back. Each sound can be heard as soon as it is decoded; a new theme's sounds take over
 * from the old one's a cue at a time, so the effects never go quiet while it loads.
 */
@Stable
internal class SoundEffects(context: Context) {
    private val assets = context.applicationContext.assets
    private val pool =
        SoundPool.Builder()
            .setMaxStreams(MAX_STREAMS)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
            .apply {
                // On the main thread, the one the pool was made on — as is everything that reads
                // or writes the sounds below.
                setOnLoadCompleteListener { _, id, status ->
                    if (status != 0) return@setOnLoadCompleteListener
                    decoded += id
                    if (id == previewId) {
                        previewId = null
                        playSample(id)
                    }
                }
            }

    /** The theme's sounds, all of them in: what plays until a new theme's are in. */
    private var ids: Map<Sfx, Map<Harmony, List<Int>>> = emptyMap()

    /**
     * The sounds of the theme loading, a cue at a time as each is loaded. A cue plays from here once
     * its sound is decoded, and from [ids] — the theme before — until then, so changing themes never
     * leaves a gap of silence.
     */
    private var incoming: Map<Sfx, Map<Harmony, List<Int>>> = emptyMap()

    /** The sounds that are the same in every theme, loaded once, a cue at a time. */
    private var fixedIds: Map<Sfx, Map<Harmony, List<Int>>> = emptyMap()

    /** The sounds the pool has finished decoding: only these can be heard. */
    private val decoded = mutableSetOf<Int>()

    /** One load at a time: a new theme picked mid-load waits for the last to be undone. */
    private val loading = Mutex()

    /** The theme whose sounds are in [ids]; null before the first. */
    private var loadedTheme: SfxTheme? = null

    /** Which take each cue played last, so the next is the other. */
    private val lastTake = mutableMapOf<Sfx, Int>()

    /** The chord the music is on right now; null — no music — plays over D, the key's home. */
    var harmony: () -> Harmony? = { null }

    /** The sound waiting to be played as a sample of a theme just picked, once it is decoded. */
    private var previewId: Int? = null

    var volume by mutableFloatStateOf(0.6f)

    fun play(cue: Sfx) {
        val chord = harmony() ?: Harmony.D
        val fresh = incoming[cue]?.get(chord)
        val takes =
            fixedIds[cue]?.get(chord)
                ?: fresh?.takeIf { it.all(decoded::contains) }
                ?: ids[cue]?.get(chord)
                ?: fresh
                ?: return
        val take = ((lastTake[cue] ?: -1) + 1) % takes.size
        lastTake[cue] = take
        playSample(takes[take])
    }

    private fun playSample(id: Int) {
        val g = gain(volume)
        if (g > 0f) pool.play(id, g, g, 1, 0, 1f)
    }

    /**
     * Swaps to [next]'s sounds, loading them off the main thread; the first call loads the fixed
     * sounds first. Each sound can be heard as soon as it is in, and the theme before goes on
     * playing until then. With [preview], one of the new sounds plays as soon as it is in, so the
     * new theme can be heard — as when it is picked on the Settings page. Call from the main thread.
     */
    suspend fun selectTheme(next: SfxTheme, preview: Boolean) {
        loading.withLock {
            if (next == loadedTheme) return
            // The title's first: they are heard first, a moment after the scene is built. A cue
            // cut short by a cancelled load is unloaded, and loaded whole by the next.
            for (folder in listOf(TITLE, BOOK)) {
                val cues = Sfx.entries.filter { it.folder == folder && it !in fixedIds }
                loadOff(cues, folder) { cue, byChord -> fixedIds = fixedIds + (cue to byChord) }
            }
            // The most used first, the rest in their order.
            val cues = Sfx.entries.filter { it.folder == null }.sortedBy { it !in FIRST }
            try {
                loadOff(cues, next.folder) { cue, byChord ->
                    incoming = incoming + (cue to byChord)
                    if (preview && cue == Sfx.Select) {
                        val sample = byChord[harmony() ?: Harmony.D]?.firstOrNull()
                        if (sample != null) if (sample in decoded) playSample(sample) else previewId = sample
                    }
                }
            } catch (cancelled: CancellationException) {
                // Picked over by another theme: what had come in goes, the theme before stays.
                val dropped = incoming
                incoming = emptyMap()
                withContext(NonCancellable + Dispatchers.IO) { dropped.unloadAll() }
                throw cancelled
            }
            val old = ids
            ids = incoming
            incoming = emptyMap()
            loadedTheme = next
            // The theme before goes once the new one can be heard whole — or after a while, at most.
            try {
                withTimeoutOrNull(OLD_THEME_KEPT_MS) {
                    while (!ids.values.all { byChord -> byChord.values.flatten().all(decoded::contains) }) {
                        delay(DECODE_POLL_MS)
                    }
                }
            } finally {
                withContext(NonCancellable + Dispatchers.IO) { old.unloadAll() }
            }
        }
    }

    /**
     * Loads [cues]' sounds from [folder], off the main thread, handing each cue's on to [loaded] on
     * the main thread as soon as they are loading. Loading is asynchronous: a sound is heard once the
     * pool has decoded it. Cancelled part way, the cue it was on is unloaded again.
     */
    private suspend fun loadOff(
        cues: List<Sfx>,
        folder: String,
        loaded: (Sfx, Map<Harmony, List<Int>>) -> Unit,
    ) {
        if (cues.isEmpty()) return
        // Back to the caller's thread — the main one — for each cue, keeping this load's own job.
        val main = coroutineContext[ContinuationInterceptor]!!
        withContext(Dispatchers.IO) {
            for (cue in cues) {
                val started = mutableListOf<Int>()
                val byChord =
                    try {
                        Harmony.entries.associateWith { chord ->
                            (1..cue.takes).map { take ->
                                coroutineContext.ensureActive()
                                // Gone with the app: stop as if cancelled, never as an error.
                                if (released) throw CancellationException("SoundEffects released")
                                val file = "sfx/$folder/${cue.file}_${chord.file}_$take.ogg"
                                // SoundPool keeps its own copy of the descriptor, so this one can close.
                                assets.openFd(file).use { pool.load(it, 1) }.also(started::add)
                            }
                        }
                    } catch (cancelled: CancellationException) {
                        if (!released) started.forEach(pool::unload)
                        throw cancelled
                    }
                withContext(main) { loaded(cue, byChord) }
            }
        }
    }

    private fun Map<Sfx, Map<Harmony, List<Int>>>.unloadAll() =
        values.forEach { byChord -> byChord.values.flatten().forEach(pool::unload) }

    /** Set by [release], so a load still running off the main thread stops short of the pool. */
    @Volatile private var released = false

    fun release() {
        released = true
        pool.release()
    }
}

/**
 * Every moment that makes a sound. The files are named by [file]. A cue with a [folder] of its own
 * sounds the same in every theme; the rest come from the theme's. Each comes in [takes] takes,
 * played in turn — more for a cue heard many times in a row.
 */
internal enum class Sfx(val file: String, val folder: String? = null, val takes: Int = TAKES) {
    Tap("tap"),
    Select("select"),
    ToggleOn("toggle_on"),
    ToggleOff("toggle_off"),
    PageTurn("page"),
    BookOpen("open", BOOK),
    BookClose("close", BOOK),
    Pick("pick"),
    Lift("lift"),
    Stick("stick"),
    Return("return"),
    Write("write"),
    Ink("ink"),
    Erase("erase"),
    Remove("remove"),
    Undo("undo"),
    /** A key that would write past the bottom of the page: nothing is written. */
    Limit("limit"),
    Prompt("prompt"),
    Clear("clear"),
    Discard("discard", BOOK),
    // The title's entrance (TitleIntro.kt, TitleEffects.kt) and the shelf's diaries popping in.
    TitleLetters("letters", TITLE),
    TitleDust("dust", TITLE),
    Crane("crane", TITLE, takes = 4),
    TitleFlight("flight", TITLE),
    DiaryPop("diary_pop", TITLE),
}

/** The five families of sounds. */
internal enum class SfxTheme(@StringRes val label: Int, val folder: String) {
    Paper(R.string.sfx_paper, "paper"),
    Glass(R.string.sfx_glass, "glass"),
    Wood(R.string.sfx_wood, "wood"),
    Water(R.string.sfx_water, "water"),
    Air(R.string.sfx_air, "air"),
}

/**
 * The music's four chords, sixteen seconds each in every piece, in each piece's own order (see
 * [Music.chords]). Every sound comes made over each — named by [file].
 */
internal enum class Harmony(val file: String) {
    D("d"),
    G("g"),
    Bm("bm"),
    A("a"),
}

/** The effects for the controls below; null — as in previews — plays nothing. */
internal val LocalSoundEffects = compositionLocalOf<SoundEffects?> { null }

/** How many takes a sound comes in, per chord, unless its [Sfx.takes] says otherwise. */
private const val TAKES = 2

/** Where the sounds that are the same in every theme are, under `assets/sfx/`. */
private const val BOOK = "book"
private const val TITLE = "title"

/**
 * Enough for many sounds overlapping — the title's: its letters, its dust and cranes coming in
 * one after another.
 */
private const val MAX_STREAMS = 12

/** The cues loaded first, as the ones heard most — on every control, and turning the page. */
private val FIRST = setOf(Sfx.Tap, Sfx.Select, Sfx.PageTurn, Sfx.ToggleOn, Sfx.ToggleOff)

/** How long, at most, the theme before is kept while a new one decodes; and how often that is checked. */
private const val OLD_THEME_KEPT_MS = 30_000L
private const val DECODE_POLL_MS = 200L
