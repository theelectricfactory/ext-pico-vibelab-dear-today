package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "JournalStore"

/** Where the days are kept, under the app's private files. */
private const val JOURNAL_DIR = "journal"

/** How long after a change the day is written, so a burst of edits is written once. */
private const val SAVE_DELAY_MS = 500L

/**
 * The journal on disk: one JSON file per day, `journal/2026-11-03.json`, holding what is on that
 * day's spread — its text blocks, ink strokes, stickers and photos (each naming its copy under
 * `photos/`, see JournalPhotos.kt). A day with nothing on it has no file.
 *
 * Positions are stored as they are kept, in page fractions, so a day reads back the same on any
 * panel size. Stickers are stored by sheet and name ("Celestial/Moon"): their drawable ids change
 * from build to build. Anything a file names that the app no longer has is skipped.
 */
internal class JournalStore(context: Context) {
    private val dir = File(context.applicationContext.filesDir, JOURNAL_DIR)

    /** The copies of the photos the days name (see JournalPhotos.kt). */
    private val photos = photoDir(context)

    private fun fileOf(day: LocalDate) = File(dir, "$day.json")

    /**
     * What was kept for [day] — its pages and its prompt — or blank pages and no prompt if nothing
     * was ever kept for it, or its file cannot be read.
     */
    fun load(day: LocalDate): StoredDay {
        val file = fileOf(day)
        if (!file.exists()) return StoredDay(BLANK, null)
        return runCatching {
            val json = JSONObject(file.readText())
            StoredDay(decode(json, photos), json.optString("prompt").takeIf { it.isNotEmpty() })
        }
            .onFailure { Log.w(TAG, "Could not read $file", it) }
            .getOrDefault(StoredDay(BLANK, null))
    }

    /**
     * Deletes every photo copy no day names, nor [keep] — the photos on the spread now, which may not
     * be written yet. Only copies made before [before] go: a photo added while this runs is never
     * taken. If any day cannot be read, nothing is deleted — its photos would look unused. Safe from
     * any thread.
     */
    @Synchronized
    fun sweepPhotos(keep: Set<String>, before: Long) {
        runCatching {
            val named = keep.toMutableSet()
            dir.listFiles().orEmpty().filter { it.extension == "json" }.forEach { file ->
                JSONObject(file.readText()).objects("photos").forEach { named += it.getString("file") }
            }
            photos.listFiles().orEmpty()
                .filter { it.name !in named && it.lastModified() < before }
                .forEach { it.delete() }
        }
            .onFailure { Log.w(TAG, "Could not sweep the unused photos", it) }
    }

    /** Every day with something kept, in order. Safe from any thread. */
    fun days(): List<LocalDate> =
        dir.listFiles()
            .orEmpty()
            // A day half-written (`.json.tmp`) is not one yet.
            .filter { it.extension == "json" }
            .mapNotNull { runCatching { LocalDate.parse(it.nameWithoutExtension) }.getOrNull() }
            .sorted()

    /** Forgets every day ever kept. Safe from any thread. */
    @Synchronized
    fun eraseAll() {
        runCatching {
            dir.listFiles()?.forEach { it.delete() }
            photos.deleteRecursively()
        }
            .onFailure { Log.w(TAG, "Could not erase $dir", it) }
    }

    /**
     * Keeps [pages] as [day]'s, with the [prompt] they answer — or forgets the day, if they are
     * blank: a day with nothing on it keeps no prompt either. Safe from any thread.
     */
    @Synchronized
    fun save(day: LocalDate, pages: PagesSnapshot, prompt: String) {
        val file = fileOf(day)
        runCatching {
            if (pages.isBlank()) {
                file.delete()
                return
            }
            dir.mkdirs()
            // Written aside and moved into place, so a crash mid-write never leaves half a day.
            val temp = File(dir, "$day.json.tmp")
            temp.writeText(encode(pages).put("prompt", prompt).toString())
            if (!temp.renameTo(file)) error("Could not move $temp into place")
        }
            .onFailure { Log.w(TAG, "Could not write $file", it) }
    }
}

private val BLANK = PagesSnapshot(emptyList(), emptyList(), emptyList())

