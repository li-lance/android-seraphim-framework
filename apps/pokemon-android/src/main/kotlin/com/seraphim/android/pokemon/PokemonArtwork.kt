package com.seraphim.android.pokemon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Size
import kotlinx.coroutines.withTimeoutOrNull

private const val ARTWORK_URL =
    "https://www.pokemon.com/static-assets/content-assets/cms2/img/pokedex/full/"

// The additional family illustrations are available offline, but don't change the home selection.
internal val Pokemon.localArtwork: Int?
    get() = when (id) {
        2 -> R.drawable.pokemon_2
        3 -> R.drawable.pokemon_3
        else -> featuredArtwork[id]
    }

internal val Pokemon.artwork: Any
    get() = localArtwork ?: ARTWORK_URL + id.toString().padStart(3, '0') + ".png"

private suspend fun Context.bitmap(data: Any, size: Size): Bitmap? {
    val request = ImageRequest.Builder(this).data(data).size(size).allowHardware(false).build()
    return (imageLoader.execute(request).drawable as? BitmapDrawable)?.bitmap
}

internal suspend fun Context.thumbnailSheet(): Bitmap? =
    bitmap("file:///android_asset/pokedex_thumbnails.png", Size.ORIGINAL)

// 12 cells per row, with cell zero reserved for a missing species.
internal fun Bitmap.thumbnail(id: Int): Bitmap? {
    val w = width / 12
    val h = w * 3 / 4
    val top = id / 12 * h
    if (h == 0 || top + h > height) return null
    return Bitmap.createBitmap(this, id % 12 * w, top, w, h)
}

internal suspend fun Context.notificationArt(item: Pokemon): Bitmap? =
    withTimeoutOrNull(2500) { bitmap(item.artwork, Size(192, 192)) }
        ?: thumbnailSheet()?.thumbnail(item.id)
