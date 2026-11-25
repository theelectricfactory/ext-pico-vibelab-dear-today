package com.pico.theelectricfactory.vibelab.content

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * The headset's own photos, for the Photos panel to choose from — the app's own gallery, right on
 * the panel beside the book, rather than the system's photo picker, a window of its own away from
 * the diary.
 *
 * What it shows is what Android's media index (MediaStore) holds in shared storage: screenshots
 * and recordings, Download, Pictures, the camera's, other apps' public folders — grouped by the
 * folder each is in, which MediaStore calls a bucket. Not what other apps keep to themselves, nor
 * photos only in the cloud. Reading it needs the user's leave: all photos, or — Android 14 on —
 * only those they choose ([PhotoAccess.Chosen]), and then only those are listed.
 *
 * A photo picked here is copied into the diary as before (see [importPhoto]).
 */

private const val TAG = "PhotoGallery"

/** What the app may read of the headset's photos. */
internal enum class PhotoAccess {
    /** None yet: the panel asks. */
    None,
    /** Only the photos the user chose when asked: the panel offers to choose more. */
    Chosen,
    /** All of them. */
    All,
}

/** Asked together: all photos, or — if the user picks "only some" — the ones they choose. */
internal val PHOTO_PERMISSIONS =
    arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

/** What the app may read of the headset's photos now. */
internal fun readPhotoAccess(context: Context): PhotoAccess {
    fun granted(permission: String) = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    return when {
        granted(Manifest.permission.READ_MEDIA_IMAGES) -> PhotoAccess.All
        granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) -> PhotoAccess.Chosen
        else -> PhotoAccess.None
    }
}

/**
 * Whether the system will still show its dialog for the photos, once refused: it stops after the
 * second no (or "don't ask again"), and then only its settings can give the leave.
 */
internal fun photosAskable(context: Context): Boolean =
    context.findActivity()?.shouldShowRequestPermissionRationale(Manifest.permission.READ_MEDIA_IMAGES) ?: false

/** Opens the system's settings at Dear Today's own page, where its permissions are given. */
internal fun openAppSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
        .onFailure { Log.w(TAG, "Could not open the app's settings", it) }
}

/** The activity this context belongs to — wrapped, as a Compose context often is — or null. */
private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

/** A photo on the headset, and the folder (bucket) it is in. */
internal class GalleryPhoto(val uri: Uri, val album: Long)

/** A folder holding photos, by MediaStore's bucket id and its name. */
internal class GalleryAlbum(val id: Long, val name: String)

/** The headset's photos, newest first, and their folders, the one with the newest photo first. */
internal class Gallery(val photos: List<GalleryPhoto>, val albums: List<GalleryAlbum>) {
    /** The photos in [album], or all of them for null. */
    fun inAlbum(album: Long?): List<GalleryPhoto> = if (album == null) photos else photos.filter { it.album == album }

    companion object {
        val Empty = Gallery(emptyList(), emptyList())
    }
}

/** Reads the headset's photos as the app may see them. Off the main thread; empty if it cannot. */
internal suspend fun loadGallery(context: Context): Gallery =
    withContext(Dispatchers.IO) {
        runCatching {
            val photos = mutableListOf<GalleryPhoto>()
            val albums = linkedMapOf<Long, GalleryAlbum>()
            val projection =
                arrayOf(
                    MediaStore.Images.Media._ID,
                    MediaStore.Images.Media.BUCKET_ID,
                    MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                )
            context.contentResolver
                .query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${MediaStore.Images.Media.DATE_ADDED} DESC",
                )
                ?.use { cursor ->
                    val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    val bucketColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
                    val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                    while (cursor.moveToNext()) {
                        val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cursor.getLong(idColumn))
                        val bucket = cursor.getLong(bucketColumn)
                        photos += GalleryPhoto(uri, bucket)
                        if (bucket !in albums) {
                            val name = cursor.getString(nameColumn)?.takeIf { it.isNotBlank() } ?: continue
                            albums[bucket] = GalleryAlbum(bucket, name)
                        }
                    }
                }
            Gallery(photos, albums.values.toList())
        }
            .onFailure { Log.w(TAG, "Could not read the photos", it) }
            .getOrDefault(Gallery.Empty)
    }

/** How big a thumbnail is asked for, in pixels: room for a tile on the panel at its density. */
private const val THUMB_PX = 288

/** How much of the thumbnails is kept in memory, in bytes. */
private const val THUMB_CACHE_BYTES = 16 * 1024 * 1024

private val thumbnails =
    object : LruCache<Uri, Bitmap>(THUMB_CACHE_BYTES) {
        override fun sizeOf(key: Uri, value: Bitmap) = value.byteCount
    }

/** The photo at [uri] as a small thumbnail, once loaded — off the main thread, then kept. */
@Composable
internal fun rememberThumbnail(uri: Uri): ImageBitmap? {
    val context = LocalContext.current
    val shown by
        produceState(thumbnails.get(uri)?.asImageBitmap(), uri) {
            if (value != null) return@produceState
            value =
                withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.loadThumbnail(uri, Size(THUMB_PX, THUMB_PX), null) }
                        .onFailure { Log.w(TAG, "Could not load a thumbnail", it) }
                        .getOrNull()
                        ?.also { thumbnails.put(uri, it) }
                        ?.asImageBitmap()
                }
        }
    return shown
}
