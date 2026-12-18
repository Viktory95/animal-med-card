package com.vi.animalmedcard.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

object FileStorage {
    private const val EXAM_DIR = "exam_images"

    fun examImagesDir(context: Context): File =
        File(context.filesDir, EXAM_DIR).apply { mkdirs() }

    fun copyExamImage(context: Context, uri: Uri): String? {
        return try {
            val file = File(examImagesDir(context), "${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            if (file.exists() && file.length() > 0L) {
                file.absolutePath
            } else {
                file.delete()
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun isInternalFile(context: Context, path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        return try {
            val base = examImagesDir(context).canonicalPath + File.separator
            File(path).canonicalPath.startsWith(base)
        } catch (_: Exception) {
            false
        }
    }

    fun deleteFile(context: Context, path: String?) {
        if (!isInternalFile(context, path)) return
        runCatching { File(path!!).delete() }
    }
}
