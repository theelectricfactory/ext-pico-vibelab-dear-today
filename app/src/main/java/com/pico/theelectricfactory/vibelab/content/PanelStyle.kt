package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.MutableFloatState
import kotlin.math.sqrt
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import java.time.LocalDate
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.annotation.DrawableRes
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.pico.theelectricfactory.vibelab.theme.KaiFontFamily
import com.pico.theelectricfactory.vibelab.theme.PrintFontFamily
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Canvas
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.gesture.data.InteractionKind
import com.pico.spatial.ui.geometry.Offset3D
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.cos
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.toOffset
import kotlin.math.ceil
import kotlin.math.floor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import kotlin.math.atan2
import kotlin.math.sin
import kotlin.math.abs
import androidx.compose.ui.unit.TextUnit
import com.pico.theelectricfactory.vibelab.R
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalFocusManager
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import android.graphics.RenderNode
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Canvas as DrawCanvas
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.design.TextFieldDefaults
import com.pico.spatial.ui.foundation.haptic.controllerHapticFeedback
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.hover.SpatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.spatialHoverEffectGroup
import com.pico.spatial.ui.foundation.hover.tween as hoverTween
import com.pico.spatial.ui.foundation.layout.offset
// Compose's 2D offset, renamed: `offset` above is SpatialUI's depth (z) offset.
import androidx.compose.foundation.layout.offset as offsetXY
import com.pico.spatial.ui.foundation.material.backgroundMaterial
import com.pico.spatial.ui.platform.Material

/*
 * The single place the panels' look is defined.
 *
 * Nothing below is specific to one panel: every panel is a [GlassPanel], every tappable thing on one
 * is a [PanelCard] (or one of the round controls built on the same recipe), and all of them read the
 * constants here. Change a value or a modifier chain in this file and every panel in the app follows
 * — that is the point. Panel files hold content and nothing else.
 */

// ---------------------------------------------------------------------------------------------
// Tokens
// ---------------------------------------------------------------------------------------------

/** Default panel width; narrower panels pass their own (see the widths below). */
internal val PANEL_WIDTH = 560.dp

/** Horizontal gap between two panels standing next to each other. */
internal val PANEL_GAP = 40.dp

internal val TOOL_DOCK_WIDTH = 280.dp
internal val TOOL_PANEL_WIDTH = 440.dp
internal val PROMPT_PANEL_WIDTH = 760.dp

/** The most a prompt of the writer's own may run to: the page prints it on two lines at most. */
internal const val PROMPT_MAX_LENGTH = 70

/** The prompt field's clear button: a light cross, in a round reach a little wider than it. */
internal val PROMPT_CLEAR_SIZE = 20.dp
internal val PROMPT_CLEAR_PADDING = 8.dp

internal val PANEL_CORNER_RADIUS = 28.dp
internal val PANEL_CARD_CORNER_RADIUS = 18.dp
internal val FLOATING_CARD_Z_OFFSET = 8.dp

/** Line icons (`ic_dt_*`) sitting inside cards and labels. */
internal val GLYPH_SIZE = 28.dp
internal val GLYPH_GAP = 14.dp

/** Space between sibling items inside a panel: cards in a column, dots in a row. */
internal val PANEL_ITEM_GAP = 12.dp

internal val INK_DOT_SIZE = 52.dp

/** Height of a choice tile — the handwriting samples: a line of the sample word and a little air. */
internal val TILE_HEIGHT = 72.dp

/** How big the handwriting tiles set their sample word. */
internal val HANDWRITING_SAMPLE_SIZE = 30.sp

internal val TAB_TRACK_PADDING = 6.dp
internal val STICKER_TILE_PADDING = 14.dp
internal const val GRABBED_STICKER_ALPHA = 0.35f
internal val DASH_STROKE_WIDTH = 2.dp
internal val DASH_LENGTH = 8.dp
internal val DASH_GAP = 6.dp
internal val DASH_COLOR = Color.White.copy(alpha = 0.7f)

/** Writing on the diary's pages — its sizes are [TextSize]. The page panel is ~530 dp across. */
internal val PAGE_TEXT_PADDING = 8.dp
/** What a text block that fits its writing keeps past its longest line, for the cursor at its end. */
internal val PAGE_TEXT_CURSOR_ROOM = 4.dp
/** How faint a choice on a panel is drawn while it cannot be picked. */
internal val DISABLED_CHOICE_ALPHA = 0.3f
internal val PAGE_TEXT_CORNER_RADIUS = 10.dp
/**
 * A selected page item's handles: white line glyphs, [PAGE_HANDLE_GLYPH_SIZE], each in a reach of
 * its own [PAGE_HANDLE_SIZE] across, all outside the item.
 */
internal val PAGE_HANDLE_SIZE = 44.dp
internal val PAGE_HANDLE_GLYPH_SIZE = 30.dp
/** How far below the item the delete handle's centre sits — above it instead where the page ends first. */
internal val PAGE_DELETE_DROP = 28.dp
/** How far past a text block's right edge the width handle's centre sits. */
internal val PAGE_WIDTH_OUTSET = 24.dp
/**
 * How far out from the item's bottom-right corner, along each side, the rotate handle's centre
 * sits. `ic_dt_turn` draws its arc round the corner at that point: change one with the other.
 */
internal val PAGE_TURN_OUTSET = 12.5.dp
/**
 * How far past a page item its turning layer reaches, while it wears its handles — as far as any
 * handle does (delete, below it), its shadow too. See [withHandleRoom].
 */
internal val PAGE_HANDLE_ROOM = 80.dp
/** The soft shadow under a handle's white glyph, so it reads on the palest paper. */
internal val PAGE_HANDLE_SHADOW = Color(0xFF281910).copy(alpha = 0.5f)
internal val PAGE_HANDLE_SHADOW_OFFSET = 1.5.dp
internal val PAGE_HANDLE_SHADOW_BLUR = 4.dp
internal val DIVIDER_THICKNESS = 1.dp
internal val DIVIDER_COLOR = Color.White.copy(alpha = 0.35f)
internal val NIB_HIT_SIZE = 64.dp
internal val NIB_CORNER_RADIUS = 14.dp

/** How big a medium's glyph is drawn in its [NIB_HIT_SIZE] box — a little larger than a card's. */
internal val MEDIUM_GLYPH_SIZE = 34.dp
internal val SELECTION_RING_WIDTH = 3.dp

internal val PANEL_MATERIAL = Material.Thin
internal val SUBPANEL_MATERIAL = Material.Regular

internal val PANEL_BACKGROUND_TINT = Color(0xFFFFC6B3).copy(alpha = 0.1f)
internal val SUBPANEL_BACKGROUND_TINT = Color(0xFFFFC6B3).copy(alpha = 0.1f)

/** The warm wash a selected card gets — the glass take on the design's gold active state. */
internal val SELECTED_CARD_TINT = Color(0xFFFFD9A8).copy(alpha = 0.38f)

/**
 * The tour's glass — its cards, its callouts and their arrow discs — washed in a saturated gold, so
 * the tour never reads as one of the app's own panels. Its button a step deeper than the card.
 */
internal val TOUR_GOLD = Color(0xFFADE3E8)
internal val TOUR_BACKGROUND_TINT = TOUR_GOLD.copy(alpha = 0.40f)
internal val TOUR_CARD_TINT = TOUR_GOLD.copy(alpha = 0.42f)

internal val SELECTION_RING_COLOR = Color.White

/**
 * The dark halo round every word on the glass, so white text still reads where the room behind
 * the panel is bright: the glass is thin, and a sunlit wall shows through it near white. Warm, like
 * the handles' shadow on the pages, and wide enough to sit under each letter rather than beside it.
 * Offset and blur are in pixels.
 */
internal val PANEL_TEXT_SHADOW =
    Shadow(color = Color(0xFF281910).copy(alpha = 0.4f), offset = Offset(0f, 1f), blurRadius = 9f)

internal fun TextStyle.withPanelTextShadow(): TextStyle = copy(shadow = PANEL_TEXT_SHADOW)

// ---------------------------------------------------------------------------------------------
// Building blocks
// ---------------------------------------------------------------------------------------------

/**
 * The glass surface every panel is built on.
 *
 * The recipe, in this order: `clip` first so the material and the tint follow the rounded corners,
 * then [backgroundMaterial] for the blur, then the tint on top of it, then `padding` so the content
 * clears the edge. Swapping the order flattens the glass.
 */
@Composable
internal fun GlassPanel(
    modifier: Modifier = Modifier,
    width: Dp = PANEL_WIDTH,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .width(width)
                .clip(RoundedCornerShape(PANEL_CORNER_RADIUS))
                .backgroundMaterial(true, PANEL_MATERIAL)
                .background(PANEL_BACKGROUND_TINT)
                .padding(24.dp, 26.dp, 24.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(PANEL_ITEM_GAP),
        content = content,
    )
}

/**
 * A panel whose content changes — the tool panel, one tool at a time — kept at the height of the
 * tallest of its [variants], with [shown] drawn at the top. A panel is placed by its centre, so one
 * that wrapped each variant would move its top edge every time the content changed; this way the
 * top stays put. The variants are measured, never drawn, so the height follows the content as it is.
 */
@Composable
internal fun <T> TallestOf(variants: List<T>, shown: T, content: @Composable (T) -> Unit) {
    SubcomposeLayout { constraints ->
        val loose = constraints.copy(minHeight = 0)
        val tallest =
            variants.maxOfOrNull { variant ->
                subcompose(variant to "measured") { content(variant) }
                    .maxOfOrNull { it.measure(loose).height } ?: 0
            } ?: 0
        val placeables = subcompose(shown to "shown") { content(shown) }.map { it.measure(loose) }
        val width = placeables.maxOfOrNull { it.width } ?: 0
        val height = maxOf(tallest, placeables.maxOfOrNull { it.height } ?: 0)
        layout(width, height) { placeables.forEach { it.place(0, 0) } }
    }
}

/** A panel's heading; [centered] for a centred panel. */
@Composable
internal fun PanelTitle(text: String, centered: Boolean = false) {
    Text(
        text = text,
        style = PicoTheme.typography.titleLarge.withPanelTextShadow(),
        color = PicoTheme.colorScheme.labelPrimary,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
    )
}

/** Small caps label over a group of controls — "HANDWRITING", "INK", "TODAY'S PROMPT". */
@Composable
internal fun PanelEyebrow(text: String) {
    Text(
        text = text.uppercase(),
        style =
            PicoTheme.typography.labelMedium
                .copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.12.em)
                .withPanelTextShadow(),
        color = PicoTheme.colorScheme.labelSecondary,
    )
}

/**
 * The day's prompt on the prompt bar, under its eyebrow: up to two lines, italic, a step over body.
 * [faint] for what stands in for it while it is hidden.
 */
@Composable
internal fun PromptText(text: String, faint: Boolean = false) {
    Text(
        text = text,
        style =
            PicoTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic).withPanelTextShadow(),
        color = if (faint) PicoTheme.colorScheme.labelSecondary else PicoTheme.colorScheme.labelPrimary,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Where the writer puts a prompt of their own, on the prompt bar in place of the day's: one line in
 * the prompt's own italic, up to [PROMPT_MAX_LENGTH] long. It takes the keyboard as soon as it shows,
 * and the keyboard's Done is [onDone].
 */
@Composable
internal fun PromptField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    val style = PicoTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic).withPanelTextShadow()
    TextField(
        value = value,
        onValueChange = { onValueChange(it.replace('\n', ' ').take(PROMPT_MAX_LENGTH)) },
        modifier = modifier.fillMaxWidth().focusRequester(focusRequester),
        placeholder = { Text(text = placeholder, style = style) },
        // Its own clear button, not SpatialUI's: that one is drawn dark, and cannot be tinted.
        trailingContent =
            if (value.isEmpty()) null
            else {
                {
                    Icon(
                        painter = painterResource(R.drawable.ic_dt_close),
                        contentDescription = uiString(R.string.prompt_clear),
                        modifier =
                            Modifier.clip(CircleShape)
                                .tappable({ onValueChange("") })
                                .padding(PROMPT_CLEAR_PADDING)
                                .size(PROMPT_CLEAR_SIZE),
                        tint = PicoTheme.colorScheme.labelPrimary,
                    )
                }
            },
        textStyle = style,
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        colors =
            TextFieldDefaults.textFieldColors(
                textColor = PicoTheme.colorScheme.labelPrimary,
                placeholderColor = PicoTheme.colorScheme.labelSecondary,
            ),
        clearable = false,
    )
}

/** A row of sibling controls, evenly gapped and vertically centred. */
@Composable
internal fun PanelRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PANEL_ITEM_GAP),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** A row whose items spread edge to edge, evenly spaced — the ink swatches. */
@Composable
internal fun PanelSpreadRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** A hairline separating two groups of controls on a panel. */
@Composable
internal fun PanelDivider() {
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .padding(vertical = PANEL_ITEM_GAP / 2)
                .height(DIVIDER_THICKNESS)
                .background(DIVIDER_COLOR)
    )
}

/**
 * The spatial half of every tap target: hover highlight, press glow and controller rumble.
 *
 * Tap works with no input plumbing anywhere: PICO OS delivers controller/hand ray hits on the
 * WindowContainer as ordinary pointer events, and each `AttachmentPanel` is a real `ComposeView`, so
 * from here on it is plain Compose click handling. PICO OS composites the hover highlight outside the
 * app process, so any interactor — ray, hand, eye — triggers it. Apply it after the caller's `clip`
 * so the highlight follows the same shape, and [spatialHoverEffect] goes before `clickable` so it
 * covers the same area the click does.
 *
 * It also makes the control's [sound] (see SoundEffects.kt) — null for a control whose action
 * makes its own.
 */
@Composable
private fun Modifier.tappable(
    onClick: () -> Unit,
    role: Role = Role.Button,
    sound: Sfx? = Sfx.Tap,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val effects = LocalSoundEffects.current
    return this.spatialHoverEffect()
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            role = role,
            onClick = {
                sound?.let { effects?.play(it) }
                onClick()
            },
        )
        .controllerHapticFeedback(interactionSource = interactionSource)
}

/**
 * The card recipe every tappable thing on a panel repeats. Prefer this over SpatialUI's `Button`,
 * which reads as a flat control next to the glass.
 *
 * Order in the chain matters: `clip` comes first so the material, the tint and the highlight all
 * follow the rounded corners. [selected] adds a warm wash on top of the glass. [fillWidth] = false
 * lets the card wrap its content, for a button that sits beside other content in a row; [centered]
 * centres the content, for tiles. [sound] is what a tap on it sounds like. [tint] is the wash over
 * the glass — the tour's button passes [TOUR_CARD_TINT].
 */
@Composable
internal fun PanelCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    fillWidth: Boolean = true,
    centered: Boolean = false,
    sound: Sfx? = Sfx.Tap,
    tint: Color = SUBPANEL_BACKGROUND_TINT,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier =
            modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                // Real depth: the card sits proud of the panel's glass surface.
                .offset(z = FLOATING_CARD_Z_OFFSET)
                .clip(RoundedCornerShape(PANEL_CARD_CORNER_RADIUS))
                .backgroundMaterial(true, SUBPANEL_MATERIAL)
                .background(tint)
                .then(if (selected) Modifier.background(SELECTED_CARD_TINT) else Modifier)
                .tappable(onClick, sound = sound)
                .padding(20.dp, 16.dp),
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * A [PanelCard] holding a line icon alone, wrapping it, for a control beside other content in a
 * row whose glyph says what it does. [description] names it, for whoever cannot see it.
 */
@Composable
internal fun PanelIconCard(glyph: Painter, description: String, onClick: () -> Unit, sound: Sfx? = Sfx.Tap) {
    PanelCard(onClick = onClick, fillWidth = false, sound = sound) {
        Icon(
            painter = glyph,
            contentDescription = description,
            modifier = Modifier.size(GLYPH_SIZE),
            tint = PicoTheme.colorScheme.labelPrimary,
        )
    }
}

/**
 * A fixed-height [PanelCard] with its content centred, for grids of choices (the handwriting
 * samples). Give it `Modifier.weight(1f)` inside a [PanelRow] so the tiles share the width.
 */
@Composable
internal fun PanelTile(
    onClick: () -> Unit,
    selected: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    PanelCard(
        onClick = onClick,
        modifier = modifier.height(TILE_HEIGHT),
        selected = selected,
        centered = true,
        sound = Sfx.Select,
        content = content,
    )
}

/**
 * A line icon plus a one-line label, the content of most cards. The `ic_dt_*` glyphs are drawn in
 * white and tinted here to the label colour; [label] may be null for an icon-only card.
 */
@Composable
internal fun GlyphLabel(glyph: Painter, label: String?, emphasized: Boolean = false) {
    Icon(
        painter = glyph,
        contentDescription = label,
        modifier = Modifier.size(GLYPH_SIZE),
        tint = PicoTheme.colorScheme.labelPrimary,
    )
    if (label != null) {
        Spacer(modifier = Modifier.width(GLYPH_GAP))
        Text(
            text = label,
            style =
                PicoTheme.typography.bodyLarge
                    .copy(fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal)
                    .withPanelTextShadow(),
            color = PicoTheme.colorScheme.labelPrimary,
        )
    }
}

/** A sample word set in one of the journal's handwriting fonts, for the handwriting tiles. */
@Composable
internal fun HandwritingSample(text: String, fontFamily: FontFamily, fontWeight: FontWeight) {
    Text(
        text = text,
        style =
            PicoTheme.typography.titleLarge
                .copy(fontFamily = fontFamily, fontWeight = fontWeight, fontSize = HANDWRITING_SAMPLE_SIZE)
                .withPanelTextShadow(),
        color = PicoTheme.colorScheme.labelPrimary,
    )
}

/** A round ink swatch. The selected one gets a white ring. */
@Composable
internal fun InkDot(color: Color, selected: Boolean, onClick: () -> Unit, label: String) {
    Box(
        modifier =
            Modifier.size(INK_DOT_SIZE)
                .clip(CircleShape)
                .then(
                    if (selected) Modifier.border(SELECTION_RING_WIDTH, SELECTION_RING_COLOR, CircleShape)
                    else Modifier
                )
                .padding(if (selected) SELECTION_RING_WIDTH * 2 else 0.dp)
                .clip(CircleShape)
                .background(color)
                .tappable(onClick, role = Role.RadioButton, sound = Sfx.Select)
                .semantics { contentDescription = label },
    )
}

/**
 * A nib size choice: a dot of [dotSize] inside a fixed rounded-square hit area, so every nib is
 * equally easy to hit however thin the stroke it stands for. The selected one gets the square
 * outlined.
 */
@Composable
internal fun NibDot(dotSize: Dp, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(NIB_CORNER_RADIUS)
    Box(
        modifier =
            Modifier.size(NIB_HIT_SIZE)
                .clip(shape)
                .then(if (selected) Modifier.background(SELECTED_CARD_TINT) else Modifier)
                .then(
                    if (selected) Modifier.border(SELECTION_RING_WIDTH, SELECTION_RING_COLOR, shape)
                    else Modifier
                )
                .tappable(onClick, role = Role.RadioButton, sound = Sfx.Select),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier.size(dotSize).clip(CircleShape).background(PicoTheme.colorScheme.labelPrimary)
        )
    }
}

/**
 * A medium choice: the tool's [glyph] in the same hit area as a [NibDot], so the row of media lines
 * up with the row of nibs. The selected one gets the square outlined.
 */
@Composable
internal fun MediumChoice(glyph: Painter, label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(NIB_CORNER_RADIUS)
    Box(
        modifier =
            Modifier.size(NIB_HIT_SIZE)
                .clip(shape)
                .then(if (selected) Modifier.background(SELECTED_CARD_TINT) else Modifier)
                .then(
                    if (selected) Modifier.border(SELECTION_RING_WIDTH, SELECTION_RING_COLOR, shape)
                    else Modifier
                )
                .tappable(onClick, role = Role.RadioButton, sound = Sfx.Select),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = glyph,
            contentDescription = label,
            modifier = Modifier.size(MEDIUM_GLYPH_SIZE),
            tint = PicoTheme.colorScheme.labelPrimary,
        )
    }
}

/**
 * The pill-shaped track the sticker theme tabs sit in. It scrolls sideways, so more themes than
 * fit simply run off the edge, as in the design. A track that does not [scroll] holds a few choices
 * that share its whole width — give each chip `Modifier.weight(1f)` — as the photo sizes do.
 */
@Composable
internal fun PanelTabTrack(scroll: Boolean = true, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                // Same depth as a PanelCard: sharing the panel's plane makes the two surfaces
                // fight and render torn.
                .offset(z = FLOATING_CARD_Z_OFFSET)
                .clip(CircleShape)
                .background(SUBPANEL_BACKGROUND_TINT)
                .then(if (scroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
                .padding(TAB_TRACK_PADDING),
        horizontalArrangement = Arrangement.spacedBy(TAB_TRACK_PADDING),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * A square sticker on the sheet, to be dragged off onto the diary. While its sticker is away in the
 * hand ([grabbed]) the tile shows what the design calls a die-cut ghost: the art faded inside a
 * dashed outline, the slot it was peeled from.
 *
 * The drag is a spatial one (`detectSpatialDragGesture`): it reports the ray's movement in 3D, and
 * keeps reporting it after the ray has left the panel, which a flat drag would not. [onDragStart]
 * gets where the tile's centre is relative to the centre of the panel it sits on, in pixels, so
 * the sticker in the hand can appear right on top of the tile; [onDrag] gets each step of the drag
 * in pixels, z towards the user; [onDragEnd] is told whether the drag was cancelled.
 */
@Composable
internal fun StickerTile(
    art: Painter,
    name: String,
    grabbed: Boolean,
    onDragStart: (fromPanelCenter: Offset) -> Unit,
    onDrag: (Offset3D) -> Unit,
    onDragEnd: (cancelled: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PANEL_CARD_CORNER_RADIUS)
    val context = LocalContext.current
    var fromPanelCenter by remember { mutableStateOf(Offset.Zero) }
    val currentFromPanelCenter by rememberUpdatedState(fromPanelCenter)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    Box(
        modifier =
            modifier
                .aspectRatio(1f)
                // Real depth, like a PanelCard.
                .offset(z = FLOATING_CARD_Z_OFFSET)
                .onGloballyPositioned { tile ->
                    val panel = tile.findRootCoordinates().size
                    val center =
                        tile.positionInRoot() + Offset(tile.size.width / 2f, tile.size.height / 2f)
                    fromPanelCenter = center - Offset(panel.width / 2f, panel.height / 2f)
                }
                .clip(shape)
                .then(
                    if (grabbed) Modifier.dashedOutline(PANEL_CARD_CORNER_RADIUS)
                    else
                        Modifier.backgroundMaterial(true, SUBPANEL_MATERIAL)
                            .background(SUBPANEL_BACKGROUND_TINT)
                )
                .spatialHoverEffect()
                .pointerInput(Unit) {
                    detectSpatialDragGesture(
                        context = context,
                        onDragStart = { _, _ -> currentOnDragStart(currentFromPanelCenter) },
                        onDragEnd = { currentOnDragEnd(false) },
                        onDragCancel = { currentOnDragEnd(true) },
                    ) { drag ->
                        currentOnDrag(drag.dragAmount)
                    }
                }
                .padding(STICKER_TILE_PADDING),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = art,
            contentDescription = name,
            modifier = Modifier.fillMaxSize().alpha(if (grabbed) GRABBED_STICKER_ALPHA else 1f),
            // Full-colour illustrations: tinting would flatten them to silhouettes.
            tint = Color.Unspecified,
        )
    }
}

private fun Modifier.dashedOutline(cornerRadius: Dp): Modifier = drawBehind {
    val stroke = DASH_STROKE_WIDTH.toPx()
    drawRoundRect(
        color = DASH_COLOR,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(cornerRadius.toPx()),
        style =
            Stroke(
                width = stroke,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH_LENGTH.toPx(), DASH_GAP.toPx())),
            ),
    )
}

