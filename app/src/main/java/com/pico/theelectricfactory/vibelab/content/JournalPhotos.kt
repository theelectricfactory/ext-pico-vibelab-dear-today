package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/*
 * The user's own photos, as the diary keeps them.
 *
 * A photo picked from the gallery is copied into the app's private files the moment it is picked —
 * `photos/<uuid>.jpg`, its long side at most [PHOTO_KEEP_PX] — and a placed photo names that copy
 * (see [PlacedPhoto]). The diary then never depends on the gallery: a photo deleted or moved there
 * stays on its page, and the picker's permission to read it, which only lasts a while, is not needed
 * again. "Erase all" takes the copies with the days (see JournalStore.kt), and a copy no day names
 * any more is swept away at the next launch ([JournalStore.sweepPhotos]) — not as soon as it leaves
 * the page, so Undo can still bring it back.
 */

private const val TAG = "JournalPhotos"

/** Where the copies are kept, under the app's private files, beside `journal/`. */
private const val PHOTO_DIR = "photos"

/** How big a photo's copy is kept, on its long side, in pixels: room to spare for the largest frame. */
private const val PHOTO_KEEP_PX = 1600

/** JPEG quality of a kept copy. */
private const val PHOTO_KEEP_QUALITY = 88

/** How big a photo is decoded to show on the pages, on its long side, in pixels. */
private const val PHOTO_SHOW_PX = 1024

/** How big a photo is decoded to print in the PDF, on its long side, in pixels. */
internal const val PHOTO_PRINT_PX = 800

/** How much decoded photo the pages keep in memory, in bytes. */
private const val PHOTO_CACHE_BYTES = 48 * 1024 * 1024

/** The folder the diary's photos are kept in. */
internal fun photoDir(context: Context): File = File(context.applicationContext.filesDir, PHOTO_DIR)

/** A photo just copied into the diary: the name of its copy, and its height over its width. */
internal class ImportedPhoto(val file: String, val aspect: Float)

/**
 * Copies the photo at [uri] — as the system photo picker hands it — into the diary, turned upright
 * and no bigger than [PHOTO_KEEP_PX]; null if it cannot be read. Off the main thread.
 */
internal suspend fun importPhoto(context: Context, uri: Uri): ImportedPhoto? =
    withContext(Dispatchers.IO) {
        runCatching {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            // ImageDecoder turns the photo upright by its EXIF orientation, and reads HEIC too.
            val bitmap =
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val long = max(info.size.width, info.size.height)
                    if (long > PHOTO_KEEP_PX) {
                        val scale = PHOTO_KEEP_PX.toFloat() / long
                        decoder.setTargetSize(
                            (info.size.width * scale).roundToInt().coerceAtLeast(1),
                            (info.size.height * scale).roundToInt().coerceAtLeast(1),
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            val dir = photoDir(context).apply { mkdirs() }
            val name = "${UUID.randomUUID()}.jpg"
            // Written aside and moved into place, so a crash mid-write never leaves half a photo.
            val temp = File(dir, "$name.tmp")
            temp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, PHOTO_KEEP_QUALITY, it) }
            if (!temp.renameTo(File(dir, name))) error("Could not move $temp into place")
            PhotoBitmaps.put(name, bitmap.scaledTo(PHOTO_SHOW_PX).asImageBitmap())
            ImportedPhoto(name, bitmap.height.toFloat() / bitmap.width)
        }
            .onFailure { Log.w(TAG, "Could not copy the photo at $uri", it) }
            .getOrNull()
    }

/**
 * The photo kept as [file], decoded to show on a page — null until it has loaded, or if it cannot
 * be. Both page panels show every photo, so the decoded photo is shared between them ([PhotoBitmaps]).
 */
@Composable
internal fun rememberPhotoBitmap(file: String): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val loaded by
        produceState(PhotoBitmaps.get(file), file) {
            if (value == null) value = PhotoBitmaps.load(context, file)
        }
    return loaded
}

/**
 * The photo kept as [file] decoded no bigger than [maxPx] on its long side, on the calling thread —
 * for the PDF, which draws off the main thread. Null if it cannot be read.
 */
internal fun decodePhoto(context: Context, file: String, maxPx: Int): ImageBitmap? =
    runCatching {
        val path = File(photoDir(context), file).path
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?.scaledTo(maxPx)
            ?.asImageBitmap()
    }
        .onFailure { Log.w(TAG, "Could not read the photo $file", it) }
        .getOrNull()

/** This bitmap, or a copy no bigger than [maxPx] on its long side. */
private fun Bitmap.scaledTo(maxPx: Int): Bitmap {
    val long = max(width, height)
    if (long <= maxPx) return this
    val scale = maxPx.toFloat() / long
    return Bitmap.createScaledBitmap(
        this,
        (width * scale).roundToInt().coerceAtLeast(1),
        (height * scale).roundToInt().coerceAtLeast(1),
        true,
    )
}

/** The photos decoded to show on the pages, kept while there is room, by the name of their copy. */
private object PhotoBitmaps {
    private val cache =
        object : LruCache<String, ImageBitmap>(PHOTO_CACHE_BYTES) {
            override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
        }

    // One decode at a time, so the two pages asking for the same photo decode it once.
    private val decoding = Mutex()

    fun get(file: String): ImageBitmap? = cache.get(file)

    fun put(file: String, bitmap: ImageBitmap) {
        cache.put(file, bitmap)
    }

    suspend fun load(context: Context, file: String): ImageBitmap? =
        decoding.withLock {
            cache.get(file)
                ?: withContext(Dispatchers.IO) { decodePhoto(context, file, PHOTO_SHOW_PX) }?.also { cache.put(file, it) }
        }
}