/** A day the book was turned away from: its pages and prompt as they were on the spread. */
internal class LeftDay(val day: LocalDate, val pages: PagesSnapshot, val prompt: String)

/** A day with something on it, as the book shows it: its pages, and the prompt under its date. */
internal class WrittenDay(val day: LocalDate, val pages: PagesSnapshot, val prompt: String)

/** A day as kept on disk: its pages, and the prompt it was written to, if one was kept. */
internal class StoredDay(val pages: PagesSnapshot, val prompt: String?)

/**
 * How the Month and Week pages mark a day with something on it: one of its stickers, if it has any,
 * picked at random; the start of what was written that day, if anything ([excerpt]); and [seed], for
 * whatever else they pick at random for it (its colour). The picks come from the date, so a day
 * keeps the same look every time, on either page.
 */
internal class DayMark(val sticker: Sticker?, val excerpt: Excerpt?, val seed: Int) {
    companion object {
        fun of(date: LocalDate, pages: PagesSnapshot): DayMark {
            val seed = date.toEpochDay().toInt()
            val stickers = pages.stickers
            val sticker = if (stickers.isEmpty()) null else stickers[Random(seed).nextInt(stickers.size)].sticker
            // In reading order: the left page before the right, then down each page.
            val blocks = pages.textBlocks.sortedWith(compareBy({ it.side }, { it.y }, { it.x }))
            val excerpt =
                blocks.firstOrNull()?.let { first ->
                    Excerpt(
                        text = blocks.joinToString("  ") { it.text.trim().replace('\n', ' ') },
                        handwriting = first.handwriting,
                        ink = first.ink,
                    )
                }
            return DayMark(sticker, excerpt, seed)
        }
    }
}

/** What a day says, all its writing run together, shown in the hand and ink it starts in. */
internal class Excerpt(val text: String, val handwriting: Handwriting, val ink: Ink)

private fun PagesSnapshot.isBlank() =
    textBlocks.isEmpty() && strokes.isEmpty() && stickers.isEmpty() && photos.isEmpty()

/**
 * Which day the book is open on, and the go-between for that day's pages and prompt: [open] keeps
 * the day being left and puts the new one on the spread, and [autosave] keeps the open day as it is
 * edited. [day] starts on today.
 *
 * A day's [prompt] is the one it was written to, kept with its pages — so it stays that day's even
 * if the list of prompts changes. A day with nothing kept has the one its date picks
 * ([defaultPrompt]) until [nextPrompt] moves it on; it is kept once the day has something on it.
 */
