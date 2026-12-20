package com.example.turnipcrossing.data

import android.content.Context
import android.net.Uri
import com.example.turnipcrossing.data.db.GuideEntryEntity
import com.example.turnipcrossing.data.db.IslandSetEntity
import com.example.turnipcrossing.data.db.StalkNoteEntity
import com.example.turnipcrossing.data.db.StalkRecordEntity
import com.example.turnipcrossing.data.db.UserEntity
import com.example.turnipcrossing.data.db.VisitEntity
import androidx.room.withTransaction
import com.example.turnipcrossing.ui.theme.AccentChoices
import com.example.turnipcrossing.util.normalizeXUsername
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class DataArchive(context: Context, private val container: AppContainer) {
    private val appContext = context.applicationContext
    private val filesDir = appContext.filesDir

    suspend fun export(): File = withContext(Dispatchers.IO) {
        val db = container.database
        val users = db.users().listAll()
        val sets = db.islandSets().listAll()
        val stalks = db.stalks().listAll()
        val visits = db.visits().listAll()
        val guides = db.guides().listAll()
        val notes = db.notes().listAll()
        val files = linkedMapOf<String, File>()
        val manifest = JSONObject()
            .put("format", FORMAT)
            .put("exportedAt", System.currentTimeMillis())
            .put("activeUserId", container.settings.flow.value.activeUserId)
            .put("users", JSONArray().apply { users.forEach { put(userJson(it, files)) } })
            .put("islandSets", JSONArray().apply { sets.forEach { put(setJson(it)) } })
            .put("stalks", JSONArray().apply { stalks.forEach { put(stalkJson(it, files)) } })
            .put("visits", JSONArray().apply { visits.forEach { put(visitJson(it, files)) } })
            .put("guides", JSONArray().apply { guides.forEach { put(guideJson(it, files)) } })
            .put("notes", JSONArray().apply { notes.forEach { put(noteJson(it)) } })
            .put("settings", settingsJson())
        val dest = File(File(appContext.cacheDir, "export").apply { mkdirs() }, "turnip-crossing-backup.zip")
        ZipOutputStream(dest.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            files.forEach { (name, file) ->
                if (!file.isFile) return@forEach
                zip.putNextEntry(ZipEntry(name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        dest
    }

    suspend fun import(uri: Uri): Boolean = withContext(Dispatchers.IO) { readBackup(uri) }

    private suspend fun readBackup(uri: Uri): Boolean {
        val temp = File(appContext.cacheDir, "import-${UUID.randomUUID()}.zip")
        val created = mutableListOf<String>()
        val imported = try {
            appContext.contentResolver.openInputStream(uri).use { input ->
                checkNotNull(input) { "Unable to read backup" }
                temp.outputStream().use { output -> input.copyTo(output) }
            }
            ZipFile(temp).use { zip ->
                val manifest = zip.getEntry("manifest.json") ?: return false
                val json = zip.getInputStream(manifest).use { it.readBytes().toString(Charsets.UTF_8) }
                    .let(::JSONObject)
                if (json.optInt("format") != FORMAT) return false
                val hadUsers = container.database.users().listAll().isNotEmpty()
                val userIds = linkedMapOf<Long, Long>()
                val images = mutableMapOf<String, String>()
                json.optJSONArray("users")?.let { users ->
                    for (index in 0 until users.length()) {
                        val item = users.getJSONObject(index)
                        restoreImages(zip, item, listOf("icon"), "avatars", images, created)
                    }
                }
                json.optJSONArray("stalks")?.let { stalks ->
                    for (index in 0 until stalks.length()) {
                        restoreImages(zip, stalks.getJSONObject(index), listOf("shop", "portal"), "shots", images, created)
                    }
                }
                json.optJSONArray("visits")?.let { visits ->
                    for (index in 0 until visits.length()) {
                        restoreImages(
                            zip,
                            visits.getJSONObject(index),
                            listOf("shot1", "shot2", "shot3", "shot4"),
                            "visits",
                            images,
                            created,
                        )
                    }
                }
                json.optJSONArray("guides")?.let { guides ->
                    for (index in 0 until guides.length()) {
                        restoreImages(zip, guides.getJSONObject(index), listOf("image"), "guides", images, created)
                    }
                }
                container.database.withTransaction {
                    insertAll(json, images, userIds)
                }
                json.optJSONObject("settings")?.let { applySettings(it) }
                if (!hadUsers) {
                    val active = userIds[json.optLong("activeUserId")] ?: userIds.values.firstOrNull()
                    if (active != null) container.settings.setActiveUser(active)
                }
            }
            true
        } catch (_: Exception) {
            created.forEach { container.images.delete(it) }
            false
        } finally {
            temp.delete()
        }
        return imported
    }

    private suspend fun insertAll(
        json: JSONObject,
        images: Map<String, String>,
        userIds: MutableMap<Long, Long>,
    ) {
        val db = container.database
        val users = json.optJSONArray("users") ?: JSONArray()
        for (index in 0 until users.length()) {
            val item = users.getJSONObject(index)
            val nickname = item.optString("nickname").trim().take(30)
            if (nickname.isEmpty()) continue
            val id = db.users().insert(
                UserEntity(
                    nickname = nickname,
                    iconPath = images[item.optString("icon")],
                    xUsername = normalizeXUsername(item.optString("xUsername")).take(40),
                    createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                ),
            )
            userIds[item.optLong("id")] = id
        }
        val sets = json.optJSONArray("islandSets") ?: JSONArray()
        for (index in 0 until sets.length()) {
            val item = sets.getJSONObject(index)
            val userId = userIds[item.optLong("userId")] ?: continue
            val island = item.optString("islandName").trim().take(40)
            val player = item.optString("playerName").trim().take(40)
            if (island.isEmpty() && player.isEmpty()) continue
            db.islandSets().insert(
                IslandSetEntity(
                    userId = userId,
                    islandName = island,
                    playerName = player,
                    sortOrder = item.optInt("sortOrder"),
                ),
            )
        }
        val stalks = json.optJSONArray("stalks") ?: JSONArray()
        for (index in 0 until stalks.length()) {
            val item = stalks.getJSONObject(index)
            val userId = userIds[item.optLong("userId")] ?: continue
            db.stalks().insert(stalkFrom(item, userId, images))
        }
        val visits = json.optJSONArray("visits") ?: JSONArray()
        for (index in 0 until visits.length()) {
            val item = visits.getJSONObject(index)
            val userId = userIds[item.optLong("userId")] ?: continue
            val island = item.optString("islandName").trim().take(40)
            if (island.isEmpty()) continue
            db.visits().insert(
                VisitEntity(
                    userId = userId,
                    date = item.optString("date").take(10),
                    islandName = island,
                    price = item.bell("price"),
                    shot1 = images[item.optString("shot1")],
                    shot2 = images[item.optString("shot2")],
                    shot3 = images[item.optString("shot3")],
                    shot4 = images[item.optString("shot4")],
                    createdAt = item.optLong("createdAt", System.currentTimeMillis()),
                ),
            )
        }
        val notes = json.optJSONArray("notes") ?: JSONArray()
        for (index in 0 until notes.length()) {
            val item = notes.getJSONObject(index)
            val userId = userIds[item.optLong("userId")] ?: continue
            val body = item.optString("body").trim().take(4000)
            if (body.isEmpty()) continue
            db.notes().insert(
                StalkNoteEntity(
                    userId = userId,
                    body = body,
                    updatedAt = item.optLong("updatedAt", System.currentTimeMillis()),
                ),
            )
        }
        val guides = json.optJSONArray("guides") ?: JSONArray()
        for (index in 0 until guides.length()) {
            val item = guides.getJSONObject(index)
            val title = item.optString("title").trim().take(80)
            val image = images[item.optString("image")]
            val url = item.optString("youtubeUrl").trim().take(200)
            if (title.isEmpty() || (image == null && url.isEmpty())) continue
            db.guides().insert(
                GuideEntryEntity(
                    title = title,
                    note = item.optString("note").trim().take(500),
                    imagePath = image,
                    youtubeUrl = url,
                    sortOrder = item.optInt("sortOrder"),
                ),
            )
        }
        syncPrimaryNames(userIds.values)
    }

    private suspend fun syncPrimaryNames(userIds: Collection<Long>) {
        val db = container.database
        userIds.forEach { userId ->
            val user = db.users().get(userId) ?: return@forEach
            val first = db.islandSets().listByUser(userId).firstOrNull()
            db.users().update(
                user.copy(
                    islandName = first?.islandName.orEmpty(),
                    playerName = first?.playerName.orEmpty(),
                ),
            )
        }
    }

    private fun stalkFrom(item: JSONObject, userId: Long, images: Map<String, String>) = StalkRecordEntity(
        userId = userId,
        buyPrice = item.bell("buyPrice"),
        monAm = item.bell("monAm"),
        monPm = item.bell("monPm"),
        tueAm = item.bell("tueAm"),
        tuePm = item.bell("tuePm"),
        wedAm = item.bell("wedAm"),
        wedPm = item.bell("wedPm"),
        thuAm = item.bell("thuAm"),
        thuPm = item.bell("thuPm"),
        friAm = item.bell("friAm"),
        friPm = item.bell("friPm"),
        satAm = item.bell("satAm"),
        satPm = item.bell("satPm"),
        location = item.optString("location").trim().take(80),
        memo = item.optString("memo").trim().take(500),
        shopShotPath = images[item.optString("shop")],
        portalShotPath = images[item.optString("portal")],
        islandName = item.optString("islandName").trim().take(40),
        playerName = item.optString("playerName").trim().take(40),
        realDate = item.optString("realDate").take(10),
        gameDate = item.optString("gameDate").take(10),
        createdAt = item.optLong("createdAt", System.currentTimeMillis()),
    )

    private fun restoreImages(
        zip: ZipFile,
        item: JSONObject,
        keys: List<String>,
        folder: String,
        images: MutableMap<String, String>,
        created: MutableList<String>,
    ) {
        keys.forEach { key ->
            val name = item.optString(key)
            if (name.isBlank() || name in images) return@forEach
            val path = unpack(zip, name, folder) ?: return@forEach
            images[name] = path
            created += path
        }
    }

    private fun unpack(zip: ZipFile, name: String, folder: String): String? {
        if (!name.startsWith("files/") || name.contains("..") || name.contains('\\')) return null
        val entry = zip.getEntry(name) ?: return null
        if (entry.size > MAX_IMAGE_BYTES) return null
        val ext = name.substringAfterLast('.', "jpg").lowercase()
        val safeExt = if (ext in setOf("jpg", "jpeg", "png", "webp")) ext else "jpg"
        val dest = File(File(filesDir, folder).apply { mkdirs() }, "${UUID.randomUUID()}.$safeExt")
        zip.getInputStream(entry).use { input -> dest.outputStream().use { input.copyTo(it) } }
        return dest.absolutePath
    }

    private fun applySettings(json: JSONObject) {
        val settings = container.settings
        runCatching { ThemeMode.valueOf(json.optString("theme")) }.getOrNull()?.let(settings::setTheme)
        val accent = json.optString("accent")
        if (accent == SettingsStore.ACCENT_CUSTOM && json.has("accentArgb")) {
            settings.setCustomAccent(json.optInt("accentArgb"))
        } else if (accent == SettingsStore.ACCENT_DYNAMIC || AccentChoices.any { it.id == accent }) {
            settings.setAccent(accent)
        }
        if (json.has("language")) settings.setLanguage(json.optString("language"))
        if (json.has("showVisits")) settings.setShowVisits(json.optBoolean("showVisits"))
        if (json.has("showGuide")) settings.setShowGuide(json.optBoolean("showGuide"))
        if (json.has("showLocation")) settings.setShowLocation(json.optBoolean("showLocation"))
        if (json.has("showMemo")) settings.setShowMemo(json.optBoolean("showMemo"))
        if (json.has("showGameDate")) settings.setShowGameDate(json.optBoolean("showGameDate"))
        if (json.has("showScreenshots")) settings.setShowScreenshots(json.optBoolean("showScreenshots"))
        if (json.has("showIslandPlayer")) settings.setShowIslandPlayer(json.optBoolean("showIslandPlayer"))
        if (json.has("showX")) settings.setShowX(json.optBoolean("showX"))
    }

    private fun userJson(user: UserEntity, files: MutableMap<String, File>) = JSONObject()
        .put("id", user.id)
        .put("nickname", user.nickname)
        .put("icon", stash(user.iconPath, files))
        .put("xUsername", user.xUsername)
        .put("createdAt", user.createdAt)

    private fun setJson(set: IslandSetEntity) = JSONObject()
        .put("userId", set.userId)
        .put("islandName", set.islandName)
        .put("playerName", set.playerName)
        .put("sortOrder", set.sortOrder)

    private fun stalkJson(record: StalkRecordEntity, files: MutableMap<String, File>) = JSONObject()
        .put("userId", record.userId)
        .putNullable("buyPrice", record.buyPrice)
        .putNullable("monAm", record.monAm)
        .putNullable("monPm", record.monPm)
        .putNullable("tueAm", record.tueAm)
        .putNullable("tuePm", record.tuePm)
        .putNullable("wedAm", record.wedAm)
        .putNullable("wedPm", record.wedPm)
        .putNullable("thuAm", record.thuAm)
        .putNullable("thuPm", record.thuPm)
        .putNullable("friAm", record.friAm)
        .putNullable("friPm", record.friPm)
        .putNullable("satAm", record.satAm)
        .putNullable("satPm", record.satPm)
        .put("location", record.location)
        .put("memo", record.memo)
        .put("shop", stash(record.shopShotPath, files))
        .put("portal", stash(record.portalShotPath, files))
        .put("islandName", record.islandName)
        .put("playerName", record.playerName)
        .put("realDate", record.realDate)
        .put("gameDate", record.gameDate)
        .put("createdAt", record.createdAt)

    private fun visitJson(visit: VisitEntity, files: MutableMap<String, File>) = JSONObject()
        .put("userId", visit.userId)
        .put("date", visit.date)
        .put("islandName", visit.islandName)
        .putNullable("price", visit.price)
        .put("shot1", stash(visit.shot1, files))
        .put("shot2", stash(visit.shot2, files))
        .put("shot3", stash(visit.shot3, files))
        .put("shot4", stash(visit.shot4, files))
        .put("createdAt", visit.createdAt)

    private fun noteJson(note: StalkNoteEntity) = JSONObject()
        .put("userId", note.userId)
        .put("body", note.body)
        .put("updatedAt", note.updatedAt)

    private fun guideJson(entry: GuideEntryEntity, files: MutableMap<String, File>) = JSONObject()
        .put("title", entry.title)
        .put("note", entry.note)
        .put("image", stash(entry.imagePath, files))
        .put("youtubeUrl", entry.youtubeUrl)
        .put("sortOrder", entry.sortOrder)

    private fun settingsJson(): JSONObject {
        val current = container.settings.flow.value
        return JSONObject()
            .put("theme", current.theme.name)
            .put("accent", current.accentId)
            .put("accentArgb", current.accentArgb)
            .put("language", current.language)
            .put("showVisits", current.showVisits)
            .put("showGuide", current.showGuide)
            .put("showLocation", current.showLocation)
            .put("showMemo", current.showMemo)
            .put("showGameDate", current.showGameDate)
            .put("showScreenshots", current.showScreenshots)
            .put("showIslandPlayer", current.showIslandPlayer)
            .put("showX", current.showX)
    }

    private fun stash(path: String?, files: MutableMap<String, File>): String? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.isFile) return null
        val safe = file.name.replace(unsafeName, "_")
        val name = "files/${files.size}-$safe"
        files[name] = file
        return name
    }

    private fun JSONObject.putNullable(key: String, value: Int?): JSONObject {
        if (value == null) put(key, JSONObject.NULL) else put(key, value)
        return this
    }

    private fun JSONObject.bell(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        val value = optInt(key, -1)
        return value.takeIf { it in 1..999 }
    }

    companion object {
        const val FORMAT = 1
        private const val MAX_IMAGE_BYTES = 20L * 1024L * 1024L
        private val unsafeName = Regex("[^A-Za-z0-9._-]")
    }
}
