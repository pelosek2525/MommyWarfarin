package cz.mommywarfarin.app.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object ImageUtils {

    private const val MAX_DIMENSION = 1024
    private const val JPEG_QUALITY = 82

    fun createTempCameraUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Loads image from Uri, corrects EXIF orientation, scales down to max 1024px,
     * saves a compressed copy in internal filesDir/meals/, and returns JPEG bytes + local path.
     */
    fun prepareMealImage(context: Context, uri: Uri): Pair<ByteArray, String> {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Nepodařilo se otevřít fotografii.")

        val rotation = readExifRotation(rawBytes)
        val decoded = decodeSampledBitmap(rawBytes, MAX_DIMENSION)
            ?: throw IllegalStateException("Nepodařilo se načíst obrázek.")

        val rotated = if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val scaled = scaleDownIfNeeded(rotated, MAX_DIMENSION)

        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos)
        val jpegBytes = baos.toByteArray()

        val mealsDir = File(context.filesDir, "meals").apply { mkdirs() }
        val savedFile = File(mealsDir, "meal_${System.currentTimeMillis()}.jpg")
        FileOutputStream(savedFile).use { out ->
            out.write(jpegBytes)
        }

        if (scaled != rotated) {
            rotated.recycle()
        }
        scaled.recycle()

        return jpegBytes to savedFile.absolutePath
    }

    private fun readExifRotation(bytes: ByteArray): Float {
        return try {
            val exif = ExifInterface(bytes.inputStream())
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (_: Exception) {
            0f
        }
    }

    private fun decodeSampledBitmap(bytes: ByteArray, reqMax: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        val largest = max(boundsOpts.outWidth, boundsOpts.outHeight)
        var inSampleSize = 1
        while (largest / inSampleSize > reqMax * 2) {
            inSampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
