package com.pico.theelectricfactory.vibelab.content

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import java.time.LocalDate
import java.time.YearMonth
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animate
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import com.pico.theelectricfactory.vibelab.R
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.geometry.Offset3D
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.compose.ui.unit.Dp
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialScaleGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialPointerEvent
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.pico.spatial.ui.foundation.content.attachmentPanelComponent
import com.pico.spatial.ui.foundation.content.panelSize
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator

/**
 * The app's root 3D content: the title, the book (MyScene's diary, placed in the Spatial Editor),
 * the shelf of diaries to pick it from, and the panels around it —
 * the prompt bar above, the tool dock on the left, the tool panel on the right, and the hint below.
 * The day's prompt is also written on the Today page itself, under its date; the bar is where it is
 * swapped for another.
 *
 * The panel pattern: `attachments` declares each panel with an `id`, `initial` looks the same `id`
 * back up as an entity, places it, and adds it to the scene. The `id` is the only link between the
 * two lambdas. Positions are in **meters**, and an [AttachmentPanel] declared without a `size` wraps
 * its content, so a panel's real size comes from Compose.
 *
 * State lives here and the panels stay stateless.
 */
@Composable
fun HomeVolume() {
    // The Spatial Editor scene (`:editor-asset`, MyScene), whose diary is the book.
    var scene by remember { mutableStateOf<Entity?>(null) }

    // The tool, the Write settings and what is on the pages — shared with the page panels.
    val journal = remember { JournalState() }
    var stickerTheme by remember { mutableStateOf(StickerTheme.Celestial) }

    // Panels are laid out in dp but placed in meters. Every offset below is derived from the panel
    // widths in PanelStyle.kt and the book's size, so changing either keeps the layout flush.
    //
    // The scale is read in a scope of its own (PhysicalScale): the SDK hands the converter down anew
    // at each step of the book — growing, opening — with the same scale, and read here, each new one
    // would recompose every panel. Only a change of scale reaches here.
    val metersPerDp = remember { mutableFloatStateOf(Float.NaN) }
    PhysicalScale { metersPerDp.floatValue = it }
    fun meters(dp: Dp) = dp.value * metersPerDp.floatValue
    // A length in meters as dp, for the panels' sizes. Never `panelSize(…, LengthUnit.Meters)` here:
    // it reads the SDK's length converter, and as it returns a value its read is HomeVolume's own —
    // so each new converter (the book growing, opening) would recompose HomeVolume, and every panel with it.
    fun dps(meters: Float) = (meters / metersPerDp.floatValue).dp
    val gap = meters(PANEL_GAP)
    val bookRight = BOOK_CENTER.x + BOOK_WIDTH / 2
    val bookTop = BOOK_CENTER.y + BOOK_HEIGHT / 2
    val bookBottom = BOOK_CENTER.y - BOOK_HEIGHT / 2
    // The side panels turn in towards the user around their centre, and come forward by as much as
    // that pushes their inner edge back, so the edge next to the book stays at the book's depth.
    val sideLift = sin(Math.toRadians(SIDE_PANEL_YAW.toDouble())).toFloat()
    val panelPositions =
        mapOf(
            TOOL_DOCK_ID to
                Vector3(
                    BOOK_CENTER.x - BOOK_WIDTH / 2 - gap - meters(TOOL_DOCK_WIDTH) / 2,
                    BOOK_CENTER.y,
                    meters(TOOL_DOCK_WIDTH) / 2 * sideLift,
                ),
            TOOL_PANEL_ID to
                Vector3(
                    bookRight + gap + meters(TOOL_PANEL_WIDTH) / 2,
                    BOOK_CENTER.y,
                    meters(TOOL_PANEL_WIDTH) / 2 * sideLift,
                ),
            PROMPT_ID to Vector3(BOOK_CENTER.x, bookTop + gap + PROMPT_HALF_HEIGHT, 0f),
            HINT_ID to Vector3(BOOK_CENTER.x, bookBottom - gap - HINT_DROP, HINT_FORWARD),
        )
    // Degrees around Y. Positive turns a panel's face towards +X, so the left one turns right.
    val panelYaws =
        mapOf(TOOL_DOCK_ID to SIDE_PANEL_YAW, TOOL_PANEL_ID to -SIDE_PANEL_YAW)

    // The shelf of small diaries waits for the title: large in the middle while its cranes come in,
    // then shrinking to its place over the book, and only then do the diaries pop in. Picking one
    // grows it into the diary's place, where the real diary takes over and opens, and the panels
    // follow.
    var diaryVisible by remember { mutableStateOf(false) }
    var bookState by remember { mutableStateOf(BookState.Choosing) }
    val picker = remember { DiaryPicker() }
    val coverTextures = remember { DiaryCoverTextures() }
    // The diary's entrance in 3D (InkBloomPanel.kt): a watercolour bloom it grows out of as it is
    // picked. And its exit, when erased (DiaryErase.kt): the dust it spins away into.
    val whirl = remember { DustWhirl() }
    var bloomEntity by remember { mutableStateOf<Entity?>(null) }
    val bloomSpread = remember { mutableFloatStateOf(0f) }
    val bloomDry = remember { mutableFloatStateOf(0f) }
    // The bloom's slow noise for each cover and the paper's fibre, baked once (PaperShaders.kt) so
    // the bloom costs a few samples a pixel rather than thirty-odd noises — by its seed.
    val bakedBlooms = remember { mutableStateMapOf<Float, BakedWatercolourBloom>() }
    // Dressing the shelf in its covers, while their textures load; stopped by a pick.
    var dressing by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var panels by remember { mutableStateOf<Map<String, Entity>>(emptyMap()) }
    // The title (TitleIntro.kt), taken out of the scene once it loads, and its cranes.
    var title by remember { mutableStateOf<Title?>(null) }
    val titleCranes = remember { TitleCranes() }
    var titleFlight by remember { mutableStateOf<Job?>(null) }
    var titleFollowsZoom by remember { mutableStateOf(false) }
    var titleEffects by remember { mutableStateOf<TitleEffects?>(null) }
    val diaryAnimator = remember { DiaryAnimator() }

    // The see-through panels that lie on the open pages — see JournalPages.kt: on each page a flat
    // one and a few strips along the gutter's curve, each sized in meters to its stretch of paper;
    // hung on the page entities in `initial`, once the diary is loaded.
    val pagePanels = PageSide.entries.flatMap { EDITOR_PAGE_PLACEMENT.panels(it) }
    var pageSurfaces by remember { mutableStateOf<Map<PageSide, Entity>>(emptyMap()) }

    // The index tabs on the book's edge: a toggle group, always exactly one selected. The diary
    // opens on Today. Hung on the diary in `initial`, once it is loaded.
    var diaryTabs by remember { mutableStateOf<DiaryTabs?>(null) }

    // A two-handed pinch on the open book scales it; the panels around it make room (see
    // DiaryZoom.kt). The grip is what the pinch takes hold of, around the page panels.
    var diaryZoom by remember { mutableStateOf<DiaryZoom?>(null) }
    var bookGrip by remember { mutableStateOf<Entity?>(null) }
    // The closed cover's tap target. Off once the book opens: left where the closed cover was, it
    // would only get in the way of rays meant for the pages.
    var coverTarget by remember { mutableStateOf<Entity?>(null) }
    // A two-handed pinch that lands on the pages — as gaze-pinch always does, looking at them —
    // zooms the book too, and is kept from writing or drawing there (see PagePinch.kt).
    val pagePinch = remember {
        PagePinch(
            zoom = { diaryZoom?.zoom ?: 1f },
            onAim = { zoom -> if (bookState == BookState.Open) diaryZoom?.aim(zoom) },
            onSettle = { diaryZoom?.settle() },
        )
    }
    var selectedTab by remember { mutableStateOf(DiaryTab.Today) }
    // The day the book is open on, and its pages kept on disk — each day its own (JournalStore.kt).
    // The Today tab shows it, stepped with the arrows by its date; on any other day the Today tab
    // is not lit, and tapping it comes back to today.
    // Each day's prompt, written under its date and on the prompt bar, is picked by its date until
    // the bar's "New prompt" moves it on, or the writer puts their own — and kept with the day's
    // pages. The bar can also hide it, for that day alone.
    val days = remember {
        JournalDays(JournalStore(context), journal) { day ->
            JournalPrompt.entries[day.toEpochDay().mod(JournalPrompt.entries.size)].key
        }
    }
    fun nextPrompt() {
        val prompts = JournalPrompt.entries
        val at = prompts.indexOfFirst { it.key == days.prompt }
        days.nextPrompt(prompts[(at + 1).mod(prompts.size)].key)
    }
    LaunchedEffect(days) { days.autosave() }
    LaunchedEffect(days) { days.sweepPhotos() }

    // The Photos panel's gallery (PhotoGallery.kt): the headset's photos, read again each time the
    // panel comes up, or the leave to see them changes. The leave is asked the first time the panel
    // shows without it, and again from its button. A photo tapped is copied into the diary
    // (JournalPhotos.kt) and mounted on the open day's right page.
    var photoAccess by remember { mutableStateOf(readPhotoAccess(context)) }
    var gallery by remember { mutableStateOf(Gallery.Empty) }
    // Read at least once with leave: until then an empty gallery says nothing.
    var galleryRead by remember { mutableStateOf(false) }
    var photoAlbum by remember { mutableStateOf<Long?>(null) }
    var photosAsked by remember { mutableStateOf(false) }
    // The user said no, this run of the app; and no in a way the system will not ask again — twice,
    // or "don't ask again" — so only the system's settings can give it now.
    var photosRefused by remember { mutableStateOf(false) }
    var photosBlocked by remember { mutableStateOf(false) }
    val photoPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            photoAccess = readPhotoAccess(context)
            photosRefused = photoAccess == PhotoAccess.None
            photosBlocked = photosRefused && !photosAskable(context)
        }
    fun askForPhotos() {
        if (photosBlocked) {
            openAppSettings(context)
            return
        }
        photosAsked = true
        runCatching { photoPermission.launch(PHOTO_PERMISSIONS) }
            .onFailure { Log.w(TAG, "Could not ask for the photos", it) }
    }
    // The effects below read what they follow in snapshotFlow, never as LaunchedEffect keys: a key is
    // read in HomeVolume's own composition, so each change — a tool picked, a tab, a day turned, a
    // slider moved — would recompose HomeVolume and every panel with it. collectLatest where the
    // effect suspends: a new value cancels the one under way.
    LaunchedEffect(Unit) { snapshotFlow { journal.tool to photoAccess }.collectLatest { (tool, _) ->
        if (tool != JournalTool.Photos) return@collectLatest
        // Asked again on coming back: the leave may have been changed in the system's settings.
        photoAccess = readPhotoAccess(context)
        if (photoAccess == PhotoAccess.None) {
            if (!photosAsked) askForPhotos()
            return@collectLatest
        }
        gallery = loadGallery(context)
        galleryRead = true
        if (photoAlbum != null && gallery.albums.none { it.id == photoAlbum }) photoAlbum = null
    } }
    fun pickPhoto(uri: Uri) {
        scope.launch {
            val photo = importPhoto(context, uri) ?: return@launch
            journal.addPhoto(photo.file, photo.aspect)
        }
    }

    // The month the Month tab shows — this one whenever the tab is tapped — and which of its days
    // have something on their pages, read again each time the calendar comes up.
    var shownMonth by remember { mutableStateOf(YearMonth.now()) }
    val monthMarks by
        produceState(emptyMap<LocalDate, DayMark>(), shownMonth, selectedTab) {
            if (selectedTab == DiaryTab.Month) value = days.marks(shownMonth)
        }

    // The same for the Week tab: the week it shows, by its Monday, and its days' marks.
    var shownWeek by remember { mutableStateOf(mondayOf(LocalDate.now())) }
    val weekMarks by
        produceState(emptyMap<LocalDate, DayMark>(), shownWeek, selectedTab) {
            if (selectedTab == DiaryTab.Week) value = days.marks(shownWeek, shownWeek.plusDays(6))
        }

    // What the Settings tab sets — the paper colour, the audio switches — kept across launches.
    val settings = remember { DiarySettings(context) }
    // Every word on the panels and pages, in the language picked on the Settings page — read as
    // state, so the page panels, composing apart, follow a new pick as the SpatialView does.
    val strings by remember { derivedStateOf { AppStrings(context, settings.language) } }
    // The Write panel offers each language only the hands that write it: the pen follows a new pick.
    LaunchedEffect(Unit) { snapshotFlow { settings.language }.collect(journal::selectLanguage) }

    // The tour (Tutorial.kt): its centred card and its callout, placed apart from `panels` — the
    // zoom moves those along the book's edges, while the callout is placed after whatever it points
    // at. Measured as laid out, in meters: the callout, to put its arrow's tip where it points, and
    // the side panels, to stand it on top of them.
    val tour = remember { Tour() }
    var tourPanels by remember { mutableStateOf<Map<String, Entity>>(emptyMap()) }
    var calloutSize by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    val panelHeights = remember { mutableStateMapOf<String, Float>() }

    // Baked at startup, off the main thread, on the GPU — tens of milliseconds a map: the fibre, then last
    // time's cover, the one opened straight away, then the others. A pick before its cover is baked
    // works its bloom out whole, as it always did.
    LaunchedEffect(Unit) {
        val dpPerMeter = 1f / meters(1.dp)
        val width = BLOOM_WIDTH_METERS * dpPerMeter
        val height = BLOOM_HEIGHT_METERS * dpPerMeter
        // A map that cannot be baked leaves the bloom worked out whole: nothing is lost but the saving.
        fun <T> baked(what: String, bake: () -> T): T? =
            runCatching(bake).onFailure { Log.w(TAG, "Could not bake the bloom's $what", it) }.getOrNull()
        val fibre = withContext(Dispatchers.Default) { baked("fibre") { bakeBloomFibre(width, height) } }
            ?: return@LaunchedEffect
        val grain = withContext(Dispatchers.Default) { baked("granules") { bakeBloomGrain() } }
            ?: return@LaunchedEffect
        val seeds = (listOf(settings.cover) + DiaryCover.entries).map(::bloomSeed).distinct()
        seeds.forEach { seed ->
            // Its shader made here too, off the main thread, rather than as the panel first needs it.
            val bloom =
                withContext(Dispatchers.Default) {
                    baked("noise") { BakedWatercolourBloom(BakedBloom(bakeBloomField(width, height, seed), fibre, grain)) }
                } ?: return@forEach
            bakedBlooms[seed] = bloom
        }
    }
    // The Settings page's "Erase all" is waiting for a yes on the right page.
    var confirmingErase by remember { mutableStateOf(false) }
    // Its "Close the app" is waiting for a yes, the same way.
    var confirmingExit by remember { mutableStateOf(false) }
    val spatialNavigator = LocalSpatialNavigator.current
    // The Settings page's "Save as PDF": what its button says, and the note it shows once it is
    // done — "Saved to Downloads" — held a few seconds and then cleared.
    var exportState by remember { mutableStateOf(ExportState.Ready) }
    var exportNote by remember { mutableStateOf<Job?>(null) }
    // ...and, before it saves, which days: asked on the right page while this is not null.
    var exportChoice by remember { mutableStateOf<ExportChoice?>(null) }
    // What is on the pages soaking away before the book closes — erased, or to choose another — and
    // how far each page has gone, 0..1. Once soaked they stay blank, until the book next opens and
    // writes them in afresh: a page panel shown again shows its last frame first, so a page put
    // back as it was would flash up.
    var pagesSoaked by remember { mutableStateOf(false) }
    val pageSoak = remember { PageSide.entries.associateWith { mutableFloatStateOf(0f) } }

    // The sound, all of it set on the Settings page: the music under everything
    // (BackgroundMusic.kt), playing only while the app is in view, and the interaction sounds
    // (SoundEffects.kt) — the controls' through LocalSoundEffects, the pages' through the journal.
    val music = remember { BackgroundMusic(context) }
    val effects = remember { SoundEffects(context) }

    // The hint under the book recommending a mouse for drawing (MouseTip.kt): up for a while after
    // the first stroke of the first few drawing sessions, and after each erase or Undo that takes
    // ink — never during the tour, nor with a mouse connected.
    val mouseTip = remember { MouseTip() }
    val mouseWatch = remember { MouseWatch(context) }
    DisposableEffect(mouseWatch) {
        mouseWatch.start()
        onDispose { mouseWatch.stop() }
    }
    fun mouseTipAfterErase() {
        if (journal.tool == JournalTool.Draw && tour.step == null && !mouseWatch.connected) {
            mouseTip.show(scope, MOUSE_TIP_AFTER_ERASE_MS)
        }
    }
    // A drawing session is the Draw tool in hand on the open Today page; its first stroke counts it.
    LaunchedEffect(Unit) { snapshotFlow {
        bookState == BookState.Open && selectedTab == DiaryTab.Today && journal.tool == JournalTool.Draw
    }.collect { drawing ->
        if (drawing) {
            mouseTip.sessionFresh = true
        } else {
            mouseTip.sessionFresh = false
            mouseTip.dismiss()
        }
    } }
    LaunchedEffect(Unit) { snapshotFlow { mouseWatch.connected }.collect { if (it) mouseTip.dismiss() } }

    // Bumped each time the book opens, for its pages to write themselves in.
    var pageEntrance by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { snapshotFlow { Triple(settings.music, settings.track, settings.musicVolume) }.collect {
        (on, track, volume) ->
        music.on = on
        music.track = track
        music.volume = volume
    } }
    // A theme picked on the page plays a sample of itself; the one kept from last time does not.
    var themeShown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { snapshotFlow { settings.effectsVolume }.collect { effects.volume = it } }
    // Loaded off the main thread (SoundEffects.kt): loading them on it would hold the first frame back.
    LaunchedEffect(Unit) { snapshotFlow { settings.effectsTheme }.collectLatest { theme ->
        val preview = themeShown
        themeShown = true
        effects.selectTheme(theme, preview = preview)
    } }
    DisposableEffect(effects) {
        // Every sound is played over the chord the music is on.
        effects.harmony = music::harmony
        // What happens on the pages sounds through here, and is also what teaches the hint under the
        // book: once its action has been done, it is not shown again.
        journal.onSound = { sfx ->
            effects.play(sfx)
            when (sfx) {
                Sfx.Write -> settings.learnHint(Hint.Write)
                Sfx.Ink -> {
                    settings.learnHint(Hint.Draw)
                    if (mouseTip.sessionFresh && tour.step == null && !mouseWatch.connected) {
                        mouseTip.sessionFresh = false
                        if (settings.drawSessions < MOUSE_TIP_SESSIONS) {
                            settings.countDrawSession()
                            mouseTip.show(scope, MOUSE_TIP_AFTER_STROKE_MS)
                        }
                    }
                }
                Sfx.Erase -> mouseTipAfterErase()
                Sfx.Stick ->
                    settings.learnHint(if (journal.tool == JournalTool.Photos) Hint.Photos else Hint.Stickers)
                else -> Unit
            }
        }
        picker.onPop = { effects.play(Sfx.DiaryPop) }
        onDispose {
            journal.onSound = {}
            picker.onPop = {}
            effects.release()
        }
    }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val inView = lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    LaunchedEffect(music, inView) { if (inView) music.play() }
    // Back from the system's settings, the leave to see the photos may have been given there.
    LaunchedEffect(inView) {
        if (!inView) return@LaunchedEffect
        photoAccess = readPhotoAccess(context)
        if (photoAccess != PhotoAccess.None) {
            photosRefused = false
            photosBlocked = false
        }
    }

    // The diary picked last time, if any: then the app starts with it alone, centred, and opens it
    // as if picked again — no shelf, no asking. "Choose another" brings the whole shelf back.
    // Read without observing it: read here, picking a diary — which changes it — would recompose
    // every panel.
    val startCover = remember { Snapshot.withoutReadObservation { settings.cover } }
    var openingOnItsOwn by remember { mutableStateOf(startCover != null) }
    // Every small diary on the shelf has popped in: only then does the hint ask for one.
    var shelfIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { snapshotFlow { selectedTab }.collect { tab ->
        if (tab != DiaryTab.Settings) {
            confirmingErase = false
            confirmingExit = false
            exportChoice = null
        }
    } }

    // The sticker in the hand while one is dragged off the Stickers panel — see StickerCarry.kt.
    // Its panel is the largest sticker's size on the paper, and the sticker is drawn in it at its
    // own, so it reads as the sticker it will become. Over a page, the page draws it instead.
    val carrier = remember { StickerCarrier(journal::hoverSticker) }
    val stickerMeters = StickerSize.L.widthFraction * PAGE_WIDTH_METERS
    val carrierPanel =
        attachmentPanelComponent(
            size = panelSize(width = dps(stickerMeters), height = dps(stickerMeters))
        ) {
            // Composed apart from the SpatialView, like the pages: its name needs the language here.
            CompositionLocalProvider(LocalAppStrings provides strings) {
                // Empty while the page draws it: the hidden panel is not redrawn, so leaving the
                // page changes it again, and it is drawn afresh as it shows.
                CarriedStickerPanel(
                    journal.grabbedSticker.takeIf { journal.stickerHover == null },
                    journal.grabbedRotation,
                    journal.grabbedSize,
                )
            }
        }
    // Spatial drags report pixels of the panel they started on; transforms are in meters.
    val metersPerPixel = meters(1.dp) / LocalDensity.current.density
    val toolPanelPosition = panelPositions.getValue(TOOL_PANEL_ID)
    val toolPanelYaw = panelYaws.getValue(TOOL_PANEL_ID)
    // Where the emptied sticker panel is put away (see StickerCarrier.putAway): a little in front of
    // the tool panel, off the pages, where nothing it covers is drawn after it.
    val carrierRest =
        yawed(Vector3(0f, 0f, CARRY_LIFT_METERS * 3), toolPanelYaw).let {
            Vector3(toolPanelPosition.x + it.x, toolPanelPosition.y + it.y, toolPanelPosition.z + it.z)
        }

    fun startStickerDrag(sticker: Sticker, fromPanelCenter: Offset) {
        journal.startCarrying(sticker)
        effects.play(Sfx.Lift)
        // Measured on the panel, which is turned by its yaw.
        val offset =
            yawed(
                Vector3(
                    fromPanelCenter.x * metersPerPixel,
                    // The view's +Y points down and the volume's up.
                    -fromPanelCenter.y * metersPerPixel,
                    CARRY_LIFT_METERS,
                ),
                toolPanelYaw,
            )
        carrier.pickUp(
            Vector3(
                toolPanelPosition.x + offset.x,
                toolPanelPosition.y + offset.y,
                toolPanelPosition.z + offset.z,
            )
        )
    }

    fun dragSticker(step: Offset3D) {
        carrier.move(
            yawed(
                Vector3(step.x * metersPerPixel, -step.y * metersPerPixel, step.z * metersPerPixel),
                toolPanelYaw,
            ),
            pageSurfaces,
        )
    }

    // Over a page it sticks there; anywhere else — or if the drag was cancelled — it flies home.
    fun endStickerDrag(cancelled: Boolean) {
        val sticker = journal.grabbedSticker ?: return
        val target = if (cancelled) null else carrier.dropTarget(pageSurfaces)
        if (target != null) {
            val (side, at) = target
            if (journal.liftedStickerId != null) journal.dropLiftedSticker(side, at.x, at.y)
            else journal.placeSticker(side, sticker, at.x, at.y)
            journal.stopCarrying()
            scope.launch { carrier.putAway(carrierRest) }
        } else {
            effects.play(Sfx.Return)
            scope.launch {
                carrier.flyHome()
                journal.stopCarrying()
                carrier.putAway(carrierRest)
            }
        }
    }

    // Dragging a sticker already on a page lifts it into the hand the same way: it starts out lying
    // where it was, can be carried anywhere — off the book too — and lands on a page or flies back.
    fun liftSticker(placed: PlacedSticker) {
        val surface = pageSurfaces[placed.side] ?: return
        val center = placed.centerOnPage
        journal.liftSticker(placed.id)
        effects.play(Sfx.Lift)
        carrier.pickUpFromPage(
            surface,
            Vector3((center.x - 0.5f) * PAGE_WIDTH_METERS, (0.5f - center.y) * PAGE_HEIGHT_METERS, 0f),
            pageSurfaces,
        )
    }

    // The drag arrives in pixels of the page it started on, which lies at the book's tilt.
    fun dragLiftedSticker(side: PageSide, step: Offset3D) {
        val surface = pageSurfaces[side] ?: return
        carrier.moveIn(
            surface,
            Vector3(step.x * metersPerPixel, -step.y * metersPerPixel, step.z * metersPerPixel),
            pageSurfaces,
        )
    }

    val stickerLift =
        StickerLift(start = ::liftSticker, drag = ::dragLiftedSticker, end = ::endStickerDrag)
    DisposableEffect(Unit) {
        onDispose {
            titleFlight?.cancel()
            diaryAnimator.stop()
            diaryTabs?.close()
            coverTextures.close()
            // Whatever the autosave has not written yet.
            days.keep()
        }
    }

    // Until one is picked and has grown into place, the shelf stands in for the diary. `enabled` is
    // the runtime side of the Editor's visibility flag.
    //
    // These effects read the book's state in snapshotFlow, never as LaunchedEffect keys: a key is
    // read in HomeVolume's own composition, so each change of state would recompose every panel — at
    // each step of the title, the shelf and the book opening.
    LaunchedEffect(Unit) { snapshotFlow { listOf(scene, diaryVisible, bookState) }.collect {
        val picked =
            bookState != BookState.Choosing &&
                bookState != BookState.Growing &&
                bookState != BookState.Shrinking
        scene?.enabled = diaryVisible && picked
        picker.shelf.enabled = diaryVisible && !picked
    } }

    // The journaling panels are there for the Today page only — they step aside for the Week,
    // Month and Settings pages. The hint stays for Week and Month, where it says how to open a day,
    // and asks for a notebook once the whole shelf is out — unless the app is opening last time's on
    // its own.
    // While the tour is on a step, the hint makes way for it — through the pause between steps too.
    // A step waits out of sight while another tab than its own is showing, and the hint is back.
    // A hint whose action has been done once (DiarySettings.hintsLearned) is not shown again; the
    // mouse tip, while up, takes the Draw hint's place.
    LaunchedEffect(Unit) { snapshotFlow {
        listOf(
            panels, tourPanels, bookState, selectedTab, openingOnItsOwn, shelfIn, tour.step, tour.showing,
            journal.tool, settings.hintsLearned, mouseTip.showing,
        )
    }.collect {
        val open = bookState == BookState.Open
        val journaling = selectedTab == DiaryTab.Today
        val step = tour.step
        val touring = open && step != null && (step.tab == null || step.tab == selectedTab)
        val onShelf =
            bookState == BookState.Choosing ||
                bookState == BookState.Growing ||
                bookState == BookState.Closing ||
                bookState == BookState.Shrinking ||
                bookState == BookState.Vanishing
        val hint = if (open) openBookHint(selectedTab, journal.tool, mouseTip.showing) else Hint.ChooseNotebook
        val learned = hint in settings.hintsLearned
        panels.forEach { (id, panel) ->
            panel.enabled =
                when (id) {
                    HINT_ID ->
                        !touring && !learned &&
                            ((open && selectedTab != DiaryTab.Settings) || (onShelf && !openingOnItsOwn && shelfIn))
                    else -> open && journaling
                }
        }
        tourPanels.forEach { (id, panel) ->
            panel.enabled = touring && tour.showing && step?.isCard == (id == TOUR_CARD_ID)
        }
    } }
    // The ribbon picked on the Settings page — or, with none picked, the diary's own.
    LaunchedEffect(Unit) { snapshotFlow { scene to settings.ribbon }.collect { (book, picked) ->
        val ribbon = picked ?: settings.cover?.ribbon ?: return@collect
        book?.tintRibbon(ribbon)
    } }
    LaunchedEffect(Unit) { snapshotFlow { scene to settings.paper }.collect { (book, paper) -> book?.tintPaper(paper) } }
    // The page panels too: they lie where the open pages are, so they only belong while it is open
    // — and while what is on them soaks away, erased.
    LaunchedEffect(Unit) { snapshotFlow { pageSurfaces to bookState }.collect { (surfaces, state) ->
        surfaces.values.forEach { it.enabled = state == BookState.Open || state == BookState.Soaking }
    } }
    // Tabs only take taps on the open book — closed, their targets would cover the cover's edge.
    LaunchedEffect(Unit) { snapshotFlow { diaryTabs to bookState }.collect { (tabs, state) ->
        tabs?.enabled = state == BookState.Open
    } }
    LaunchedEffect(Unit) { snapshotFlow { bookGrip to bookState }.collect { (grip, state) ->
        grip?.enabled = state == BookState.Open
    } }
    // The pages change under any pinch in progress: let go of it.
    LaunchedEffect(Unit) { snapshotFlow { selectedTab to bookState }.collect { pagePinch.clear() } }
    LaunchedEffect(Unit) { snapshotFlow { coverTarget to bookState }.collect { (target, state) ->
        target?.enabled = state == BookState.Closed
    } }
    LaunchedEffect(Unit) { snapshotFlow { Triple(diaryTabs, selectedTab, days.day) }.collect { (tabs, tab, day) ->
        val awayFromToday = tab == DiaryTab.Today && day != LocalDate.now()
        tabs?.select(if (awayFromToday) null else tab)
    } }

    // Back to the Today page, on today — turning to it, unless it is already there.
    fun backToToday() {
        if (selectedTab == DiaryTab.Today && days.day == LocalDate.now()) return
        effects.play(Sfx.PageTurn)
        selectedTab = DiaryTab.Today
        days.open(LocalDate.now())
    }

    // The tour starts on its own the first time a diary opens — and again once "Replay" on the
    // Settings page, or erasing everything, has cleared it — on today's page, once that has written
    // itself in. Each step then waits for what it asks, and moves the tour on (or back).
    LaunchedEffect(Unit) { snapshotFlow { bookState to settings.tourDone }.collectLatest { (state, done) ->
        if (state != BookState.Open || done || tour.active) return@collectLatest
        backToToday()
        delay(TOUR_START_DELAY_MS)
        tour.start()
    } }
    // In snapshotFlow, not as a key: read here, each step of the tour recomposed every panel.
    LaunchedEffect(Unit) { snapshotFlow { tour.step }.collectLatest { current ->
        val step = current ?: return@collectLatest
        val next =
            step.awaitOutcome(
                journal,
                days,
                { selectedTab },
                { diaryZoom },
                // Nothing to pick: none on the headset, or no leave to see them — asked and refused.
                noPhotos = {
                    if (photoAccess == PhotoAccess.None) photosRefused
                    else galleryRead && gallery.photos.isEmpty()
                },
            )
        tour.goTo(next, pause = next.ordinal > step.ordinal)
    } }
    fun finishTour() {
        settings.finishTour()
        tour.stop()
    }
    fun tourButton(step: TourStep) {
        if (step == TourStep.Done) {
            finishTour()
            backToToday()
        } else {
            scope.launch { tour.goTo(step.afterTap, pause = false) }
        }
    }

    // Where the callout stands: its arrow's tip just off what it points at, a little in front of it,
    // and turned towards the user as the side panels are, when it is off to one side of the book.
    // Read from where everything is now, so it follows the book's zoom.
    fun placeCallout(callout: Entity, target: CalloutTarget) {
        val frame = scene?.getParent() ?: return
        val (width, height) = calloutSize ?: (meters(TOUR_CALLOUT_WIDTH) to CALLOUT_HEIGHT_GUESS)
        fun positionOf(id: String) = panels[id]?.components?.get(TransformComponent::class.java)?.position
        // Turned by how far out its middle stands: straight ahead within the centre band, and as far
        // as the side panels only out at the book's edge — so one near the middle barely turns.
        val bookHalfWidth = BOOK_WIDTH / 2 * (diaryZoom?.zoom ?: 1f)
        fun sideYaw(centreX: Float): Float {
            val off = centreX - BOOK_CENTER.x
            val out =
                ((abs(off) - CALLOUT_CENTRE_BAND) / (bookHalfWidth - CALLOUT_CENTRE_BAND)).coerceIn(0f, 1f)
            // Exponential: barely turning near the middle, turning fast only towards the edge.
            val turn = (exp(CALLOUT_YAW_CURVE * out) - 1f) / (exp(CALLOUT_YAW_CURVE) - 1f)
            return if (off < 0f) SIDE_PANEL_YAW * turn else -SIDE_PANEL_YAW * turn
        }
        // The callout's middle across, before it is turned: over the tip, or beside it.
        fun centreX(tipX: Float) =
            if (target.arrow == CalloutArrow.Left) tipX + CALLOUT_TIP_GAP + width / 2 else tipX
        // The arrow's tip — x and y of what it points at, z how far forward the callout stands.
        val tip: Vector3 =
            when (target) {
                is CalloutTarget.Page -> {
                    val page = pageSurfaces[target.side] ?: return
                    fun onPage(up: Float) =
                        page.convertPositionTo(
                            Vector3(target.across * PAGE_WIDTH_METERS / 2, up * PAGE_HEIGHT_METERS / 2, 0f),
                            frame,
                        )
                    val at = onPage(target.up)
                    // The book leans: standing up from the tip, the callout keeps clear of the page
                    // all the way to its top edge — the far half of it too, once it is turned.
                    val top = onPage(1f)
                    val turnedBack = width / 2 * abs(sin(Math.toRadians(sideYaw(centreX(at.x)).toDouble())).toFloat())
                    Vector3(at.x, at.y, maxOf(at.z, top.z) + turnedBack + CALLOUT_FORWARD)
                }
                CalloutTarget.ToolDock,
                CalloutTarget.ToolPanel -> {
                    val id = if (target == CalloutTarget.ToolDock) TOOL_DOCK_ID else TOOL_PANEL_ID
                    val panel = positionOf(id) ?: return
                    val panelTop = (panelHeights[id] ?: SIDE_PANEL_HEIGHT_GUESS) / 2
                    Vector3(panel.x, panel.y + panelTop, panel.z + CALLOUT_FORWARD)
                }
                CalloutTarget.Prompt -> {
                    val bar = positionOf(PROMPT_ID) ?: return
                    Vector3(bar.x + meters(PROMPT_PANEL_WIDTH) / 2, bar.y, bar.z + CALLOUT_FORWARD)
                }
                is CalloutTarget.Tab -> {
                    val at = diaryTabs?.outerEdgeOf(target.tab, frame) ?: return
                    // In front of the tool panel's outer edge, which stands out there on the Today page.
                    val toolPanelYaw = panelYaws.getValue(TOOL_PANEL_ID)
                    val outer =
                        positionOf(TOOL_PANEL_ID)?.let {
                            it.z + yawed(Vector3(meters(TOOL_PANEL_WIDTH) / 2, 0f, 0f), toolPanelYaw).z
                        } ?: at.z
                    Vector3(at.x, at.y, maxOf(at.z, outer) + CALLOUT_FORWARD)
                }
            }
        val yaw = sideYaw(centreX(tip.x))
        // Always in front of the prompt bar and its "New prompt", which stands proud of its glass:
        // a callout on a page's top edge stands up where the bar is, and the book leans back, so
        // that edge can be behind the bar. The half turned away when it is turned counts too.
        val inFront =
            positionOf(PROMPT_ID)?.let { bar ->
                val clear =
                    bar.z + meters(FLOATING_CARD_Z_OFFSET) + CALLOUT_FORWARD +
                        width / 2 * abs(sin(Math.toRadians(yaw.toDouble())).toFloat())
                if (tip.z < clear) Vector3(tip.x, tip.y, clear) else tip
            } ?: tip
        // From the tip to the callout's middle, in the callout's own turned plane.
        val position =
            inFront +
                yawed(
                    if (target.arrow == CalloutArrow.Down) Vector3(0f, CALLOUT_TIP_GAP + height / 2, 0f)
                    else Vector3(CALLOUT_TIP_GAP + width / 2, 0f, 0f),
                    yaw,
                )
        callout.components[TransformComponent::class.java]?.apply {
            setPosition(position)
            setEulerAngles(EulerAngles(0f, yaw, 0f))
        }
    }
    LaunchedEffect(Unit) { snapshotFlow { Triple(tourPanels, tour.step, bookState) }.collectLatest { (shown, step, _) ->
        val callout = shown[TOUR_CALLOUT_ID] ?: return@collectLatest
        val target = step?.target ?: return@collectLatest
        snapshotFlow { Triple(diaryZoom?.zoom, calloutSize, panelHeights.toMap()) }
            .collect { placeCallout(callout, target) }
    } }

    // A tap opens the closed book; once open it stays open. Taps while it opens are ignored. As
    // the pages come into view they write themselves in (PageTransition.kt), if that effect is on.
    fun openBook() {
        val diary = scene ?: return
        if (!diary.enabled || bookState != BookState.Closed) return
        bookState = BookState.Opening
        effects.play(Sfx.BookOpen)
        scope.launch {
            diaryAnimator.open(diary)
            pageEntrance++
            pagesSoaked = false
            bookState = BookState.Open
        }
    }

    // Picking a diary off the shelf grows it into place, swaps it for the real diary — the same
    // book in the same pose, dressed in the picked cover — and opens that. Only the first pick counts.
    fun pickDiary(index: Int) {
        val diary = scene ?: return
        if (bookState != BookState.Choosing) return
        bookState = BookState.Growing
        effects.play(Sfx.Pick)
        dressing?.cancel()
        // Next time the app opens straight onto this one.
        settings.selectCover(picker.coverAt(index))
        scope.launch {
            // Usually loaded already, for the shelf; if not, it loads while the book grows.
            val look = async { coverTextures.load(picker.coverAt(index)) }
            val bloom = bloomEntity
            // The bloom spreads under the small diary as it grows, and stays under the real one.
            bloom?.let { entity ->
                picker.bookRootAt(index)?.let { entity.setParent(it) }
                bloomSpread.floatValue = 0f
                bloomDry.floatValue = 0f
                entity.enabled = true
                launch {
                    animate(0f, 1f, animationSpec = tween(BLOOM_SPREAD_MILLIS, easing = LinearOutSlowInEasing)) { v, _ ->
                        bloomSpread.floatValue = v
                    }
                }
            }
            picker.grow(index, diaryZoom?.zoom ?: 1f)
            diary.wearCover(look.await())
            // A ribbon colour picked on the Settings page outlasts the cover's own.
            settings.ribbon?.let { diary.tintRibbon(it) }
            bloom?.let { entity -> bookRootOf(diary)?.let { entity.setParent(it) } }
            bookState = BookState.Closed
            // Shown here rather than left to the effect above, which only runs after the next
            // recomposition: the animator will not play on a disabled entity.
            diary.enabled = diaryVisible
            picker.hide()
            // The real diary's materials hold on to the textures they wear; the rest go.
            coverTextures.close()
            openBook()
            // Once the book is open, the bloom dries and lifts off the paper.
            bloom?.let { entity ->
                snapshotFlow { bookState }.first { it == BookState.Open }
                animate(0f, 1f, animationSpec = tween(BLOOM_DRY_MILLIS, easing = LinearEasing)) { v, _ ->
                    bloomDry.floatValue = v
                }
                entity.enabled = false
            }
        }
    }

    // Dresses the shelf's diaries as their covers load. Opening last time's on its own, it then
    // lets that one idle a moment, alone, and picks it — the same grow and open as a tap would.
    fun dressShelf() {
        dressing =
            scope.launch {
                // Not until the title has made way: the diaries pop in as they are dressed.
                snapshotFlow { diaryVisible }.first { it }
                picker.dress(coverTextures)
                if (openingOnItsOwn && bookState == BookState.Choosing) {
                    delay(SOLO_IDLE_MS)
                    startCover?.let { pickDiary(it.ordinal) }
                } else {
                    delay((picker.secondsUntilIn() * 1000).toLong())
                    shelfIn = true
                }
            }
    }

    // Soaks what is on the open pages away into the paper — [first] the page, the other
    // [SOAK_LAG_MILLIS] after it — and leaves them blank until the book next opens. The book must be
    // in [BookState.Soaking], the page panels' state for it.
    suspend fun soakPages(first: PageSide) {
        pageSoak.values.forEach { it.floatValue = 0f }
        pagesSoaked = true
        coroutineScope {
            for (side in listOf(first, PageSide.entries.first { it != first })) {
                launch {
                    if (side != first) delay(SOAK_LAG_MILLIS)
                    animate(0f, 1f, animationSpec = tween(PAGE_SOAK_AWAY_MILLIS, easing = LinearEasing)) { v, _ ->
                        pageSoak.getValue(side).floatValue = v
                    }
                }
            }
        }
    }

    // "Choose another" on the Settings page: the pick played backwards — the pages soak away from
    // the left, where it was tapped, the book closes, shrinks back onto the shelf, and the other
    // diaries pop in again around it. The next pick opens on the Settings page, where this one was
    // left, written in afresh.
    fun chooseAnotherDiary() {
        val diary = scene ?: return
        if (bookState != BookState.Open) return
        bookState = BookState.Soaking
        openingOnItsOwn = false
        shelfIn = false
        scope.launch {
            // Closed and shrunk from the size it was pinched to — which the next diary keeps.
            diaryZoom?.settle()
            val zoom = diaryZoom?.zoom ?: 1f
            soakPages(first = PageSide.Left)
            confirmingErase = false
            bookState = BookState.Closing
            effects.play(Sfx.BookClose)
            diaryAnimator.close(diary)
            bookState = BookState.Shrinking
            // Swapped here rather than left to the effect above, so no frame shows neither.
            diary.enabled = false
            picker.shelf.enabled = diaryVisible
            picker.shrink(scope, zoom)
            dressShelf()
            days.open(LocalDate.now())
            bookState = BookState.Choosing
        }
    }

    // "Yes, erase all" on the Settings page: the warning soaks away into the paper, then the rest
    // of the spread; the book closes, spins on itself faster and faster and vanishes into a whirl of
    // its dust (DiaryErase.kt). Only once it has gone are the pages and the settings erased — the
    // paper and the ink would change colour before the user's eyes — and the whole shelf pops in
    // again to choose from, as on the first launch. The next pick opens on today.
    fun eraseDiary() {
        val diary = scene ?: return
        if (bookState != BookState.Open) return
        bookState = BookState.Soaking
        openingOnItsOwn = false
        shelfIn = false
        scope.launch {
            diaryZoom?.settle()
            soakPages(first = PageSide.Right)
            bookState = BookState.Vanishing
            effects.play(Sfx.BookClose)
            diaryAnimator.close(diary)
            // Its middle, closed: the cover's tap target sits on the cover's centre.
            val middle = coverTarget?.convertPositionTo(Vector3(0f, 0f, 0f), diary) ?: Vector3(0f, 0f, 0f)
            effects.play(Sfx.Discard)
            val parent = diary.getParent()
            if (parent != null) launch { whirl.play(diary.convertPositionTo(middle, parent)) }
            spinAway(diary, middle)
            days.eraseAll()
            settings.resetAll()
            // Erased, the next diary opens on the tour from the start.
            tour.stop()
            confirmingErase = false
            selectedTab = DiaryTab.Today
            delay(SHELF_AFTER_VANISH_MS)
            picker.shelf.enabled = diaryVisible
            picker.bringBack(scope)
            dressShelf()
            bookState = BookState.Choosing
        }
    }

    // "Save as PDF" on the Settings page: first which days — the written ones, as they are now, are
    // offered on the right page (ExportChoice). With none, the button says so and nothing is asked.
    fun chooseExport() {
        if (exportState == ExportState.Saving) return
        exportNote?.cancel()
        exportState = ExportState.Ready
        exportNote =
            scope.launch {
                val written = days.everyDay()
                if (written.isEmpty()) {
                    exportChoice = null
                    exportState = ExportState.Empty
                    delay(EXPORT_NOTE_MS)
                    exportState = ExportState.Ready
                    return@launch
                }
                confirmingErase = false
                confirmingExit = false
                exportChoice = ExportChoice(written, days.day)
            }
    }

    // ...then the days chosen, into Downloads (DiaryExport.kt), drawn at the page panels' own scale.
    fun saveAsPdf(choice: ExportChoice) {
        if (exportState == ExportState.Saving) return
        exportChoice = null
        exportNote?.cancel()
        exportState = ExportState.Saving
        val pageWidthDp = PAGE_WIDTH_METERS / meters(1.dp)
        val chosen = choice.chosen
        val titlePage = choice.titlePage
        val fileName = choice.fileName()
        exportNote =
            scope.launch {
                exportState =
                    saveDiaryPdf(context, chosen, titlePage, fileName, settings.paper, settings.ink, pageWidthDp, strings)
                delay(EXPORT_NOTE_MS)
                exportState = ExportState.Ready
            }
    }

    // The title's entrance: large in the middle while its letters are written in, its dust comes out
    // and its cranes come in, then flying to its place over the book — the diaries coming out as it
    // passes halfway. The cranes and the dust carry on.
    fun playTitle() {
        val shown = title ?: return
        titleFlight?.cancel()
        titleFlight =
            scope.launch {
                shown.placeLarge()
                // Hidden before it is shown, not when the coroutine below gets round to it: the
                // letters would show whole for a frame or more first.
                titleEffects?.hide()
                shown.entity.enabled = true
                effects.play(Sfx.TitleLetters)
                // Overlapping: the letters written in, the dust coming out, then the cranes.
                val cranesAfter = titleEffects?.cranesAfter ?: 0f
                launch { titleEffects?.play(onDust = { effects.play(Sfx.TitleDust) }) }
                launch { titleCranes.play(after = cranesAfter) { effects.play(Sfx.Crane) } }
                shown.flyHome(
                    waitSeconds = cranesAfter + titleCranes.settledAfter - TITLE_SETS_OFF_EARLY,
                    onSetOff = { effects.play(Sfx.TitleFlight) },
                    onHalfway = { diaryVisible = true },
                )
                // Over the book, it rises as the book is pinched larger.
                if (!titleFollowsZoom) {
                    diaryZoom?.follow(shown.entity, shown.home, UP)
                    titleFollowsZoom = true
                }
                diaryVisible = true
            }
    }

    // What a page is showing — a change turns it (PageTransition.kt) — and what is kept of it to show
    // it going: by the time the page turns, the state already holds the next one, so the day or
    // sheet just left comes from `days.left`.
    fun pageKey(): PageKey =
        when (selectedTab) {
            DiaryTab.Today -> PageKey(DiaryTab.Today, day = days.day, sheet = days.sheet, visit = days.visit)
            DiaryTab.Week -> PageKey(DiaryTab.Week, week = shownWeek)
            DiaryTab.Month -> PageKey(DiaryTab.Month, month = shownMonth)
            DiaryTab.Settings -> PageKey(DiaryTab.Settings)
        }
    fun freezePage(key: PageKey): PageFrame =
        when (key.tab) {
            DiaryTab.Today ->
                if (key.day == days.day && key.visit == days.visit)
                    PageFrame(
                        key,
                        journal.pages(),
                        days.shownPrompt.takeIf { days.sheet == 0 },
                        sheetCount = days.sheetCount,
                    )
                else
                    days.left
                        ?.takeIf { it.day == key.day && it.visit == key.visit }
                        ?.let { PageFrame(key, it.pages, it.prompt, sheetCount = it.sheetCount) }
                        ?: PageFrame(key)
            DiaryTab.Week -> PageFrame(key, marks = weekMarks)
            DiaryTab.Month -> PageFrame(key, marks = monthMarks)
            DiaryTab.Settings -> PageFrame(key)
        }

    // A page the book has turned away from, drawn as it was — to be seen going, and nothing more.
    @Composable
    fun FrozenPageContent(side: PageSide, frame: PageFrame) {
        val key = frame.key
        when (key.tab) {
            DiaryTab.Today ->
                Box(modifier = Modifier.fillMaxSize()) {
                    val pages = frame.pages ?: PagesSnapshot(emptyList(), emptyList(), emptyList())
                    if (side == PageSide.Left && key.day != null) {
                        FrozenJournalPage(side, pages) {
                            PageHeading(
                                text = dateHeading(key.day, strings),
                                onPrevious = {},
                                onNext = {},
                                sheet = sheetHeading(key.sheet, frame.sheetCount, strings),
                            )
                            frame.prompt?.let { PagePrompt(text = promptText(it, strings)) }
                        }
                    } else {
                        FrozenJournalPage(side, pages)
                    }
                }
            else ->
                PrintedPage(Modifier) {
                    when (key.tab) {
                        DiaryTab.Week ->
                            WeekPageContent(side, key.week ?: shownWeek, frame.marks, {}, {}, {})
                        DiaryTab.Month ->
                            MonthPageContent(side, key.month ?: shownMonth, frame.marks, {}, {}, {})
                        else ->
                            SettingsPageContent(side, settings, false, {}, {}, {}, {})
                    }
                }
        }
    }

    // The Settings tab lays its own page out over the paper; every other tab shows the journal.
    // Today's left page is headed with the date, as the Settings page is with its title; its arrows
    // step to the day before or after. The page is written in as a whole as it turns (PageTransition.kt).
    @Composable
    fun PageContent(side: PageSide, holds: (Float) -> Boolean) {
        when {
            selectedTab == DiaryTab.Settings -> PrintedPage(Modifier) {
                SettingsPageContent(
                    side = side,
                    settings = settings,
                    confirmingErase = confirmingErase,
                    onChooseCover = ::chooseAnotherDiary,
                    onErase = {
                        confirmingExit = false
                        exportChoice = null
                        confirmingErase = true
                    },
                    onEraseConfirmed = ::eraseDiary,
                    onEraseCancelled = { confirmingErase = false },
                    exportState = exportState,
                    onExport = ::chooseExport,
                    onReplayTour = settings::replayTour,
                    confirmingExit = confirmingExit,
                    onExit = {
                        confirmingErase = false
                        exportChoice = null
                        confirmingExit = true
                    },
                    onExitConfirmed = {
                        // Written now rather than left to the autosave's delay, then the volume closes.
                        days.keep()
                        spatialNavigator.closeWindowContainer()
                    },
                    onExitCancelled = { confirmingExit = false },
                    exportChoice = exportChoice,
                    onExportConfirmed = ::saveAsPdf,
                    onExportCancelled = { exportChoice = null },
                )
            }
            // A day tapped on the Week or Month page opens on the Today tab.
            selectedTab == DiaryTab.Week -> PrintedPage(Modifier) {
                WeekPageContent(
                    side = side,
                    monday = shownWeek,
                    marks = weekMarks,
                    onPrevious = { shownWeek = shownWeek.minusWeeks(1) },
                    onNext = { shownWeek = shownWeek.plusWeeks(1) },
                    onDay = { date ->
                        settings.learnHint(Hint.TapDay)
                        days.open(date)
                        selectedTab = DiaryTab.Today
                    },
                )
            }
            selectedTab == DiaryTab.Month -> PrintedPage(Modifier) {
                MonthPageContent(
                    side = side,
                    month = shownMonth,
                    marks = monthMarks,
                    onPrevious = { shownMonth = shownMonth.minusMonths(1) },
                    onNext = { shownMonth = shownMonth.plusMonths(1) },
                    onDay = { date ->
                        settings.learnHint(Hint.TapDay)
                        days.open(date)
                        selectedTab = DiaryTab.Today
                    },
                )
            }
            // The date's arrows step through the day's sheets, then on to the next day or back to
            // the last sheet of the one before. Only the first sheet prints the prompt.
            selectedTab == DiaryTab.Today && side == PageSide.Left ->
                JournalPage(side, journal, stickerLift, settings.gazePen, { pagePinch.active }, holds) {
                    PageHeading(
                        text = dateHeading(days.day, strings),
                        onPrevious = days::turnBack,
                        onNext = days::turnForward,
                        sheet = sheetHeading(days.sheet, days.sheetCount, strings),
                    )
                    if (days.sheet == 0) days.shownPrompt?.let { PagePrompt(text = promptText(it, strings)) }
                }
            // The day's last sheet, once both its pages have something on them, offers another.
            selectedTab == DiaryTab.Today ->
                JournalPage(side, journal, stickerLift, settings.gazePen, { pagePinch.active }, holds) {
                    val full = journal.hasContentOn(PageSide.Left) && journal.hasContentOn(PageSide.Right)
                    if (days.sheet == days.sheetCount - 1 && full) PageAddSheet(onClick = days::addSheet)
                }
            else -> JournalPage(side, journal, stickerLift, settings.gazePen, { pagePinch.active }, holds)
        }
    }

    // Everything the book prints on its pages is in the ink picked on the Settings page, and a
    // two-handed pinch on either page is the book's, not the page's. Soaked away (see
    // [soakPages]), the whole page goes, and takes no more taps. Each of a page's panels lays out
    // the whole page and shows its own stretch of it (see [pageWindow]).
    @Composable
    fun Page(panel: PagePanel) = CompositionLocalProvider(
        LocalPageInk provides settings.ink.color,
        // The page panels compose apart from the SpatialView, outside its provider below, so their
        // controls — the Settings page's, the calendar's, the day arrows — get the effects here, and
        // every word on them its language.
        LocalSoundEffects provides effects,
        LocalAppStrings provides strings,
    ) {
        val side = panel.side
        val soaking = pagesSoaked
        val soak = pageSoak.getValue(side)
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            Box(
                modifier =
                    Modifier.pageWindow(panel)
                        .pagePinch(pagePinch, side, panel)
                        .inkReveal(progress = { if (soaking) soak.floatValue else 1f }, soak = soaking)
                        .then(if (soaking) Modifier.takeNoInput() else Modifier)
            ) {
                PageTransition(
                    key = pageKey(),
                    entrance = pageEntrance,
                    lagMillis = if (side == PageSide.Right) PAGE_RIGHT_LAG_MILLIS else 0,
                    window = panel.from..panel.to,
                    freeze = ::freezePage,
                    frozen = { frame -> FrozenPageContent(side, frame) },
                    live = { PageContent(side, panel::holds) },
                )
            }
        }
    }
    // The watercolour bloom under the book, on the plane of its pages and a little below them.
    val bloomPanel =
        attachmentPanelComponent(
            size = panelSize(width = dps(BLOOM_WIDTH_METERS), height = dps(BLOOM_HEIGHT_METERS))
        ) {
            InkBloomPanel(
                spread = { bloomSpread.floatValue },
                dry = { bloomDry.floatValue },
                cover = settings.cover,
                baked = { seed -> bakedBlooms[seed] },
            )
        }
    val pagePanelComponents =
        pagePanels.map { panel ->
            panel to
                attachmentPanelComponent(
                    size =
                        panelSize(width = dps(panel.widthMeters), height = dps(PAGE_HEIGHT_METERS))
                ) {
                    Page(panel)
                }
        }

    fun attachPages(diary: Entity, placement: PagePlacement): Map<PageSide, Entity> =
        PageSide.entries.associateWith { side ->
            attachPageSurface(diary, side, pagePanelComponents.filter { it.first.side == side }, placement)
        }

    // Every control on every panel plays its sound through this, and has its words in this language.
    CompositionLocalProvider(LocalSoundEffects provides effects, LocalAppStrings provides strings) {
        SpatialView(
            modifier =
                Modifier.gripPinch(pagePinch).pointerInput(Unit) {
                    detectSpatialTapGesture(
                        context,
                        TargetEntity.any { isDiaryTapTarget(it) || diaryPickOf(it) != null },
                    ) { tap ->
                        when (val pick = tap.targetEntity?.let(::diaryPickOf)) {
                            null -> openBook()
                            else -> pickDiary(pick)
                        }
                    }
                }
                    // The tabs answer the press, not the release, as the controls on the pages do: a
                    // tap only counts if the hand barely moves while pinched, and with gaze it often
                    // moves enough to make it a drag — the tab was simply not taken.
                    .pointerInput(Unit) {
                        detectSpatialPointerEvent(context, TargetEntity.any { diaryTabOf(it) != null }) { events ->
                            val tab =
                                events.firstOrNull { it.isDownEvent() }?.targetedEntity?.let(::diaryTabOf)
                                    ?: return@detectSpatialPointerEvent false
                            // Tapping the selected tab keeps it: there is always one. Today also comes
                            // back to today from whatever day the arrows had stepped to. Only going to
                            // a day sounds like a page turning; the other tabs are plain taps.
                            if (bookState == BookState.Open) {
                                effects.play(if (tab == DiaryTab.Today) Sfx.PageTurn else Sfx.Tap)
                                selectedTab = tab
                                if (tab == DiaryTab.Today) days.open(LocalDate.now())
                                if (tab == DiaryTab.Month) shownMonth = YearMonth.now()
                                if (tab == DiaryTab.Week) shownWeek = mondayOf(LocalDate.now())
                            }
                            true
                        }
                    }
                    // Each spatial gesture needs its own pointerInput: detectors sharing one block
                    // cancel each other out.
                    .pointerInput(scene) {
                        val target = scene ?: return@pointerInput
                        detectSpatialScaleGesture(
                            context,
                            TargetEntity.hit(target),
                            onScaleEnd = { diaryZoom?.settle() },
                            onScaleCancel = { diaryZoom?.settle() },
                        ) {
                            // Each step is the change since the last: it moves the aim, and the book
                            // eases after it.
                            val zoom = diaryZoom
                            if (bookState == BookState.Open && zoom != null) {
                                zoom.aim(zoom.target * it.scaleValue)
                            }
                        }
                    },
            initial = { content, attachments ->
                val carried =
                    Entity().apply {
                        setName("CarriedSticker")
                        components.set(carrierPanel)
                        carrier.attach(this)
                    }
                content.addEntity(carried)

                val panelsById =
                    panelPositions.mapNotNull { (id, position) ->
                        attachments.entity(id = id)?.apply {
                            enabled = false
                            components[TransformComponent::class.java]?.apply {
                                setPosition(position)
                                panelYaws[id]?.let { setEulerAngles(EulerAngles(0f, it, 0f)) }
                            }
                            content.addEntity(this)
                        }?.let { id to it }
                    }
                panels = panelsById.toMap()
                tourPanels =
                    listOf(TOUR_CARD_ID, TOUR_CALLOUT_ID)
                        .mapNotNull { id ->
                            attachments.entity(id = id)?.apply {
                                enabled = false
                                components[TransformComponent::class.java]?.setPosition(
                                    Vector3(BOOK_CENTER.x, BOOK_CENTER.y, TOUR_CARD_FORWARD)
                                )
                                content.addEntity(this)
                            }?.let { id to it }
                        }
                        .toMap()

                // Once the diary is in: its pinch zoom, with every panel following its own edge of
                // the book, and the carried sticker kept the size it is on the paper.
                fun zoomFor(diary: Entity, placement: PagePlacement) {
                    bookGrip = attachBookGrip(diary, placement).apply { enabled = false }
                    diaryZoom =
                        DiaryZoom(diary, BOOK_WIDTH / 2, BOOK_HEIGHT / 2).apply {
                            panelsById.forEach { (id, panel) ->
                                follow(
                                    panel,
                                    panelPositions.getValue(id),
                                    PANEL_DIRECTIONS.getValue(id),
                                    pitch = PANEL_PITCHES[id],
                                    pitchPerMeter = PANEL_PITCH_PER_METER[id] ?: 0f,
                                )
                            }
                            scaleAlong(carried)
                        }
                }

                content.addEntity(picker.shelf)
                bloomEntity =
                    Entity().apply {
                        setName("InkBloom")
                        components.set(bloomPanel)
                        components[TransformComponent::class.java]?.setPosition(Vector3(0f, 0f, BLOOM_DEPTH_METERS))
                        enabled = false
                        content.addEntity(this)
                    }
                content.addEntity(whirl.root)
                scope.launch { whirl.build() }

                // The title's writing is drawn and its dust made while the scene loads.
                val titleWriting = scope.async { loadTitleWriting(context) }
                val titleDust = scope.async { loadTitleDust(context) }
                val craneAnimation = loadCraneAnimation(context)
                loadEditorScene().apply {
                    enabled = false
                    components[TransformComponent::class.java]?.setPosition(BOOK_CENTER)
                    // Out of the scene before the shelf clones it, and before it is hidden — and on
                    // its way first: the shelf and the diary are set up while it writes itself in.
                    title = detachTitle(this)
                    title?.let {
                        // Hidden until its entrance is ready to play from the first frame.
                        it.entity.enabled = false
                        content.addEntity(it.entity)
                        titleCranes.attach(it.entity, craneAnimation)
                        val writing = titleWriting.await()
                        titleEffects = TitleEffects.attach(it.entity, writing)
                        // The dust is hung whenever it is ready: the letters do not wait for it.
                        scope.launch {
                            titleDust.await()?.let { parts -> titleEffects?.addDust(parts) }
                        }
                        playTitle()
                    }
                    // Cloned before the tap target, tabs and page panels go on — and after the
                    // paper is tinted, so the small diaries' pages match the big one.
                    tintPaper(settings.paper)
                    picker.fill(this, BOOK_CENTER, solo = startCover?.ordinal)
                    picker.start(scope)
                    dressShelf()
                    coverTarget = addDiaryTapTarget(this)
                    diaryTabs = DiaryTabs.attach(this)
                    pageSurfaces = attachPages(this, EDITOR_PAGE_PLACEMENT)
                    zoomFor(this, EDITOR_PAGE_PLACEMENT)
                    content.addEntity(this)
                    scene = this
                }
            },
            attachments = {
                AttachmentPanel(id = TOOL_DOCK_ID) {
                    Box(Modifier.onSizeChanged { panelHeights[TOOL_DOCK_ID] = it.height * metersPerPixel }) {
                        ToolDockPanel(
                            selectedTool = journal.tool,
                            onSelectTool = journal::selectTool,
                            onUndo = { if (journal.undo()) mouseTipAfterErase() },
                        )
                    }
                }
                AttachmentPanel(id = TOOL_PANEL_ID) {
                    Box(Modifier.onSizeChanged { panelHeights[TOOL_PANEL_ID] = it.height * metersPerPixel }) {
                        ToolPanel(
                            tool = journal.tool,
                            handwriting = journal.handwriting,
                            onHandwriting = journal::selectHandwriting,
                            textSize = journal.textSize,
                            onTextSize = journal::selectTextSize,
                            tooBigTextSizes =
                                if (journal.selectedBlockId != null) journal.tooBigTextSizes else emptySet(),
                            textAlignment = journal.textAlignment,
                            onTextAlignment = journal::selectTextAlignment,
                            ink = journal.ink,
                            onInk = journal::selectInk,
                            medium = journal.medium,
                            onMedium = journal::selectMedium,
                            nib = journal.nib,
                            onNib = journal::selectNib,
                            erasing = journal.erasing,
                            onToggleEraser = journal::toggleEraser,
                            stickerTheme = stickerTheme,
                            onStickerTheme = { stickerTheme = it },
                            grabbedSticker = journal.grabbedSticker,
                            stickerSize = journal.stickerSize,
                            onStickerSize = journal::selectStickerSize,
                            onStickerDragStart = ::startStickerDrag,
                            onStickerDrag = ::dragSticker,
                            onStickerDragEnd = ::endStickerDrag,
                            photoFrame = journal.photoFrame,
                            onPhotoFrame = journal::selectPhotoFrame,
                            photoSize = journal.photoSize,
                            onPhotoSize = journal::selectPhotoSize,
                            gallery = gallery,
                            photoAccess = photoAccess,
                            album = photoAlbum,
                            onAlbum = { photoAlbum = it },
                            onPickPhoto = ::pickPhoto,
                            onAllowPhotos = ::askForPhotos,
                            photosBlocked = photosBlocked,
                        )
                    }
                }
                AttachmentPanel(id = PROMPT_ID) {
                    // Read inside the bar, not here: the prompt changes with the day.
                    PromptPanel(
                        day = { days.day },
                        prompt = { promptText(days.prompt, strings) },
                        ownPrompt = { JournalPrompt.ofKey(days.prompt) == null },
                        hidden = { days.promptHidden },
                        onNewPrompt = ::nextPrompt,
                        onWritePrompt = days::writePrompt,
                        onHidePrompt = days::hidePrompt,
                    )
                }
                AttachmentPanel(id = HINT_ID) {
                    // Read inside the hint, not here: read here, each step of the book recomposed
                    // every panel.
                    HintPanel(
                        tool = { journal.tool },
                        tab = { selectedTab },
                        choosing = { bookState != BookState.Open },
                        mouseTip = { mouseTip.showing },
                    )
                }
                AttachmentPanel(id = TOUR_CARD_ID) {
                    val step = tour.step
                    if (step != null && step.isCard) {
                        val last = step == TourStep.Done
                        TourCardPanel(
                            step = step,
                            onButton = { tourButton(step) },
                            onSkip = if (last) null else ::finishTour,
                            // The last one turns back to today, and sounds like it — when it does.
                            sound =
                                if (last && (selectedTab != DiaryTab.Today || days.day != LocalDate.now())) null
                                else Sfx.Tap,
                        )
                    }
                }
                AttachmentPanel(id = TOUR_CALLOUT_ID) {
                    Box(
                        Modifier.onSizeChanged {
                            if (it.width > 0) calloutSize = it.width * metersPerPixel to it.height * metersPerPixel
                        }
                    ) {
                        val step = tour.step
                        val target = step?.target
                        if (target != null) {
                            TourCalloutPanel(step, target.arrow, onTap = { tourButton(step) }, onSkip = ::finishTour)
                        }
                    }
                }
            },
        )
    }
}