/**
 * The see-through surface laid over each open page of the diary — what takes the writing, the ink
 * and the stickers. It has no background of its own: the paper is the 3D page underneath.
 *
 * [onTap], when set, gets taps on the bare paper as fractions (0..1) of the page — across, then
 * down. Taps that land on something placed on the page (a text block) are that thing's, not this.
 * Place children with [atPageFraction].
 *
 * What is on the page does not show in the strip [hidden], across it as fractions of the page's
 * width: on the right page the ribbon lies over the paper there, and what reaches into it goes under
 * it. Only the drawing is cut: the page keeps its size, and taps and strokes still reach all of it.
 */
@Composable
internal fun PageSurface(
    onTap: ((Offset) -> Unit)?,
    hidden: ClosedFloatingPointRange<Float>? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    var pageSize by remember { mutableStateOf(IntSize.Zero) }
    val laidOut = remember { PageCoordinates() }
    Box(
        modifier =
            Modifier.fillMaxSize()
                .onSizeChanged { pageSize = it }
                // Placed before its children are, so they can measure themselves against it.
                .onPlaced { laidOut.coordinates = it }
                .then(
                    if (hidden == null) Modifier
                    else
                        Modifier.drawWithContent {
                            clipRect(
                                left = size.width * hidden.start,
                                right = size.width * hidden.endInclusive,
                                clipOp = ClipOp.Difference,
                            ) {
                                this@drawWithContent.drawContent()
                            }
                        }
                )
                .then(
                    if (onTap == null) Modifier
                    else
                        Modifier.pointerInput(onTap) {
                            detectTapGestures { at ->
                                onTap(Offset(at.x / size.width, at.y / size.height))
                            }
                        }
                )
    ) {
        // Children that move by dragging need the page's size to turn pixels into fractions.
        CompositionLocalProvider(
            LocalPageSize provides pageSize,
            LocalPageCoordinates provides laidOut::coordinates,
        ) {
            content()
        }
    }
}

/** The size of the [PageSurface] a child sits on, in pixels. */
private val LocalPageSize = compositionLocalOf { IntSize.Zero }

/** Where a [PageSurface] was last placed — see [LocalPageCoordinates]. */
private class PageCoordinates {
    var coordinates: LayoutCoordinates? = null
}

/**
 * The [PageSurface] a child sits on, as laid out — to measure where on the page the child is. A
 * page panel shows only a stretch of the page (see `pageWindow`), so its root is not the page.
 */
internal val LocalPageCoordinates = staticCompositionLocalOf<() -> LayoutCoordinates?> { { null } }

/**
 * Places a child of a [PageSurface] with its top-left corner at ([x], [y]) and its width at
 * [widthFraction], all as fractions of the page — so it sits on the same spot of the paper at any
 * panel size. A child that may [fit] takes as little of that width as it needs.
 */
internal fun Modifier.atPageFraction(x: Float, y: Float, widthFraction: Float, fit: Boolean = false): Modifier =
    atPageFraction(x, y, { widthFraction }, fit)

/**
 * [atPageFraction], its width read as it is laid out: a width that changes — a text block being
 * resized — lays out this alone again, never what else is on the page.
 */
internal fun Modifier.atPageFraction(x: Float, y: Float, widthFraction: () -> Float, fit: Boolean = false): Modifier =
    layout { measurable, constraints ->
        val width = (constraints.maxWidth * widthFraction()).roundToInt()
        val placeable =
            measurable.measure(
                constraints.copy(minWidth = if (fit) 0 else width, maxWidth = width, minHeight = 0)
            )
        // The node spans the whole page and places the child inside it. Sized to the child but
        // drawn offset, its bounds would no longer cover the child, and taps on it would miss.
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(
                (constraints.maxWidth * x).roundToInt(),
                (constraints.maxHeight * y).roundToInt(),
            )
        }
    }

/**
 * Shifts a child of a [PageSurface] by [shift] — fractions of the page, read as it is drawn — on a
 * layer of its own, put after [atPageFraction]. For a drag under way (see
 * `JournalState.moveShift`): moving the layer redraws nothing, neither the child nor what else is on
 * the page. Compose moves the child's input with the layer, so the drag goes on.
 *
 * **The layer is the child's size**, with room for its handles ([withHandleRoom]), never the
 * page's: a panel leaves out a layer whose bounds lie off its stretch, and a page-sized layer,
 * shifted, would keep bounds far from the child — carried onto the facing page, the child would be
 * missing from that page's panels, or show cut at their seams.
 */
@Composable
internal fun Modifier.shiftedOnPage(shift: () -> Offset): Modifier {
    val page = LocalPageSize.current
    return withHandleRoom(
        PAGE_HANDLE_ROOM,
        Modifier.graphicsLayer {
            val by = shift()
            translationX = by.x * page.width
            translationY = by.y * page.height
        },
    )
}

/**
 * A block of writing on a page, typed with the system keyboard and drawn in the block's own hand
 * and ink — no field chrome, so it reads as written on the paper.
 *
 * [selected] outlines it, and with [showControls] offers a delete button (top right), a rotate
 * handle (bottom left) and a width handle (bottom right, [onResize]); the block is drawn turned by
 * [rotation] and [turn] — a turn under way, read as it is drawn — its lines set by [textAlign]
 * across its width; [onGestureEnd] once a drag moving it or a turn ends; while [editable] a
 * selected block also takes the keyboard.
 *
 * With [showControls] — the Write tool — a block not [editable] is moved like a sticker or a photo,
 * by dragging the block itself: selected first if it was not, never with the keyboard. A tap on it
 * is [onTap]: the first selects it, the next types into it (see `JournalState.typing`). Once it
 * takes the keyboard the field has its own gestures: a tap places the cursor, a drag selects words.
 *
 * The keyboard's Enter key starts a new line in the same block, and the text also wraps at the
 * block's edge. A block is let go by tapping bare paper or picking another tool, and the keyboard
 * goes with it.
 *
 * A block that may [fitWidth] is only as wide as its longest line — or its "Write here…", while it
 * is empty — within the width it is given, which its lines wrap at. The first time what is typed
 * into it wraps there, [onWidthFilled]: that width is the one the writer has chosen. While it is
 * being moved its lines still fit the room it is moved into; but if it is left wrapping at the edge,
 * the next move, turn or resize keeps the width it has.
 *
 * A block never grows past the bottom of its page, [top] being where it starts down it. A key that
 * would make it is not written, and [onRefuse] — the stop's sound; deleting is always taken. Its
 * width handle stops before its lines would reach that far, and while it is selected
 * [onTooBigSizes] gets the [TextSize]s it would run off the page in, which the Write panel does not
 * offer. Its height is measured unturned.
 */