@Stable
internal class JournalDays(
    private val store: JournalStore,
    private val journal: JournalState,
    private val defaultPrompt: (LocalDate) -> String,
) {
    var day: LocalDate by mutableStateOf(LocalDate.now())
        private set

    /** The open day's prompt, if it differs from — or was kept instead of — its date's default. */
    private var keptPrompt by mutableStateOf<String?>(null)

    /** The prompt the open day is written to. */
    val prompt: String
        get() = keptPrompt ?: defaultPrompt(day)

    init {
        show(store.load(day))
    }

    /**
     * The day last turned away from, as it was on the spread then — for the page to show it going
     * (see PageTransition.kt).
     */
    var left: LeftDay? = null
        private set

    /** Turns the book to [next]: what is on the spread is kept as the day being left, first. */
    fun open(next: LocalDate) {
        if (next == day) return
        left = LeftDay(day, journal.pages(), prompt)
        keep()
        day = next
        show(store.load(next))
    }

    /** Gives the open day [next] as its prompt — the prompt's refresh button. */
    fun nextPrompt(next: String) {
        keptPrompt = next
    }

    private fun show(stored: StoredDay) {
        journal.open(stored.pages)
        keptPrompt = stored.prompt
    }

    /**
     * The days of [month] that have something on their pages, each with how the calendar marks it.
     * The open day is read as it is on the spread, the rest from disk, off the main thread.
     */
    suspend fun marks(month: YearMonth): Map<LocalDate, DayMark> =
        marks(month.atDay(1), month.atEndOfMonth())

    /** As [marks] for a month, for the days [from] to [to], both included — a week. */
    suspend fun marks(from: LocalDate, to: LocalDate): Map<LocalDate, DayMark> {
        val openDay = day
        val openPages = journal.pages()
        return withContext(Dispatchers.IO) {
            generateSequence(from) { it.plusDays(1) }
                .takeWhile { !it.isAfter(to) }
                .mapNotNull { date ->
                    val pages = if (date == openDay) openPages else store.load(date).pages
                    if (pages.isBlank()) null else date to DayMark.of(date, pages)
                }
                .toMap()
        }
    }

    /**
     * Every day with something on its pages, in order, each with the prompt it shows — for saving
     * the diary whole. The open day is read as it is on the spread, the rest from disk, off the main
     * thread.
     */
    suspend fun everyDay(): List<WrittenDay> {
        val openDay = day
        val openPages = journal.pages()
        val openPrompt = prompt
        return withContext(Dispatchers.IO) {
            (store.days() + openDay).distinct().sorted().mapNotNull { date ->
                val written =
                    if (date == openDay) WrittenDay(date, openPages, openPrompt)
                    else store.load(date).let { WrittenDay(date, it.pages, it.prompt ?: defaultPrompt(date)) }
                written.takeUnless { it.pages.isBlank() }
            }
        }
    }

    /**
     * Erases the whole journal — every day, on disk and on the spread — and opens on today, blank.
     * There is no undoing it.
     */
    fun eraseAll() {
        store.eraseAll()
        day = LocalDate.now()
        show(StoredDay(BLANK, null))
    }

    /**
     * Clears away the photo copies no day uses any more — taken off a page, or never kept — once, at
     * launch: Undo can bring a photo back only within a session. Off the main thread.
     */
    suspend fun sweepPhotos() {
        val since = System.currentTimeMillis()
        val onSpread = journal.photos.map { it.file }.toSet()
        withContext(Dispatchers.IO) { store.sweepPhotos(onSpread, since) }
    }

    /** Writes the open day as it is now. On the calling thread: for leaving a day or the app. */
    fun keep() {
        store.save(day, journal.pages(), prompt)
    }

    /**
     * Writes the open day [SAVE_DELAY_MS] after each change, off the main thread, for as long as it
     * runs. Each write goes to the day the change was made on, even if the book has been turned since.
     */
    suspend fun autosave() {
        snapshotFlow { Triple(day, journal.pages(), prompt) }
            // What was just loaded needs no writing back.
            .drop(1)
            .collectLatest { (onDay, pages, onPrompt) ->
                delay(SAVE_DELAY_MS)
                withContext(Dispatchers.IO) { store.save(onDay, pages, onPrompt) }
            }
    }
}

// ---------------------------------------------------------------------------------------------
// The file format
// ---------------------------------------------------------------------------------------------

private const val FORMAT_VERSION = 1

private fun encode(pages: PagesSnapshot): JSONObject =
    JSONObject()
        .put("version", FORMAT_VERSION)
        .put(
            "textBlocks",
            JSONArray(
                pages.textBlocks.map { block ->
                    JSONObject()
                        .put("id", block.id)
                        .put("x", block.x.toDouble())
                        .put("y", block.y.toDouble())
                        .put("text", block.text)
                        .put("handwriting", block.handwriting.name)
                        .put("ink", block.ink.name)
                        .put("size", block.size.name)
                        .put("rotation", block.rotation.toDouble())
                }
            ),
        )
        .put(
            "strokes",
            JSONArray(
                pages.strokes.map { stroke ->
                    JSONObject()
                        .put("id", stroke.id)
                        .put("ink", stroke.ink.name)
                        .put("nib", stroke.nib.name)
                        .put("medium", stroke.medium.name)
                        // Flat x, y pairs: a stroke can hold hundreds of points.
                        .put(
                            "points",
                            JSONArray(stroke.points.flatMap { listOf(it.x.toDouble(), it.y.toDouble()) }),
                        )
                }
            ),
        )
        .put(
            "stickers",
            JSONArray(
                pages.stickers.mapNotNull { placed ->
                    val key = stickerKeyOf(placed.sticker) ?: return@mapNotNull null
                    JSONObject()
                        .put("id", placed.id)
                        .put("sticker", key)
                        .put("x", placed.x.toDouble())
                        .put("y", placed.y.toDouble())
                        .put("rotation", placed.rotation.toDouble())
                }
            ),
        )
        .put(
            "photos",
            JSONArray(
                pages.photos.map { photo ->
                    JSONObject()
                        .put("id", photo.id)
                        .put("file", photo.file)
                        .put("aspect", photo.aspect.toDouble())
                        .put("x", photo.x.toDouble())
                        .put("y", photo.y.toDouble())
                        .put("size", photo.size.name)
                        .put("frame", photo.frame.name)
                        .put("rotation", photo.rotation.toDouble())
                }
            ),
        )

