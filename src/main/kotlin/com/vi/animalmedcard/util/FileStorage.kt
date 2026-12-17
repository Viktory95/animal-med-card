package com.vi.animalmedcard.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

object FileStorage {
    fun copyExamImage(context: Context, uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "exam_images").apply { mkdirs() }
            val file = File(dir, "${UUID.randomUUID()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun deleteFile(path: String?) {
        if (!path.isNullOrBlank()) {
            runCatching { File(path).delete() }
        }
    }
}