@Composable
internal fun PageTextBlock(
    text: String,
    fontFamily: FontFamily,
    fontWeight: FontWeight,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    textAlign: TextAlign,
    ink: Color,
    selected: Boolean,
    editable: Boolean,
    showControls: Boolean,
    onTextChange: (String) -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onMove: (dx: Float, dy: Float) -> Unit,
    rotation: Float,
    onRotate: (degrees: Float) -> Unit,
    onResize: (dw: Float, shownWidth: Float, pageAspect: Float) -> Unit,
    onGestureStart: () -> Unit,
    modifier: Modifier = Modifier,
    fitWidth: Boolean = false,
    onWidthFilled: () -> Unit = {},
    top: Float = 0f,
    onRefuse: () -> Unit = {},
    onTooBigSizes: (Set<TextSize>) -> Unit = {},
    onTap: () -> Unit = {},
    turn: () -> Float = { 0f },
    onGestureEnd: () -> Unit = {},
) {
    var blockSize by remember { mutableStateOf(IntSize.Zero) }
    val measurer = rememberTextMeasurer()
    val pageSize = LocalPageSize.current
    // The width the block is given to lay its lines out in — all of it, or as much as a block that
    // fits its writing may take — which is where they wrap.
    var givenWidth by remember { mutableIntStateOf(0) }
    val padding = with(LocalDensity.current) { PAGE_TEXT_PADDING.roundToPx() }
    // Seen while laying the block out, acted on once it is laid out. The text it was last laid out
    // with tells a line wrapped by typing from one wrapped already, before the keyboard came.
    var filled by remember { mutableStateOf(false) }
    val laidOutText = remember { arrayOfNulls<String>(1) }
    val currentOnWidthFilled by rememberUpdatedState(onWidthFilled)
    LaunchedEffect(filled) {
        if (filled) {
            filled = false
            currentOnWidthFilled()
        }
    }
    val placeholder = uiString(R.string.page_write_here)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(selected, editable) {
        if (selected && editable) focusRequester.requestFocus() else focusManager.clearFocus()
    }
    val style =
        TextStyle(
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontSize = fontSize,
            lineHeight = lineHeight,
            color = ink,
            textAlign = textAlign,
        )
    val shown = if (text.isEmpty() && selected) placeholder else text
    // How tall [content] makes the block, in [at], its lines wrapping at [width] — as the field
    // lays it out — and whether a block that tall would run off the bottom of the page.
    fun heightOf(content: String, at: TextStyle = style, width: Int = givenWidth): Int =
        measurer
            .measure(content, at, constraints = Constraints(maxWidth = (width - 2 * padding).coerceAtLeast(0)))
            .size
            .height + 2 * padding
    fun runsOff(height: Int): Boolean =
        givenWidth > 0 && pageSize.height > 0 && height > pageSize.height * (1f - top)
    // Taller than now and off the page: refused. Never shorter, so deleting is always taken.
    fun outgrows(height: Int): Boolean = runsOff(height) && height > heightOf(text)
    val tooBig =
        remember(text, fontFamily, fontWeight, fontSize, givenWidth, pageSize, top, selected) {
            if (!selected || givenWidth == 0) emptySet()
            else
                TextSize.entries
                    .filter { size ->
                        size.fontSize != fontSize &&
                            outgrows(heightOf(text, style.copy(fontSize = size.fontSize, lineHeight = size.lineHeight)))
                    }
                    .toSet()
        }
    val currentOnTooBigSizes by rememberUpdatedState(onTooBigSizes)
    LaunchedEffect(tooBig, selected) { if (selected) currentOnTooBigSizes(tooBig) }
    // Keeps the width it is given; and, fitting its writing, measures it as the field will lay it
    // out, the longest line wrapping at the width given — then gives the field just that, and the
    // room the cursor takes after it.
    val fit =
        Modifier.layout { measurable, constraints ->
            givenWidth = constraints.maxWidth
            if (!fitWidth) {
                val placeable = measurable.measure(constraints)
                return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            val room = (constraints.maxWidth - 2 * padding).coerceAtLeast(0)
            val lines = measurer.measure(shown, style, constraints = Constraints(maxWidth = room))
            // More lines than the writer broke it into: one wrapped at the edge, as it was typed.
            val typed = editable && text.isNotEmpty() && text != laidOutText[0]
            if (typed && lines.lineCount > text.count { it == '\n' } + 1) filled = true
            laidOutText[0] = text
            val width =
                (lines.size.width + 2 * padding + PAGE_TEXT_CURSOR_ROOM.roundToPx())
                    .coerceAtMost(constraints.maxWidth)
            val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
    // A move, a turn or a resize starting. A block fitting its writing that already wraps at the
    // edge — moved there, or written before blocks kept the width they filled — keeps that width
    // from now on.
    val startGesture = {
        onGestureStart()
        if (fitWidth && text.isNotEmpty() && givenWidth > 0) {
            val lines =
                measurer.measure(
                    text,
                    style,
                    constraints = Constraints(maxWidth = (givenWidth - 2 * padding).coerceAtLeast(0)),
                )
            if (lines.lineCount > text.count { it == '\n' } + 1) onWidthFilled()
        }
    }
    val context = LocalContext.current
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentStartGesture by rememberUpdatedState(startGesture)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnGestureEnd by rememberUpdatedState(onGestureEnd)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentPageSize by rememberUpdatedState(pageSize)
    val currentRotation by rememberUpdatedState(rotation)
    // Moved by dragging it, as a sticker is — each gesture its own pointerInput, as they see one
    // event stream. Not while it takes the keyboard: then a drag is the field's, selecting words.
    val handled =
        if (!showControls || editable) Modifier
        else
            Modifier.pointerInput(Unit) { detectTapGestures { currentOnTap() } }
                .pointerInput(Unit) {
                    detectSpatialDragGesture(
                        context = context,
                        onDragStart = { _, _ ->
                            if (!currentSelected) currentOnSelect()
                            currentStartGesture()
                        },
                        onDragEnd = { currentOnGestureEnd() },
                        onDragCancel = { currentOnGestureEnd() },
                    ) { drag ->
                        val page = currentPageSize
                        if (page.width > 0 && page.height > 0) {
                            // Arrives in the block's turned frame; the page's is what it moves in.
                            val step = Offset(drag.dragAmount.x, drag.dragAmount.y).turnedBy(currentRotation)
                            currentOnMove(step.x / page.width, step.y / page.height)
                        }
                    }
                }
    Box(modifier = modifier.then(fit).onSizeChanged { blockSize = it }) {
        // Rotated about its own centre — after the placement, so it turns in place. A graphics
        // layer also turns the block's input, so taps, drags and handles keep working at any angle.
        Box(modifier = Modifier.graphicsLayer { rotationZ = rotation + turn() }.then(handled)) {
            BasicTextField(
                value = text,
                onValueChange = { new -> if (outgrows(heightOf(new))) onRefuse() else onTextChange(new) },
                enabled = editable,
                textStyle = style,
                cursorBrush = SolidColor(ink),
                modifier =
                    Modifier.fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { if (it.isFocused) onSelect() }
                        .then(if (selected) Modifier.dashedOutline(PAGE_TEXT_CORNER_RADIUS) else Modifier)
                        // Inside the outline, which is the page's own marking, not ink.
                        .inkOnPaper(WRITTEN_INK_LOOK)
                        .padding(PAGE_TEXT_PADDING),
                decorationBox = { field ->
                    if (text.isEmpty() && selected) {
                        Text(text = placeholder, style = style.copy(color = ink.copy(alpha = 0.4f)))
                    }
                    field()
                },
            )
        }
        // The handles on a layer of their own, turned with the block, with room for them (see
        // [withHandleRoom]) — the field's own layer is left as it is, as is how it shows its cursor.
        if (selected && showControls) {
            Box(
                modifier =
                    Modifier.matchParentSize()
                        .withHandleRoom(PAGE_HANDLE_ROOM, Modifier.graphicsLayer { rotationZ = rotation + turn() })
            ) {
                PageItemControls(
                    itemSize = blockSize,
                    onGestureStart = startGesture,
                    onGestureEnd = onGestureEnd,
                    onRotate = onRotate,
                    // Narrower is taller: it stops before its lines would run off the page.
                    onResize = { dw, shownWidth, pageAspect ->
                        val narrower = ((shownWidth + dw) * pageSize.width).roundToInt()
                        if (dw >= 0f || !outgrows(heightOf(text, width = narrower))) {
                            onResize(dw, shownWidth, pageAspect)
                        }
                    },
                    onDelete = onDelete,
                )
            }
        }
    }
}

/**
 * [layer] — the graphics layer that turns a page item — made [room] larger than the item on every
 * side, the item keeping its own size and place. A page is several panels (see `JournalPages.kt`),
 * each drawing the whole page, and a panel leaves out a layer lying wholly off its stretch — with
 * everything in it, the item's handles too, which reach past the item: a handle lying over a seam
 * would show only on the panel the item is on, cut off at the seam. Room for the handles keeps them
 * in the layer's bounds, so the next panel draws its share of them. The layer stays centred on the
 * item, so it still turns and scales about the item's centre.
 */
private fun Modifier.withHandleRoom(room: Dp, layer: Modifier): Modifier =
    layout { measurable, constraints ->
        val m = room.roundToPx()
        val placeable = measurable.measure(constraints.grownBy(2 * m))
        layout(placeable.width - 2 * m, placeable.height - 2 * m) { placeable.place(-m, -m) }
    }
        .then(layer)
        .layout { measurable, constraints ->
            val m = room.roundToPx()
            val placeable = measurable.measure(constraints.grownBy(-2 * m))
            layout(placeable.width + 2 * m, placeable.height + 2 * m) { placeable.place(m, m) }
        }

/** These constraints [by] pixels larger — or smaller, given a negative [by] — each way. */
private fun Constraints.grownBy(by: Int): Constraints {
    fun grown(size: Int) = if (size == Constraints.Infinity) size else (size + by).coerceAtLeast(0)
    return Constraints(grown(minWidth), grown(maxWidth), grown(minHeight), grown(maxHeight))
}

/**
 * The handles a selected page item wears — a text block, a sticker or a photo — white glyphs, all
 * outside it: delete under its middle, rotate round its bottom-right corner and, given [onResize] —
 * a text block's width — width off the middle of its right edge. Each item moves by being dragged
 * itself. Where the page ends before there is room for delete under the item, it goes above it.
 * [itemSize] is the item's own size, which the rotate handle turns about the centre of.
 * [onGestureStart] runs as a turn or a resize begins, so each one is a single step for Undo, and
 * [onGestureEnd] as it ends.
 */
@Composable
private fun BoxScope.PageItemControls(
    itemSize: IntSize,
    onGestureStart: () -> Unit,
    onGestureEnd: () -> Unit,
    onRotate: (degrees: Float) -> Unit,
    onDelete: () -> Unit,
    onResize: ((dw: Float, shownWidth: Float, pageAspect: Float) -> Unit)? = null,
) {
    val deleteReach = PAGE_DELETE_DROP + PAGE_HANDLE_SIZE / 2
    val deleteReachPx = with(LocalDensity.current) { deleteReach.toPx() }
    var deleteAbove by remember { mutableStateOf(false) }
    // Where the item lies on the page, turned or not, says which side delete has room on.
    Box(
        modifier =
            Modifier.matchParentSize().onGloballyPositioned { item ->
                val page = item.findRootCoordinates().size
                deleteAbove = item.boundsInRoot().bottom + deleteReachPx > page.height
            }
    )
    PageRotateHandle(
        blockSize = itemSize,
        onStart = onGestureStart,
        onEnd = onGestureEnd,
        onRotate = onRotate,
        modifier = Modifier.align(Alignment.BottomEnd),
    )
    if (onResize != null) {
        PageWidthHandle(
            blockSize = itemSize,
            onStart = onGestureStart,
            onEnd = onGestureEnd,
            onResize = onResize,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
    Box(
        modifier =
            Modifier.align(if (deleteAbove) Alignment.TopCenter else Alignment.BottomCenter)
                .offsetXY(y = if (deleteAbove) -(PAGE_HANDLE_SIZE / 2 + PAGE_DELETE_DROP) else PAGE_HANDLE_SIZE / 2 + PAGE_DELETE_DROP)
                .size(PAGE_HANDLE_SIZE)
                .clip(CircleShape)
                .handleHoverGroup(PageHandleHover.delete)
                .tappable(onDelete, sound = Sfx.Remove),
        contentAlignment = Alignment.Center,
    ) {
        PageHandleGlyph(
            painter = painterResource(R.drawable.ic_dt_trash),
            description = uiString(R.string.page_delete),
            size = PAGE_HANDLE_GLYPH_SIZE,
        )
    }
}

/**
 * The hover groups the page item handles light up in, one per handle — shared by every page panel.
 * A page is several panels (see `JournalPages.kt`), each drawing the whole page, and the system
 * lights a control looked at only on the panel the gaze lands on: a handle lying across a seam lit
 * up cut in two. In one group, both its halves light together. Only one item on the pages is
 * selected at a time, so one group per handle is enough.
 */
private object PageHandleHover {
    val rotate: SpatialHoverEffectGroup = SpatialHoverEffectGroup.obtain()
    val width: SpatialHoverEffectGroup = SpatialHoverEffectGroup.obtain()
    val delete: SpatialHoverEffectGroup = SpatialHoverEffectGroup.obtain()
}

/** In [group], lit when any of its copies is looked at — see [PageHandleHover]. */
private fun Modifier.handleHoverGroup(group: SpatialHoverEffectGroup): Modifier =
    spatialHoverEffectGroup(group.behavior(SpatialHoverEffectGroup.Behavior.TriggerAndResponder))

/** A page item handle's white line glyph, a soft shadow under it so it reads on the palest paper. */
@Composable
private fun PageHandleGlyph(painter: Painter, description: String?, size: Dp) {
    Box(contentAlignment = Alignment.Center) {
        Icon(
            painter = painter,
            contentDescription = null,
            modifier =
                Modifier.size(size)
                    .offsetXY(y = PAGE_HANDLE_SHADOW_OFFSET)
                    .blur(PAGE_HANDLE_SHADOW_BLUR, BlurredEdgeTreatment.Unbounded),
            tint = PAGE_HANDLE_SHADOW,
        )
        Icon(painter = painter, contentDescription = description, modifier = Modifier.size(size), tint = Color.White)
    }
}

/**
 * A sticker stuck on a page: the die-cut art, square, turned by [rotation] and [turn] — a turn
 * under way, read as it is drawn — about its centre; [onGestureEnd] once that turn ends.
 *
 * While [interactive] (the Stickers tool) a tap selects it, a selected sticker is outlined and
 * wears rotate and delete handles, and dragging the sticker itself lifts it off the page — which is
 * how it moves:
 * [onLiftStart], then each step of the ray in [onLift] (pixels in this page's plane, z off it), then
 * [onLiftEnd]. That drag is a spatial one, so it carries on past the edge of the page. While it is
 * [lifted] the sticker is in the hand, so it is drawn invisible here — but stays composed, because
 * the drag carrying it is this composable's and would end with it. Otherwise
 * the sticker takes no input at all, so drawing and writing pass straight through it.
 *
 * A [fresh] sticker, just stuck down, is pressed onto the paper ([rememberStickerPress]): it lands a
 * little large and settles to its size; [onSettled] once it has.
 */
@Composable
internal fun PageSticker(
    art: Painter,
    name: String,
    rotation: Float,
    selected: Boolean,
    lifted: Boolean,
    interactive: Boolean,
    onSelect: () -> Unit,
    onGestureStart: () -> Unit,
    onRotate: (degrees: Float) -> Unit,
    onDelete: () -> Unit,
    onLiftStart: () -> Unit,
    onLift: (Offset3D) -> Unit,
    onLiftEnd: (cancelled: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    fresh: Boolean = false,
    onSettled: () -> Unit = {},
    turn: () -> Float = { 0f },
    onGestureEnd: () -> Unit = {},
) {
    var stickerSize by remember { mutableStateOf(IntSize.Zero) }
    val press = rememberStickerPress(fresh, onSettled)
    val context = LocalContext.current
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnLiftStart by rememberUpdatedState(onLiftStart)
    val currentOnLift by rememberUpdatedState(onLift)
    val currentOnLiftEnd by rememberUpdatedState(onLiftEnd)
    val currentRotation by rememberUpdatedState(rotation)
    Box(
        modifier =
            modifier
                .withHandleRoom(
                    if (selected && interactive && !lifted) PAGE_HANDLE_ROOM else 0.dp,
                    Modifier.graphicsLayer {
                        rotationZ = rotation + turn()
                        alpha = if (lifted) 0f else 1f
                        // Read here, at draw time: the press redraws the sticker, never recomposes it.
                        scaleX = press.value
                        scaleY = press.value
                    },
                )
                .onSizeChanged { stickerSize = it }
    ) {
        Icon(
            painter = art,
            contentDescription = name,
            modifier =
                Modifier.fillMaxWidth()
                    .aspectRatio(1f)
                    .then(if (selected) Modifier.dashedOutline(PAGE_TEXT_CORNER_RADIUS) else Modifier)
                    .then(
                        if (interactive)
                            Modifier.pointerInput(Unit) {
                                    detectTapGestures { currentOnSelect() }
                                }
                                // Its own pointerInput: gestures sharing one see one event stream.
                                .pointerInput(Unit) {
                                    detectSpatialDragGesture(
                                        context = context,
                                        onDragStart = { _, _ -> currentOnLiftStart() },
                                        onDragEnd = { currentOnLiftEnd(false) },
                                        onDragCancel = { currentOnLiftEnd(true) },
                                    ) { drag ->
                                        // Arrives in the sticker's turned frame; the page's is
                                        // what the lift moves in.
                                        val step = drag.dragAmount
                                        val flat = Offset(step.x, step.y).turnedBy(currentRotation)
                                        currentOnLift(Offset3D(flat.x, flat.y, step.z))
                                    }
                                }
                        else Modifier
                    ),
            // Full-colour illustrations: tinting would flatten them to silhouettes.
            tint = Color.Unspecified,
        )
        if (selected && interactive && !lifted) {
            PageItemControls(
                itemSize = stickerSize,
                onGestureStart = onGestureStart,
                onGestureEnd = onGestureEnd,
                onRotate = onRotate,
                onDelete = onDelete,
            )
        }
    }
}

/**
 * How a sticker is pressed onto the paper as it is stuck down: it lands [STICKER_PRESS_FROM] times
 * its size and springs to it — [STICKER_PRESS_DAMPING] lets it give a touch past, as a thumb
 * pressing it flat would — settling in about a fifth of a second.
 */
internal const val STICKER_PRESS_FROM = 1.12f
internal const val STICKER_PRESS_DAMPING = 0.5f
internal const val STICKER_PRESS_STIFFNESS = 900f

/**
 * Presses a sticker down each time it is [fresh]ly stuck — its scale, read at draw time — and calls
 * [onSettled] once it has settled.
 */
@Composable
private fun rememberStickerPress(fresh: Boolean, onSettled: () -> Unit): Animatable<Float, AnimationVector1D> {
    val scale = remember { Animatable(1f) }
    val currentOnSettled by rememberUpdatedState(onSettled)
    LaunchedEffect(fresh) {
        if (!fresh) return@LaunchedEffect
        scale.snapTo(STICKER_PRESS_FROM)
        scale.animateTo(1f, spring(STICKER_PRESS_DAMPING, STICKER_PRESS_STIFFNESS))
        currentOnSettled()
    }
    return scale
}

// ---------------------------------------------------------------------------------------------
// Photos on the pages (JournalPhotos.kt)
// ---------------------------------------------------------------------------------------------

/*
 * A photo is mounted as a print: on [PHOTO_PRINT_PAPER] with a border of its [PhotoFrame]'s (a
 * fraction of the photo's width — an instant print's wide bottom margin), or bare under album
 * corners; taped down at its top corners, or held by [PHOTO_CORNER] corners. Its picture is cropped
 * to an aspect between [PHOTO_MIN_ASPECT] and [PHOTO_MAX_ASPECT] — a panorama would be a ribbon —
 * and printed a little quieter and warmer than the screen shows it ([PHOTO_SATURATION]). It casts a
 * soft shadow onto the paper, [PHOTO_SHADOW_REACH] of its width.
 *
 * **A photo just added develops**, as an instant print does, over [PHOTO_DEVELOP_MILLIS]: it lands
 * ([PHOTO_LAND_SCALE], over the first [PHOTO_LAND] of it), its picture coming up out of a milky
 * [PHOTO_DEVELOP_MILK] — grey and flat at first ([PHOTO_DEVELOP_CONTRAST]), the colour last, the
 * edges after the middle ([PHOTO_DEVELOP_EDGE]).
 */
internal val PHOTO_PRINT_PAPER = Color(0xFFF8F5EE)
internal val PHOTO_DEVELOP_MILK = Color(0xFFCDD1C4)
internal const val PHOTO_DEVELOP_MILLIS = 3600
internal const val PHOTO_DEVELOP_CONTRAST = 0.5f
internal const val PHOTO_DEVELOP_EDGE = 0.7f
internal const val PHOTO_LAND = 0.09f
internal const val PHOTO_LAND_SCALE = 0.07f
internal const val PHOTO_MIN_ASPECT = 0.72f
internal const val PHOTO_MAX_ASPECT = 1.36f
internal const val PHOTO_SATURATION = 0.9f
internal const val PHOTO_WARMTH = 0.03f
internal val PHOTO_SHADOW = Color(0xFF2B2018)
internal const val PHOTO_SHADOW_ALPHA = 0.18f
internal const val PHOTO_SHADOW_REACH = 0.02f

/** Washi tape across a taped print's top corners: its length and width (of the photo's), its slant. */
internal val PHOTO_TAPE = Color(0xFFE6D8B8)
internal const val PHOTO_TAPE_ALPHA = 0.8f
internal const val PHOTO_TAPE_LENGTH = 0.32f
internal const val PHOTO_TAPE_WIDTH = 0.085f
internal const val PHOTO_TAPE_ANGLE = 38f
internal const val PHOTO_TAPE_TEETH = 4

/** Album corners: how long each leg is (of the photo's width), and how far off the corner it reaches. */
internal val PHOTO_CORNER = Color(0xFF3A2F28)
internal const val PHOTO_CORNER_SIZE = 0.15f
internal const val PHOTO_CORNER_OVERHANG = 0.015f

/** How big a frame's sample is on the Photos panel. */
internal val PHOTO_SAMPLE_SIZE = 60.dp

/** A frame's sample shows this picture: sky over a field. */
private val PHOTO_SAMPLE_SCENE =
    Brush.verticalGradient(
        0f to Color(0xFFB4C8D6),
        0.6f to Color(0xFFE2DAC4),
        0.61f to Color(0xFFA3B48A),
        1f to Color(0xFF7C9270),
    )

/** A frame's border, as fractions of the photo's width. */
private class PhotoBorder(val side: Float, val top: Float, val bottom: Float)

private fun PhotoFrame.border(): PhotoBorder =
    when (this) {
        PhotoFrame.Instant -> PhotoBorder(side = 0.06f, top = 0.06f, bottom = 0.21f)
        PhotoFrame.Taped -> PhotoBorder(side = 0.035f, top = 0.035f, bottom = 0.035f)
        PhotoFrame.Corners -> PhotoBorder(side = 0f, top = 0f, bottom = 0f)
    }

/**
 * How far past its own edges a photo in [frame] reaches on the paper — its shadow, and the tape or
 * corners holding it — as a fraction of its width. A photo is kept on the paper with this much room.
 */
internal fun photoReach(frame: PhotoFrame): Float =
    when (frame) {
        PhotoFrame.Instant -> 2 * PHOTO_SHADOW_REACH
        PhotoFrame.Taped -> PHOTO_TAPE_LENGTH * 0.35f
        PhotoFrame.Corners -> PHOTO_CORNER_OVERHANG + 2 * PHOTO_SHADOW_REACH
    }

/** How tall the picture of a photo of [aspect] is printed, against its width. */
private fun photoPictureAspect(aspect: Float) = aspect.coerceIn(PHOTO_MIN_ASPECT, PHOTO_MAX_ASPECT)

/** How tall a photo of [aspect] is in [frame], border and all, against its width. */
internal fun photoOuterAspect(frame: PhotoFrame, aspect: Float): Float {
    val border = frame.border()
    return border.top + border.bottom + (1f - 2 * border.side) * photoPictureAspect(aspect)
}

/** How a developed photo is printed: a touch quieter and warmer than the screen. */
private val PHOTO_PRINT_FILTER = photoFilter(1f)

/**
 * The picture's colour [develop] of the way through developing: from flat and grey to
 * [PHOTO_SATURATION] and full contrast, warmed by [PHOTO_WARMTH] all along.
 */
private fun photoFilter(develop: Float): ColorFilter {
    val d = develop.coerceIn(0f, 1f)
    val matrix = ColorMatrix().apply { setToSaturation(PHOTO_SATURATION * d * d) }
    val contrast = PHOTO_DEVELOP_CONTRAST + (1f - PHOTO_DEVELOP_CONTRAST) * d
    val lift = (1f - contrast) * 0.5f * 255f
    matrix.timesAssign(
        ColorMatrix(
            floatArrayOf(
                contrast * (1f + PHOTO_WARMTH), 0f, 0f, 0f, lift,
                0f, contrast, 0f, 0f, lift,
                0f, 0f, contrast * (1f - 2 * PHOTO_WARMTH), 0f, lift,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    )
    return ColorFilter.colorMatrix(matrix)
}

/**
 * A photo mounted in [frame], [width] wide with its top left at [topLeft]: its shadow, its print,
 * the picture — [image] cropped to fit, or [placeholder] (milk, if none) while there is none — and
 * the tape or corners holding it, [develop] of the way through developing. Drawn by the pages and the
 * PDF alike, so a photo prints as it shows. Never clipped: the tape and corners reach past it.
 */
internal fun DrawScope.drawPhoto(
    image: ImageBitmap?,
    frame: PhotoFrame,
    aspect: Float,
    topLeft: Offset,
    width: Float,
    develop: Float = 1f,
    placeholder: Brush? = null,
) {
    val border = frame.border()
    val height = width * photoOuterAspect(frame, aspect)
    val outer = Rect(topLeft, Size(width, height))
    val picture =
        Rect(
            left = outer.left + width * border.side,
            top = outer.top + width * border.top,
            right = outer.right - width * border.side,
            bottom = outer.bottom - width * border.bottom,
        )

    // A soft shadow on the paper, below and to the right: a few widening washes.
    val reach = width * PHOTO_SHADOW_REACH
    repeat(3) { i ->
        val grow = reach * (i + 1)
        drawRect(
            PHOTO_SHADOW,
            topLeft = Offset(outer.left - grow / 2 + reach * 0.5f, outer.top - grow / 2 + reach),
            size = Size(width + grow, height + grow),
            alpha = PHOTO_SHADOW_ALPHA / 3f,
        )
    }
    if (frame != PhotoFrame.Corners) drawRect(PHOTO_PRINT_PAPER, outer.topLeft, outer.size)

    when {
        image != null -> {
            // Cropped about its middle to the printed aspect.
            val printed = picture.height / picture.width
            val own = image.height.toFloat() / image.width
            val src =
                if (own > printed) {
                    val h = image.width * printed
                    Rect(0f, (image.height - h) / 2, image.width.toFloat(), (image.height + h) / 2)
                } else {
                    val w = image.height / printed
                    Rect((image.width - w) / 2, 0f, (image.width + w) / 2, image.height.toFloat())
                }
            drawImage(
                image,
                srcOffset = IntOffset(src.left.roundToInt(), src.top.roundToInt()),
                srcSize = IntSize(src.width.roundToInt(), src.height.roundToInt()),
                dstOffset = IntOffset(picture.left.roundToInt(), picture.top.roundToInt()),
                dstSize = IntSize(picture.width.roundToInt(), picture.height.roundToInt()),
                colorFilter = if (develop >= 1f) PHOTO_PRINT_FILTER else photoFilter(develop),
                filterQuality = FilterQuality.Medium,
            )
        }
        placeholder != null -> translate(picture.left, picture.top) { drawRect(placeholder, size = picture.size) }
        else -> drawRect(PHOTO_DEVELOP_MILK, picture.topLeft, picture.size)
    }

    // Still developing: milk over the picture, clearing from the middle out.
    if (develop < 1f) {
        val left = 1f - develop
        drawRect(PHOTO_DEVELOP_MILK, picture.topLeft, picture.size, alpha = left * left)
        drawRect(
            Brush.radialGradient(
                0f to Color.Transparent,
                0.5f to Color.Transparent,
                1f to PHOTO_DEVELOP_MILK,
                center = picture.center,
                radius = maxOf(picture.width, picture.height) * 0.75f,
            ),
            picture.topLeft,
            picture.size,
            alpha = sqrt(left) * PHOTO_DEVELOP_EDGE,
        )
    }

    when (frame) {
        PhotoFrame.Taped -> {
            drawPhotoTape(Offset(outer.left + width * 0.05f, outer.top + width * 0.01f), -PHOTO_TAPE_ANGLE, width)
            drawPhotoTape(Offset(outer.right - width * 0.05f, outer.top + width * 0.01f), PHOTO_TAPE_ANGLE, width)
        }
        PhotoFrame.Corners -> drawPhotoCorners(outer, width)
        PhotoFrame.Instant -> Unit
    }
}

/** A strip of washi tape across [center], turned [degrees], its ends torn into teeth. */
private fun DrawScope.drawPhotoTape(center: Offset, degrees: Float, photoWidth: Float) {
    val length = photoWidth * PHOTO_TAPE_LENGTH
    val thickness = photoWidth * PHOTO_TAPE_WIDTH
    val tooth = thickness / PHOTO_TAPE_TEETH
    val left = center.x - length / 2
    val right = center.x + length / 2
    val top = center.y - thickness / 2
    val strip =
        Path().apply {
            moveTo(left, top)
            lineTo(right, top)
            // The torn ends: a zigzag down each.
            for (i in 1..PHOTO_TAPE_TEETH) {
                lineTo(right - if (i % 2 == 1) tooth * 0.6f else 0f, top + tooth * i)
            }
            lineTo(left, top + thickness)
            for (i in PHOTO_TAPE_TEETH - 1 downTo 0) {
                lineTo(left + if (i % 2 == 1) tooth * 0.6f else 0f, top + tooth * i)
            }
            close()
        }
    rotate(degrees, pivot = center) {
        drawPath(strip, PHOTO_TAPE, alpha = PHOTO_TAPE_ALPHA)
        // Two faint threads along it, as washi paper has.
        listOf(0.3f, 0.7f).forEach { at ->
            val y = top + thickness * at
            drawLine(Color.White, Offset(left + tooth, y), Offset(right - tooth, y), strokeWidth = thickness * 0.06f, alpha = 0.25f)
        }
    }
}

/** Four album corners on [outer], each a right triangle reaching a little past its corner. */
private fun DrawScope.drawPhotoCorners(outer: Rect, photoWidth: Float) {
    val leg = photoWidth * PHOTO_CORNER_SIZE
    val over = photoWidth * PHOTO_CORNER_OVERHANG
    listOf(
        Triple(Offset(outer.left - over, outer.top - over), 1f, 1f),
        Triple(Offset(outer.right + over, outer.top - over), -1f, 1f),
        Triple(Offset(outer.left - over, outer.bottom + over), 1f, -1f),
        Triple(Offset(outer.right + over, outer.bottom + over), -1f, -1f),
    ).forEach { (corner, across, down) ->
        val along = Offset(corner.x + leg * across, corner.y)
        val downward = Offset(corner.x, corner.y + leg * down)
        drawPath(
            Path().apply {
                moveTo(corner.x, corner.y)
                lineTo(along.x, along.y)
                lineTo(downward.x, downward.y)
                close()
            },
            PHOTO_CORNER,
        )
        // The slit's edge catches the light.
        drawLine(Color.White, along, downward, strokeWidth = leg * 0.03f, alpha = 0.18f)
    }
}

/**
 * Runs a photo's developing each time it is [developing] — and calls [onDeveloped] once it has;
 * otherwise it is developed. Both pages draw every photo, so the one that finishes second is simply
 * told it is done.
 */
@Composable
private fun rememberPhotoDevelop(developing: Boolean, onDeveloped: () -> Unit): MutableFloatState {
    val develop = remember { mutableFloatStateOf(if (developing) 0f else 1f) }
    val currentOnDeveloped by rememberUpdatedState(onDeveloped)
    LaunchedEffect(developing) {
        if (!developing) {
            develop.floatValue = 1f
            return@LaunchedEffect
        }
        develop.floatValue = 0f
        animate(0f, 1f, animationSpec = tween(PHOTO_DEVELOP_MILLIS, easing = LinearEasing)) { value, _ ->
            develop.floatValue = value
        }
        currentOnDeveloped()
    }
    return develop
}

/**
 * One of the user's photos on a page (see [drawPhoto]), the copy kept as [file], turned by
 * [rotation] and [turn] — a turn under way, read as it is drawn — about its centre.
 *
 * While [interactive] (the Photos tool) a tap selects it, and dragging the photo itself moves it
 * across the spread — over the spine too, [onGestureEnd] once the drag ends; a selected photo is
 * outlined and wears rotate and delete handles. Otherwise it takes no input at all, so drawing and
 * writing pass straight over it.
 * A [developing] photo, just added, lands and develops; [onDeveloped] once it has.
 */
@Composable
internal fun PagePhoto(
    file: String,
    frame: PhotoFrame,
    aspect: Float,
    rotation: Float,
    selected: Boolean,
    interactive: Boolean,
    onSelect: () -> Unit,
    onGestureStart: () -> Unit,
    onMove: (dx: Float, dy: Float) -> Unit,
    onRotate: (degrees: Float) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    developing: Boolean = false,
    onDeveloped: () -> Unit = {},
    turn: () -> Float = { 0f },
    onGestureEnd: () -> Unit = {},
) {
    val image = rememberPhotoBitmap(file)
    val develop = rememberPhotoDevelop(developing, onDeveloped)
    var photoSize by remember { mutableStateOf(IntSize.Zero) }
    val pageSize = LocalPageSize.current
    val currentPageSize by rememberUpdatedState(pageSize)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnGestureStart by rememberUpdatedState(onGestureStart)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnGestureEnd by rememberUpdatedState(onGestureEnd)
    val currentRotation by rememberUpdatedState(rotation)
    Box(
        modifier =
            modifier
                .withHandleRoom(
                    if (selected && interactive) PAGE_HANDLE_ROOM else 0.dp,
                    Modifier.graphicsLayer {
                        rotationZ = rotation + turn()
                        val landed = (develop.floatValue / PHOTO_LAND).coerceAtMost(1f)
                        alpha = landed
                        scaleX = 1f + PHOTO_LAND_SCALE * (1f - landed)
                        scaleY = scaleX
                    },
                )
                .onSizeChanged { photoSize = it }
    ) {
        Canvas(
            modifier =
                Modifier.fillMaxWidth()
                    .aspectRatio(1f / photoOuterAspect(frame, aspect))
                    .then(if (selected) Modifier.dashedOutline(PAGE_TEXT_CORNER_RADIUS) else Modifier)
                    .then(
                        if (interactive)
                            Modifier.pointerInput(Unit) { detectTapGestures { currentOnSelect() } }
                                // Its own pointerInput: gestures sharing one see one event stream.
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = {
                                            currentOnSelect()
                                            currentOnGestureStart()
                                        },
                                        onDragEnd = { currentOnGestureEnd() },
                                        onDragCancel = { currentOnGestureEnd() },
                                    ) { change, drag ->
                                        change.consume()
                                        val page = currentPageSize
                                        if (page.width > 0 && page.height > 0) {
                                            // Arrives in the photo's turned frame; the page's is
                                            // what it moves in.
                                            val step = drag.turnedBy(currentRotation)
                                            currentOnMove(step.x / page.width, step.y / page.height)
                                        }
                                    }
                                }
                        else Modifier
                    ),
            contentDescription = uiString(R.string.page_photo),
        ) {
            drawPhoto(image, frame, aspect, Offset.Zero, size.width, develop.floatValue)
        }
        if (selected && interactive) {
            PageItemControls(
                itemSize = photoSize,
                onGestureStart = onGestureStart,
                onGestureEnd = onGestureEnd,
                onRotate = onRotate,
                onDelete = onDelete,
            )
        }
    }
}

/** The Photos panel's gallery: three across, a fixed height that scrolls, the tiles a step apart. */
private const val PHOTO_GRID_COLUMNS = 3
private val PHOTO_GRID_HEIGHT = 300.dp
private val PHOTO_GRID_GAP = 8.dp
private val PHOTO_THUMB_CORNER = 10.dp

/**
 * The Photos panel's gallery (PhotoGallery.kt): [count] photos, each drawn by [photo], in a grid
 * three across, as tall as [PHOTO_GRID_HEIGHT] whatever it holds — so the panel keeps its height —
 * scrolling when there are more; [footer], if any, the whole width under the last row.
 */
@Composable
internal fun PhotoGrid(count: Int, photo: @Composable (index: Int) -> Unit, footer: (@Composable () -> Unit)? = null) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(PHOTO_GRID_COLUMNS),
        modifier =
            Modifier.fillMaxWidth().height(PHOTO_GRID_HEIGHT).clip(RoundedCornerShape(PANEL_CARD_CORNER_RADIUS)),
        horizontalArrangement = Arrangement.spacedBy(PHOTO_GRID_GAP),
        verticalArrangement = Arrangement.spacedBy(PHOTO_GRID_GAP),
    ) {
        items(count) { photo(it) }
        if (footer != null) item(span = { GridItemSpan(maxLineSpan) }) { footer() }
    }
}

/** What the gallery's room holds when it has no photos to show — no leave yet, or none — centred in it. */
@Composable
internal fun PhotoGridPlaceholder(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().height(PHOTO_GRID_HEIGHT),
        verticalArrangement = Arrangement.spacedBy(PANEL_ITEM_GAP, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/** One photo in the gallery: square, cropped to fill, tappable; [image] null while it loads. */
@Composable
internal fun PhotoThumb(image: ImageBitmap?, label: String, onClick: () -> Unit) {
    Box(
        modifier =
            Modifier.aspectRatio(1f)
                .clip(RoundedCornerShape(PHOTO_THUMB_CORNER))
                .background(SUBPANEL_BACKGROUND_TINT)
                .tappable(onClick, sound = Sfx.Select)
                .semantics { contentDescription = label }
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** A frame as the Photos panel offers it: a little print of a landscape, mounted in [frame]. */
@Composable
internal fun PhotoFrameSample(frame: PhotoFrame, label: String) {
    Canvas(modifier = Modifier.size(PHOTO_SAMPLE_SIZE), contentDescription = label) {
        val aspect = 0.8f
        val outer = photoOuterAspect(frame, aspect)
        // Room left round it for the tape and the corners.
        val width = minOf(size.width, size.height / outer) * 0.74f
        val topLeft = Offset((size.width - width) / 2, (size.height - width * outer) / 2)
        rotate(-4f, pivot = center) {
            drawPhoto(null, frame, aspect, topLeft, width, placeholder = PHOTO_SAMPLE_SCENE)
        }
    }
}

/**
 * A text size choice: an "A" drawn at [sampleSize] in a fixed rounded-square hit area, outlined
 * when selected — the same look as a [NibDot], so the two pickers read as siblings. One not
 * [enabled] is faded and takes no taps.
 */
@Composable
internal fun TextSizeChoice(sampleSize: TextUnit, selected: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    val shape = RoundedCornerShape(NIB_CORNER_RADIUS)
    Box(
        modifier =
            Modifier.size(NIB_HIT_SIZE)
                .alpha(if (enabled) 1f else DISABLED_CHOICE_ALPHA)
                .clip(shape)
                .then(if (selected) Modifier.background(SELECTED_CARD_TINT) else Modifier)
                .then(
                    if (selected) Modifier.border(SELECTION_RING_WIDTH, SELECTION_RING_COLOR, shape)
                    else Modifier
                )
                .then(
                    if (enabled) Modifier.tappable(onClick, role = Role.RadioButton, sound = Sfx.Select)
                    else Modifier
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "A",
            style =
                PicoTheme.typography.bodyLarge
                    .copy(fontSize = sampleSize, fontWeight = FontWeight.SemiBold)
                    .withPanelTextShadow(),
            color = PicoTheme.colorScheme.labelPrimary,
        )
    }
}

/** A small pill-shaped choice, for the sticker theme tabs and the photo sizes. Its words are centred in it. */
@Composable
internal fun PanelChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    sound: Sfx? = Sfx.Select,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            // Sits on a PanelTabTrack, so it floats a step in front of the track's own depth.
            modifier.offset(z = FLOATING_CARD_Z_OFFSET)
                .clip(CircleShape)
                .backgroundMaterial(true, SUBPANEL_MATERIAL)
                .background(if (selected) SELECTED_CARD_TINT else SUBPANEL_BACKGROUND_TINT)
                .tappable(onClick, role = Role.Tab, sound = sound)
                .padding(16.dp, 8.dp),
    ) {
        Text(
            text = text,
            style =
                PicoTheme.typography.bodyMedium
                    .copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                    .withPanelTextShadow(),
            color = PicoTheme.colorScheme.labelPrimary,
        )
    }
}

/**
 * A sticker sheet's chip: the sheet's icon ([StickerTheme.icon]), round, on the [PanelChip] recipe — tinted
 * when it is the sheet showing. [name] is what it says to a screen reader; the panel names the
 * sheet picked over its stickers.
 */
@Composable
internal fun StickerThemeChip(
    art: Painter,
    name: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            // Sits on a PanelTabTrack, so it floats a step in front of the track's own depth.
            modifier.offset(z = FLOATING_CARD_Z_OFFSET)
                .aspectRatio(1f)
                .clip(CircleShape)
                .backgroundMaterial(true, SUBPANEL_MATERIAL)
                .background(if (selected) SELECTED_CARD_TINT else SUBPANEL_BACKGROUND_TINT)
                .tappable(onClick, role = Role.Tab, sound = Sfx.Select)
                .padding(STICKER_THEME_CHIP_PADDING),
    ) {
        Icon(
            painter = art,
            contentDescription = name,
            modifier = Modifier.fillMaxSize(),
            // Full-colour illustrations: tinting would flatten them to silhouettes.
            tint = Color.Unspecified,
        )
    }
}

/** Room round the sticker in a sheet's chip. */
internal val STICKER_THEME_CHIP_PADDING = 5.dp

/** A secondary, borderless text action — the dock's Undo. */
@Composable
internal fun PanelTextAction(
    glyph: Painter,
    label: String,
    onClick: () -> Unit,
    sound: Sfx? = Sfx.Tap,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(PANEL_CARD_CORNER_RADIUS))
                .tappable(onClick, sound = sound)
                .padding(12.dp, 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = glyph,
            contentDescription = null,
            modifier = Modifier.size(GLYPH_SIZE * 0.75f),
            tint = PicoTheme.colorScheme.labelSecondary,
        )
        Spacer(modifier = Modifier.width(GLYPH_GAP / 2))
        Text(
            text = label,
            style = PicoTheme.typography.bodyMedium.withPanelTextShadow(),
            color = PicoTheme.colorScheme.labelSecondary,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// The tour (Tutorial.kt)
// ---------------------------------------------------------------------------------------------

/** The tour's centred cards — the welcome and the goodbye: narrow, their buttons the full width. */
internal val TOUR_CARD_WIDTH = 272.dp
private val TOUR_CARD_PADDING_X = 22.dp
private val TOUR_CARD_PADDING_Y = 26.dp

/** A tour callout's glass, without its arrow. */
internal val TOUR_CALLOUT_WIDTH = 360.dp

/** The glass disc the callout's arrow is drawn on — half over the callout's edge, half out of it. */
internal val CALLOUT_ARROW_SIZE = 44.dp

/**
 * A callout breathes while it waits: it shrinks by this much of its size and grows back, once every
 * [CALLOUT_PULSE_SECONDS], about its arrow's tip — which stays on what it points at. Drawn, not laid
 * out: the panel keeps its size, so nothing else moves — and nothing else is drawn again. (Scaling
 * its entity instead had every panel recomposed and redrawn each frame, and they fell behind.)
 */
internal const val CALLOUT_PULSE = 0.06f
internal const val CALLOUT_PULSE_SECONDS = 1.6f

/** How long the tour lets what was just done be seen before it shows its next step. */
internal const val TOUR_STEP_PAUSE_MS = 700L

/** How long the tour waits, once the book is open, for the pages to have written themselves in. */
internal const val TOUR_START_DELAY_MS = 1200L

/** How long typing must have stopped for the tour to take a text as written. */
internal const val TOUR_TYPING_PAUSE_MS = 1500L

/** Which way a callout's arrow points from it: down at what is under it, or left at what is beside it. */
internal enum class CalloutArrow {
    Down,
    Left,
}

/**
 * A glass panel with everything in it centred — the tour's cards: the [text] at the top, and the
 * [actions] stacked under it, a step further down, each as wide as the panel.
 */
@Composable
internal fun CenteredGlassPanel(
    width: Dp,
    text: @Composable ColumnScope.() -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            Modifier.width(width)
                .clip(RoundedCornerShape(PANEL_CORNER_RADIUS))
                .backgroundMaterial(true, PANEL_MATERIAL)
                .background(TOUR_BACKGROUND_TINT)
                .padding(TOUR_CARD_PADDING_X, TOUR_CARD_PADDING_Y),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PANEL_ITEM_GAP * 2),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PANEL_ITEM_GAP),
            content = text,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(PANEL_ITEM_GAP),
            content = actions,
        )
    }
}

/**
 * A tour callout: the [GlassPanel] recipe, tappable as a whole ([onClick]), with its arrow on a
 * glass disc sitting on its edge, half over the glass and half out, a step proud of it like a card —
 * on the bottom edge for [CalloutArrow.Down], on the left one for [CalloutArrow.Left]. The arrow's
 * tip is the middle of that edge of the whole — what HomeVolume places on the thing pointed at.
 */
@Composable
internal fun CalloutPanel(
    arrow: CalloutArrow,
    onClick: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val down = arrow == CalloutArrow.Down
    // Room for the half of the disc that hangs out.
    val hang = CALLOUT_ARROW_SIZE / 2
    // Read only while drawing, below: the breath redraws the callout and recomposes nothing.
    val breath =
        rememberInfiniteTransition(label = "callout")
            .animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        tween((CALLOUT_PULSE_SECONDS * 500).toInt(), easing = FastOutSlowInEasing),
                        RepeatMode.Reverse,
                    ),
                label = "breath",
            )
    Box(
        modifier =
            Modifier.graphicsLayer {
                    val scale = 1f - CALLOUT_PULSE * breath.value
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = if (down) TransformOrigin(0.5f, 1f) else TransformOrigin(0f, 0.5f)
                }
                .padding(bottom = if (down) hang else 0.dp, start = if (down) 0.dp else hang),
        contentAlignment = if (down) Alignment.BottomCenter else Alignment.CenterStart,
    ) {
        Column(
            modifier =
                Modifier.width(TOUR_CALLOUT_WIDTH)
                    .clip(RoundedCornerShape(PANEL_CORNER_RADIUS))
                    .backgroundMaterial(true, PANEL_MATERIAL)
                    .background(TOUR_BACKGROUND_TINT)
                    .tappable(onClick)
                    // As much under the content as over it: "Skip tour" brings its own padding. The
                    // disc on the bottom edge sits clear of both, between the line and the link;
                    // on the left edge it would cover the glyph, so the content makes room.
                    .padding(
                        start = if (down) 22.dp else 22.dp + hang,
                        top = 18.dp,
                        end = 22.dp,
                        bottom = 8.dp,
                    ),
            verticalArrangement = Arrangement.spacedBy(PANEL_ITEM_GAP / 2),
            content = content,
        )
        CalloutArrowDisc(
            degrees = if (down) 90f else 180f,
            modifier = Modifier.offsetXY(x = if (down) 0.dp else -hang, y = if (down) hang else 0.dp),
        )
    }
}

