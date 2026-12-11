package com.pintv.app.download

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.pintv.app.bridge.PinInfo
import com.pintv.app.webview.DESKTOP_UA
import com.pintv.app.webview.REFERER
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.io.InputStream

/** Downloads pin images to Pictures/PinTV and lists them for the Downloads screen. */
class ImageStore(private val context: Context) {

    private val client = OkHttpClient.Builder().followRedirects(true).build()

    private val legacyDir: File
        get() = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "PinTV").apply { mkdirs() }

    /** Tries the original-size image first, then the URL shown on the page. */
    suspend fun download(pin: PinInfo): Result<Uri> = withContext(Dispatchers.IO) {
        val urls = listOf(pin.imageUrl, pin.fallbackUrl).filter { it.isNotBlank() }.distinct()
        var last: Exception = IOException("No image found for this pin")
        for (url in urls) {
            try {
                return@withContext Result.success(fetchAndSave(url))
            } catch (e: Exception) {
                last = e
            }
        }
        Result.failure(last)
    }

    private fun fetchAndSave(url: String): Uri {
        val request = Request.Builder()
            .url(url)
            .header("Referer", REFERER)
            .header("User-Agent", DESKTOP_UA)
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            val body = resp.body ?: throw IOException("Empty response")
            val mime = body.contentType()?.toString()?.substringBefore(';')?.trim() ?: "image/jpeg"
            if (!mime.startsWith("image/")) throw IOException("Not an image")
            val ext = when {
                "png" in mime -> "png"
                "webp" in mime -> "webp"
                "gif" in mime -> "gif"
                else -> "jpg"
            }
            val name = "pin_${System.currentTimeMillis()}.$ext"
            return save(name, mime, body.byteStream())
        }
    }

    private fun save(name: String, mime: String, input: InputStream): Uri {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PinTV")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Can't create the file")
            try {
                val out = resolver.openOutputStream(uri) ?: throw IOException("Can't write the file")
                out.use { input.copyTo(it) }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
            return uri
        } else {
            val file = File(legacyDir, name)
            file.outputStream().use { input.copyTo(it) }
            return Uri.fromFile(file)
        }
    }

    suspend fun list(): List<Uri> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val out = mutableListOf<Uri>()
            val projection = arrayOf(MediaStore.Images.Media._ID)
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?",
                arrayOf(Environment.DIRECTORY_PICTURES + "/PinTV%"),
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                while (c.moveToNext()) {
                    out += ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(idCol))
                }
            }
            out
        } else {
            legacyDir.listFiles()
                ?.filter { it.isFile }
                ?.sortedByDescending { it.lastModified() }
                ?.map { Uri.fromFile(it) }
                ?: emptyList()
        }
    }

    suspend fun delete(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            if (uri.scheme == "file") File(uri.path!!).delete()
            else context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }
}
