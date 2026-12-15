package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import com.pico.theelectricfactory.vibelab.R
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import java.time.LocalDate
import java.time.YearMonth
import kotlin.random.Random
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "JournalStore"

/** Where the days are kept, under the app's private files. */
private const val JOURNAL_DIR = "journal"

/** How long after a change the day is written, so a burst of edits is written once. */
private const val SAVE_DELAY_MS = 500L

/** How many days either side of the open one are read ahead (see [JournalDays]). */
private const val READ_AHEAD_DAYS = 1

/**
 * The journal on disk: one JSON file per day, `journal/2026-11-03.json`, holding what is on that
 * day's spread — its text blocks, ink strokes, stickers and photos (each naming its copy under
 * `photos/`, see JournalPhotos.kt). A day with nothing on it has no file.
 *
 * A day can run over more than one sheet (a spread each, see [JournalDays.addSheet]). Its first
 * sheet is the file's own fields, as every day was before there were more; the sheets after it are
 * in `moreSheets`, each with the same fields. A blank sheet is never kept.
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
     * What was kept for [day] — its sheets, its prompt and whether the prompt is hidden — or one
     * blank sheet and no prompt if nothing was ever kept for it, or its file cannot be read.
     */
    fun load(day: LocalDate): StoredDay {
        val file = fileOf(day)
        if (!file.exists()) return StoredDay(listOf(BLANK), null, promptHidden = false)
        return runCatching {
            val json = JSONObject(file.readText())
            StoredDay(
                listOf(decode(json, photos)) + json.objects(MORE_SHEETS).map { decode(it, photos) },
                json.optString("prompt").takeIf { it.isNotEmpty() },
                promptHidden = json.optBoolean("promptHidden"),
            )
        }
            .onFailure { Log.w(TAG, "Could not read $file", it) }
            .getOrDefault(StoredDay(listOf(BLANK), null, promptHidden = false))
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
                val json = JSONObject(file.readText())
                (listOf(json) + json.objects(MORE_SHEETS)).forEach { sheet ->
                    sheet.objects("photos").forEach { named += it.getString("file") }
                }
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
     * Keeps [sheets] as [day]'s, with the [prompt] they answer and whether it is [promptHidden] — or
     * forgets the day, if they are all blank: a day with nothing on it keeps no prompt either, unless
     * the prompt is the writer's own or hidden, which were chosen for that day. A blank sheet is not
     * kept: the day reads back without it. Safe from any thread.
     */
    @Synchronized
    fun save(day: LocalDate, sheets: List<PagesSnapshot>, prompt: String, promptHidden: Boolean) {
        val file = fileOf(day)
        runCatching {
            val kept = sheets.filterNot { it.isBlank() }
            if (kept.isEmpty() && !promptHidden && JournalPrompt.ofKey(prompt) != null) {
                file.delete()
                return
            }
            dir.mkdirs()
            // Written aside and moved into place, so a crash mid-write never leaves half a day.
            val temp = File(dir, "$day.json.tmp")
            val json = encode(kept.firstOrNull() ?: BLANK).put("prompt", prompt)
            if (kept.size > 1) json.put(MORE_SHEETS, JSONArray(kept.drop(1).map(::encode)))
            if (promptHidden) json.put("promptHidden", true)
            temp.writeText(json.toString())
            if (!temp.renameTo(file)) error("Could not move $temp into place")
        }
            .onFailure { Log.w(TAG, "Could not write $file", it) }
    }
}

private val BLANK = PagesSnapshot(emptyList(), emptyList(), emptyList())

/**
 * A sheet the book was turned away from — [sheet] of [day], opened as [visit] (see
 * [JournalDays.visit]) — its pages and prompt as they were on the spread: no prompt if hidden, or if
 * it is not the day's first sheet.
 */
internal class LeftDay(
    val day: LocalDate,
    val sheet: Int,
    val sheetCount: Int,
    val visit: Int,
    val pages: PagesSnapshot,
    val prompt: String?,
)

/**
 * A day with something on it, as the book shows it: its sheets, none blank, and the prompt under
 * its date — none if hidden.
 */
internal class WrittenDay(val day: LocalDate, val sheets: List<PagesSnapshot>, val prompt: String?)

