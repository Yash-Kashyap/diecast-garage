package com.diecastgarage.scan

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import java.io.ByteArrayOutputStream

/** The Worker rejects images over 1.5 MB, so stay comfortably below that. */
private const val MAX_BYTES = 1_300_000
private const val MAX_SIDE = 1280

/** A captured photo, upright, scaled down for upload, plus the same pixels for on-device OCR. */
class PreparedPhoto(val bitmap: Bitmap, val jpeg: ByteArray)

/**
 * Decodes the camera's JPEG (large, rotated by metadata), applies the rotation, scales the long side to
 * [MAX_SIDE] and re-encodes. Returns null if the bytes cannot be decoded.
 */
fun preparePhoto(source: ByteArray, rotationDegrees: Int): PreparedPhoto? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(source, 0, source.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
    val decoded = BitmapFactory.decodeByteArray(source, 0, source.size, BitmapFactory.Options().apply { inSampleSize = sample })
        ?: return null

    val scale = MAX_SIDE.toFloat() / maxOf(decoded.width, decoded.height)
    val matrix = Matrix().apply {
        postRotate(rotationDegrees.toFloat())
        if (scale < 1f) postScale(scale, scale)
    }
    val upright = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    if (upright !== decoded) decoded.recycle()

    var quality = 82
    var bytes: ByteArray
    do {
        val out = ByteArrayOutputStream()
        upright.compress(Bitmap.CompressFormat.JPEG, quality, out)
        bytes = out.toByteArray()
        quality -= 8
    } while (bytes.size > MAX_BYTES && quality >= 40)
    return if (bytes.size > MAX_BYTES) null else PreparedPhoto(upright, bytes)
}
