package es.rgmf.riegalgoandroid.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.MediaType
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import java.io.IOException

/**
 * En lugar de leer todo el archivo en un ByteArray con readBytes(), crea un RequestBody
 * personalizado que abre el InputStream del ContentResolver y escribe los datos por trozos
 * (chunks, por ejemplo de 8 * 1024 bytes = 8 KB) en el BufferedSink de OkHttp. Así la memoria
 * usada se mantiene pequeña y constante aunque el archivo pese mucho.
 */

// RequestBody desde InputStream
private fun uriStreamRequestBody(
    context: Context,
    uri: Uri,
    contentType: MediaType?,
    contentLength: Long = -1L
): RequestBody = object : RequestBody() {

    override fun contentType(): MediaType? = contentType

    override fun contentLength(): Long = contentLength

    @Throws(IOException::class)
    override fun writeTo(sink: BufferedSink) {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("Cannot open the stream for URI: $uri")

        inputStream.use { stream ->
            sink.writeAll(stream.source())
        }
    }
}

// Construye el MultipartBody.Part usando el stream
suspend fun buildMultipartPartsFromUris(
    context: Context,
    uris: List<Uri>,
    partName: String = "file"
): List<MultipartBody.Part> = withContext(Dispatchers.IO) {
    val appContext = context.applicationContext
    uris.mapNotNull { uri ->
        uriToMultipartPartStream(appContext, uri, partName)
    }
}

private fun uriToMultipartPartStream(
    context: Context,
    uri: Uri,
    partName: String
): MultipartBody.Part? {
    val resolver = context.contentResolver
    val mimeType = resolver.getType(uri) ?: "application/octet-stream"
    val mediaType = mimeType.toMediaTypeOrNull()

    val (displayName, size) = queryNameAndSize(resolver, uri)
    val extension = displayName?.substringAfterLast('.', missingDelimiterValue = "")
        ?.takeIf { it.isNotBlank() }
        ?: MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        ?: "bin"

    val fileName = displayName?.takeIf { it.contains('.') }
        ?: "media_${System.currentTimeMillis()}.$extension"

    resolver.openInputStream(uri)?.close() ?: return null

    val requestBody = uriStreamRequestBody(
        context = context,
        uri = uri,
        contentType = mediaType,
        contentLength = size
    )

    return MultipartBody.Part.createFormData(partName, fileName, requestBody)
}

private fun queryNameAndSize(
    resolver: android.content.ContentResolver,
    uri: Uri
): Pair<String?, Long> {
    var name: String? = null
    var size = -1L

    resolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
        null,
        null,
        null
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)

            if (nameIdx != -1 && !cursor.isNull(nameIdx)) {
                name = cursor.getString(nameIdx)
            }
            if (sizeIdx != -1 && !cursor.isNull(sizeIdx)) {
                size = cursor.getLong(sizeIdx)
            }
        }
    }
    return name to size
}