/**
 * A day as kept on disk: its sheets — always at least one — the prompt it was written to, if one
 * was kept, and whether the prompt is hidden on it.
 */
internal class StoredDay(val sheets: List<PagesSnapshot>, val prompt: String?, val promptHidden: Boolean) {
    companion object {
        /**
         * The day [JournalStore.load] reads back once [JournalStore.save] has written these: no
         * blank sheets but at least one, and no prompt for a day that keeps nothing.
         */
        fun asSaved(sheets: List<PagesSnapshot>, prompt: String, promptHidden: Boolean): StoredDay {
            val kept = sheets.filterNot { it.isBlank() }
            return if (kept.isEmpty() && !promptHidden && JournalPrompt.ofKey(prompt) != null) {
                StoredDay(listOf(BLANK), null, promptHidden = false)
            } else {
                StoredDay(kept.ifEmpty { listOf(BLANK) }, prompt.takeIf { it.isNotEmpty() }, promptHidden)
            }
        }
    }
}

/**
 * How the Month and Week pages mark a day with something on it: one of its stickers, if it has any,
 * picked at random; the start of what was written that day, if anything ([excerpt]); and [seed], for
 * whatever else they pick at random for it (its colour). The picks come from the date, so a day
 * keeps the same look every time, on either page. Every sheet of the day counts, in order.
 */
