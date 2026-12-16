package com.example.turnipcrossing.data

import android.content.Context
import com.example.turnipcrossing.data.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AppContainer(context: Context) {
    val context: Context = context.applicationContext
    val database: AppDatabase = AppDatabase.create(this.context)
    val settings: SettingsStore = SettingsStore(this.context)
    val images: ImageStore = ImageStore(this.context)

    suspend fun clearUserData() {
        withContext(Dispatchers.IO) {
            database.clearAllTables()
            listOf("avatars", "shots", "visits", "guides").forEach { folder ->
                File(context.filesDir, folder).deleteRecursively()
            }
        }
    }
}
