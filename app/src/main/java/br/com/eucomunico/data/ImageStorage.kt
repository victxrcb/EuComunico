package br.com.eucomunico.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Fotografias personalizadas, sempre no armazenamento privado do aplicativo. A referência
 * salva no banco é `file:<nome>`, nunca um caminho ou Uri temporário.
 */
class ImageStorage(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val directory: File get() = File(context.filesDir, DIRECTORY)

    private val cache = object : LruCache<String, Bitmap>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    /**
     * Copia a foto escolhida, reduzida e regravada em JPEG (o que descarta os metadados,
     * como a localização). Lança [IOException] se a imagem não puder ser lida.
     */
    suspend fun importPhoto(uri: Uri): String = withContext(dispatcher) {
        val bitmap = decode(uri)
        val flattened = createBitmap(bitmap.width, bitmap.height)
        Canvas(flattened).apply {
            drawColor(Color.WHITE)
            drawBitmap(bitmap, 0f, 0f, null)
        }
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Sem pasta de fotos")
        val name = "${UUID.randomUUID()}.jpg"
        val temporary = File(directory, "$name.tmp")
        try {
            temporary.outputStream().use { output ->
                if (!flattened.compress(Bitmap.CompressFormat.JPEG, QUALITY, output)) {
                    throw IOException("Falha ao gravar a foto")
                }
            }
            if (!temporary.renameTo(File(directory, name))) throw IOException("Falha ao salvar a foto")
        } finally {
            temporary.delete()
        }
        PREFIX + name
    }

    suspend fun load(reference: String): Bitmap? = withContext(dispatcher) {
        cache.get(reference) ?: fileFor(reference)
            ?.takeIf { it.isFile }
            // Lê e fecha o arquivo antes de decodificar, para nunca segurar a foto aberta.
            ?.let { file -> file.readBytes().let { BitmapFactory.decodeByteArray(it, 0, it.size) } }
            ?.also { cache.put(reference, it) }
    }

    fun exists(reference: String): Boolean = fileFor(reference)?.isFile == true

    suspend fun delete(reference: String) = withContext(dispatcher) {
        cache.remove(reference)
        fileFor(reference)?.delete()
        Unit
    }

    /** Apaga fotos que não são mais usadas por nenhum cartão ou categoria. */
    suspend fun deleteUnused(referencesInUse: Set<String>) = withContext(dispatcher) {
        directory.listFiles().orEmpty()
            .filter { PREFIX + it.name !in referencesInUse }
            .forEach {
                cache.remove(PREFIX + it.name)
                it.delete()
            }
    }

    suspend fun deleteAll() = withContext(dispatcher) {
        cache.evictAll()
        directory.deleteRecursively()
        Unit
    }

    private fun decode(uri: Uri): Bitmap = try {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val largest = max(info.size.width, info.size.height)
            if (largest > MAX_SIDE) {
                val scale = MAX_SIDE.toFloat() / largest
                decoder.setTargetSize(
                    (info.size.width * scale).roundToInt().coerceAtLeast(1),
                    (info.size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }
    } catch (error: SecurityException) {
        throw IOException("Sem permissão para ler a foto", error)
    }

    private fun fileFor(reference: String): File? {
        if (!reference.startsWith(PREFIX)) return null
        val name = reference.removePrefix(PREFIX)
        // Impede que uma referência aponte para fora da pasta de fotos.
        if (!SAFE_NAME.matches(name)) return null
        return File(directory, name)
    }

    companion object {
        const val PREFIX = "file:"
        private const val DIRECTORY = "card_images"
        private const val MAX_SIDE = 1024
        private const val QUALITY = 88
        private const val CACHE_BYTES = 24 * 1024 * 1024
        private val SAFE_NAME = Regex("[A-Za-z0-9-]+\\.jpg")
    }
}
