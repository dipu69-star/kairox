package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.min

/**
 * Gallery profile-image codec (1.4.4). There is no Firebase Storage in
 * this project, so a gallery-picked avatar/banner is compressed to a
 * small JPEG and stored Base64-encoded on the user's own profile doc
 * (photoData / bannerData, rules v8). Decoding is a plain Base64 decode;
 * Coil then loads the ByteArray like any other image model.
 */
fun decodeProfileImage(data: String?): ByteArray? {
    if (data.isNullOrBlank()) return null
    return try {
        Base64.decode(data, Base64.DEFAULT)
    } catch (e: IllegalArgumentException) {
        null
    }
}

/**
 * Reads [uri] (from the Android Photo Picker — no storage permission is
 * involved), center-crops it to the target aspect, resizes it to at most
 * [targetWidth]x[targetHeight], and JPEG-encodes + Base64-encodes it.
 * Quality and scale step down until the encoded string fits [maxChars].
 * Returns null when the image cannot be read or never fits. Call on a
 * background dispatcher: this does real decode/encode work.
 */
fun encodeGalleryImage(
    context: Context,
    uri: Uri,
    targetWidth: Int,
    targetHeight: Int,
    maxChars: Int
): String? {
    // Pass 1: bounds only, so huge gallery photos are never fully decoded.
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        } ?: return null
    } catch (e: Exception) {
        return null
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    // Pass 2: sampled decode, at least the target size where possible.
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= targetWidth &&
        bounds.outHeight / (sample * 2) >= targetHeight
    ) {
        sample *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val source = try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        }
    } catch (e: Exception) {
        null
    } ?: return null

    // Center-crop to the target aspect ratio.
    val targetAspect = targetWidth.toFloat() / targetHeight.toFloat()
    val sourceAspect = source.width.toFloat() / source.height.toFloat()
    val cropWidth: Int
    val cropHeight: Int
    if (sourceAspect > targetAspect) {
        cropHeight = source.height
        cropWidth = (cropHeight * targetAspect).toInt().coerceAtLeast(1)
    } else {
        cropWidth = source.width
        cropHeight = (cropWidth / targetAspect).toInt().coerceAtLeast(1)
    }
    val cropX = (source.width - cropWidth) / 2
    val cropY = (source.height - cropHeight) / 2
    val cropped = try {
        Bitmap.createBitmap(source, cropX, cropY, cropWidth, cropHeight)
    } catch (e: Exception) {
        source.recycle()
        return null
    }
    if (cropped !== source) source.recycle()

    // Never upscale: scale down to the target, keeping the aspect.
    val baseScale = min(
        1f,
        min(
            targetWidth.toFloat() / cropped.width.toFloat(),
            targetHeight.toFloat() / cropped.height.toFloat()
        )
    )

    // Step quality, then scale, until the Base64 fits the budget.
    val scaleSteps = floatArrayOf(1f, 0.75f, 0.5f, 0.35f)
    val qualitySteps = intArrayOf(80, 70, 60, 50, 40)
    for (scaleStep in scaleSteps) {
        val outWidth = (cropped.width * baseScale * scaleStep).toInt().coerceAtLeast(1)
        val outHeight = (cropped.height * baseScale * scaleStep).toInt().coerceAtLeast(1)
        val scaled = if (outWidth == cropped.width && outHeight == cropped.height) {
            cropped
        } else {
            try {
                Bitmap.createScaledBitmap(cropped, outWidth, outHeight, true)
            } catch (e: Exception) {
                null
            } ?: continue
        }
        for (quality in qualitySteps) {
            val bytes = ByteArrayOutputStream()
            val ok = try {
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, bytes)
            } catch (e: Exception) {
                false
            }
            if (ok) {
                val encoded = Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
                if (encoded.length <= maxChars) {
                    if (scaled !== cropped) scaled.recycle()
                    cropped.recycle()
                    return encoded
                }
            }
        }
        if (scaled !== cropped) scaled.recycle()
    }
    cropped.recycle()
    return null
}
