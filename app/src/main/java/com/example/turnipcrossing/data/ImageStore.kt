package com.example.turnipcrossing.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID

class ImageStore(context: Context) {
    private val appContext = context.applicationContext

    fun import(uri: Uri, folder: String): String {
        val dir = File(appContext.filesDir, folder).apply { mkdirs() }
        val ext = when (appContext.contentResolver.getType(uri)) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val dest = File(dir, "${UUID.randomUUID()}.$ext")
        appContext.contentResolver.openInputStream(uri).use { input ->
            checkNotNull(input) { "Unable to read image" }
            dest.outputStream().use { output -> input.copyTo(output) }
        }
        return dest.absolutePath
    }

    fun delete(path: String?) {
        if (path.isNullOrBlank()) return
        val file = File(path)
        if (file.exists()) file.delete()
    }
}
