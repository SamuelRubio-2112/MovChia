package com.movchia.app.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.math.max

/** Archivos de medios del CMS (por ahora, miniaturas elegidas desde el dispositivo). */
interface MediaRepository {
    /**
     * Sube la imagen apuntada por [uri] como miniatura y devuelve la URL pública.
     * La imagen se reduce y comprime antes de subirla para que Storage cueste lo mínimo.
     */
    suspend fun uploadThumbnail(uri: Uri): Result<String>
}

class FirebaseMediaRepository(
    private val context: Context,
    private val storage: FirebaseStorage,
) : MediaRepository {

    override suspend fun uploadThumbnail(uri: Uri): Result<String> = runCatching {
        val bytes = withContext(Dispatchers.IO) { compress(uri) }
        val ref = storage.reference.child("$THUMBNAILS_FOLDER/${UUID.randomUUID()}.jpg")
        val metadata = StorageMetadata.Builder().setContentType("image/jpeg").build()
        ref.putBytes(bytes, metadata).await()
        ref.downloadUrl.await().toString()
    }.recoverCatching { e ->
        throw IllegalStateException(friendlyMessage(e), e)
    }

    /** Decodifica con submuestreo, limita el lado mayor a [MAX_SIDE] px y comprime a JPEG. */
    private fun compress(uri: Uri): ByteArray {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: throw IllegalStateException("No se pudo abrir la imagen.")
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IllegalStateException("El archivo no es una imagen válida.")

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IllegalStateException("No se pudo leer la imagen.")

        val longest = max(decoded.width, decoded.height)
        val bitmap = if (longest > MAX_SIDE) {
            val ratio = MAX_SIDE.toFloat() / longest
            Bitmap.createScaledBitmap(decoded, (decoded.width * ratio).toInt(), (decoded.height * ratio).toInt(), true)
        } else {
            decoded
        }
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        }
    }

    private fun friendlyMessage(e: Throwable): String = when {
        e.message?.contains("permission", ignoreCase = true) == true || e.message?.contains("403") == true ->
            "No tienes permiso para subir imágenes. Revisa que tu cuenta tenga rol de personal."
        e.message?.contains("network", ignoreCase = true) == true ->
            "Sin conexión. Revisa tu red e inténtalo de nuevo."
        else -> e.message ?: "No se pudo subir la imagen."
    }

    private companion object {
        /** Carpeta cubierta por `storage.rules` (lectura pública, escritura del personal). */
        const val THUMBNAILS_FOLDER = "contents/thumbnails"
        const val MAX_SIDE = 1024
        const val JPEG_QUALITY = 82
    }
}

/** Modo demo: no sube nada; la app muestra la imagen local directamente. */
class DemoMediaRepository : MediaRepository {
    override suspend fun uploadThumbnail(uri: Uri): Result<String> = Result.success(uri.toString())
}

class SwitchingMediaRepository(private val select: () -> MediaRepository) : MediaRepository {
    override suspend fun uploadThumbnail(uri: Uri) = select().uploadThumbnail(uri)
}
