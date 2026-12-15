package com.pico.theelectricfactory.vibelab.content

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import android.net.Uri
import com.pico.spatial.ui.geometry.Offset3D
import com.pico.theelectricfactory.vibelab.R

/**
 * The panel right of the book. Its content follows the tool picked in the dock: handwriting, text
 * size and ink for Write; medium, nib, ink and eraser for Draw; the sticker sheets and the size a
 * sticker is stuck at for Stickers; for Photos, the headset's photos to pick one from
 * (PhotoGallery.kt) and the frame and size it is mounted in. It is always as tall as the tallest of
 * them — every tool — so its top edge stays where it is whichever is showing (see [TallestOf]).
 * Every sticker sheet holds as many stickers, so one of them stands for all.
 *
 * Content only — the look comes from `PanelStyle.kt`. State lives in [HomeVolume].
 */
@Composable
internal fun ToolPanel(
    tool: JournalTool,
    handwriting: Handwriting,
    onHandwriting: (Handwriting) -> Unit,
    textSize: TextSize,
    onTextSize: (TextSize) -> Unit,
    tooBigTextSizes: Set<TextSize>,
    textAlignment: TextAlignment,
    onTextAlignment: (TextAlignment) -> Unit,
    ink: Ink,
    onInk: (Ink) -> Unit,
    medium: Medium,
    onMedium: (Medium) -> Unit,
    nib: Nib,
    onNib: (Nib) -> Unit,
    erasing: Boolean,
    onToggleEraser: () -> Unit,
    stickerTheme: StickerTheme,
    onStickerTheme: (StickerTheme) -> Unit,
    grabbedSticker: Sticker?,
    stickerSize: StickerSize,
    onStickerSize: (StickerSize) -> Unit,
    onStickerDragStart: (Sticker, fromPanelCenter: Offset) -> Unit,
    onStickerDrag: (Offset3D) -> Unit,
    onStickerDragEnd: (cancelled: Boolean) -> Unit,
    photoFrame: PhotoFrame,
    onPhotoFrame: (PhotoFrame) -> Unit,
    photoSize: PhotoSize,
    onPhotoSize: (PhotoSize) -> Unit,
    gallery: Gallery,
    photoAccess: PhotoAccess,
    album: Long?,
    onAlbum: (Long?) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onAllowPhotos: () -> Unit,
    photosBlocked: Boolean,
    modifier: Modifier = Modifier,
) {
    TallestOf(variants = TOOL_VIEWS, shown = ToolView(tool, stickerTheme)) { view ->
        GlassPanel(modifier = modifier, width = TOOL_PANEL_WIDTH) {
            ToolContent(
                tool = view.tool,
                handwriting = handwriting,
                onHandwriting = onHandwriting,
                textSize = textSize,
                onTextSize = onTextSize,
                tooBigTextSizes = tooBigTextSizes,
                textAlignment = textAlignment,
                onTextAlignment = onTextAlignment,
                ink = ink,
                onInk = onInk,
                medium = medium,
                onMedium = onMedium,
                nib = nib,
                onNib = onNib,
                erasing = erasing,
                onToggleEraser = onToggleEraser,
                stickerTheme = view.stickerTheme,
                onStickerTheme = onStickerTheme,
                grabbedSticker = grabbedSticker,
                stickerSize = stickerSize,
                onStickerSize = onStickerSize,
                onStickerDragStart = onStickerDragStart,
                onStickerDrag = onStickerDrag,
                onStickerDragEnd = onStickerDragEnd,
                photoFrame = photoFrame,
                onPhotoFrame = onPhotoFrame,
                photoSize = photoSize,
                onPhotoSize = onPhotoSize,
                gallery = gallery,
                photoAccess = photoAccess,
                album = album,
                onAlbum = onAlbum,
                onPickPhoto = onPickPhoto,
                onAllowPhotos = onAllowPhotos,
                photosBlocked = photosBlocked,
            )
        }
    }
}

/** One look the panel can have: a tool, and for Stickers, which sheet. */
private data class ToolView(val tool: JournalTool, val stickerTheme: StickerTheme)

/**
 * The looks the panel is sized by: each tool. The sticker sheets all hold as many stickers, so the
 * first stands for every one — measuring all of them would decode every sheet's art.
 */
private val TOOL_VIEWS = JournalTool.entries.map { ToolView(it, StickerTheme.entries.first()) }

