package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compresses a user-selected image URI into a Firestore-safe base64 JPEG data URL
 * without requiring legacy storage permissions (works with Android Photo Picker).
 */
suspend fun encodePickedImageToDataUrl(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = 720,
    maxChars: Int = 180_000
): Result<String> = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected image"))

        val srcWidth = boundsOpts.outWidth
        val srcHeight = boundsOpts.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) {
            return@withContext Result.failure(IllegalArgumentException("Unsupported or corrupted image file"))
        }

        var sampleSize = 1
        while ((srcWidth / sampleSize) > maxDimensionPx * 2 || (srcHeight / sampleSize) > maxDimensionPx * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext Result.failure(IllegalStateException("Failed to decode image"))

        val maxSide = max(decoded.width, decoded.height)
        val scaled = if (maxSide > maxDimensionPx) {
            val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
            val targetW = max(1, (decoded.width * ratio).roundToInt())
            val targetH = max(1, (decoded.height * ratio).roundToInt())
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val qualities = listOf(84, 72, 60, 48, 36)
        var encodedResult: String? = null
        val baos = ByteArrayOutputStream()
        for (q in qualities) {
            baos.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, baos)
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            val candidate = "data:image/jpeg;base64,$b64"
            encodedResult = candidate
            if (candidate.length <= maxChars) {
                break
            }
        }
        scaled.recycle()

        val finalUrl = encodedResult
            ?: return@withContext Result.failure(IllegalStateException("Image encoding failed"))
        if (finalUrl.length > 240_000) {
            return@withContext Result.failure(IllegalArgumentException("Image is too large even after compression. Choose a smaller image."))
        }
        Result.success(finalUrl)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

/**
 * Renders either a compressed `data:image/...;base64,...` URI or a standard remote URL via Coil.
 */
@Composable
fun EncodedOrNetworkImage(
    source: String,
    contentDescription: String?,
    contentScale: ContentScale,
    modifier: Modifier = Modifier
) {
    val trimmed = source.trim()
    val decodedBitmap = remember(trimmed) {
        if (trimmed.startsWith("data:image", ignoreCase = true)) {
            val commaIdx = trimmed.indexOf("base64,")
            if (commaIdx != -1) {
                runCatching {
                    val b64 = trimmed.substring(commaIdx + 7)
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            } else null
        } else {
            null
        }
    }

    if (decodedBitmap != null) {
        Image(
            bitmap = decodedBitmap,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        AsyncImage(
            model = trimmed,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}