/** The callout's arrow, pen-drawn on a small glass disc, turned [degrees] from pointing right. */
@Composable
private fun CalloutArrowDisc(degrees: Float, modifier: Modifier) {
    Box(
        modifier =
            modifier
                .size(CALLOUT_ARROW_SIZE)
                // Real depth, as a card has: the disc sits proud of the callout's glass.
                .offset(z = FLOATING_CARD_Z_OFFSET)
                .clip(CircleShape)
                .backgroundMaterial(true, PANEL_MATERIAL)
                .background(TOUR_BACKGROUND_TINT),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_dt_pointer),
            contentDescription = null,
            modifier = Modifier.size(GLYPH_SIZE).rotate(degrees),
            tint = PicoTheme.colorScheme.labelPrimary,
        )
    }
}

/** What a tour callout asks for: the glyph of what it is about, and one short line. */
@Composable
internal fun CalloutText(glyph: Painter, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = glyph,
            contentDescription = null,
            modifier = Modifier.size(GLYPH_SIZE),
            tint = PicoTheme.colorScheme.labelPrimary,
        )
        Spacer(modifier = Modifier.width(GLYPH_GAP))
        Text(
            text = text,
            style = PicoTheme.typography.bodyLarge.withPanelTextShadow(),
            color = PicoTheme.colorScheme.labelPrimary,
        )
    }
}

/** A short paragraph on a panel, under its title — the tour's cards; [centered] for a centred one. */
@Composable
internal fun PanelBody(text: String, centered: Boolean = false) {
    Text(
        text = text,
        style = PicoTheme.typography.bodyLarge.withPanelTextShadow(),
        color = PicoTheme.colorScheme.labelSecondary,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
    )
}

/**
 * The quietest action a panel has, plain words with no card under them — the tour's "Skip tour".
 * [fillWidth] makes it as wide as the panel, its words centred, for a stack of full-width actions.
 */
@Composable
internal fun PanelQuietAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false,
) {
    Box(
        modifier =
            modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .clip(RoundedCornerShape(PANEL_CARD_CORNER_RADIUS))
                .tappable(onClick)
                .padding(12.dp, 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = PicoTheme.typography.bodyMedium.withPanelTextShadow(),
            color = PicoTheme.colorScheme.labelSecondary,
        )
    }
}

/** A one-line coach mark: sparkle glyph plus an italic hint, on its own glass pill. */
@Composable
internal fun HintPill(glyph: Painter, text: String) {
    Row(
        modifier =
            Modifier.clip(CircleShape)
                .backgroundMaterial(true, PANEL_MATERIAL)
                .background(PANEL_BACKGROUND_TINT)
                .padding(24.dp, 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = glyph,
            contentDescription = null,
            modifier = Modifier.size(GLYPH_SIZE * 0.75f),
            tint = PicoTheme.colorScheme.labelPrimary,
        )
        Spacer(modifier = Modifier.width(GLYPH_GAP))
        Text(
            text = text,
            style = PicoTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic).withPanelTextShadow(),
            color = PicoTheme.colorScheme.labelPrimary,
        )
    }
}

/**
 * [this] drag step, measured inside an item turned by [degrees] (clockwise), turned back into the
 * frame the item sits in.
 */
private fun Offset.turnedBy(degrees: Float): Offset {
    val turn = Math.toRadians(degrees.toDouble())
    val c = cos(turn).toFloat()
    val s = sin(turn).toFloat()
    return Offset(x * c - y * s, x * s + y * c)
}

/**
 * The arc round a selected page item's bottom-right corner, just outside it: drag it round the
 * item's centre to turn the item. [onRotate] gets each step of the turn in degrees, clockwise, and
 * [onEnd] runs as it is let go.
 *
 * Each step is the change in the pointer's angle about the item's centre ([blockSize] / 2). The
 * pointer arrives in the item's own, already-turned frame, so measuring steps rather than an
 * absolute angle is what keeps the turn following the hand.
 */