/** The day in [json]; its photos' copies are in [photoDir], and one whose copy is gone is skipped. */
private fun decode(json: JSONObject, photoDir: File): PagesSnapshot =
    PagesSnapshot(
        textBlocks =
            json.objects("textBlocks").mapNotNull { o ->
                TextBlock(
                    id = o.getInt("id"),
                    x = o.getDouble("x").toFloat(),
                    y = o.getDouble("y").toFloat(),
                    text = o.getString("text"),
                    handwriting = enumOrNull<Handwriting>(o.optString("handwriting")) ?: return@mapNotNull null,
                    ink = enumOrNull<Ink>(o.optString("ink")) ?: return@mapNotNull null,
                    size = enumOrNull<TextSize>(o.optString("size")) ?: return@mapNotNull null,
                    rotation = o.optDouble("rotation", 0.0).toFloat(),
                )
            },
        strokes =
            json.objects("strokes").mapNotNull { o ->
                val flat = o.getJSONArray("points")
                InkStroke(
                    id = o.getInt("id"),
                    points =
                        (0 until flat.length() / 2).map { i ->
                            Offset(flat.getDouble(2 * i).toFloat(), flat.getDouble(2 * i + 1).toFloat())
                        },
                    ink = enumOrNull<Ink>(o.optString("ink")) ?: return@mapNotNull null,
                    nib = enumOrNull<Nib>(o.optString("nib")) ?: return@mapNotNull null,
                    // Days kept before there were media were all drawn in pen.
                    medium = enumOrNull<Medium>(o.optString("medium")) ?: Medium.Pen,
                )
            },
        stickers =
            json.objects("stickers").mapNotNull { o ->
                PlacedSticker(
                    id = o.getInt("id"),
                    sticker = stickerByKey(o.optString("sticker")) ?: return@mapNotNull null,
                    x = o.getDouble("x").toFloat(),
                    y = o.getDouble("y").toFloat(),
                    rotation = o.optDouble("rotation", 0.0).toFloat(),
                )
            },
        photos =
            json.objects("photos").mapNotNull { o ->
                val file = o.getString("file")
                if (!File(photoDir, file).exists()) return@mapNotNull null
                PlacedPhoto(
                    id = o.getInt("id"),
                    file = file,
                    aspect = o.getDouble("aspect").toFloat(),
                    x = o.getDouble("x").toFloat(),
                    y = o.getDouble("y").toFloat(),
                    size = enumOrNull<PhotoSize>(o.optString("size")) ?: PhotoSize.M,
                    frame = enumOrNull<PhotoFrame>(o.optString("frame")) ?: PhotoFrame.Instant,
                    rotation = o.optDouble("rotation", 0.0).toFloat(),
                )
            },
    )

private fun JSONObject.objects(name: String): List<JSONObject> {
    val array = optJSONArray(name) ?: return emptyList()
    return (0 until array.length()).map { array.getJSONObject(it) }
}

private inline fun <reified E : Enum<E>> enumOrNull(name: String): E? =
    enumValues<E>().firstOrNull { it.name == name }

/** Every sticker on every sheet, by "Sheet/Name" — names alone repeat across sheets. */
private val STICKERS_BY_KEY: Map<String, Sticker> =
    StickerTheme.entries
        .flatMap { theme -> theme.stickers.map { "${theme.name}/${it.name}" to it } }
        .toMap()

private fun stickerByKey(key: String): Sticker? = STICKERS_BY_KEY[key]

private fun stickerKeyOf(sticker: Sticker): String? =
    STICKERS_BY_KEY.entries.firstOrNull { it.value == sticker }?.key