@Composable
private fun ColumnScope.ToolContent(
    tool: JournalTool,
    handwriting: Handwriting,
    onHandwriting: (Handwriting) -> Unit,
    textSize: TextSize,
    onTextSize: (TextSize) -> Unit,
    tooBigTextSizes: Set<TextSize>,
    textAlignment: TextAlignment,
    onTextAlignment: (TextAlignment) -> Unit,
    ink: Ink,
    onInk: (Ink) -> Unit,
    medium: Medium,
    onMedium: (Medium) -> Unit,
    nib: Nib,
    onNib: (Nib) -> Unit,
    erasing: Boolean,
    onToggleEraser: () -> Unit,
    stickerTheme: StickerTheme,
    onStickerTheme: (StickerTheme) -> Unit,
    grabbedSticker: Sticker?,
    stickerSize: StickerSize,
    onStickerSize: (StickerSize) -> Unit,
    onStickerDragStart: (Sticker, fromPanelCenter: Offset) -> Unit,
    onStickerDrag: (Offset3D) -> Unit,
    onStickerDragEnd: (cancelled: Boolean) -> Unit,
    photoFrame: PhotoFrame,
    onPhotoFrame: (PhotoFrame) -> Unit,
    photoSize: PhotoSize,
    onPhotoSize: (PhotoSize) -> Unit,
    gallery: Gallery,
    photoAccess: PhotoAccess,
    album: Long?,
    onAlbum: (Long?) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onAllowPhotos: () -> Unit,
    photosBlocked: Boolean,
) {
    PanelTitle(uiString(tool.label))
    when (tool) {
        JournalTool.Write -> {
            val sample = uiString(R.string.handwriting_sample)
            Handwriting.offeredIn(LocalAppStrings.current.language).chunked(2).forEach { pair ->
                PanelRow {
                    pair.forEach { face ->
                        PanelTile(
                            onClick = { onHandwriting(face) },
                            selected = face == handwriting,
                            modifier = Modifier.weight(1f),
                        ) {
                            HandwritingSample(sample, face.fontFamily, face.fontWeight)
                        }
                    }
                }
            }
            PanelSpreadRow {
                TextSize.entries.forEach { size ->
                    TextSizeChoice(
                        sampleSize = size.sampleSize,
                        selected = size == textSize,
                        onClick = { onTextSize(size) },
                        enabled = size !in tooBigTextSizes,
                    )
                }
            }
            PanelSpreadRow {
                TextAlignment.entries.forEach { choice ->
                    MediumChoice(
                        glyph = painterResource(choice.glyph),
                        label = uiString(choice.label),
                        selected = choice == textAlignment,
                        onClick = { onTextAlignment(choice) },
                    )
                }
            }
            PanelDivider()
            InkDots(ink, onInk)
        }
        // What to draw with, how thick, then in what ink.
        JournalTool.Draw -> {
            PanelEyebrow(uiString(R.string.tool_medium))
            PanelSpreadRow {
                Medium.entries.forEach { choice ->
                    MediumChoice(
                        glyph = painterResource(choice.glyph),
                        label = uiString(choice.label),
                        selected = !erasing && choice == medium,
                        onClick = { onMedium(choice) },
                    )
                }
            }
            PanelEyebrow(uiString(R.string.tool_nib))
            PanelSpreadRow {
                Nib.entries.forEach { size ->
                    NibDot(
                        dotSize = size.dotSize,
                        selected = !erasing && size == nib,
                        onClick = { onNib(size) },
                    )
                }
            }
            InkRow(ink, onInk)
            PanelCard(
                onClick = onToggleEraser,
                selected = erasing,
                centered = true,
                sound = if (erasing) Sfx.ToggleOff else Sfx.ToggleOn,
            ) {
                GlyphLabel(
                    painterResource(R.drawable.ic_dt_eraser),
                    uiString(R.string.tool_eraser),
                    emphasized = erasing,
                )
            }
        }
        JournalTool.Stickers -> {
            // The sheets, each shown by its icon; the one picked is named over its stickers.
            StickerTheme.entries.chunked(STICKER_THEME_COLUMNS).forEach { row ->
                PanelTabTrack(scroll = false) {
                    row.forEach { theme ->
                        StickerThemeChip(
                            art = uiImage(theme.icon.art, STICKER_THEME_SAMPLE),
                            name = uiString(theme.label),
                            selected = theme == stickerTheme,
                            modifier = Modifier.weight(1f),
                        ) {
                            onStickerTheme(theme)
                        }
                    }
                    repeat(STICKER_THEME_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            PanelEyebrow(uiString(stickerTheme.label))
            stickerTheme.stickers.chunked(STICKER_COLUMNS).forEach { row ->
                PanelRow {
                    row.forEach { sticker ->
                        StickerTile(
                            art = uiImage(sticker.art, STICKER_THUMBNAIL_SAMPLE),
                            name = uiString(sticker.label),
                            grabbed = sticker == grabbedSticker,
                            onDragStart = { from -> onStickerDragStart(sticker, from) },
                            onDrag = onStickerDrag,
                            onDragEnd = onStickerDragEnd,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    // Keep a short last row on the same grid as the full ones.
                    repeat(STICKER_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            PanelEyebrow(uiString(R.string.photo_size))
            PanelTabTrack(scroll = false) {
                StickerSize.entries.forEach { size ->
                    PanelChip(uiString(size.label), size == stickerSize, Modifier.weight(1f)) { onStickerSize(size) }
                }
            }
        }
        JournalTool.Photos -> {
            PhotoGallery(gallery, photoAccess, album, onAlbum, onPickPhoto, onAllowPhotos, photosBlocked)
            PanelEyebrow(uiString(R.string.photo_frame))
            PanelRow {
                PhotoFrame.entries.forEach { frame ->
                    PanelCard(
                        onClick = { onPhotoFrame(frame) },
                        selected = frame == photoFrame,
                        centered = true,
                        sound = Sfx.Select,
                        modifier = Modifier.weight(1f),
                    ) {
                        PhotoFrameSample(frame, uiString(frame.label))
                    }
                }
            }
            PanelEyebrow(uiString(R.string.photo_size))
            PanelTabTrack(scroll = false) {
                PhotoSize.entries.forEach { size ->
                    PanelChip(uiString(size.label), size == photoSize, Modifier.weight(1f)) { onPhotoSize(size) }
                }
            }
        }
    }
}

/**
 * The headset's photos, to tap one onto the page: tabs for their folders ("All" first, always
 * there, so the panel keeps its height), and a grid of them. Without leave to see them it asks for
 * it — or, once the system will not ask again ([blocked]), sends the user to its settings; with
 * leave for only some, it offers to choose more under the last row.
 */
@Composable
private fun PhotoGallery(
    gallery: Gallery,
    access: PhotoAccess,
    album: Long?,
    onAlbum: (Long?) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onAllowPhotos: () -> Unit,
    blocked: Boolean,
) {
    PanelEyebrow(uiString(R.string.photo_yours))
    PanelTabTrack {
        PanelChip(uiString(R.string.photo_all), album == null) { onAlbum(null) }
        gallery.albums.forEach { folder -> PanelChip(folder.name, album == folder.id) { onAlbum(folder.id) } }
    }
    if (access == PhotoAccess.None) {
        PhotoGridPlaceholder {
            PanelBody(uiString(R.string.photo_allow_text), centered = true)
            PanelCard(onClick = onAllowPhotos, centered = true) {
                GlyphLabel(painterResource(R.drawable.ic_dt_photo), uiString(if (blocked) R.string.photo_allow_settings else R.string.photo_allow), emphasized = true)
            }
        }
        return
    }
    val shown = gallery.inAlbum(album)
    if (shown.isEmpty() && access == PhotoAccess.All) {
        PhotoGridPlaceholder { PanelBody(uiString(R.string.photo_none), centered = true) }
        return
    }
    val name = uiString(R.string.page_photo)
    PhotoGrid(
        count = shown.size,
        photo = { index ->
            val photo = shown[index]
            PhotoThumb(rememberThumbnail(photo.uri), name) { onPickPhoto(photo.uri) }
        },
        footer =
            if (access == PhotoAccess.Chosen) {
                { PanelQuietAction(uiString(R.string.photo_more), onAllowPhotos, fillWidth = true) }
            } else null,
    )
}

@Composable
private fun InkRow(ink: Ink, onInk: (Ink) -> Unit) {
    PanelEyebrow(uiString(R.string.tool_ink))
    InkDots(ink, onInk)
}

@Composable
private fun InkDots(ink: Ink, onInk: (Ink) -> Unit) {
    Ink.entries.chunked(INK_COLUMNS).forEach { row ->
        PanelSpreadRow {
            row.forEach { choice ->
                InkDot(
                    color = choice.color,
                    selected = choice == ink,
                    onClick = { onInk(choice) },
                    label = uiString(choice.label),
                )
            }
        }
    }
}

/** The sticker sheet's grid: four across, so a sheet of twelve takes three rows. */
private const val STICKER_COLUMNS = 4

/** The sheets' chips: seven to a row, so fourteen sheets take two. */
private const val STICKER_THEME_COLUMNS = 7

/** A sheet's chip shows its icon small, so it is decoded at 1/this of its size. */
private const val STICKER_THEME_SAMPLE = 4