@Composable
private fun PageRotateHandle(
    blockSize: IntSize,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    onRotate: (degrees: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnStart by rememberUpdatedState(onStart)
    val currentOnEnd by rememberUpdatedState(onEnd)
    val currentBlockSize by rememberUpdatedState(blockSize)
    val currentOnRotate by rememberUpdatedState(onRotate)
    Box(
        modifier =
            modifier
                .offsetXY(x = PAGE_HANDLE_SIZE / 2 + PAGE_TURN_OUTSET, y = PAGE_HANDLE_SIZE / 2 + PAGE_TURN_OUTSET)
                .size(PAGE_HANDLE_SIZE)
                .clip(CircleShape)
                .handleHoverGroup(PageHandleHover.rotate)
                .spatialHoverEffect()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { currentOnStart() },
                        onDragEnd = { currentOnEnd() },
                        onDragCancel = { currentOnEnd() },
                    ) { change, _ ->
                        change.consume()
                        val block = currentBlockSize
                        // The handle's top-left in the block's frame: centred just out from the corner.
                        val outset = PAGE_TURN_OUTSET.toPx()
                        val origin =
                            Offset(
                                block.width - size.width / 2f + outset,
                                block.height - size.height / 2f + outset,
                            )
                        val center = Offset(block.width / 2f, block.height / 2f)
                        val from = origin + change.previousPosition - center
                        val to = origin + change.position - center
                        var step =
                            Math.toDegrees(
                                    (atan2(to.y, to.x) - atan2(from.y, from.x)).toDouble()
                                )
                                .toFloat()
                        if (step > 180f) step -= 360f
                        if (step < -180f) step += 360f
                        currentOnRotate(step)
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        // Drawn the handle's whole size: the glyph itself puts the arc round the corner.
        PageHandleGlyph(
            painter = painterResource(R.drawable.ic_dt_turn),
            description = uiString(R.string.page_rotate),
            size = PAGE_HANDLE_SIZE,
        )
    }
}

/**
 * The grip just off the middle of a selected text block's right edge: drag it sideways to make the block wider
 * or narrower; its height follows the writing. [onResize] gets each step as a fraction of the
 * page's width, with how wide the block is laid out ([blockSize]) as a fraction of it too — what a
 * block fitting its writing starts from — and the page's width over its height; [onEnd] runs as it
 * is let go.
 *
 * The handle sits inside the block, which is turned — so the drag arrives in the block's own frame,
 * where across is along its lines: just what its width wants, with no turning back.
 */
@Composable
private fun PageWidthHandle(
    blockSize: IntSize,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    onResize: (dw: Float, shownWidth: Float, pageAspect: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnStart by rememberUpdatedState(onStart)
    val currentOnEnd by rememberUpdatedState(onEnd)
    val pageSize = LocalPageSize.current
    val currentPageSize by rememberUpdatedState(pageSize)
    val currentBlockSize by rememberUpdatedState(blockSize)
    val currentOnResize by rememberUpdatedState(onResize)
    Box(
        modifier =
            modifier
                .offsetXY(x = PAGE_HANDLE_SIZE / 2 + PAGE_WIDTH_OUTSET)
                .size(PAGE_HANDLE_SIZE)
                .clip(CircleShape)
                .handleHoverGroup(PageHandleHover.width)
                .spatialHoverEffect()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { currentOnStart() },
                        onDragEnd = { currentOnEnd() },
                        onDragCancel = { currentOnEnd() },
                    ) { change, drag ->
                        change.consume()
                        val page = currentPageSize
                        if (page.width > 0 && page.height > 0) {
                            currentOnResize(
                                drag.x / page.width,
                                currentBlockSize.width.toFloat() / page.width,
                                page.width.toFloat() / page.height,
                            )
                        }
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        PageHandleGlyph(
            painter = painterResource(R.drawable.ic_dt_width),
            description = uiString(R.string.page_width),
            size = PAGE_HANDLE_GLYPH_SIZE,
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Ink on the pages
// ---------------------------------------------------------------------------------------------

/**
 * The least distance, as a fraction of the page, between two points kept in a stroke — well under
 * a millimetre on the paper, so nothing visible is lost while a hand held still piles up nothing.
 */
internal const val INK_MIN_STEP = 0.002f

/**
 * How much of the way from the pen to each new sample the pen moves — a moving average that irons
 * out the hand's tremor, which the ray magnifies into a wobble at arm's length. Lower is smoother
 * but trails the hand further behind; 1 is the raw ray. From the kanban's drawing pad.
 */
internal const val INK_SMOOTHING = 0.35f

/**
 * How much of a stroke's start and end may be a hook, in milliseconds: the flick the ray draws as
 * the hand jolts with the press and the release. Only cut if it turns away — see [trimHooks].
 */
internal const val INK_PRESS_TRIM_MILLIS = 50L
internal const val INK_RELEASE_TRIM_MILLIS = 80L

/**
 * How sharply a stroke's end has to turn away from the stroke to count as a hook and be cut, in
 * degrees — and how many points back the stroke's own direction is read over.
 */
internal const val INK_HOOK_ANGLE_DEGREES = 50.0
internal const val INK_HOOK_DIRECTION_POINTS = 3

/*
 * How ink sits in the paper (see PaperShaders.kt): spread in dp, the rest 0..1. The pen's ink
 * feathers and pits most; the writing in text blocks less, so small letters stay crisp; what the
 * book prints on its own pages least of all. None of them pools darker along its edge: the ink is
 * the colour picked, all the way to its edge — only the watercolour dries to a rim.
 */
internal val PEN_INK_LOOK = InkLook(spread = 0.9f, rough = 0.7f, pool = 0f, grain = 0.7f)
internal val WRITTEN_INK_LOOK = InkLook(spread = 0.45f, rough = 0.45f, pool = 0f, grain = 0.45f)
internal val PRINTED_INK_LOOK = InkLook(spread = 0.4f, rough = 0.35f, pool = 0f, grain = 0.4f)

/**
 * A pen down and up within [INK_TAP_MILLIS], straying no more than [INK_TAP_SLOP] of the page, is a
 * tap rather than a stroke.
 */
internal const val INK_TAP_SLOP = 0.012f
internal const val INK_TAP_MILLIS = 350L

/** How long a stroke takes to dry once the pen lifts, and an erased one to soak away. */
internal const val INK_DRY_MILLIS = 900
internal const val INK_SOAK_MILLIS = 450

/**
 * The pen's load along a stroke: how wide the line is, against its nib, where the pen moved slowly
 * ([PEN_SLOW_LOAD]) and fast ([PEN_FAST_LOAD]). Speed is read off the spacing of the stroke's points,
 * which are sampled as the hand moves: [PEN_SLOW_STEP] apart (fractions of the page) or less is
 * slow, [PEN_FAST_STEP] or more is fast. The pen leaves a drop where it touched down ([PEN_DROP])
 * and thins as it lifts off ([PEN_LIFT]).
 */
internal const val PEN_SLOW_LOAD = 1.2f
internal const val PEN_FAST_LOAD = 0.72f
internal const val PEN_SLOW_STEP = 0.003f
internal const val PEN_FAST_STEP = 0.018f
internal const val PEN_DROP = 1.25f
internal const val PEN_LIFT = 0.8f

/*
 * How far a stroke can ink, for the layer it is drawn on (see `StrokeLayer`): its line is never
 * wider, either side of a point, than [INK_REACH_LOAD] times half its width — the pen's drop where it
 * touched down, the widest any medium loads — and the ink feathers out [INK_FEATHER_REACH] times its
 * look's spread past the line: the furthest `INK_ON_PAPER` (PaperShaders.kt) samples, `0.45 + 0.9`
 * of it. Change one with the other. [INK_LAYER_SLACK_PX] more, for the edge's antialiasing.
 */
internal const val INK_REACH_LOAD = PEN_SLOW_LOAD * PEN_DROP
internal const val INK_FEATHER_REACH = 1.35f
internal const val INK_LAYER_SLACK_PX = 3f

/*
 * The other media (see [Medium]): how wide each draws against its nib, how much of the paper shows
 * through it, and how it sits in the paper. A pencil is fine and dry — graphite pitted all over by
 * the tooth; a watercolour brush is broad and wet, feathering far and drying darker at its edge; a
 * marker is broad and flat, its colour the ink's as picked — never pooled darker or pitted, which
 * greys it — and only a little clear, so the paper shows faintly through and writing over it reads.
 *
 * The pencil's and the watercolour's opacity is their run's, put on round the run as it is drawn
 * (see `inMediumLayer`). The pencil's layer is a run of strokes, so where two cross they read as
 * one; each watercolour stroke is a layer of its own (see [Medium.strokeLayers]), so a wash over a
 * wash shows both, as it does while it is painted. The marker's is each stroke's own (see
 * [Medium.overlaps]), so its strokes show through one another where they cross. Either way the
 * shader is told how clear a line is (its `level`), or it would read the clear line as solid ink.
 */
internal const val PENCIL_WIDTH_SCALE = 0.6f
internal const val PENCIL_OPACITY = 0.75f
internal val PENCIL_INK_LOOK = InkLook(spread = 0.15f, rough = 0.9f, pool = 0f, grain = 1f)
internal const val WATERCOLOUR_WIDTH_SCALE = 2.5f
internal const val WATERCOLOUR_OPACITY = 0.32f
internal val WATERCOLOUR_INK_LOOK = InkLook(spread = 2.2f, rough = 0.9f, pool = 0.45f, grain = 0.5f)

/**
 * The watercolour's pigment is the ink picked pushed this much further from grey, at the same
 * lightness: so clear, it lets the paper through, and the colour would read washed out.
 */
internal const val WATERCOLOUR_SATURATION = 1.3f
internal const val MARKER_WIDTH_SCALE = 3f
internal const val MARKER_OPACITY = 0.8f
internal val MARKER_INK_LOOK = InkLook(spread = 0.2f, rough = 0.2f, pool = 0f, grain = 0.05f)

/**
 * The calligraphy pen's broad nib, its edge at [CALLIGRAPHY_ANGLE_DEGREES] from across the page —
 * clockwise, the page's y running down — as a right hand holds it: a hairline up to the right, the
 * full width down to the right. A stroke across the nib is [CALLIGRAPHY_WIDTH_SCALE] times its nib
 * wide, one along it [CALLIGRAPHY_HAIRLINE] of that.
 */
internal const val CALLIGRAPHY_WIDTH_SCALE = 1.6f
internal const val CALLIGRAPHY_ANGLE_DEGREES = -45f
internal const val CALLIGRAPHY_HAIRLINE = 0.18f

/*
 * Turning to another day or tab (see PageTransition.kt): the page soaks away over
 * [PAGE_SOAK_MILLIS] while the next is written in over [PAGE_WRITE_MILLIS], starting
 * [PAGE_WRITE_DELAY_MILLIS] in, through the same blotches in the same order — close on the soak's
 * heels but never ahead of it, so the new ink only comes where the old has gone. The right page
 * follows the left by [PAGE_RIGHT_LAG_MILLIS] (none: the spread turns as one).
 */
internal const val PAGE_SOAK_MILLIS = 800
internal const val PAGE_WRITE_MILLIS = 1100
internal const val PAGE_WRITE_DELAY_MILLIS = 150
internal const val PAGE_RIGHT_LAG_MILLIS = 0

/**
 * How the page turn runs: the page going soaks away at an even pace from the first moment
 * ([PAGE_SOAK_EASING]); the next is written in fast and settles ([PAGE_WRITE_EASING]).
 */
internal val PAGE_WRITE_EASING: Easing = FastOutSlowInEasing
internal val PAGE_SOAK_EASING: Easing = LinearEasing

/**
 * The ink drawn on a page: every stroke on the spread, shifted by this page's [spreadOffset] and
 * clipped to the paper — the bottom layer, under the writing and the stickers.
 *
 * While [drawing], a drag lays down a new stroke in [penColor] at [penWidth] (a fraction of the
 * page's width), in [penMedium], and hands its points to [onStroke] as fractions of this page. While [erasing], a
 * drag reports every point it passes through to [onErase] instead, after one [onEraseStart] per
 * gesture — so a whole sweep of the eraser is a single step for Undo. Neither: the layer only shows.
 * A pen put down and lifted without moving is a tap: drawing, it is offered to [onTap] first, as
 * fractions of this page, and if that takes it — it landed on a text block or a sticker — no dot is
 * drawn.
 *
 * **A stroke crosses the spine.** The ink is held to the spread, not to this page, so a stroke drawn
 * on one page runs on onto the other — and while it is drawn, it is in [live], in spread
 * coordinates, which both pages draw: the facing page shows it coming over as it is drawn.
 *
 * The gesture is the kanban's drawing pad's: it inks from the moment the pen is down (no touch
 * slop eating the start), takes every move the system batched into an event, smooths the ray's
 * tremor and cuts the hooks a press and a release flick onto the ends.
 *
 * **With gaze-pinch the pen goes [gazeGain] of the way the hand does** (the eraser too), from where
 * it went down. After a gaze-pinch the pointer follows the hand, not the eyes, and on the pages a
 * small movement drew a long stroke. With a ray, a poke or a controller the ink stays under the
 * pointer. The system says which it is once the drag gets going ([gestureKind]), and the stroke so
 * far is laid again then. [pinching] is a two-handed pinch taking the pointer (see PagePinch.kt):
 * what was drawn of the stroke is dropped.
 *
 * **The ink is in layers**, each sitting in the paper (see [inkOnPaper]) as its medium does: the dry
 * strokes, a layer for each run of one medium, in the order they were drawn ([inMediumRuns]), drawn
 * once and kept until they change; each stroke in [drying], wet, drying over [INK_DRY_MILLIS] and then
 * handed to [onDried]; each stroke in [erased], soaking away over [INK_SOAK_MILLIS] and then handed
 * to [onSoakedAway]; and on top the stroke being drawn, wet. With the wet ink effect off, every
 * stroke is drawn dry at once; with the eraser effect off, erased strokes are simply gone.
 */
@Composable
internal fun PageInkLayer(
    strokes: List<InkStroke>,
    spreadOffset: Float,
    drawing: Boolean,
    erasing: Boolean,
    penColor: Color,
    penWidth: Float,
    onStroke: (List<Offset>) -> Unit,
    onEraseStart: () -> Unit,
    onErase: (Offset) -> Unit,
    drying: List<Int> = emptyList(),
    erased: List<InkStroke> = emptyList(),
    onDried: (Int) -> Unit = {},
    onSoakedAway: (Int) -> Unit = {},
    onTap: (Offset) -> Boolean = { false },
    gazeGain: Float = 1f,
    pinching: () -> Boolean = { false },
    penMedium: Medium = Medium.Pen,
    live: SnapshotStateList<Offset> = remember { mutableStateListOf() },
) {
    // [live] is in spread coordinates; the pen works in this page's.
    fun onThisPage(at: Offset) = Offset(at.x - spreadOffset, at.y)
    fun onSpread(at: Offset) = Offset(at.x + spreadOffset, at.y)
    val currentOnStroke by rememberUpdatedState(onStroke)
    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnEraseStart by rememberUpdatedState(onEraseStart)
    val currentOnErase by rememberUpdatedState(onErase)
    val currentGazeGain by rememberUpdatedState(gazeGain)
    val currentPinching by rememberUpdatedState(pinching)
    // What the gesture under way is drawn with, once the system has said — see [gestureKind].
    val kind = remember { GestureKind() }
    fun gain() = if (kind.value == InteractionKind.GazePinch) currentGazeGain else 1f
    val input =
        when {
            erasing ->
                Modifier.pointerInput("erase") {
                    fun fraction(at: Offset) = Offset(at.x / size.width, at.y / size.height)
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        kind.value = null
                        val start = fraction(down.position)
                        fun reach(at: Offset) = start + (fraction(at) - start) * gain()
                        currentOnEraseStart()
                        currentOnErase(start)
                        while (true) {
                            val change =
                                awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            // Taken by a two-handed pinch (see PagePinch.kt) — asked, not read off the
                            // change being consumed: [gestureKind] consumes it too.
                            if (currentPinching()) break
                            change.historical.forEach { currentOnErase(reach(it.position)) }
                            currentOnErase(reach(change.position))
                            if (!change.pressed) break
                        }
                    }
                }
            drawing ->
                Modifier.pointerInput("draw") {
                    // The ray is not held to the page — the pointer stays this page's past its edge
                    // — only where the ink lands is ([onPage]): on the spread, so it runs on over
                    // the spine onto the facing page. Held before it is scaled, a pen going half
                    // the ray's way could never get further than half way to the edge.
                    fun fraction(at: Offset) = Offset(at.x / size.width, at.y / size.height)
                    fun onPage(at: Offset) =
                        Offset(at.x.coerceIn(-spreadOffset, INK_SPREAD_WIDTH - spreadOffset), at.y.coerceIn(0f, 1f))
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        kind.value = null
                        val start = onPage(fraction(down.position))
                        // Every sample of the ray, and when, so the stroke can be laid again from
                        // the start once the system says it is a gaze-pinch and its gain changes.
                        val samples = mutableListOf<Offset>()
                        val sampleTimes = mutableListOf<Long>()
                        // When each kept point was sampled, alongside [live], for the trim.
                        val times = mutableListOf<Long>()
                        // The pen: where the ink is, which trails the ray — see INK_SMOOTHING.
                        var pen = start
                        var laidWith = 1f
                        live.clear()
                        live.add(onSpread(pen))
                        times.add(down.uptimeMillis)
                        var upTime = down.uptimeMillis

                        // The ray at [at], its way from the start scaled by [gain], held to the page.
                        fun lay(at: Offset, time: Long, gain: Float) {
                            pen += (onPage(start + (at - start) * gain) - pen) * INK_SMOOTHING
                            if ((pen - onThisPage(live.last())).getDistance() >= INK_MIN_STEP) {
                                live.add(onSpread(pen))
                                times.add(time)
                            }
                        }
                        fun extend(at: Offset, time: Long) {
                            val sample = fraction(at)
                            samples += sample
                            sampleTimes += time
                            val gain = gain()
                            if (gain == laidWith) {
                                lay(sample, time, gain)
                                return
                            }
                            laidWith = gain
                            pen = start
                            live.clear()
                            live.add(onSpread(start))
                            times.clear()
                            times.add(down.uptimeMillis)
                            samples.indices.forEach { lay(samples[it], sampleTimes[it], gain) }
                        }
                        // Set when a two-handed pinch takes the pointer mid-stroke (see
                        // PagePinch.kt): the stroke so far is dropped, not kept.
                        var taken = false
                        try {
                            while (true) {
                                val change =
                                    awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                        ?: break
                                // Asked, not read off the change being consumed: [gestureKind]
                                // consumes it too.
                                if (currentPinching()) {
                                    taken = true
                                    break
                                }
                                change.historical.forEach { extend(it.position, it.uptimeMillis) }
                                extend(change.position, change.uptimeMillis)
                                upTime = change.uptimeMillis
                                if (!change.pressed) break
                            }
                        } finally {
                            // How far the pen strayed from where it went down: a tap, if hardly.
                            val strayed = samples.maxOfOrNull { (it - start).getDistance() * laidWith } ?: 0f
                            val tap =
                                strayed <= INK_TAP_SLOP && upTime - down.uptimeMillis <= INK_TAP_MILLIS
                            val tapped = !taken && tap && currentOnTap(start)
                            val stroke =
                                trimHooks(live.map(::onThisPage), times, down.uptimeMillis, upTime)
                            if (stroke.isNotEmpty() && !taken && !tapped) currentOnStroke(stroke)
                            live.clear()
                        }
                    }
                }
            else -> Modifier
        }
    val context = LocalContext.current
    val gestureKind =
        if (drawing || erasing) Modifier.gestureKind(context, kind) else Modifier
    // The kind's detector innermost, so it hears each event before the pen does.
    Box(modifier = Modifier.fillMaxSize().then(input).then(gestureKind)) {
        // A layer — a pass of the ink shader — for each run of one medium, so a page drawn in one
        // medium is one layer, and each change of medium adds one.
        strokes.filter { it.id !in drying }.inMediumRuns().forEach { run ->
            key("dry", run.first().id) { StrokeLayer(run, spreadOffset) }
        }
        drying.forEach { id ->
            key("drying", id) {
                strokes.firstOrNull { it.id == id }?.let { stroke ->
                    DryingStroke(stroke, spreadOffset) { onDried(id) }
                }
            }
        }
        erased.forEach { stroke ->
            key("erased", stroke.id) {
                SoakingStroke(stroke, spreadOffset) { onSoakedAway(stroke.id) }
            }
        }
        Canvas(modifier = Modifier.fillMaxSize().inMedium(penMedium, wet = { 1f })) {
            if (live.isNotEmpty()) {
                inMediumLayer(penMedium) {
                    inStrokeLayer(penMedium) { drawPenLine(live.map(::onThisPage), penColor, penWidth, penMedium) }
                }
            }
        }
    }
}

/** The open spread is two pages wide, in page fractions: how far a stroke may run. */
private const val INK_SPREAD_WIDTH = 2f

/** What the gesture under way on a [PageInkLayer] is drawn with, once the system has said; null before. */
private class GestureKind {
    var value: InteractionKind? = null
}

/**
 * Records into [kind] what each drag on this layer comes from — a gaze-pinch, a ray, a poke — as the
 * system reports it once the drag gets going. Only the spatial drag detector is told, so it runs
 * beside the pen's own gesture, for this alone. It consumes the pointer once the drag starts, which
 * is why the pen asks [PagePinch] whether a pinch has taken it rather than reading consumption, and
 * why the pen consumes nothing itself: the detector gives up on a drag something else consumed.
 */
private fun Modifier.gestureKind(context: Context, kind: GestureKind): Modifier =
    pointerInput(kind) {
        detectSpatialDragGesture(
            context = context,
            onDragStart = { _, drag -> kind.value = drag.interactionKind },
        ) {}
    }

/**
 * One stroke on this page, shifted by its [spreadOffset], as the pen laid it down — solid, unless
 * its medium [Medium.overlaps]: then at its medium's opacity (see [inStrokeLayer]). Otherwise the
 * opacity is put on round the run it is drawn in (see [inMediumLayer]). [page] is the page's size, which a layer
 * holding only a piece of it (see [StrokeLayer]) is not.
 */
internal fun DrawScope.drawStroke(stroke: InkStroke, spreadOffset: Float, page: Size = size) {
    val points = stroke.points.map { Offset(it.x - spreadOffset, it.y) }
    inStrokeLayer(stroke.medium, page) {
        drawPenLine(points, stroke.ink.color, stroke.widthFraction, stroke.medium, page)
    }
}

/**
 * Draws one stroke with [draw]: as it is, or — in a medium that [Medium.overlaps] — solid on a
 * layer of its own, put down at the medium's opacity. So the stroke is no darker where its own
 * pieces overlap, and shows through the strokes before it where it crosses them.
 */
private fun DrawScope.inStrokeLayer(medium: Medium, page: Size = size, draw: DrawScope.() -> Unit) {
    if (!medium.overlaps || medium.opacity >= 1f) return draw()
    // Past the page on every side, for a stroke crossing onto the facing page: a rectangle, never
    // a clip Skia has to turn into a region when it writes a PDF (see DiaryExport.kt).
    val bounds = Rect(-page.width, -page.height, page.width * 3, page.height * 2)
    drawContext.canvas.saveLayer(bounds, Paint().apply { alpha = medium.opacity })
    draw()
    drawContext.canvas.restore()
}

/**
 * Draws [draw] — a run of strokes of one [medium], or one stroke — solid on a layer of its own,
 * put down at the medium's opacity, for a medium the paper shows through whose strokes do not
 * [Medium.overlaps]: so where they cross they read as one, and a line is only ever as clear as its
 * medium. Any other medium is drawn as it is ([inStrokeLayer] sees to one that overlaps). The PDF
 * lays its runs the same way (see DiaryExport.kt).
 *
 * **Why on the canvas, not as the layer's alpha.** The picture taken of a page as it turns away
 * (see PageTransition.kt) holds what is drawn, not the layers' effects: with the opacity a
 * `graphicsLayer` alpha over the ink's layer, the picture would lose the strokes — watercolour and
 * pencil would go at once, while the rest soaks away.
 */
private fun DrawScope.inMediumLayer(medium: Medium, page: Size = size, draw: DrawScope.() -> Unit) {
    if (medium.overlaps || medium.opacity >= 1f) return draw()
    val bounds = Rect(-page.width, -page.height, page.width * 3, page.height * 2)
    drawContext.canvas.saveLayer(bounds, Paint().apply { alpha = medium.opacity })
    draw()
    drawContext.canvas.restore()
}

/**
 * Draws this layer as ink of [medium] in the paper (see [inkOnPaper]). What it draws is already as
 * clear as the medium ([inMediumLayer], [inStrokeLayer]), so the ink is told how clear a line is
 * (its `level`) and keeps to it.
 */
@Composable
private fun Modifier.inMedium(
    medium: Medium,
    wet: () -> Float = { 0f },
    origin: () -> Offset = { Offset.Zero },
): Modifier = inkOnPaper(medium.look, wet, level = medium.opacity, origin = origin)

/**
 * [strokes], all of one medium, shifted by [spreadOffset], as ink in the paper (see [inMedium]) — on
 * a layer only as big as what they can ink on this page, or on none if that is nothing.
 *
 * **Why not the whole page.** A layer with an effect is drawn off-screen, as big as it is, and the
 * ink's effect is worked out over every pixel of it. Each watercolour stroke is a layer of its own
 * ([Medium.strokeLayers]), and every stroke is drawn on both pages, so as page-sized layers twenty
 * washes would be forty page-sized buffers, each run through the shader over blank paper. Held to what each stroke reaches, a wash costs its own size, and nothing on the
 * page it does not reach.
 *
 * The layer is worked out as it is laid out, so it is right from its very first frame — a page
 * turning away is composed afresh and must draw its ink at once (see PageTransition.kt). The paper's
 * fibre is told where the layer sits on the page ([inkOnPaper]'s origin), so the ink looks exactly
 * as it would on a page-sized layer.
 */
@Composable
private fun StrokeLayer(strokes: List<InkStroke>, spreadOffset: Float, wet: () -> Float = { 0f }) {
    val medium = strokes.first().medium
    // Where the layer is, and the page it is on: set as it is laid out, read as it is drawn.
    val laid = remember { mutableStateOf<LaidStrokes?>(null) }
    Spacer(
        modifier =
            Modifier.layout { measurable, constraints ->
                    val page = IntSize(constraints.maxWidth, constraints.maxHeight)
                    val margin = medium.look.spread * INK_FEATHER_REACH * density + INK_LAYER_SLACK_PX
                    val area = strokes.areaOnPage(spreadOffset, page, margin)
                    laid.value = area?.let { LaidStrokes(it, page) }
                    val placeable =
                        measurable.measure(Constraints.fixed(area?.width ?: 0, area?.height ?: 0))
                    layout(page.width, page.height) { placeable.place(area?.left ?: 0, area?.top ?: 0) }
                }
                .inMedium(medium, wet, origin = { laid.value?.area?.topLeft?.toOffset() ?: Offset.Zero })
                .drawBehind {
                    val (area, page) = laid.value ?: return@drawBehind
                    translate(-area.left.toFloat(), -area.top.toFloat()) {
                        val pageSize = Size(page.width.toFloat(), page.height.toFloat())
                        inMediumLayer(medium, pageSize) { strokes.forEach { drawStroke(it, spreadOffset, pageSize) } }
                    }
                }
    )
}

/** Where a [StrokeLayer] lies — [area], in pixels of its [page] — once it is laid out. */
private data class LaidStrokes(val area: IntRect, val page: IntSize)

/**
 * The pixels of a [page] that these strokes, shifted by [spreadOffset], can ink: each point as far
 * out as its line is ever wide there ([INK_REACH_LOAD]), the bends of the spline between points
 * (see [drawPenLine]: a curve never leaves the hull of its points and its control points), and
 * [margin] more for the ink to feather into the paper — held to the page. Null if that is nothing:
 * the strokes are all on the facing page.
 */
private fun List<InkStroke>.areaOnPage(spreadOffset: Float, page: IntSize, margin: Float): IntRect? {
    val w = page.width.toFloat()
    val h = page.height.toFloat()
    if (w <= 0f || h <= 0f) return null
    var left = Float.POSITIVE_INFINITY
    var top = Float.POSITIVE_INFINITY
    var right = Float.NEGATIVE_INFINITY
    var bottom = Float.NEGATIVE_INFINITY
    forEach { stroke ->
        val reach = w * stroke.widthFraction / 2 * INK_REACH_LOAD + margin
        fun take(at: Offset) {
            left = minOf(left, at.x - reach)
            top = minOf(top, at.y - reach)
            right = maxOf(right, at.x + reach)
            bottom = maxOf(bottom, at.y + reach)
        }
        val px = stroke.points.map { Offset((it.x - spreadOffset) * w, it.y * h) }
        px.forEachIndexed { i, start ->
            take(start)
            if (i < px.lastIndex) {
                val end = px[i + 1]
                take(start + (end - px[maxOf(i - 1, 0)]) / 6f)
                take(end - (px[minOf(i + 2, px.lastIndex)] - start) / 6f)
            }
        }
    }
    val area =
        IntRect(
            left = floor(left).toInt().coerceAtLeast(0),
            top = floor(top).toInt().coerceAtLeast(0),
            right = ceil(right).toInt().coerceAtMost(page.width),
            bottom = ceil(bottom).toInt().coerceAtMost(page.height),
        )
    return area.takeIf { it.width > 0 && it.height > 0 }
}

/** A stroke just laid down, on its own layer while it dries; [onDried] once it has. */
@Composable
private fun DryingStroke(stroke: InkStroke, spreadOffset: Float, onDried: () -> Unit) {
    val wet = remember { mutableFloatStateOf(1f) }
    val currentOnDried by rememberUpdatedState(onDried)
    LaunchedEffect(Unit) {
        animate(1f, 0f, animationSpec = tween(INK_DRY_MILLIS, easing = LinearOutSlowInEasing)) { value, _ ->
            wet.floatValue = value
        }
        currentOnDried()
    }
    StrokeLayer(listOf(stroke), spreadOffset, wet = { wet.floatValue })
}

/** A stroke just rubbed out, soaking away into the paper; [onGone] once nothing is left of it. */
@Composable
private fun SoakingStroke(stroke: InkStroke, spreadOffset: Float, onGone: () -> Unit) {
    val soaked = remember { mutableFloatStateOf(0f) }
    val currentOnGone by rememberUpdatedState(onGone)
    LaunchedEffect(Unit) {
        animate(0f, 1f, animationSpec = tween(INK_SOAK_MILLIS, easing = LinearEasing)) { value, _ ->
            soaked.floatValue = value
        }
        currentOnGone()
    }
    Canvas(
        modifier =
            Modifier.fillMaxSize()
                .inkReveal(progress = { soaked.floatValue }, soak = true, seed = stroke.id * 7.31f)
                .inMedium(stroke.medium)
    ) {
        inMediumLayer(stroke.medium) { drawStroke(stroke, spreadOffset) }
    }
}

/**
 * Draws one stroke as a pen lays it down, through [points] — fractions of this area — its width
 * [widthFraction] of the area's width loaded up and down along it as [medium] loads it (see
 * [MediumLoad]): by speed, wider where the pen moved slowly, finer where it moved fast (see
 * [PEN_SLOW_LOAD]), a drop where it touched down and thinner where it lifted off; evenly; by the
 * way the line runs against a broad nib (see [CALLIGRAPHY_ANGLE_DEGREES]); or evenly and cut square
 * at its ends (see [drawFlatLine]).
 *
 * **A Catmull-Rom spline through the points**, not lines from point to point: a ray delivers its
 * samples far apart when the hand moves fast, and straight segments showed every sample as a corner.
 * Each span from point i to i + 1 is the cubic Bézier with controls `p[i] + (p[i+1] − p[i−1]) / 6`
 * and `p[i+1] − (p[i+2] − p[i]) / 6`; the ends reuse the end point as their missing neighbour.
 *
 * Drawn as a run of short round-capped segments, each as wide as the load where it is. The inks are
 * opaque, so where the caps overlap nothing shows.
 */
/**
 * [color] as this medium lays it: pushed [Medium.saturation] times as far from the grey of its own
 * lightness, so it is more vivid but no darker.
 */
private fun Medium.pigment(color: Color): Color {
    if (saturation == 1f) return color
    val grey = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
    fun pushed(channel: Float) = (grey + (channel - grey) * saturation).coerceIn(0f, 1f)
    return Color(pushed(color.red), pushed(color.green), pushed(color.blue), color.alpha)
}

private fun DrawScope.drawPenLine(
    points: List<Offset>,
    color: Color,
    widthFraction: Float,
    medium: Medium = Medium.Pen,
    page: Size = size,
) {
    if (points.isEmpty()) return
    val color = medium.pigment(color)
    val half = page.width * widthFraction / 2
    val px = points.map { Offset(it.x * page.width, it.y * page.height) }
    val load =
        when (medium.load) {
            MediumLoad.Speed -> penLoad(points)
            MediumLoad.Even -> FloatArray(points.size) { 1f }
            MediumLoad.Angle -> nibLoad(px)
            MediumLoad.Flat -> return drawFlatLine(px, color, half * 2)
        }
    val drop = if (medium.load == MediumLoad.Speed) PEN_DROP else 1f
    drawCircle(color = color, radius = half * load[0] * drop, center = px.first())
    if (px.size == 1) return
    var from = px.first()
    var fromLoad = load[0]
    for (i in 0 until px.size - 1) {
        val before = px[maxOf(i - 1, 0)]
        val start = px[i]
        val end = px[i + 1]
        val after = px[minOf(i + 2, px.lastIndex)]
        if (start == end) continue
        val c1 = start + (end - before) / 6f
        val c2 = end - (after - start) / 6f
        val steps = ((end - start).getDistance() / PEN_SEGMENT_PX).toInt().coerceIn(1, 12)
        for (s in 1..steps) {
            val t = s / steps.toFloat()
            val u = 1 - t
            val to = start * (u * u * u) + c1 * (3 * u * u * t) + c2 * (3 * u * t * t) + end * (t * t * t)
            val toLoad = load[i] + (load[i + 1] - load[i]) * t
            drawLine(
                color = color,
                start = from,
                end = to,
                strokeWidth = half * (fromLoad + toLoad),
                cap = StrokeCap.Round,
            )
            from = to
            fromLoad = toLoad
        }
    }
}

/** How long, in pixels, each piece of a [drawPenLine] is at most — short enough to follow its curve. */
private const val PEN_SEGMENT_PX = 5f

/**
 * A line [width] wide all along, through [px] — pixels — on the same spline as [drawPenLine], its
 * ends cut square across the way it runs there: one stroked path, so nothing overlaps and no round
 * cap shows. A pen put down without moving leaves a square.
 */
private fun DrawScope.drawFlatLine(px: List<Offset>, color: Color, width: Float) {
    if (px.size == 1) {
        drawRect(color, topLeft = px[0] - Offset(width / 2, width / 2), size = Size(width, width))
        return
    }
    val path = Path().apply { moveTo(px[0].x, px[0].y) }
    for (i in 0 until px.size - 1) {
        val before = px[maxOf(i - 1, 0)]
        val start = px[i]
        val end = px[i + 1]
        val after = px[minOf(i + 2, px.lastIndex)]
        if (start == end) continue
        val c1 = start + (end - before) / 6f
        val c2 = end - (after - start) / 6f
        path.cubicTo(c1.x, c1.y, c2.x, c2.y, end.x, end.y)
    }
    drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Butt, join = StrokeJoin.Round))
}

/**
 * The pen's load at each of a stroke's [points] (see [PEN_SLOW_LOAD]): read off how far apart the
 * points either side of it are, smoothed so the line swells and thins gradually, thinned at the end.
 */
private fun penLoad(points: List<Offset>): FloatArray {
    val n = points.size
    var load =
        FloatArray(n) { i ->
            val before = points[maxOf(i - 1, 0)]
            val after = points[minOf(i + 1, n - 1)]
            val gaps = (minOf(i + 1, n - 1) - maxOf(i - 1, 0)).coerceAtLeast(1)
            val step = (after - before).getDistance() / gaps
            val fast = ((step - PEN_SLOW_STEP) / (PEN_FAST_STEP - PEN_SLOW_STEP)).coerceIn(0f, 1f)
            PEN_SLOW_LOAD + (PEN_FAST_LOAD - PEN_SLOW_LOAD) * fast * fast * (3 - 2 * fast)
        }
    repeat(3) {
        load = FloatArray(n) { i -> (load[maxOf(i - 1, 0)] + 2 * load[i] + load[minOf(i + 1, n - 1)]) / 4 }
    }
    // Thinning over the last few points, as the pen lifts off.
    val tail = minOf(4, n - 1)
    for (k in 0..tail) load[n - 1 - k] *= PEN_LIFT + (1 - PEN_LIFT) * k.toFloat() / tail.coerceAtLeast(1)
    return load
}

/**
 * A broad nib's load at each point of a stroke — [px], in pixels: wide where the line runs across
 * the nib, down to [CALLIGRAPHY_HAIRLINE] where it runs along it. The way it runs is read off the
 * points either side, and smoothed so the line swells and thins round a curve, not point by point.
 */
private fun nibLoad(px: List<Offset>): FloatArray {
    val n = px.size
    val nib = Math.toRadians(CALLIGRAPHY_ANGLE_DEGREES.toDouble()).toFloat()
    var load =
        FloatArray(n) { i ->
            val way = px[minOf(i + 1, n - 1)] - px[maxOf(i - 1, 0)]
            if (way == Offset.Zero) return@FloatArray 1f
            val across = abs(sin(atan2(way.y, way.x) - nib))
            CALLIGRAPHY_HAIRLINE + (1 - CALLIGRAPHY_HAIRLINE) * across
        }
    repeat(2) {
        load = FloatArray(n) { i -> (load[maxOf(i - 1, 0)] + 2 * load[i] + load[minOf(i + 1, n - 1)]) / 4 }
    }
    return load
}

/**
 * A stroke with the hooks cut off its ends — and only the hooks.
 *
 * Pressing and letting go jolt the hand, and the ray with it, so a stroke can start or end with a
 * short flick off in another direction. An end is cut only if it **turns** away from the stroke by
 * more than [INK_HOOK_ANGLE_DEGREES]; an end that carries on the way the stroke was going is
 * drawing, and stays. A stroke too short to tell is kept whole. From the kanban's drawing pad.
 */
private fun trimHooks(
    points: List<Offset>,
    times: List<Long>,
    downTime: Long,
    upTime: Long,
): List<Offset> {
    val first = times.indexOfFirst { it >= downTime + INK_PRESS_TRIM_MILLIS }
    val last = times.indexOfLast { it <= upTime - INK_RELEASE_TRIM_MILLIS }
    if (first < 0 || last < 0 || last - first < 2) return points

    fun isHook(along: Offset, end: Offset): Boolean {
        val a = along.getDistance()
        val e = end.getDistance()
        if (a < INK_MIN_STEP || e < INK_MIN_STEP) return false
        val cosine = (along.x * end.x + along.y * end.y) / (a * e)
        return cosine < cos(Math.toRadians(INK_HOOK_ANGLE_DEGREES)).toFloat()
    }
    val reach = INK_HOOK_DIRECTION_POINTS
    val headHooks = isHook(points[minOf(first + reach, last)] - points[first], points[first] - points[0])
    val tailHooks = isHook(points[last] - points[maxOf(last - reach, first)], points.last() - points[last])
    return points.subList(if (headHooks) first else 0, (if (tailHooks) last else points.lastIndex) + 1)
}

/**
 * The sticker in the hand while it is dragged from the sheet to the diary: a pale, colourless ghost
 * of it, a placeholder for where the real one will be stuck. As wide as [modifier] lets it be, and
 * square: the carried entity's panel off the book, the spot it would land on over a page.
 */
@Composable
internal fun StickerGhost(
    art: Painter,
    name: String,
    rotation: Float = 0f,
    scale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = art,
        contentDescription = name,
        modifier =
            modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer {
                    rotationZ = rotation
                    scaleX = scale
                    scaleY = scale
                }
                .alpha(STICKER_GHOST_ALPHA),
        colorFilter = STICKER_GHOST_FILTER,
    )
}

