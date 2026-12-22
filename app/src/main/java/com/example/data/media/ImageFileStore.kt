package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.File
import java.util.UUID

object ImageFileStore {
    const val LOCAL_PREFIX = "local://"
    private const val MEDIA_DIR = "solle_media"
    private val localRefRegex = Regex("^local://([A-Za-z0-9_.-]+)$")

    fun mediaDir(context: Context): File =
        File(context.applicationContext.filesDir, MEDIA_DIR).apply {
            if (!exists()) mkdirs()
        }

    fun isLocalRef(value: String?): Boolean =
        value != null && localRefRegex.matches(value)

    fun resolveLocalFile(filesDir: File, ref: String?): File? {
        if (ref.isNullOrBlank()) return null
        val match = localRefRegex.matchEntire(ref) ?: return null
        val fileName = match.groupValues[1]
        if (fileName.contains("..")) return null
        val dir = File(filesDir, MEDIA_DIR)
        val file = File(dir, fileName)
        return file.takeIf { it.exists() && it.isFile }
    }

    fun materializeToLocalFile(context: Context, imageRef: String?): String? {
        if (imageRef.isNullOrBlank()) return null
        if (isLocalRef(imageRef)) {
            val existing = resolveLocalFile(context.applicationContext.filesDir, imageRef)
            return if (existing != null) imageRef else null
        }
        if (!imageRef.startsWith("data:image/")) return null
        val commaIdx = imageRef.indexOf(',')
        if (commaIdx <= 0) return null
        val header = imageRef.substring(0, commaIdx).lowercase()
        val ext = when {
            header.contains("png") -> "png"
            header.contains("webp") -> "webp"
            else -> "jpg"
        }
        val b64 = imageRef.substring(commaIdx + 1)
        val bytes = try {
            Base64.decode(b64, Base64.DEFAULT)
        } catch (_: Exception) {
            return null
        }
        if (bytes.isEmpty() || bytes.size > 6_000_000) return null
        val fileName = "img_${UUID.randomUUID()}.$ext"
        val outFile = File(mediaDir(context), fileName)
        outFile.writeBytes(bytes)
        return "$LOCAL_PREFIX$fileName"
    }

    fun toDataUrl(context: Context, imageRef: String?): String? {
        if (imageRef.isNullOrBlank()) return null
        if (imageRef.startsWith("data:image/")) return imageRef
        val file = resolveLocalFile(context.applicationContext.filesDir, imageRef) ?: return null
        val bytes = try {
            file.readBytes()
        } catch (_: Exception) {
            return null
        }
        val mime = when (file.extension.lowercase()) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }
        return "data:$mime;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
    }

    fun decodeBitmap(context: Context, imageRef: String?): Bitmap? =
        decodeBitmapFromFilesDir(context.applicationContext.filesDir, imageRef)

    fun decodeBitmapFromFilesDir(filesDir: File?, imageRef: String?): Bitmap? {
        if (imageRef.isNullOrBlank()) return null
        if (isLocalRef(imageRef) && filesDir != null) {
            val file = resolveLocalFile(filesDir, imageRef) ?: return null
            return try {
                BitmapFactory.decodeFile(file.absolutePath)
            } catch (_: Exception) {
                null
            }
        }
        if (imageRef.startsWith("data:image/")) {
            val commaIdx = imageRef.indexOf(',')
            if (commaIdx <= 0) return null
            return try {
                val bytes = Base64.decode(imageRef.substring(commaIdx + 1), Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

    fun deleteIfLocal(context: Context, imageRef: String?) {
        val file = resolveLocalFile(context.applicationContext.filesDir, imageRef) ?: return
        runCatching { file.delete() }
    }

    fun clearAll(context: Context) {
        val dir = mediaDir(context)
        dir.listFiles()?.forEach { runCatching { it.delete() } }
    }
}