/** [day] as the Today page heads it — "Wednesday, 28 October", "10月28日 星期三". */
internal fun dateHeading(day: LocalDate, strings: AppStrings): String =
    strings.date(R.string.date_heading_pattern, day)

/** Which of its [count] sheets [sheet] is, after the date — "Page 1/2" — or none for a day of one. */
internal fun sheetHeading(sheet: Int, count: Int, strings: AppStrings): String? =
    if (count > 1) strings.format(R.string.page_sheet, sheet + 1, count) else null

private enum class BookState {
    /** The shelf of small diaries, waiting for a pick. */
    Choosing,
    /** The picked one growing into place. */
    Growing,
    Closed,
    Opening,
    Open,
    /** Closing again, to go back to the shelf ("Choose another" on the Settings page). */
    Closing,
    /** Shrinking back onto the shelf, the others popping in around it. */
    Shrinking,
    /**
     * What is on the pages soaking away, before the book closes: erased, or to choose another (see
     * [soakPages]).
     */
    Soaking,
    /** Erased: closing, then spinning away into its dust. */
    Vanishing,
}

private const val TAG = "HomeVolume"

/** How long "Save as PDF" shows how it went before it is a button again. */
private const val EXPORT_NOTE_MS = 4000L

private const val TOOL_DOCK_ID = "tool_dock"
private const val TOOL_PANEL_ID = "tool_panel"
private const val HINT_ID = "hint"
private const val PROMPT_ID = "prompt"
private const val TOUR_CARD_ID = "tour_card"
private const val TOUR_CALLOUT_ID = "tour_callout"