internal class DayMark(val sticker: Sticker?, val excerpt: Excerpt?, val seed: Int) {
    companion object {
        fun of(date: LocalDate, sheets: List<PagesSnapshot>): DayMark {
            val seed = date.toEpochDay().toInt()
            val stickers = sheets.flatMap { it.stickers }
            val sticker = if (stickers.isEmpty()) null else stickers[Random(seed).nextInt(stickers.size)].sticker
            // In reading order: sheet by sheet, the left page before the right, then down each page.
            val blocks =
                sheets.flatMap { sheet -> sheet.textBlocks.sortedWith(compareBy({ it.side }, { it.y }, { it.x })) }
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

internal fun PagesSnapshot.isBlank() =
    textBlocks.isEmpty() && strokes.isEmpty() && stickers.isEmpty() && photos.isEmpty()

/**
 * Which day the book is open on, which of its sheets is on the spread, and the go-between for that
 * day's pages and prompt: [open] keeps the day being left and puts the new one on the spread,
 * [openSheet] turns to another sheet of the same day, and [autosave] keeps the open day as it is
 * edited. [day] starts on today, on its first sheet.
 *
 * **Sheets.** A day starts as one sheet — a spread — and [addSheet] gives it another after its
 * last. The date's arrows step through a day's sheets before going on to the next day or back to
 * the one before ([turnForward], [turnBack]). A sheet left with nothing on either page goes as soon
 * as the book is turned away from it, if the day has another, and the sheets after it move up.
 *
 * A day's [prompt] is the one it was written to, kept with its pages — so it stays that day's even
 * if the list of prompts changes. A day with nothing kept has the one its date picks
 * ([defaultPrompt]) until [nextPrompt] moves it on, or the writer puts their own ([writePrompt]);
 * one from the list is kept once the day has something on it, their own at once. Each day can also
 * have its prompt hidden ([hidePrompt]): the bar then offers it back, and the page shows none. Only
 * the day's first sheet prints it.
 *
 * **Turning to another day never waits on the disk.** The day left is written off the main thread
 * and the day turned to is usually read already: the days either side of the open one are read
 * ahead ([readAround]), and a day left is kept as it was left. Reading and writing it there and
 * then would hold back the turn's first frame. Every write and every read off the main
 * thread goes through one queue ([disk]), in order — so a day is never read before it is written,
 * and a write never lands after one issued later for the same day ([write]).
 */
@Stable
internal class JournalDays(
    private val store: JournalStore,
    private val journal: JournalState,
    private val defaultPrompt: (LocalDate) -> String,
) {
    var day: LocalDate by mutableStateOf(LocalDate.now())
        private set

    /** One writer and reader at a time, in the order asked: see the class's notes. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val disk = Dispatchers.IO.limitedParallelism(1)

    /**
     * Where the writes are run from. Not the composition's scope: a write asked for must happen even
     * if the screen that asked has gone.
     */
    private val writes = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Days as they will read back from disk — read ahead, or left — so turning to one waits on nothing. */
    private val ready = HashMap<LocalDate, StoredDay>()

    /** Which of [ready] were only read ahead, to be let go once the book is turned well away. */
    private val readAhead = HashSet<LocalDate>()

    /**
     * The last write asked for each day ([write]), and how many times the journal was erased — set
     * on the main thread, read by the writer.
     */
    private val lastWrite = ConcurrentHashMap<LocalDate, Long>()
    private val writeCount = AtomicLong()
    @Volatile private var erasures = 0

    /** Which of the open day's sheets is on the spread, counted from 0. */
    var sheet by mutableIntStateOf(0)
        private set

    /**
     * The open day's sheets, each as it was last put away. The one on the spread lives in [journal],
     * and its slot here may be behind it: [sheetsNow] has them all as they are.
     */
    private var sheets by mutableStateOf(listOf(BLANK))

    /** How many sheets the open day has: always at least one. */
    val sheetCount: Int
        get() = sheets.size

    /**
     * Counts every sheet put on the spread, so a sheet is told from the one it follows even when a
     * blank sheet going leaves it at the same number (see [PageKey]).
     */
    var visit by mutableIntStateOf(0)
        private set

    /** The open day's prompt, if it differs from — or was kept instead of — its date's default. */
    private var keptPrompt by mutableStateOf<String?>(null)

    /** The prompt the open day is written to. */
    val prompt: String
        get() = keptPrompt ?: defaultPrompt(day)

    /** Whether the open day's prompt is hidden — on the page, and on the bar but for showing it again. */
    var promptHidden by mutableStateOf(false)
        private set

    /** The prompt the open day's first page shows under its date: none while it is hidden. */
    val shownPrompt: String?
        get() = prompt.takeUnless { promptHidden }

    init {
        show(store.load(day), atLastSheet = false)
        readAround(day)
    }

    /**
     * The sheet last turned away from, as it was on the spread then — for the page to show it going
     * (see PageTransition.kt).
     */
    var left: LeftDay? = null
        private set

    /** The open day's sheets as they are now, the one on the spread read off the pages. */
    fun sheetsNow(): List<PagesSnapshot> = sheets.toMutableList().also { it[sheet] = journal.pages() }

    /**
     * Turns the book to [next], on its first sheet — or on its last, [atLastSheet], coming back to it
     * from the day after. What is on the spread is kept as the sheet being left, first. Turned to the
     * day it is already on, it goes back to that day's first sheet.
     */
    fun open(next: LocalDate, atLastSheet: Boolean = false) {
        if (next == day) {
            openSheet(0)
            return
        }
        leave()
        val left = day
        val sheets = sheetsNow()
        ready[left] = StoredDay.asSaved(sheets, prompt, promptHidden)
        readAhead -= left
        write(left, sheets, prompt, promptHidden)
        day = next
        show(ready[next] ?: store.load(next), atLastSheet)
        readAround(next)
    }

    /**
     * Turns to the open day's sheet [index]. The sheet being left is kept as it is — unless it is
     * blank and the day has another, when it goes, and [index] is counted as the sheets stand after.
     */
    fun openSheet(index: Int) {
        if (index == sheet || index !in sheets.indices) return
        leave()
        val pages = journal.pages()
        val all = sheets.toMutableList()
        all[sheet] = pages
        var next = index
        if (pages.isBlank() && all.size > 1) {
            all.removeAt(sheet)
            if (next > sheet) next--
        }
        sheets = all
        put(next)
    }

    /** Gives the open day a blank sheet after its last, and turns to it. */
    fun addSheet() {
        sheets = sheets + BLANK
        openSheet(sheets.lastIndex)
    }

    /** The arrow after the date: the open day's next sheet, or past its last, the day after. */
    fun turnForward() {
        if (sheet < sheets.lastIndex) openSheet(sheet + 1) else open(day.plusDays(1))
    }

    /** The arrow before the date: the open day's sheet before, or from its first, the day before's last. */
    fun turnBack() {
        if (sheet > 0) openSheet(sheet - 1) else open(day.minusDays(1), atLastSheet = true)
    }

    /** Gives the open day [next] as its prompt — the prompt's refresh button. */
    fun nextPrompt(next: String) {
        keptPrompt = next
    }

    /**
     * Gives the open day the writer's own [words] as its prompt — kept as they are, in any language.
     * Nothing but blanks gives the day back the prompt its date picks.
     */
    fun writePrompt(words: String) {
        keptPrompt = words.trim().takeIf { it.isNotEmpty() }
    }

    /** Hides the open day's prompt, or shows it again. */
    fun hidePrompt(hidden: Boolean) {
        promptHidden = hidden
    }

    /** Keeps the sheet on the spread as the one being left, for the page to show it going. */
    private fun leave() {
        left = LeftDay(day, sheet, sheets.size, visit, journal.pages(), shownPrompt.takeIf { sheet == 0 })
    }

    private fun show(stored: StoredDay, atLastSheet: Boolean) {
        keptPrompt = stored.prompt
        promptHidden = stored.promptHidden
        sheets = stored.sheets.ifEmpty { listOf(BLANK) }
        put(if (atLastSheet) sheets.lastIndex else 0)
    }

    /** Puts the open day's sheet [index] on the spread. */
    private fun put(index: Int) {
        sheet = index
        visit++
        journal.open(sheets[index])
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
        val openSheets = sheetsNow()
        return withContext(disk) {
            generateSequence(from) { it.plusDays(1) }
                .takeWhile { !it.isAfter(to) }
                .mapNotNull { date ->
                    val sheets = (if (date == openDay) openSheets else store.load(date).sheets).filterNot { it.isBlank() }
                    if (sheets.isEmpty()) null else date to DayMark.of(date, sheets)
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
        val openSheets = sheetsNow()
        val openPrompt = shownPrompt
        return withContext(disk) {
            (store.days() + openDay).distinct().sorted().mapNotNull { date ->
                val written =
                    if (date == openDay) WrittenDay(date, openSheets.filterNot { it.isBlank() }, openPrompt)
                    else
                        store.load(date).let {
                            WrittenDay(
                                date,
                                it.sheets.filterNot { sheet -> sheet.isBlank() },
                                if (it.promptHidden) null else it.prompt ?: defaultPrompt(date),
                            )
                        }
                written.takeUnless { it.sheets.isEmpty() }
            }
        }
    }

    /**
     * Erases the whole journal — every day, on disk and on the spread — and opens on today, blank.
     * There is no undoing it.
     */
    fun eraseAll() {
        // Nothing written or read before this may come back after it.
        erasures++
        ready.clear()
        readAhead.clear()
        store.eraseAll()
        day = LocalDate.now()
        show(StoredDay(listOf(BLANK), null, promptHidden = false), atLastSheet = false)
    }

    /**
     * Clears away the photo copies no day uses any more — taken off a page, or never kept — once, at
     * launch: Undo can bring a photo back only within a session. Off the main thread.
     */
    suspend fun sweepPhotos() {
        val since = System.currentTimeMillis()
        val onSpread = sheetsNow().flatMap { it.photos }.map { it.file }.toSet()
        withContext(disk) { store.sweepPhotos(onSpread, since) }
    }

    /** Writes the open day as it is now. On the calling thread: for leaving a day or the app. */
    fun keep() {
        // Any write still queued for this day is older than this one, and must not land after it.
        lastWrite[day] = writeCount.incrementAndGet()
        store.save(day, sheetsNow(), prompt, promptHidden)
    }

    /**
     * Writes [sheets] as [target]'s, off the main thread, in turn with every other write and read —
     * unless another write has been asked for that day since, or the journal erased, by the time its
     * turn comes.
     */
    private fun write(target: LocalDate, sheets: List<PagesSnapshot>, prompt: String, promptHidden: Boolean) {
        val mine = writeCount.incrementAndGet()
        lastWrite[target] = mine
        val erased = erasures
        writes.launch {
            withContext(disk) {
                if (lastWrite[target] == mine && erasures == erased) store.save(target, sheets, prompt, promptHidden)
            }
        }
    }

    /**
     * Reads the days either side of [at] ahead, off the main thread, into [ready] — unless one is
     * there already: a day left is as it was left, newer than its file may yet be. Days read ahead
     * and since left far behind are let go.
     */
    private fun readAround(at: LocalDate) {
        val far = readAhead.filter { abs(it.toEpochDay() - at.toEpochDay()) > READ_AHEAD_DAYS }
        ready -= far.toSet()
        readAhead -= far.toSet()
        for (offset in 1..READ_AHEAD_DAYS) {
            for (other in listOf(at.minusDays(offset.toLong()), at.plusDays(offset.toLong()))) {
                if (other in ready) continue
                val erased = erasures
                writes.launch {
                    val read = withContext(disk) { store.load(other) }
                    if (other !in ready && erasures == erased) {
                        ready[other] = read
                        readAhead += other
                    }
                }
            }
        }
    }

    /**
     * Writes the open day [SAVE_DELAY_MS] after each change, off the main thread, for as long as it
     * runs. Each write goes to the day the change was made on, even if the book has been turned since.
     */
    suspend fun autosave() {
        snapshotFlow { SavedDay(day, sheetsNow(), prompt, promptHidden) }
            // What was just loaded needs no writing back.
            .drop(1)
            .collectLatest { saved ->
                delay(SAVE_DELAY_MS)
                write(saved.day, saved.sheets, saved.prompt, saved.promptHidden)
            }
    }
}

/** What [JournalDays.autosave] writes, as it was when the change was made. */
private data class SavedDay(
    val day: LocalDate,
    val sheets: List<PagesSnapshot>,
    val prompt: String,
    val promptHidden: Boolean,
)

// ---------------------------------------------------------------------------------------------
// The file format
// ---------------------------------------------------------------------------------------------

/** 2: a day can hold more sheets, in [MORE_SHEETS]. A version 1 day reads as one sheet, as it was. */
private const val FORMAT_VERSION = 2

/** A day's sheets after the first, each with the fields of a day; absent for a day of one sheet. */
private const val MORE_SHEETS = "moreSheets"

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
                        .put("width", block.width.toDouble())
                        .put("alignment", block.alignment.name)
                        .put("autoWidth", block.autoWidth)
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
                        .put("size", placed.size.name)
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
                    // Absent from a day saved before blocks had them: as every block was then.
                    width = o.optDouble("width", TEXT_BLOCK_WIDTH.toDouble()).toFloat(),
                    alignment = enumOrNull<TextAlignment>(o.optString("alignment")) ?: TextAlignment.Left,
                    autoWidth = o.optBoolean("autoWidth", false),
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
                    // Days saved before stickers had sizes hold the one size there was.
                    size = enumOrNull<StickerSize>(o.optString("size")) ?: StickerSize.M,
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

/**
 * Stickers taken off their sheet, by the key days were saved with: no longer offered, but still
 * drawn — and saved again under the same key — on the days that hold them. A sticker moved to
 * another sheet maps to where it is now, and is saved under its new key from then on.
 */
private val RETIRED_STICKERS: Map<String, Sticker> =
    mapOf(
        "Ribbons/Wing" to Sticker("Wing", R.drawable.sticker_ribbon_wing, R.string.sticker_wing),
        "Wellness/Yoga" to Sticker("Yoga", R.drawable.sticker_wellness_yoga_hand, R.string.sticker_yoga_hand),
        "Wellness/Fresh Air" to Sticker("Fresh Air", R.drawable.sticker_wellness_fresh_air, R.string.sticker_fresh_air),
        "Hobbies/Microphone" to Sticker("Microphone", R.drawable.sticker_hobby_microphone, R.string.sticker_microphone),
        "Washi/Ticket Stub" to STICKERS_BY_KEY.getValue("Hobbies/Ticket Stub"),
    )

private fun stickerByKey(key: String): Sticker? = STICKERS_BY_KEY[key] ?: RETIRED_STICKERS[key]

private fun stickerKeyOf(sticker: Sticker): String? =
    (STICKERS_BY_KEY.entries + RETIRED_STICKERS.entries).firstOrNull { it.value == sticker }?.key
