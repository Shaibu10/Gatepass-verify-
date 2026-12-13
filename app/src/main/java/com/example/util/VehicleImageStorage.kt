package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object VehicleImageStorage {

  private const val IMAGES_DIR_NAME = "vehicle_images"
  private const val LOGO_DIR_NAME = "institution_logo"
  private const val CAPTURES_DIR_NAME = "vehicle_captures"
  private const val MAX_IMAGE_DIMENSION_PX = 1280
  private const val MAX_LOGO_DIMENSION_PX = 512
  private const val JPEG_QUALITY = 85

  fun createTempCameraCapture(context: Context): Pair<Uri, File> {
    val captureDir = File(context.cacheDir, CAPTURES_DIR_NAME).apply { mkdirs() }
    val tempFile = File(captureDir, "capture_${UUID.randomUUID()}.jpg")
    val uri =
      FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        tempFile,
      )
    return uri to tempFile
  }

  suspend fun saveCompressedImageFromUri(
    context: Context,
    sourceUri: Uri,
  ): String? =
    saveScaledImageFromUri(
      context = context,
      sourceUri = sourceUri,
      targetDirName = IMAGES_DIR_NAME,
      filePrefix = "veh_",
      maxDimensionPx = MAX_IMAGE_DIMENSION_PX,
      asPng = false,
    )

  suspend fun saveInstitutionLogoFromUri(
    context: Context,
    sourceUri: Uri,
  ): String? =
    saveScaledImageFromUri(
      context = context,
      sourceUri = sourceUri,
      targetDirName = LOGO_DIR_NAME,
      filePrefix = "logo_",
      maxDimensionPx = MAX_LOGO_DIMENSION_PX,
      asPng = true,
    )

  private suspend fun saveScaledImageFromUri(
    context: Context,
    sourceUri: Uri,
    targetDirName: String,
    filePrefix: String,
    maxDimensionPx: Int,
    asPng: Boolean,
  ): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val resolver = context.contentResolver

        // 1. Read image bounds without allocating pixels
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(sourceUri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
          return@runCatching null
        }

        // 2. Read EXIF orientation if available
        val orientation =
          resolver.openInputStream(sourceUri)?.use { stream ->
            runCatching {
              ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
              )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
          } ?: ExifInterface.ORIENTATION_NORMAL

        // 3. Decode downsampled bitmap
        val sampleSize =
          calculateInSampleSize(
            boundsOptions.outWidth,
            boundsOptions.outHeight,
            maxDimensionPx,
          )
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded =
          resolver.openInputStream(sourceUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
          } ?: return@runCatching null

        val transformed = applyExifAndScale(decoded, orientation, maxDimensionPx)
        if (transformed !== decoded) {
          decoded.recycle()
        }

        val targetDir = File(context.filesDir, targetDirName).apply { mkdirs() }
        val ext = if (asPng) "png" else "jpg"
        val destFile = File(targetDir, "$filePrefix${UUID.randomUUID()}.$ext")
        FileOutputStream(destFile).use { out ->
          if (asPng) {
            transformed.compress(Bitmap.CompressFormat.PNG, 100, out)
          } else {
            transformed.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
          }
          out.flush()
        }
        transformed.recycle()
        destFile.absolutePath
      }.getOrNull()
    }

  suspend fun saveCompressedImageFromCameraFile(
    context: Context,
    tempFile: File,
  ): String? =
    withContext(Dispatchers.IO) {
      try {
        if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
        saveCompressedImageFromUri(context, Uri.fromFile(tempFile))
      } finally {
        runCatching {
          if (tempFile.exists()) tempFile.delete()
        }
      }
    }

  fun deleteManagedImage(path: String?) {
    if (path.isNullOrBlank()) return
    runCatching {
      val file = File(path)
      if (file.parentFile?.name == IMAGES_DIR_NAME && file.exists()) {
        file.delete()
      }
    }
  }

  fun deleteInstitutionLogo(path: String?) {
    if (path.isNullOrBlank()) return
    runCatching {
      val file = File(path)
      if (file.parentFile?.name == LOGO_DIR_NAME && file.exists()) {
        file.delete()
      }
    }
  }

  private fun calculateInSampleSize(
    width: Int,
    height: Int,
    maxDimension: Int,
  ): Int {
    var inSampleSize = 1
    var currentW = width
    var currentH = height
    while (currentW > maxDimension * 2 || currentH > maxDimension * 2) {
      inSampleSize *= 2
      currentW /= 2
      currentH /= 2
    }
    return inSampleSize.coerceAtLeast(1)
  }

  private fun applyExifAndScale(
    bitmap: Bitmap,
    orientation: Int,
    maxDimensionPx: Int,
  ): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.postScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.postScale(-1f, 1f)
      }
    }

    val rotated =
      if (!matrix.isIdentity) {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
      } else {
        bitmap
      }

    val maxSide = maxOf(rotated.width, rotated.height)
    if (maxSide <= maxDimensionPx) {
      return rotated
    }

    val ratio = maxDimensionPx.toFloat() / maxSide.toFloat()
    val targetW = (rotated.width * ratio).toInt().coerceAtLeast(1)
    val targetH = (rotated.height * ratio).toInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(rotated, targetW, targetH, true)
    if (rotated !== bitmap && scaled !== rotated) {
      rotated.recycle()
    }
    return scaled
  }
}