/** How far in front of the book's centre the tour's cards stand, in meters. */
private const val TOUR_CARD_FORWARD = 0.25f

/**
 * How far in front of what it points at a tour callout stands, and how far short of it its arrow's
 * tip stops, in meters.
 */
private const val CALLOUT_FORWARD = 0.04f
private const val CALLOUT_TIP_GAP = 0.01f

/**
 * How far either side of the book's middle a callout still faces straight ahead, in meters; further
 * out it turns towards the user, more the further out, up to [SIDE_PANEL_YAW] at the book's edge.
 */
private const val CALLOUT_CENTRE_BAND = 0.08f

/**
 * How sharply a callout's turn grows on its way out to the book's edge: (e^(k·t) − 1) / (e^k − 1).
 * Near 0 it grows evenly; higher keeps it near straight ahead longer and turns it late.
 */
private const val CALLOUT_YAW_CURVE = 2.5f

/** Until they have been measured: a callout's height, and a side panel's, in meters. */
private const val CALLOUT_HEIGHT_GUESS = 0.12f
private const val SIDE_PANEL_HEIGHT_GUESS = 0.4f

/**
 * The watercolour bloom under the picked diary: its size, in meters of the book's own frame (the
 * open spread is 0.86 × 0.54), how far under the pages it lies, and how long it takes to spread
 * and, once the book is open, to dry off.
 */