/**
 * The ghost's look: the sticker's art with its colour taken out and lifted towards white, so it
 * reads as a placeholder for the real thing rather than the sticker itself.
 */
private val STICKER_GHOST_FILTER =
    ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.18f, 0.35f, 0.07f, 0f, 102f,
                0.18f, 0.35f, 0.07f, 0f, 102f,
                0.18f, 0.35f, 0.07f, 0f, 102f,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    )

private const val STICKER_GHOST_ALPHA = 0.7f

// ---------------------------------------------------------------------------------------------
// The Settings page — printed on the paper
// ---------------------------------------------------------------------------------------------

/*
 * The Settings tab lays its controls out on the open pages themselves, in the book's own printed
 * voice: dark ink on the paper, a serif face. Unlike the glass panels there is
 * no surface here; the paper is the 3D page underneath, and its ruled lines are the layout grid:
 * every label is written just above a line, its control beside it from the middle of the page on.
 */

/**
 * Where the paper's ruled lines fall on a page panel, as fractions of its height: the first, and
 * the step to the next. From `JR_LinedPaper.png` (1024 × 1408): 18 lines, the first at row 170, one
 * every 65.5 rows — mapped onto the 0.5324 m paper, centred in the 0.538 m panel.
 */
internal const val RULE_FIRST = 0.1247f
internal const val RULE_STEP = 0.04604f

/**
 * The ink the book prints its own pages in — titles, labels, rules, outlines, controls — set on the
 * Settings page (see [BookInk]). Read it through [LocalPageInk]; [SETTINGS_INK] is the default.
 */
internal val SETTINGS_INK = Color(0xFF2B2420)
internal val LocalPageInk = compositionLocalOf { SETTINGS_INK }
internal val SETTINGS_PAGE_PADDING = 44.dp
internal val SETTINGS_HEADING_SIZE = 50.sp

/**
 * Everything the book writes on its own pages — the Settings page, the Today page's date, the Month
 * and Week titles, the calendar's days and weekdays, the Week cards' days — is written by hand, in
 * the Write panel's second hand (Caveat). Caveat runs small and narrow, so its sizes are a step up
 * from a print face's. Caveat has no Chinese: in Chinese the book writes in the Kai hand (WenKai),
 * Latin and numbers too, so a page reads as one hand.
 */
internal fun pageFontFamily(language: AppLanguage): FontFamily =
    if (language == AppLanguage.Chinese) KaiFontFamily else PrintFontFamily

/** [pageFontFamily] in the language picked. */
internal val PageFontFamily: FontFamily
    @Composable @ReadOnlyComposable get() = pageFontFamily(LocalAppStrings.current.language)
internal val PAGE_DATE_SIZE = 38.sp

/**
 * How far in from the page's edge a dated title starts: less than the page's margin, so the arrow
 * before it hangs out into the margin and the words line up further left.
 */
internal val PAGE_HEADING_START = 22.dp

/** The arrows either side of the date: drawn this size, taking taps over a larger circle. */
internal val PAGE_ARROW_SIZE = 26.dp
internal val PAGE_ARROW_HIT_SIZE = 48.dp
internal val SETTINGS_LABEL_SIZE = 31.sp
internal val SETTINGS_GLYPH_SIZE = 24.dp

/** How far over its ruled line text is written — just clear of it, as by hand. */
internal val SETTINGS_TEXT_LIFT = 3.dp

/**
 * Controls are drawn to fit the ~30 dp band between two lines, but take taps over a larger area
 * around the drawing — a ray is hard to land on a 24 dp dot.
 */
internal val SWATCH_SIZE = 24.dp
internal val SWATCH_HIT_SIZE = 40.dp
internal val SWATCH_RING_WIDTH = 2.dp
internal val SWATCH_RING_GAP = 3.dp
internal const val SWATCH_EDGE_ALPHA = 0.25f

/**
 * The switch, drawn in ink like the rest of the page: an outlined pill, washed in ochre when on, its
 * knob a solid dot to the right; empty when off, the knob a hollow ring to the left. Matte — no
 * gradient, no gloss.
 */
internal val TOGGLE_WIDTH = 50.dp
internal val TOGGLE_HEIGHT = 26.dp
internal val TOGGLE_KNOB_SIZE = 18.dp
internal val TOGGLE_HIT_WIDTH = 72.dp
internal val TOGGLE_HIT_HEIGHT = 48.dp
internal val TOGGLE_LINE_WIDTH = 1.5.dp
internal const val TOGGLE_LINE_ALPHA = 0.75f
internal val TOGGLE_ON_WASH = Color(0xFFB8955A).copy(alpha = 0.35f)

/**
 * [side]'s page of the book's own print — Settings, Week, Month. Children are laid out on the
 * paper's lines with [onRule] and [inBand], inside the page's side margins — the right page keeps
 * further from the spine, by [OUTER_PAGE_SPINE_MARGIN] — and inside the page's flat panel
 * ([flatStretch]), clear of its seam by [SEAM_CLEARANCE]: a control or a calendar day across a
 * seam would light up cut in two when looked at. That leaves both pages near enough as wide for
 * the calendar's columns and the Week cards to match across the spread.
 */
@Composable
internal fun SettingsPage(side: PageSide, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier =
            Modifier.fillMaxSize()
                .insideFlatPanel(
                    flat = flatStretch(side),
                    start = SETTINGS_PAGE_PADDING + if (side == PageSide.Right) OUTER_PAGE_SPINE_MARGIN else 0.dp,
                    end = SETTINGS_PAGE_PADDING,
                ),
        content = content,
    )
}

/** How far anything on a [SettingsPage] keeps from the seam its flat panel ends at. */
internal val SEAM_CLEARANCE = 8.dp

/**
 * Lays this out [start] and [end] in from the page's edges, and further in where that would still
 * reach past the [flat] stretch of the page (fractions of its width) — the page being the whole
 * width this is given.
 */
private fun Modifier.insideFlatPanel(flat: ClosedFloatingPointRange<Float>, start: Dp, end: Dp): Modifier =
    layout { measurable, constraints ->
        val width = constraints.maxWidth
        val clearance = SEAM_CLEARANCE.roundToPx()
        val left = maxOf(start.roundToPx(), if (flat.start > 0f) (flat.start * width).roundToInt() + clearance else 0)
        val right =
            maxOf(end.roundToPx(), if (flat.endInclusive < 1f) ((1f - flat.endInclusive) * width).roundToInt() + clearance else 0)
        val inner = (width - left - right).coerceAtLeast(0)
        val placeable = measurable.measure(Constraints.fixed(inner, constraints.maxHeight))
        layout(width, constraints.maxHeight) { placeable.place(left, 0) }
    }

/**
 * A page the book prints whole — Settings, Week, Month: sitting in the paper like everything it
 * prints ([PRINTED_INK_LOOK]), and [written] in as the page turns (see PageTransition.kt).
 */
@Composable
internal fun PrintedPage(written: Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().inkOnPaper(PRINTED_INK_LOOK).then(written),
        content = content,
    )
}

/** How much further from the spine the right page's text starts. */
internal val OUTER_PAGE_SPINE_MARGIN = 28.dp

/**
 * Places a child of a [SettingsPage] with its text written on ruled line [line] (0 = the first
 * line): its baseline [SETTINGS_TEXT_LIFT] over the line. A child without text sits centred on the
 * line instead.
 */
internal fun Modifier.onRule(line: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0))
    val baseline = placeable[FirstBaseline].takeIf { it != AlignmentLine.Unspecified }
    val ruleY = (constraints.maxHeight * (RULE_FIRST + line * RULE_STEP)).roundToInt()
    val y =
        if (baseline != null) ruleY - SETTINGS_TEXT_LIFT.roundToPx() - baseline
        else ruleY - placeable.height / 2
    // The node spans the page and places the child inside it, like [atPageFraction].
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, y) }
}

/**
 * Places a child of a [SettingsPage] centred in the band between ruled line [line] and the next —
 * the band text written on line [line] + 1 sits in.
 */
internal fun Modifier.inBand(line: Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0))
    val centerY = (constraints.maxHeight * (RULE_FIRST + (line + 0.5f) * RULE_STEP)).roundToInt()
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(0, centerY - placeable.height / 2)
    }
}

/** The ruled line a page's title is written on — the Settings title, today's date. */
internal const val PAGE_HEADING_LINE = 1f

/** A page's title — "Settings" — written on [PAGE_HEADING_LINE]; for a child of [SettingsPage]. */
@Composable
internal fun SettingsHeading(text: String, fontSize: TextUnit = SETTINGS_HEADING_SIZE) {
    val ink = LocalPageInk.current
    Text(
        text = text,
        style = TextStyle(fontFamily = PageFontFamily, fontSize = fontSize),
        color = ink,
        modifier = Modifier.onRule(PAGE_HEADING_LINE),
    )
}

/**
 * The same title, at [PAGE_DATE_SIZE] in [PageFontFamily], over a journal page — the day's date — inside the Settings
 * page's margins, between pen-drawn arrows to the day before ([onPrevious]) and after ([onNext]).
 * Only the arrows take taps; the rest goes through to the paper. The arrows make [sound]: a page
 * turning, for another day. A day of more than one sheet has its [sheet] after the date — "P.
 * 1/2" — smaller than the date, and lighter, as the prompt is.
 */
@Composable
internal fun PageHeading(
    text: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    sound: Sfx? = Sfx.PageTurn,
    sheet: String? = null,
) {
    val ink = LocalPageInk.current
    Box(
        modifier =
            Modifier.fillMaxSize()
                .padding(start = PAGE_HEADING_START, end = SETTINGS_PAGE_PADDING)
    ) {
        Row(
            modifier = Modifier.onRule(PAGE_HEADING_LINE),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PageArrow(painterResource(R.drawable.ic_dt_arrow_back), uiString(R.string.page_previous), onPrevious, sound)
            Text(
                text = text,
                style = TextStyle(fontFamily = PageFontFamily, fontSize = PAGE_DATE_SIZE),
                color = ink,
                modifier = Modifier.alignByBaseline(),
            )
            sheet?.let {
                Text(
                    text = it,
                    style = TextStyle(fontFamily = PageFontFamily, fontSize = PAGE_SHEET_SIZE),
                    color = ink.copy(alpha = PAGE_PROMPT_ALPHA),
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline().padding(start = PAGE_SHEET_GAP),
                )
            }
            PageArrow(painterResource(R.drawable.ic_dt_arrow_forward), uiString(R.string.page_next), onNext, sound)
        }
    }
}

/** The date's sheet — "P. 1/2" — on the Today page's heading: its size, and its gap from the date. */
internal val PAGE_SHEET_SIZE = 26.sp
internal val PAGE_SHEET_GAP = 10.dp

/**
 * The ring the "+" that gives a day another sheet is drawn in, the line it is drawn with, and how
 * far in from the page's outer edge it takes taps — out in the margin, as the date's back arrow is.
 */
internal val PAGE_ADD_SHEET_SIZE = 40.dp
internal val PAGE_ADD_SHEET_LINE = 1.5.dp
internal val PAGE_ADD_SHEET_END = 16.dp

