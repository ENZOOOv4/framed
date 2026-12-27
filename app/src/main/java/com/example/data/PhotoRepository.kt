package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.processing.ImageProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PhotoRepository(
    private val context: Context,
    private val dao: PhotoDao
) {
    val photos: Flow<List<PhotoRecord>> = dao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    private val originalsDir: File by lazy {
        File(context.filesDir, "originals").apply { mkdirs() }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.count() == 0) {
            dao.insertAll(SamplePhotos.initialRecords().map { it.toEntity() })
        }
    }

    suspend fun getPhoto(id: Long): PhotoRecord? = withContext(Dispatchers.IO) {
        dao.getById(id)?.toDomain()
    }

    suspend fun saveBitmapAsCapture(
        bitmap: Bitmap,
        settings: CameraSettings,
        title: String = "Frame Capture"
    ): Long = withContext(Dispatchers.IO) {
        val fileName = "framed_${System.currentTimeMillis()}.jpg"
        val destFile = File(originalsDir, fileName)
        FileOutputStream(destFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)
        }
        val lens = when {
            settings.isFrontCamera -> "23mm"
            settings.zoomRatio >= 1.9f -> "50mm"
            settings.zoomRatio >= 1.35f -> "35mm"
            else -> "24mm"
        }
        val record = PhotoRecord(
            title = title,
            filePath = destFile.absolutePath,
            capturedAtMillis = System.currentTimeMillis(),
            lensLabel = lens,
            apertureLabel = if (settings.isFrontCamera) "f/2.2" else "f/1.8",
            shutterLabel = settings.shutterLabel,
            isoValue = settings.isoValue,
            evValue = settings.evCompensation,
            isRaw = settings.rawEnabled,
            recipe = EditRecipe(
                filmLook = settings.filmLook,
                dateStampStyle = settings.dateStampOnCapture,
                cropAspect = settings.aspectRatio,
                borderStyle = BorderStyle.PLAIN
            )
        )
        dao.insert(record.toEntity())
    }

    suspend fun importFromUri(uri: Uri): Long? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmap(uri, 2048) ?: return@withContext null
            val fileName = "imported_${System.currentTimeMillis()}.jpg"
            val destFile = File(originalsDir, fileName)
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            val record = PhotoRecord(
                title = "Imported Frame",
                filePath = destFile.absolutePath,
                capturedAtMillis = System.currentTimeMillis(),
                lensLabel = "26mm",
                apertureLabel = "f/1.8",
                shutterLabel = "1/125s",
                isoValue = 100,
                recipe = EditRecipe(filmLook = FilmLook.ORIGINAL)
            )
            dao.insert(record.toEntity())
        }.getOrNull()
    }

    suspend fun updatePhoto(record: PhotoRecord) = withContext(Dispatchers.IO) {
        dao.update(record.toEntity())
    }

    suspend fun deletePhoto(record: PhotoRecord) = withContext(Dispatchers.IO) {
        dao.deleteById(record.id)
        record.filePath?.let { path ->
            runCatching { File(path).delete() }
        }
    }

    suspend fun loadOriginalBitmap(record: PhotoRecord, maxDimension: Int = 1800): Bitmap? =
        withContext(Dispatchers.IO) {
            val source = when {
                record.filePath != null && File(record.filePath).exists() -> {
                    decodeSampledFile(record.filePath, maxDimension)
                }
                record.sampleResId != null -> {
                    decodeSampledResource(record.sampleResId, maxDimension)
                }
                else -> null
            }
            source
        }

    suspend fun exportToGallery(record: PhotoRecord, recipe: EditRecipe): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = loadOriginalBitmap(record, 2048)
                    ?: throw IllegalStateException("Could not load original photo.")
                val rendered = ImageProcessor.renderFinalOutput(
                    source = base,
                    recipe = recipe,
                    record = record
                )
                val filename = "Framed_${System.currentTimeMillis()}.jpg"
                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Framed")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    ?: throw IllegalStateException("Failed to create MediaStore entry.")
                resolver.openOutputStream(uri)?.use { out ->
                    rendered.compress(Bitmap.CompressFormat.JPEG, 95, out)
                } ?: throw IllegalStateException("Failed to open output stream.")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }
                uri
            }
        }

    suspend fun prepareShareUri(record: PhotoRecord, recipe: EditRecipe): Result<Uri> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = loadOriginalBitmap(record, 1600)
                    ?: throw IllegalStateException("Could not load original photo.")
                val rendered = ImageProcessor.renderFinalOutput(
                    source = base,
                    recipe = recipe,
                    record = record
                )
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(exportDir, "framed_share_${System.currentTimeMillis()}.jpg")
                FileOutputStream(file).use { out ->
                    rendered.compress(Bitmap.CompressFormat.JPEG, 94, out)
                }
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            }
        }

    private fun decodeSampledResource(resId: Int, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        }
        return BitmapFactory.decodeResource(context.resources, resId, options)
    }

    private fun decodeSampledFile(path: String, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        }
        return BitmapFactory.decodeFile(path, options)
    }

    private fun decodeScaledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        }
        val raw = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null
        val longest = maxOf(raw.width, raw.height)
        if (longest <= maxDim) return raw
        val scale = maxDim.toFloat() / longest
        val matrix = Matrix().apply { postScale(scale, scale) }
        return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        while (width / sample > maxDim * 2 || height / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }
}