private const val BLOOM_WIDTH_METERS = 1.5f
private const val BLOOM_HEIGHT_METERS = 1.0f
private const val BLOOM_DEPTH_METERS = -0.012f
private const val BLOOM_SPREAD_MILLIS = 1800
private const val BLOOM_DRY_MILLIS = 1600

/** Which edge of the book each panel follows as it is pinched larger or smaller; see DiaryZoom. */
private val UP = Vector3(0f, 1f, 0f)
private val PANEL_DIRECTIONS =
    mapOf(
        // The side panels also come forward as the book grows, a third as far as they move out.
        TOOL_DOCK_ID to Vector3(-1f, 0f, SIDE_PANEL_FORWARD),
        TOOL_PANEL_ID to Vector3(1f, 0f, SIDE_PANEL_FORWARD),
        HINT_ID to Vector3(0f, -1f, SIDE_PANEL_FORWARD),
        PROMPT_ID to UP,
    )

/** How far forward the side panels come as the book grows, for every meter they move out. */
private const val SIDE_PANEL_FORWARD = 0.45f

/**
 * Panels tipped to look up at the user, in degrees (negative tips the top back), and how much more
 * for every meter the zoom pushes them out — the hint, under the book, tips further as it drops.
 */
private val PANEL_PITCHES = mapOf(HINT_ID to -15f)
private val PANEL_PITCH_PER_METER = mapOf(HINT_ID to -120f)