/** How much of the page's ink the "+" and its ring are drawn in: a light mark in the margin. */
internal const val PAGE_ADD_SHEET_ALPHA = 0.5f

/**
 * A pen-drawn "+" in a ring, at the foot of a journal's right page, under its last ruled line and
 * out in its outer margin — where a page number would be: it gives the day another sheet ([onClick]),
 * and makes [sound], a page turning, for the book turns to it. Fires on press, like the date's
 * arrows; the rest of the page goes through to the paper.
 */
@Composable
internal fun PageAddSheet(onClick: () -> Unit, sound: Sfx? = Sfx.PageTurn) {
    val ink = LocalPageInk.current.copy(alpha = PAGE_ADD_SHEET_ALPHA)
    val label = uiString(R.string.page_add_sheet)
    Box(modifier = Modifier.fillMaxSize().padding(end = PAGE_ADD_SHEET_END)) {
        Row(
            modifier = Modifier.inBand(RULE_COUNT - 1).fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Box(
                modifier =
                    Modifier.size(PAGE_ARROW_HIT_SIZE)
                        .clip(CircleShape)
                        .tappableOnPress(onClick, role = Role.Button, sound = sound)
                        .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier.size(PAGE_ADD_SHEET_SIZE).border(PAGE_ADD_SHEET_LINE, ink, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dt_add),
                        contentDescription = null,
                        modifier = Modifier.size(PAGE_ARROW_SIZE),
                        tint = ink,
                    )
                }
            }
        }
    }
}

/** The day's prompt, under the Today page's date: a step smaller than it, on the next lines. */
internal val PAGE_PROMPT_SIZE = 30.sp
internal const val PAGE_PROMPT_LINE = 2
internal const val PAGE_PROMPT_LINES = 2
internal const val PAGE_PROMPT_ALPHA = 0.8f

/**
 * The day's prompt, written under the date on the Today page — printed by the book, so it is part
 * of the page, not something written on it: it cannot be edited or erased. It runs on the ruled
 * lines from [PAGE_PROMPT_LINE], up to [PAGE_PROMPT_LINES] of them, its words under the date's.
 * Another prompt is picked on the prompt bar above the book (`PromptPanel.kt`).
 */
@Composable
internal fun PagePrompt(text: String) {
    val ink = LocalPageInk.current
    BoxWithConstraints(
        modifier =
            Modifier.fillMaxSize().padding(start = PAGE_HEADING_START, end = SETTINGS_PAGE_PADDING)
    ) {
        val ruleSpacing = with(LocalDensity.current) { (constraints.maxHeight * RULE_STEP).toSp() }
        Row(modifier = Modifier.onRule(PAGE_PROMPT_LINE.toFloat()).fillMaxWidth()) {
            // Under the date's words, past the room its back arrow takes.
            Spacer(modifier = Modifier.width(PAGE_ARROW_HIT_SIZE))
            Text(
                text = text,
                style =
                    TextStyle(
                        fontFamily = PageFontFamily,
                        fontSize = PAGE_PROMPT_SIZE,
                        lineHeight = ruleSpacing,
                    ),
                color = ink.copy(alpha = PAGE_PROMPT_ALPHA),
                maxLines = PAGE_PROMPT_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

/** A pen-drawn arrow beside a page's heading, firing on press like the Settings controls. */
@Composable
private fun PageArrow(
    glyph: Painter,
    label: String,
    onClick: () -> Unit,
    sound: Sfx? = Sfx.PageTurn,
) {
    val ink = LocalPageInk.current
    Box(
        modifier =
            Modifier.size(PAGE_ARROW_HIT_SIZE)
                .clip(CircleShape)
                .tappableOnPress(onClick, role = Role.Button, sound = sound)
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = glyph,
            contentDescription = null,
            modifier = Modifier.size(PAGE_ARROW_SIZE),
            tint = ink,
        )
    }
}

/**
 * A setting written on ruled line [line] (see [onRule]): its glyph and [label] in the left half of
 * the page, and its [control] — a switch, a row of choices — from the middle on, centred in the
 * band the words are written in, the one just above the line.
 */
@Composable
internal fun SettingsRow(
    glyph: Painter,
    label: String,
    line: Int,
    control: @Composable RowScope.() -> Unit = {},
) {
    val ink = LocalPageInk.current
    Row(modifier = Modifier.onRule(line.toFloat()), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = glyph,
            contentDescription = null,
            modifier = Modifier.size(SETTINGS_GLYPH_SIZE),
            tint = ink,
        )
        Spacer(modifier = Modifier.width(GLYPH_GAP))
        Text(
            text = label,
            style = TextStyle(fontFamily = PageFontFamily, fontSize = SETTINGS_LABEL_SIZE),
            color = ink,
        )
    }
    Row(modifier = Modifier.inBand(line - 1).fillMaxWidth()) {
        Spacer(modifier = Modifier.weight(1f))
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            content = control,
        )
    }
}

/**
 * Like [tappable], but fires the moment the ray presses, not when it lets go — for small controls
 * on the open pages. A press there that drifts off the control before the release (the pinch moves
 * the hand, the page is seen at an angle) would cancel a click; a press cannot be lost that way.
 * The page's drag handles work on the same principle. Makes its [sound] on the press, too.
 *
 * Lit up while looked at or pointed at, with the system's hover highlight, in the shape the
 * control is clipped to — with gaze nothing else shows which control a pinch will take. The app
 * never learns where the eyes are: the system draws it. [systemHover] = false leaves that
 * highlight off, for a control that shows it is looked at in its own way (see [inkHoverGroup]).
 */
@Composable
private fun Modifier.tappableOnPress(
    onPress: () -> Unit,
    role: Role,
    sound: Sfx?,
    systemHover: Boolean = true,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val currentOnPress by rememberUpdatedState(onPress)
    val currentSound by rememberUpdatedState(sound)
    val effects by rememberUpdatedState(LocalSoundEffects.current)
    return this.then(if (systemHover) Modifier.spatialHoverEffect() else Modifier).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                val press = PressInteraction.Press(down.position)
                interactionSource.tryEmit(press)
                currentSound?.let { effects?.play(it) }
                currentOnPress()
                // Hold the press for the haptic and the highlight until the ray lets go.
                if (waitForUpOrCancellation() != null) {
                    interactionSource.tryEmit(PressInteraction.Release(press))
                } else {
                    interactionSource.tryEmit(PressInteraction.Cancel(press))
                }
            }
        }
        .semantics {
            this.role = role
            onClick {
                currentOnPress()
                true
            }
        }
        .controllerHapticFeedback(interactionSource = interactionSource)
}

internal val PAPER_BUTTON_LINE = 1.5.dp
internal val PAPER_BUTTON_TEXT_SIZE = 27.sp
/** As small as a button's words get to stay on one line — "Saved to Downloads" in the PDF's. */
internal val PAPER_BUTTON_MIN_TEXT_SIZE = 16.sp
internal val PAPER_BUTTON_HIT_HEIGHT = 48.dp
internal val PAPER_BUTTON_PADDING = 18.dp
internal val PAPER_ACTION_GAP = 16.dp

/**
 * A button drawn on the paper: its words in a pill outlined in ink, or — [emphasized], for the one
 * that does the deed — the pill filled with ink and the words in paper. Fires on press, like the
 * other controls on the pages; [sound] is null for a button whose action makes its own. Words too long
 * for the room it has are written smaller, never on two lines.
 */
@Composable
internal fun PaperButton(
    text: String,
    onClick: () -> Unit,
    emphasized: Boolean = false,
    sound: Sfx? = Sfx.Tap,
) {
    val ink = LocalPageInk.current
    Box(
        modifier =
            Modifier.height(PAPER_BUTTON_HIT_HEIGHT)
                .clip(CircleShape)
                .tappableOnPress(onClick, role = Role.Button, sound = sound),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(fontFamily = PageFontFamily, fontSize = PAPER_BUTTON_TEXT_SIZE),
            color = if (emphasized) CALENDAR_TODAY_FILL else ink,
            maxLines = 1,
            autoSize =
                TextAutoSize.StepBased(
                    minFontSize = PAPER_BUTTON_MIN_TEXT_SIZE,
                    maxFontSize = PAPER_BUTTON_TEXT_SIZE,
                    stepSize = 1.sp,
                ),
            modifier =
                Modifier.clip(CircleShape)
                    .then(
                        if (emphasized) Modifier.background(ink)
                        else Modifier.border(PAPER_BUTTON_LINE, ink, CircleShape)
                    )
                    .padding(horizontal = PAPER_BUTTON_PADDING),
        )
    }
}

/** A row of [PaperButton]s centred in the band above ruled line [line], from the page's margin. */
@Composable
internal fun SettingsActions(line: Int, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.inBand(line - 1),
        horizontalArrangement = Arrangement.spacedBy(PAPER_ACTION_GAP),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * A paragraph written on the paper's lines from ruled line [line] down: its line height is the
 * rules' spacing, so every line of it sits on one. For a child of [SettingsPage].
 */
@Composable
internal fun RuledParagraph(text: String, line: Int) {
    val ink = LocalPageInk.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val ruleSpacing = with(LocalDensity.current) { (constraints.maxHeight * RULE_STEP).toSp() }
        Text(
            text = text,
            style =
                TextStyle(
                    fontFamily = PageFontFamily,
                    fontSize = SETTINGS_LABEL_SIZE,
                    lineHeight = ruleSpacing,
                ),
            color = ink,
            modifier = Modifier.onRule(line.toFloat()),
        )
    }
}

/** A round colour choice — the paper colours, the inks. [selected] rings it in ink. */
@Composable
internal fun PaperSwatch(color: Color, selected: Boolean, label: String, onClick: () -> Unit) {
    val ink = LocalPageInk.current
    Box(
        modifier =
            Modifier.size(SWATCH_HIT_SIZE)
                .clip(CircleShape)
                .tappableOnPress(onClick, role = Role.RadioButton, sound = Sfx.Select)
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        // The selected one is ringed in ink a little way out, the paper showing between — so the
        // ring shows round any colour, even an ink swatch the same as the ring. Circled by hand.
        val ring = rememberDrawnIn(selected)
        if (selected) {
            Canvas(
                modifier = Modifier.size(SWATCH_SIZE + (SWATCH_RING_GAP + SWATCH_RING_WIDTH) * 2)
            ) {
                drawHandRing(ring.value, ink, SWATCH_RING_WIDTH.toPx(), seed = label.hashCode())
            }
        }
        Box(
            modifier =
                Modifier.size(SWATCH_SIZE)
                    .clip(CircleShape)
                    .background(color)
                    .border(DIVIDER_THICKNESS, ink.copy(alpha = SWATCH_EDGE_ALPHA), CircleShape)
        )
    }
}

/**
 * How far a mark on a Settings control is drawn in, 0..1 — read at draw time: drawn afresh over
 * [DRAWN_MILLIS] each time [mark] changes, and whole at first, so
 * nothing is redrawn as the page comes up.
 */
@Composable
private fun rememberDrawnIn(mark: Any): Animatable<Float, AnimationVector1D> {
    val drawn = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(mark) {
        if (first) {
            first = false
            return@LaunchedEffect
        }
        drawn.snapTo(0f)
        drawn.animateTo(1f, tween(DRAWN_MILLIS, easing = LinearOutSlowInEasing))
    }
    return drawn
}

/** How long a Settings control's mark takes to draw in. */
internal const val DRAWN_MILLIS = 340

/**
 * A ring drawn round this area by hand, [drawn] (0..1) of the way round: a pen circle, a little off
 * round, starting high on the left and running on past where it began. [seed] keeps its shape.
 */
private fun DrawScope.drawHandRing(drawn: Float, ink: Color, width: Float, seed: Int) {
    if (drawn <= 0f) return
    val random = kotlin.random.Random(seed)
    val phase = random.nextFloat() * 6.283f
    val radius = (minOf(size.width, size.height) - width) / 2
    val path = Path()
    val steps = 48
    val sweep = HAND_RING_SWEEP * drawn
    for (i in 0..steps) {
        val a = HAND_RING_START + sweep * i / steps
        // Off round, and spiralling out a touch as it overshoots, as a quick pen circle does.
        val r = radius * (1f + 0.05f * sin(a * 2f + phase) - 0.04f * (a - HAND_RING_START) / HAND_RING_SWEEP)
        val p = Offset(center.x + cos(a) * r, center.y + sin(a) * r)
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    drawPath(path, ink, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Where a hand-drawn ring starts, and how far round it runs, in radians: a little over a turn. */
private const val HAND_RING_START = -2.2f
private const val HAND_RING_SWEEP = 6.283f * 1.08f

/** An on/off switch drawn in ink on the paper. */
@Composable
internal fun PaperToggle(checked: Boolean, label: String, onToggle: () -> Unit) {
    val ink = LocalPageInk.current
    // How far on it is, 0..1: the wash is brushed in behind the knob as it slides across.
    val at = remember { Animatable(if (checked) 1f else 0f) }
    LaunchedEffect(checked) {
        at.animateTo(if (checked) 1f else 0f, tween(DRAWN_MILLIS, easing = FastOutSlowInEasing))
    }
    Box(
        modifier =
            Modifier.size(TOGGLE_HIT_WIDTH, TOGGLE_HIT_HEIGHT)
                .clip(CircleShape)
                .tappableOnPress(
                    onToggle,
                    role = Role.Switch,
                    sound = if (checked) Sfx.ToggleOff else Sfx.ToggleOn,
                )
                .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier.size(TOGGLE_WIDTH, TOGGLE_HEIGHT)
                    .clip(CircleShape)
                    .drawBehind {
                        drawRect(TOGGLE_ON_WASH, size = Size(size.width * at.value, size.height))
                    }
                    .border(TOGGLE_LINE_WIDTH, ink.copy(alpha = TOGGLE_LINE_ALPHA), CircleShape)
                    .padding((TOGGLE_HEIGHT - TOGGLE_KNOB_SIZE) / 2),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier =
                    Modifier.graphicsLayer {
                            translationX = (TOGGLE_WIDTH - TOGGLE_HEIGHT).toPx() * at.value
                        }
                        .size(TOGGLE_KNOB_SIZE)
                        .clip(CircleShape)
                        .then(
                            if (checked) Modifier.background(ink.copy(alpha = TOGGLE_LINE_ALPHA))
                            else Modifier.border(TOGGLE_LINE_WIDTH, ink.copy(alpha = TOGGLE_LINE_ALPHA), CircleShape)
                        )
            )
        }
    }
}

/**
 * One of a list of choices written between two pen-drawn arrows, which step to the one before
 * ([onPrevious]) and after ([onNext]) — the Settings page's music and effects theme. The arrows
 * make [sound].
 */
@Composable
internal fun PaperChoice(
    text: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    sound: Sfx? = Sfx.Select,
) {
    val ink = LocalPageInk.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PageArrow(painterResource(R.drawable.ic_dt_arrow_back), uiString(R.string.page_previous), onPrevious, sound)
        // Each new choice is written in, left to right.
        val written = rememberDrawnIn(text)
        Text(
            text = text,
            style = TextStyle(fontFamily = PageFontFamily, fontSize = PAPER_BUTTON_TEXT_SIZE),
            color = ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier =
                Modifier.weight(1f).inkReveal(progress = { written.value }, direction = Offset(1f, 0f)),
        )
        PageArrow(painterResource(R.drawable.ic_dt_arrow_forward), uiString(R.string.page_next), onNext, sound)
    }
}

/**
 * A slider drawn in ink: a ruled line, the part up to [value] (0..1) drawn heavier, and a solid
 * knob. A press sets it where it lands and a drag follows the ray; [onChange] gets every step and
 * [onDone] the release, which also makes [sound] — the effects volume's tick, heard at its new
 * level.
 */
@Composable
internal fun PaperSlider(
    value: Float,
    label: String,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
    sound: Sfx? = Sfx.Select,
) {
    val ink = LocalPageInk.current
    val interactionSource = remember { MutableInteractionSource() }
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnDone by rememberUpdatedState(onDone)
    val effects by rememberUpdatedState(LocalSoundEffects.current)
    val currentSound by rememberUpdatedState(sound)
    Canvas(
        modifier =
            Modifier.fillMaxWidth()
                .height(SLIDER_HIT_HEIGHT)
                // Lit up while looked at, as the other controls on the pages are.
                .clip(CircleShape)
                .spatialHoverEffect()
                .pointerInput(Unit) {
                    val inset = SLIDER_KNOB_SIZE.toPx() / 2
                    fun at(x: Float) = ((x - inset) / (size.width - 2 * inset)).coerceIn(0f, 1f)
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        val press = PressInteraction.Press(down.position)
                        interactionSource.tryEmit(press)
                        currentOnChange(at(down.position.x))
                        while (true) {
                            val change =
                                awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            currentOnChange(at(change.position.x))
                            change.consume()
                            if (!change.pressed) break
                        }
                        interactionSource.tryEmit(PressInteraction.Release(press))
                        currentOnDone()
                        currentSound?.let { effects?.play(it) }
                    }
                }
                .semantics { contentDescription = label }
                .controllerHapticFeedback(interactionSource = interactionSource)
    ) {
        val inset = SLIDER_KNOB_SIZE.toPx() / 2
        val y = size.height / 2
        val x = inset + (size.width - 2 * inset) * value
        val line = ink.copy(alpha = TOGGLE_LINE_ALPHA)
        val end = Offset(size.width - inset, y)
        drawLine(line, Offset(inset, y), end, TOGGLE_LINE_WIDTH.toPx(), StrokeCap.Round)
        drawLine(line, Offset(inset, y), Offset(x, y), SLIDER_FILL_WIDTH.toPx(), StrokeCap.Round)
        drawCircle(line, radius = inset, center = Offset(x, y))
    }
}

/** The slider's knob, the heavier stroke up to it, and the height it takes presses over. */
internal val SLIDER_KNOB_SIZE = 18.dp
internal val SLIDER_FILL_WIDTH = 3.5.dp
internal val SLIDER_HIT_HEIGHT = 48.dp

// ---------------------------------------------------------------------------------------------
// The Month page — a calendar printed across the spread
// ---------------------------------------------------------------------------------------------

/*
 * The Month tab's calendar: the month's title on the left page, Monday to
 * Thursday under it and Friday to Sunday on the right page, every column the same width. A day
 * with something on its pages is washed in one of [CALENDAR_DAY_TINTS] and shows one of its
 * stickers; today is outlined in ink.
 */

/**
 * The watercolour washes a day with something on it is painted in — soft pastels. The
 * Week page's day strips take them too.
 */
internal val CALENDAR_DAY_TINTS =
    listOf(
        Color(0xFFF3CDB0), // peach
        Color(0xFFC2D3B4), // sage
        Color(0xFFC6D6E2), // sky
        Color(0xFFD9CCE3), // lavender
        Color(0xFFF2DFAE), // butter
        Color(0xFFEDBFB5), // rose
    )
internal val CALENDAR_TODAY_FILL = Color(0xFFFBF8F2)
internal val CALENDAR_TODAY_RING = 2.dp
internal val CALENDAR_CELL_PADDING = 8.dp
internal val CALENDAR_DAY_SIZE = 27.sp
internal val CALENDAR_WEEKDAY_SIZE = 26.sp
internal val CALENDAR_STICKER_SIZE = 52.dp

/**
 * Sticker art is drawn large enough for the biggest sticker on the paper; a tile on the Stickers
 * panel or a day on the Week and Month pages shows it at a fraction of that, so it is decoded at
 * 1/this of its size.
 */
internal const val STICKER_THUMBNAIL_SAMPLE = 2

/** A sticker on the Month or Week page is stuck down at a slant, up to this either way. */
internal const val STICKER_TILT_DEGREES = 30f

/** The calendar's ruled grid, drawn by hand in ink. */
internal val CALENDAR_GRID_LINE = 1.6.dp
internal const val CALENDAR_GRID_ALPHA = 0.7f

/**
 * A day's wash: inset this far in its square, its edge wavering by up to [WASH_WOBBLE] — the
 * pigment pooled darker along it ([WASH_EDGE], [WASH_EDGE_DARKEN] towards the ink) and the middle
 * lifted lighter ([WASH_LIFT]: that much less pigment there), as watercolour dries.
 */
internal val WASH_INSET = 5.dp
internal val WASH_RADIUS = 12.dp
internal val WASH_WOBBLE = 1.4.dp
internal val WASH_EDGE = 2.5.dp
internal const val WASH_EDGE_DARKEN = 0.16f
internal const val WASH_LIFT = 0.35f
internal const val WASH_RIM_ALPHA = 0.45f

/**
 * How much of a wash is pigment: the paper's grain and ruled lines show through the rest. The
 * pigment is deepened to match (see [washPigment]), so on white paper the wash is still its tint —
 * a glaze over the lines, not a coat on top of them. Lower lets more of the lines through.
 */
internal const val WASH_ALPHA = 0.45f

/**
 * A day looked at on the Month or Week page is outlined in ink this heavy (see [inkHoverGroup]),
 * fading in over this long.
 */
internal val HOVER_INK_LINE = 3.5.dp
internal const val HOVER_INK_MILLIS = 150

/** Days after today, printed but not yet lived: their number is faded to this. */
internal const val CALENDAR_LATER_ALPHA = 0.4f

/** How many column widths a page is: the left page holds four, the right three. */
internal const val CALENDAR_COLUMNS = 4

/**
 * How many column widths in from the spine the right page's three columns start: 0.5 would centre
 * them; a little more sets them out towards the page's edge.
 */
internal const val CALENDAR_RIGHT_PAGE_LEAD = 0.8f

/** The weekday names are written on this ruled line; the grid fills the page below them. */
internal const val CALENDAR_WEEKDAY_LINE = 2f
internal const val CALENDAR_GRID_TOP = 0.235f
internal const val CALENDAR_GRID_BOTTOM = 0.86f

/** One day on the calendar. [tint] is null for a day with nothing on it; [sticker] is its art. */
internal class CalendarDay(
    val date: LocalDate,
    /** The day, as it is read aloud — in the language picked. */
    val label: String,
    val tint: Color?,
    @DrawableRes val sticker: Int?,
    val today: Boolean,
    val later: Boolean,
)

/**
 * The weekday names over this page's columns, [lead] column widths in from the left (see
 * [CalendarGrid]).
 */