/**
 * How long each page takes to soak away before the book closes, and how long after the first the
 * second starts.
 */
private const val PAGE_SOAK_AWAY_MILLIS = 1100
private const val SOAK_LAG_MILLIS = 350L

/** How long after the erased book has vanished the shelf comes back, while its dust settles. */
private const val SHELF_AFTER_VANISH_MS = 500L

/** How long last time's diary idles alone, once it has popped in, before it grows and opens. */
private const val SOLO_IDLE_MS = 1500L

/** How much lower than right under the book the hint sits, and how far towards the user, in meters. */
private const val HINT_DROP = 0.1f
private const val HINT_FORWARD = 0.12f

/** Roughly half the prompt bar's height, in meters, so its bottom edge clears the book. */
private const val PROMPT_HALF_HEIGHT = 0.05f

/**
 * The open book's centre and footprint, in meters. The panels are laid out around this box.
 *
 * In meters from the volume's centre, and the scene (book, title, shelf) is placed here. It depends
 * on the volume's height (the manifest's defaultsize): a shorter volume moves it down by half the
 * difference, so the top stays where it is. TITLE_START_CENTER moves with it.
 */
private val BOOK_CENTER = Vector3(0f, -0.19f, 0f)

// The open book's footprint as seen from the front, padded a little so the panels clear it.
// Width: 0.82 m of pages plus the index tabs sticking out of the right edge.
private const val BOOK_WIDTH = 0.92f
// Height: the 0.56 m pages through the 45° tilt — the top edge leans towards the user, so it reads
// taller than the plain projection would suggest.
private const val BOOK_HEIGHT = 0.56f


/** Degrees the side panels turn in towards the user. 0 = flat, facing straight ahead. */
private const val SIDE_PANEL_YAW = 20f

/** [v] turned [degrees] around Y — a panel-local vector into the volume's axes. */
private fun yawed(v: Vector3, degrees: Float): Vector3 {
    val r = Math.toRadians(degrees.toDouble())
    val c = cos(r).toFloat()
    val s = sin(r).toFloat()
    return Vector3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c)
}

/**
 * Reads the physical length converter in a scope of its own and hands on how many meters a dp is —
 * on the first composition, and again only if that changes. The SDK provides a new converter at
 * moments that change nothing (the book growing, opening); a caller reading it directly would
 * recompose with each.
 */
@Composable
private fun PhysicalScale(onScale: (Float) -> Unit) {
    val metersPerDp = LocalPhysicalLengthConverter.current.dpToLength(1.dp, LengthUnit.Meters)
    onScale(metersPerDp)
}