@Composable
internal fun CalendarWeekdays(names: List<String>, lead: Float) {
    val ink = LocalPageInk.current
    Row(modifier = Modifier.onRule(CALENDAR_WEEKDAY_LINE).fillMaxWidth()) {
        CalendarSpacer(lead)
        names.forEach { name ->
            Text(
                text = name,
                style =
                    TextStyle(fontFamily = PageFontFamily, fontSize = CALENDAR_WEEKDAY_SIZE),
                color = ink,
                modifier = Modifier.weight(1f).padding(start = CALENDAR_CELL_PADDING),
            )
        }
        CalendarSpacer(CALENDAR_COLUMNS - lead - names.size)
    }
}

/** Room for [columns] calendar columns — a fraction of one, too — or nothing. */
@Composable
private fun RowScope.CalendarSpacer(columns: Float) {
    if (columns > 0f) Spacer(modifier = Modifier.weight(columns))
}

/**
 * This page's part of the month: one row per week, a slot per weekday this page holds, ruled into a
 * hand-drawn grid. Every column is a [CALENDAR_COLUMNS]th of the page wide, on both pages alike, so
 * a page with fewer days starts [lead] column widths in — half a column centres three. Null slots
 * are days of another month. A day fires [onDay] on press.
 */
@Composable
internal fun CalendarGrid(
    weeks: List<List<CalendarDay?>>,
    lead: Float,
    onDay: (LocalDate) -> Unit,
) {
    val ink = LocalPageInk.current
    val columns = weeks.firstOrNull()?.size ?: 0
    Column(
        modifier =
            Modifier.pageBand(CALENDAR_GRID_TOP, CALENDAR_GRID_BOTTOM).drawBehind {
                drawCalendarGrid(rows = weeks.size, lead = lead, columns = columns, ink = ink)
            }
    ) {
        weeks.forEach { week ->
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                CalendarSpacer(lead)
                week.forEach { day ->
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (day != null) CalendarCell(day, onDay)
                    }
                }
                CalendarSpacer(CALENDAR_COLUMNS - lead - week.size)
            }
        }
    }
}

/** The grid's lines, each one drawn by hand: a little uneven, the same every time it is drawn. */
private fun DrawScope.drawCalendarGrid(rows: Int, lead: Float, columns: Int, ink: Color) {
    if (columns == 0 || rows == 0) return
    val cellW = size.width / CALENDAR_COLUMNS
    val cellH = size.height / rows
    val left = lead * cellW
    val width = CALENDAR_GRID_LINE.toPx()
    for (r in 0..rows) {
        inkLine(Offset(left, r * cellH), Offset(left + columns * cellW, r * cellH), 100 + r, width, ink)
    }
    for (c in 0..columns) {
        inkLine(Offset(left + c * cellW, 0f), Offset(left + c * cellW, size.height), 200 + c, width, ink)
    }
}

/** A pen line from [from] to [to], wavering gently off true; [seed] keeps its waver from frame to frame. */
private fun DrawScope.inkLine(from: Offset, to: Offset, seed: Int, width: Float, ink: Color) {
    val random = kotlin.random.Random(seed)
    val phaseA = random.nextFloat() * 6.283f
    val phaseB = random.nextFloat() * 6.283f
    val along = to - from
    val length = along.getDistance()
    if (length == 0f) return
    val across = Offset(-along.y / length, along.x / length)
    val waver = width * 0.7f
    val path = Path().apply {
        moveTo(from.x, from.y)
        val steps = 24
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            val off = waver * (0.7f * sin(t * 8.2f + phaseA) + 0.3f * sin(t * 19.5f + phaseB))
            val p = from + along * t + across * off
            lineTo(p.x, p.y)
        }
    }
    drawPath(
        path,
        ink.copy(alpha = CALENDAR_GRID_ALPHA),
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

@Composable
private fun CalendarCell(day: CalendarDay, onDay: (LocalDate) -> Unit) {
    val ink = LocalPageInk.current
    val fill = if (day.today) CALENDAR_TODAY_FILL else day.tint
    val seed = day.date.toEpochDay().toInt()
    Box(
        modifier =
            Modifier.fillMaxSize()
                .drawBehind {
                    if (fill != null) {
                        drawWash(fill, seed, edge = if (day.today) ink else null, ink = ink)
                    }
                }
                .inkHoverGroup()
                .tappableOnPress(
                    { onDay(day.date) },
                    role = Role.Button,
                    sound = Sfx.PageTurn,
                    systemHover = false,
                )
                .semantics { contentDescription = day.label }
    ) {
        // The wash's own outline, gone over in a heavier line — whether the day is washed or not.
        InkHover { drawPath(washShape(seed), ink, style = inkHoverStroke()) }
        Box(modifier = Modifier.fillMaxSize().padding(CALENDAR_CELL_PADDING)) {
            Text(
                text = day.date.dayOfMonth.toString(),
                style = TextStyle(fontFamily = PageFontFamily, fontSize = CALENDAR_DAY_SIZE),
                color = if (day.later) ink.copy(alpha = CALENDAR_LATER_ALPHA) else ink,
                modifier = Modifier.align(Alignment.TopStart),
            )
            if (day.sticker != null) {
                // Full colour: a tint would flatten the art to a silhouette.
                Image(
                    painter = uiImage(day.sticker, STICKER_THUMBNAIL_SAMPLE),
                    contentDescription = null,
                    modifier =
                        Modifier.align(Alignment.BottomEnd)
                            .size(CALENDAR_STICKER_SIZE)
                            .graphicsLayer { rotationZ = stickerTilt(seed) },
                )
            }
        }
    }
}

/**
 * Looked at, a day on the Month or Week page is gone over in ink — its outline drawn heavier — not
 * lit up by the system's highlight. The app never learns where the eyes are, so it cannot draw this
 * itself: [InkHover] draws the heavy line once, and the system shows it ([HOVER_INK_MILLIS] to fade
 * in) only while the cell is looked at or pointed at. The cell and its [InkHover] share a hover
 * group, so looking at any part of the cell brings it up; the cell's own effect changes nothing.
 */
@Composable
private fun Modifier.inkHoverGroup(): Modifier =
    this.spatialHoverEffectGroup().spatialHoverEffect { alpha(1f) }

/**
 * The heavier line [inkHoverGroup] shows, drawn by [line] over the whole cell — into a node of its
 * own, so a picture of the page can leave it out ([withoutInkHover]).
 */
@Composable
private fun BoxScope.InkHover(line: DrawScope.() -> Unit) {
    val node = remember { RenderNode("InkHover") }
    DisposableEffect(node) {
        inkHoverNodes += node
        onDispose {
            inkHoverNodes -= node
            node.discardDisplayList()
        }
    }
    Box(
        modifier =
            Modifier.matchParentSize()
                .spatialHoverEffect {
                    animation(hoverTween(durationMillis = HOVER_INK_MILLIS)) {
                        alpha(if (it.isActive) 1f else 0f)
                    }
                }
                .drawBehind {
                    val width = size.width.toInt()
                    val height = size.height.toInt()
                    if (width <= 0 || height <= 0) return@drawBehind
                    node.setPosition(0, 0, width, height)
                    val canvas = node.beginRecording(width, height)
                    try {
                        // A scope of its own, with the density as a value: this one's, swapped into
                        // its own drawing, would read its density from itself, round and round.
                        CanvasDrawScope().draw(Density(density, fontScale), layoutDirection, DrawCanvas(canvas), size) {
                            line()
                        }
                    } finally {
                        node.endRecording()
                    }
                    drawIntoCanvas { it.nativeCanvas.drawRenderNode(node) }
                }
    )
}

/** Every [InkHover] line composed, on any page. Main thread only. */
private val inkHoverNodes = mutableSetOf<RenderNode>()

/**
 * Runs [block] — taking a picture of a page — with every [InkHover] line left out. On screen the
 * system shows each line only while its day is looked at, but it does not do so in a picture, where
 * every line would show at once: the page going (PageTransition) would come up with all its days outlined.
 * Each line is hidden as a property of its node, read when the picture is drawn, and shown again
 * before the next frame, so the screen never sees it change. Main thread only.
 */
internal fun <T> withoutInkHover(block: () -> T): T {
    inkHoverNodes.forEach { it.setAlpha(0f) }
    try {
        return block()
    } finally {
        inkHoverNodes.forEach { it.setAlpha(1f) }
    }
}

private fun DrawScope.inkHoverStroke() =
    Stroke(width = HOVER_INK_LINE.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

/**
 * A watercolour wash of [color] filling the cell, inset from its lines: a rounded square whose edge
 * wavers, pigment pooled darker along that edge and lifted in the middle. [edge], if given, rims it
 * in ink instead — today's square. [seed] keeps its shape from frame to frame. It comes and goes
 * with the page, written in and soaked away like everything else printed on it.
 */
private fun DrawScope.drawWash(color: Color, seed: Int, edge: Color?, ink: Color) {
    val shape = washShape(seed)
    // Lifted in the middle by thinning the pigment, never by painting white over it: the ruled
    // lines under the page stay visible through the whole wash.
    val pigment = washPigment(color)
    drawPath(
        shape,
        Brush.radialGradient(
            listOf(
                pigment.copy(alpha = WASH_ALPHA * (1f - WASH_LIFT)),
                pigment.copy(alpha = WASH_ALPHA),
            ),
            center = center,
            // As wide as the wash is long, so a long one lifts along its length, not in a spot.
            radius = maxOf(size.width, size.height) * 0.5f,
        ),
    )
    val rim = edge ?: lerp(pigment, ink, WASH_EDGE_DARKEN).copy(alpha = WASH_RIM_ALPHA)
    drawPath(
        shape,
        rim,
        style =
            Stroke(
                width = if (edge != null) CALENDAR_TODAY_RING.toPx() else WASH_EDGE.toPx(),
                join = StrokeJoin.Round,
            ),
    )
}

/** A day's wash's outline in this cell, the same for the same [seed]. */
private fun DrawScope.washShape(seed: Int): Path {
    val inset = WASH_INSET.toPx()
    return wobblyRoundRect(
        left = inset,
        top = inset,
        right = size.width - inset,
        bottom = size.height - inset,
        radius = WASH_RADIUS.toPx(),
        wobble = WASH_WOBBLE.toPx(),
        seed = seed,
    )
}

/**
 * The pigment that, laid at [WASH_ALPHA] over white paper, shows as [tint]: each channel deepened
 * by as much as the paper showing through lightens it. Over a ruled line it darkens the line only
 * as much as watercolour would, so the line reads through.
 */
private fun washPigment(tint: Color): Color {
    val paper = 1f - WASH_ALPHA
    fun deepen(c: Float) = ((c - paper) / WASH_ALPHA).coerceIn(0f, 1f)
    return Color(deepen(tint.red), deepen(tint.green), deepen(tint.blue))
}

/**
 * A rounded rectangle across [left]..[right] × [top]..[bottom], its corners [radius] round whatever
 * its proportions, its outline pushed in and out by up to [wobble] along its length — the way a
 * brush or a pen never quite keeps to a line. [seed] keeps the waver the same from frame to frame.
 */
private fun wobblyRoundRect(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    radius: Float,
    wobble: Float,
    seed: Int,
): Path {
    val r = radius.coerceAtMost(minOf(right - left, bottom - top) / 2)
    val random = kotlin.random.Random(seed)
    val phaseA = random.nextFloat() * 6.283f
    val phaseB = random.nextFloat() * 6.283f
    // The outline as it runs clockwise from the top-left corner's end: each piece is a straight
    // side or a quarter turn, sampled every [step] along its length; a point is pushed out along
    // the outline's normal there.
    val straightW = right - left - 2 * r
    val straightH = bottom - top - 2 * r
    val arc = (Math.PI / 2 * r).toFloat()
    val perimeter = 2 * straightW + 2 * straightH + 4 * arc
    val step = 3f
    val samples = maxOf(24, (perimeter / step).toInt())
    // A point on the true outline [d] along it, with the outward normal there.
    fun at(d: Float): FloatArray {
        var rest = d
        fun side(len: Float) = (rest < len).also { if (!it) rest -= len }
        fun turn(cx: Float, cy: Float, from: Float): FloatArray {
            val a = from + rest / r
            return floatArrayOf(cx + cos(a) * r, cy + sin(a) * r, cos(a), sin(a))
        }
        return when {
            side(straightW) -> floatArrayOf(left + r + rest, top, 0f, -1f)
            side(arc) -> turn(right - r, top + r, -HALF_PI)
            side(straightH) -> floatArrayOf(right, top + r + rest, 1f, 0f)
            side(arc) -> turn(right - r, bottom - r, 0f)
            side(straightW) -> floatArrayOf(right - r - rest, bottom, 0f, 1f)
            side(arc) -> turn(left + r, bottom - r, HALF_PI)
            side(straightH) -> floatArrayOf(left, bottom - r - rest, -1f, 0f)
            else -> turn(left + r, top + r, 2 * HALF_PI)
        }
    }
    return Path().apply {
        for (i in 0 until samples) {
            val d = i * perimeter / samples
            val u = d / perimeter
            val push = wobble * (0.6f * sin(u * 6.283f * 3f + phaseA) + 0.4f * sin(u * 6.283f * 7f + phaseB))
            val (x, y, nx, ny) = at(d)
            if (i == 0) moveTo(x + nx * push, y + ny * push) else lineTo(x + nx * push, y + ny * push)
        }
        close()
    }
}

private const val HALF_PI = (Math.PI / 2).toFloat()

/** Gives a child of a [SettingsPage] the page's height between fractions [top] and [bottom]. */
private fun Modifier.pageBand(top: Float, bottom: Float): Modifier = layout { measurable, constraints ->
    val y0 = (constraints.maxHeight * top).roundToInt()
    val y1 = (constraints.maxHeight * bottom).roundToInt()
    val placeable =
        measurable.measure(constraints.copy(minHeight = y1 - y0, maxHeight = y1 - y0))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, y0) }
}

/**
 * The wash a day with something on it gets, from its [DayMark.seed]: random, but the same day always
 * gets the same one — on the Month page and the Week page alike.
 */
internal fun dayTint(seed: Int): Color =
    CALENDAR_DAY_TINTS[kotlin.random.Random(seed * 31 + 7).nextInt(CALENDAR_DAY_TINTS.size)]

// ---------------------------------------------------------------------------------------------
// The Week page — a card per day across the spread
// ---------------------------------------------------------------------------------------------

/*
 * The Week tab, drawn like the Month page: the week's dates as the left page's
 * title, Monday to Wednesday under it and Thursday to Sunday on the right page, each day a box ruled
 * by hand in ink. A day with something on its pages is washed in its watercolour (see [dayTint],
 * [drawWash]), with one of its stickers in the corner and the start of its writing under its name,
 * in the hand and ink it was written in. Today's box is washed light and rimmed in ink.
 */

internal val WEEK_CARD_GAP = 12.dp
internal val WEEK_CARD_RADIUS = 16.dp
internal val WEEK_CARD_PADDING = 12.dp
internal val WEEK_DAY_SIZE = 29.sp
internal val WEEK_EXCERPT_SIZE = 22.sp
internal val WEEK_EXCERPT_LINE_HEIGHT = 26.sp
internal const val WEEK_EXCERPT_LINES = 2

/** The space between a day's name and the start of its writing. */
internal val WEEK_EXCERPT_GAP = 10.dp

/** How much of the right page's width its cards take. */
internal const val WEEK_OUTER_CARD_WIDTH = 0.95f
internal val WEEK_STICKER_SIZE = 64.dp

/**
 * The cards fill the page between these fractions of its height, under the title on the left. The
 * right page has no title: its cards start higher, at [WEEK_OUTER_CARDS_TOP], and sit centred.
 */
internal const val WEEK_OUTER_CARDS_TOP = 0.1f
internal const val WEEK_CARDS_TOP = 0.215f
internal const val WEEK_CARDS_BOTTOM = 0.93f

/** One day's card on the Week page. [tint] is null for a day with nothing on it. */
internal class WeekDay(
    val date: LocalDate,
    val label: String,
    val tint: Color?,
    @DrawableRes val sticker: Int?,
    val excerpt: String?,
    val excerptFont: FontFamily?,
    val excerptWeight: FontWeight?,
    val excerptInk: Color?,
    val today: Boolean,
)

/**
 * This page's days, one card each, sharing the page's height. [outer] = true is the right page: its
 * cards are a little shorter, [WEEK_OUTER_CARD_WIDTH] of the page, and sit out against its edge,
 * away from the spine. A card fires [onDay] on press.
 */
@Composable
internal fun WeekCards(days: List<WeekDay>, outer: Boolean, onDay: (LocalDate) -> Unit) {
    Column(
        modifier =
            Modifier.pageBand(
                    if (outer) WEEK_OUTER_CARDS_TOP else WEEK_CARDS_TOP,
                    if (outer) 1f - WEEK_OUTER_CARDS_TOP else WEEK_CARDS_BOTTOM,
                )
                // The whole page wide, so the shorter cards can sit against its outer edge.
                .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(WEEK_CARD_GAP),
        horizontalAlignment = Alignment.End,
    ) {
        days.forEach { day ->
            Box(
                modifier =
                    Modifier.weight(1f).fillMaxWidth(if (outer) WEEK_OUTER_CARD_WIDTH else 1f)
            ) {
                WeekCard(day, onDay)
            }
        }
    }
}

@Composable
private fun WeekCard(day: WeekDay, onDay: (LocalDate) -> Unit) {
    val ink = LocalPageInk.current
    val seed = day.date.toEpochDay().toInt()
    val wash = if (day.today) CALENDAR_TODAY_FILL else day.tint
    Box(
        modifier =
            Modifier.fillMaxSize()
                .drawBehind {
                    if (wash != null) drawWash(wash, seed, edge = null, ink = ink)
                    drawInkBox(
                        seed,
                        if (day.today) CALENDAR_TODAY_RING.toPx() else CALENDAR_GRID_LINE.toPx(),
                        if (day.today) ink else ink.copy(alpha = CALENDAR_GRID_ALPHA),
                    )
                }
                .inkHoverGroup()
                .tappableOnPress(
                    { onDay(day.date) },
                    role = Role.Button,
                    sound = Sfx.PageTurn,
                    systemHover = false,
                )
                .semantics { contentDescription = day.label }
    ) {
        // The card's box, gone over in a heavier line.
        InkHover { drawInkBox(seed, HOVER_INK_LINE.toPx(), ink) }
        Box(
            modifier =
                Modifier.fillMaxSize().padding(horizontal = WEEK_CARD_PADDING, vertical = 6.dp)
        ) {
            Column {
                Text(
                    text = day.label,
                    style = TextStyle(fontFamily = PageFontFamily, fontSize = WEEK_DAY_SIZE),
                    color = ink,
                )
                if (day.excerpt != null) {
                    Text(
                        text = day.excerpt,
                        style =
                            TextStyle(
                                fontFamily = day.excerptFont,
                                fontWeight = day.excerptWeight,
                                fontSize = WEEK_EXCERPT_SIZE,
                                lineHeight = WEEK_EXCERPT_LINE_HEIGHT,
                            ),
                        color = day.excerptInk ?: ink,
                        maxLines = WEEK_EXCERPT_LINES,
                        overflow = TextOverflow.Ellipsis,
                        // A little below the day's name, and clear of the sticker in the corner.
                        modifier =
                            Modifier.padding(
                                top = WEEK_EXCERPT_GAP,
                                end = if (day.sticker != null) WEEK_STICKER_SIZE else 0.dp,
                            ),
                    )
                }
            }
            if (day.sticker != null) {
                // Full colour: a tint would flatten the art to a silhouette.
                Image(
                    painter = uiImage(day.sticker, STICKER_THUMBNAIL_SAMPLE),
                    contentDescription = null,
                    modifier =
                        Modifier.align(Alignment.TopEnd)
                            .size(WEEK_STICKER_SIZE)
                            .graphicsLayer { rotationZ = stickerTilt(seed) },
                )
            }
        }
    }
}

/** A box ruled by hand around the whole cell, in [color]; [seed] keeps its waver from frame to frame. */
private fun DrawScope.drawInkBox(seed: Int, width: Float, color: Color) {
    val inset = width / 2
    drawPath(
        wobblyRoundRect(
            left = inset,
            top = inset,
            right = size.width - inset,
            bottom = size.height - inset,
            radius = WEEK_CARD_RADIUS.toPx(),
            wobble = WASH_WOBBLE.toPx() * 0.6f,
            seed = seed + 1,
        ),
        color,
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

/** A sticker's slant on the Month and Week pages: random, within ±[STICKER_TILT_DEGREES], kept per day. */
private fun stickerTilt(seed: Int): Float =
    (kotlin.random.Random(seed * 17 + 3).nextFloat() * 2f - 1f) * STICKER_TILT_DEGREES

// ---------------------------------------------------------------------------------------------
// The diary saved as a PDF — Settings' "Save as PDF" (DiaryExport.kt)
// ---------------------------------------------------------------------------------------------

/**
 * How wide one page of the PDF is, in points: a spread is two of them, as tall as the paper is for
 * its width — half an A3 sheet across.
 */
internal const val PDF_PAGE_WIDTH_PT = 595

/**
 * The paper and its ruled lines as `JR_LinedPaper.png` prints them — white, and grey; each paper
 * colour tints both, as it tints the texture on the book
 * (see [PaperColour.over]).
 */
internal val PRINTED_PAPER = Color.White
internal val PRINTED_RULE = Color(0xFFB4B4B4)

/** How far the PDF's paper and rules are taken towards white, past the colour the book shows. */
internal const val PDF_PAPER_LIGHTEN = 0.5f

/** How many lines the paper is ruled with, as [RULE_FIRST] and [RULE_STEP] place them. */
internal const val RULE_COUNT = 18

/** Where the ruled lines start and end across a page, and how thick they are, all as fractions. */
internal const val PDF_RULE_START = 0.05f
internal const val PDF_RULE_END = 0.95f
internal const val PDF_RULE_WEIGHT = 0.0021f

/** The fold down the middle of a spread: a faint line in the rules' colour. */
internal val PDF_SPINE_WIDTH = 1.5.dp
internal const val PDF_SPINE_ALPHA = 0.5f

/** The title page: "Dear Today" on [PDF_TITLE_LINE], the days it holds on [PDF_DATES_LINE]. */
internal val PDF_TITLE_SIZE = 96.sp
internal const val PDF_TITLE_LINE = 6f
internal const val PDF_DATES_LINE = 8f
