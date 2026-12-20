package com.example.turnipcrossing.ui.viewmodel

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.turnipcrossing.R
import com.example.turnipcrossing.TurnipApplication
import com.example.turnipcrossing.data.AppContainer
import com.example.turnipcrossing.data.DataArchive
import com.example.turnipcrossing.data.ImageStore
import com.example.turnipcrossing.data.SettingsStore
import com.example.turnipcrossing.data.TurnipLogOcr
import com.example.turnipcrossing.data.db.GuideEntryEntity
import com.example.turnipcrossing.data.db.IslandSetEntity
import com.example.turnipcrossing.data.db.StalkNoteEntity
import com.example.turnipcrossing.data.db.StalkRecordEntity
import com.example.turnipcrossing.data.db.UserEntity
import com.example.turnipcrossing.data.db.VisitEntity
import com.example.turnipcrossing.data.db.sellPrices
import com.example.turnipcrossing.data.db.shots
import com.example.turnipcrossing.domain.CountSpan
import com.example.turnipcrossing.domain.isValidBellInput
import com.example.turnipcrossing.domain.parseBellInput
import com.example.turnipcrossing.util.normalizeHttpUrl
import com.example.turnipcrossing.util.normalizeXUsername
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

sealed interface SaveResult {
    data object Ok : SaveResult
    data class Error(@param:StringRes val message: Int) : SaveResult
}

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data object Missing : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
}

@Composable
inline fun <reified T : ViewModel> turnipViewModel(
    key: String? = null,
    crossinline create: (AppContainer) -> T,
): T {
    val container = (LocalContext.current.applicationContext as TurnipApplication).container
    return viewModel(
        key = key,
        factory = object : ViewModelProvider.Factory {
            override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
                @Suppress("UNCHECKED_CAST")
                return create(container) as VM
            }
        },
    )
}

private class NewImages(private val images: ImageStore) {
    private val created = mutableSetOf<String>()

    fun import(uri: Uri, folder: String): String {
        val path = images.import(uri, folder)
        created += path
        return path
    }

    fun dropIfNew(path: String?) {
        if (path != null && created.remove(path)) images.delete(path)
    }

    fun commit(previous: List<String?>, current: List<String?>) {
        val keep = current.filterNotNull().toSet()
        previous.filterNotNull().filter { it !in keep }.forEach { images.delete(it) }
        created.filter { it !in keep }.forEach { images.delete(it) }
        created.clear()
    }

    fun discard() {
        created.forEach { images.delete(it) }
        created.clear()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(private val container: AppContainer) : ViewModel() {
    val settings = container.settings
    val users = container.database.users().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val records = settings.flow.flatMapLatest { current ->
        if (current.activeUserId == 0L) flowOf(emptyList())
        else container.database.stalks().observeByUser(current.activeUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val islandSets = settings.flow.flatMapLatest { current ->
        if (current.activeUserId == 0L) flowOf(emptyList())
        else container.database.islandSets().observeByUser(current.activeUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            container.database.users().observeAll().collect { list ->
                val active = settings.flow.value.activeUserId
                when {
                    list.isEmpty() && active != 0L -> settings.setActiveUser(0L)
                    list.isNotEmpty() && list.none { it.id == active } -> settings.setActiveUser(list.first().id)
                }
            }
        }
    }

    var countSpan by mutableStateOf(CountSpan.ALL)
    var countAnchor by mutableStateOf(LocalDate.now())
        private set
    var rangeStart by mutableStateOf(LocalDate.now().withDayOfMonth(1))
    var rangeEnd by mutableStateOf(LocalDate.now())

    fun selectUser(id: Long) = settings.setActiveUser(id)

    fun shiftCountAnchor(steps: Int) {
        val amount = steps.toLong()
        countAnchor = when (countSpan) {
            CountSpan.YEAR -> countAnchor.plusYears(amount)
            CountSpan.MONTH -> countAnchor.plusMonths(amount)
            CountSpan.WEEK -> countAnchor.plusWeeks(amount)
            CountSpan.ALL, CountSpan.RANGE -> countAnchor
        }
    }

    fun deleteUser(user: UserEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            val stalks = container.database.stalks().listByUser(user.id)
            val visits = container.database.visits().listByUser(user.id)
            stalks.forEach {
                container.images.delete(it.shopShotPath)
                container.images.delete(it.portalShotPath)
            }
            visits.forEach { visit -> visit.shots().forEach { container.images.delete(it) } }
            container.images.delete(user.iconPath)
            container.database.users().delete(user)
            onDone()
        }
    }
}

data class IslandDraft(
    val key: Long,
    val id: Long = 0,
    val island: String = "",
    val player: String = "",
)

class UserEditViewModel(private val container: AppContainer, private val userId: Long) : ViewModel() {
    private val users = container.database.users()
    private val sets = container.database.islandSets()
    private val settings = container.settings
    private val images = NewImages(container.images)
    private var originalIcon: String? = null
    private var nextKey = 1L

    var nickname by mutableStateOf("")
    var drafts by mutableStateOf(listOf(IslandDraft(key = 0)))
    var xName by mutableStateOf("")
    var iconPath by mutableStateOf<String?>(null)
    var error by mutableStateOf<Int?>(null)
    var ready by mutableStateOf(userId == 0L)
    private var saving = false

    init {
        if (userId != 0L) {
            viewModelScope.launch {
                val user = users.get(userId)
                if (user == null) {
                    error = R.string.missing_record
                } else {
                    nickname = user.nickname
                    xName = user.xUsername
                    iconPath = user.iconPath
                    originalIcon = user.iconPath
                    val loaded = sets.listByUser(userId)
                    drafts = if (loaded.isEmpty()) {
                        listOf(IslandDraft(key = nextKey++))
                    } else {
                        loaded.map { IslandDraft(key = nextKey++, id = it.id, island = it.islandName, player = it.playerName) }
                    }
                }
                ready = true
            }
        }
    }

    fun addSet() {
        drafts = drafts + IslandDraft(key = nextKey++)
    }

    fun removeSet(key: Long) {
        val next = drafts.filter { it.key != key }
        drafts = next.ifEmpty { listOf(IslandDraft(key = nextKey++)) }
    }

    fun editIsland(key: Long, value: String) {
        drafts = drafts.map { if (it.key == key) it.copy(island = value.take(40)) else it }
    }

    fun editPlayer(key: Long, value: String) {
        drafts = drafts.map { if (it.key == key) it.copy(player = value.take(40)) else it }
    }

    fun importBackup(uri: Uri, onDone: () -> Unit) {
        if (saving) return
        saving = true
        ready = false
        viewModelScope.launch {
            try {
                val ok = DataArchive(container.context, container).import(uri)
                if (ok) onDone() else error = R.string.import_failed
            } finally {
                saving = false
                ready = true
            }
        }
    }

    fun onIcon(uri: Uri) {
        images.dropIfNew(iconPath)
        iconPath = images.import(uri, "avatars")
    }

    fun clearIcon() {
        images.dropIfNew(iconPath)
        iconPath = null
    }

    fun save(onDone: () -> Unit) {
        if (saving) return
        val name = nickname.trim()
        if (name.isEmpty()) {
            error = R.string.need_nickname
            return
        }
        saving = true
        viewModelScope.launch {
            try {
            val cleaned = drafts.map {
                it.copy(island = it.island.trim(), player = it.player.trim())
            }.filter { it.island.isNotEmpty() || it.player.isNotEmpty() }
            val primary = cleaned.firstOrNull()
            val entity = UserEntity(
                id = userId,
                nickname = name,
                iconPath = iconPath,
                islandName = primary?.island.orEmpty(),
                playerName = primary?.player.orEmpty(),
                xUsername = normalizeXUsername(xName),
                createdAt = if (userId == 0L) System.currentTimeMillis() else users.get(userId)?.createdAt
                    ?: System.currentTimeMillis(),
            )
            val id = if (userId == 0L) users.insert(entity) else {
                users.update(entity)
                userId
            }
            val existingSets = if (userId == 0L) emptyList() else sets.listByUser(id)
            val keep = cleaned.map { it.id }.filter { it != 0L }.toSet()
            existingSets.filter { it.id !in keep }.forEach { sets.delete(it) }
            cleaned.forEachIndexed { index, draft ->
                val row = IslandSetEntity(
                    id = draft.id,
                    userId = id,
                    islandName = draft.island,
                    playerName = draft.player,
                    sortOrder = index,
                )
                if (draft.id == 0L) sets.insert(row) else sets.update(row)
            }
            images.commit(listOf(originalIcon), listOf(iconPath))
            if (userId == 0L || settings.flow.value.activeUserId == userId) {
                settings.setActiveUser(id)
            }
            onDone()
            } finally {
                saving = false
            }
        }
    }

    override fun onCleared() {
        images.discard()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RecordListViewModel(container: AppContainer) : ViewModel() {
    val records = container.settings.flow.flatMapLatest { current ->
        if (current.activeUserId == 0L) flowOf(emptyList())
        else container.database.stalks().observeByUser(current.activeUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val activeUserId = container.settings.flow
}

class StalkEditViewModel(private val container: AppContainer, private val recordId: Long) : ViewModel() {
    private val stalks = container.database.stalks()
    private val users = container.database.users()
    private val sets = container.database.islandSets()
    private val settings = container.settings
    private val images = NewImages(container.images)
    private var originalShop: String? = null
    private var originalPortal: String? = null

    var buyText by mutableStateOf("")
    var prices by mutableStateOf(List(12) { "" })
    var location by mutableStateOf("")
    var memo by mutableStateOf("")
    var island by mutableStateOf("")
    var player by mutableStateOf("")
    var islandSets by mutableStateOf<List<IslandSetEntity>>(emptyList())
    var choice by mutableStateOf<IslandChoice>(IslandChoice.None)
    var realDate by mutableStateOf(LocalDate.now())
    var gameDate by mutableStateOf<LocalDate?>(null)
    var shopShot by mutableStateOf<String?>(null)
    var portalShot by mutableStateOf<String?>(null)
    var error by mutableStateOf<Int?>(null)
    var ready by mutableStateOf(false)
    var missing by mutableStateOf(false)
    var readingLog by mutableStateOf(false)
    var readLogNote by mutableStateOf<Int?>(null)
    var readLogCount by mutableStateOf(0)
    private var saving = false

    init {
        viewModelScope.launch {
            if (recordId == 0L) {
                val userId = settings.flow.value.activeUserId
                if (users.get(userId) == null) {
                    missing = true
                } else {
                    islandSets = sets.listByUser(userId)
                    islandSets.firstOrNull()?.let(::chooseSet)
                }
            } else {
                val record = stalks.get(recordId)
                if (record == null) {
                    missing = true
                } else {
                    buyText = record.buyPrice?.toString().orEmpty()
                    prices = record.sellPrices().map { it?.toString().orEmpty() }
                    location = record.location
                    memo = record.memo
                    islandSets = sets.listByUser(record.userId)
                    applyIslandChoice(record.islandName, record.playerName)
                    realDate = runCatching { LocalDate.parse(record.realDate) }.getOrDefault(LocalDate.now())
                    gameDate = record.gameDate.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    shopShot = record.shopShotPath
                    portalShot = record.portalShotPath
                    originalShop = record.shopShotPath
                    originalPortal = record.portalShotPath
                }
            }
            ready = true
        }
    }

    fun setPrice(index: Int, value: String) {
        prices = prices.toMutableList().also { it[index] = value.filter(Char::isDigit).take(3) }
    }

    fun setBuy(value: String) {
        buyText = value.filter(Char::isDigit).take(3)
    }

    fun chooseNone() {
        choice = IslandChoice.None
        island = ""
        player = ""
    }

    fun chooseSet(set: IslandSetEntity) {
        choice = IslandChoice.Registered(set.id)
        island = set.islandName
        player = set.playerName
    }

    private fun applyIslandChoice(islandName: String, playerName: String) {
        val match = islandSets.find { it.islandName == islandName && it.playerName == playerName }
        when {
            match != null -> chooseSet(match)
            islandName.isBlank() && playerName.isBlank() -> chooseNone()
            else -> {
                choice = IslandChoice.Kept
                island = islandName
                player = playerName
            }
        }
    }

    fun onShop(uri: Uri) {
        images.dropIfNew(shopShot)
        shopShot = images.import(uri, "shots")
    }

    fun clearShop() {
        images.dropIfNew(shopShot)
        shopShot = null
    }

    fun onPortal(uri: Uri) {
        images.dropIfNew(portalShot)
        portalShot = images.import(uri, "shots")
    }

    fun clearPortal() {
        images.dropIfNew(portalShot)
        portalShot = null
    }

    fun readLog(uri: Uri) {
        if (readingLog) return
        readingLog = true
        readLogNote = null
        viewModelScope.launch {
            val path = try {
                withContext(Dispatchers.IO) { images.import(uri, "shots") }
            } catch (_: Exception) {
                readLogNote = R.string.read_log_failed
                readingLog = false
                return@launch
            }
            applyLog(path, replacePortal = true)
        }
    }

    fun readAttachedLog() {
        val path = portalShot ?: return
        if (readingLog) return
        readingLog = true
        readLogNote = null
        viewModelScope.launch { applyLog(path, replacePortal = false) }
    }

    private suspend fun applyLog(path: String, replacePortal: Boolean) {
        try {
            val found = withContext(Dispatchers.Default) { TurnipLogOcr.read(path) }
            val count = found.count { it != null }
            if (count == 0) {
                if (replacePortal) images.dropIfNew(path)
                readLogNote = R.string.read_log_failed
            } else {
                if (replacePortal) {
                    images.dropIfNew(portalShot)
                    portalShot = path
                }
                prices = prices.mapIndexed { index, old -> found[index]?.toString() ?: old }
                readLogCount = count
                readLogNote = R.string.read_log_done
            }
        } catch (_: Exception) {
            if (replacePortal) images.dropIfNew(path)
            readLogNote = R.string.read_log_failed
        } finally {
            readingLog = false
        }
    }

    fun save(onDone: () -> Unit) {
        if (saving) return
        saving = true
        val userId = if (recordId == 0L) settings.flow.value.activeUserId else null
        viewModelScope.launch {
            try {
            val existing = if (recordId == 0L) null else stalks.get(recordId)
            val ownerId = existing?.userId ?: userId ?: 0L
            if (ownerId == 0L) {
                error = R.string.no_user_title
                return@launch
            }
            val texts = listOf(buyText) + prices
            if (texts.any { !isValidBellInput(it) }) {
                error = R.string.invalid_price
                return@launch
            }
            val buy = parseBellInput(buyText)
            val sells = prices.map { parseBellInput(it) }
            if (buy == null && sells.all { it == null }) {
                error = R.string.need_some_price
                return@launch
            }
            val entity = StalkRecordEntity(
                id = recordId,
                userId = ownerId,
                buyPrice = buy,
                monAm = sells[0], monPm = sells[1],
                tueAm = sells[2], tuePm = sells[3],
                wedAm = sells[4], wedPm = sells[5],
                thuAm = sells[6], thuPm = sells[7],
                friAm = sells[8], friPm = sells[9],
                satAm = sells[10], satPm = sells[11],
                location = location.trim(),
                memo = memo.trim(),
                shopShotPath = shopShot,
                portalShotPath = portalShot,
                islandName = island.trim(),
                playerName = player.trim(),
                realDate = realDate.toString(),
                gameDate = gameDate?.toString().orEmpty(),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            )
            if (recordId == 0L) stalks.insert(entity) else stalks.update(entity)
            images.commit(listOf(originalShop, originalPortal), listOf(shopShot, portalShot))
            onDone()
            } finally {
                saving = false
            }
        }
    }

    override fun onCleared() {
        images.discard()
    }
}

class StalkDetailViewModel(private val container: AppContainer, private val recordId: Long) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val state = container.database.stalks().observe(recordId).flatMapLatest { record ->
        if (record == null) flowOf(LoadState.Missing)
        else container.database.users().observe(record.userId).map { user ->
            LoadState.Ready(record to user)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            val record = container.database.stalks().get(recordId) ?: return@launch
            container.images.delete(record.shopShotPath)
            container.images.delete(record.portalShotPath)
            container.database.stalks().delete(record)
            onDone()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class VisitListViewModel(container: AppContainer) : ViewModel() {
    val visits = container.settings.flow.flatMapLatest { current ->
        if (current.activeUserId == 0L) flowOf(emptyList())
        else container.database.visits().observeByUser(current.activeUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val activeUserId = container.settings.flow
}

class VisitEditViewModel(container: AppContainer, private val visitId: Long) : ViewModel() {
    private val visits = container.database.visits()
    private val settings = container.settings
    private val images = NewImages(container.images)
    private var originalShots = listOf<String?>(null, null, null, null)

    var island by mutableStateOf("")
    var priceText by mutableStateOf("")
    var date by mutableStateOf(LocalDate.now())
    var shots by mutableStateOf(listOf<String?>(null, null, null, null))
    var error by mutableStateOf<Int?>(null)
    var ready by mutableStateOf(false)
    var missing by mutableStateOf(false)
    private var saving = false

    init {
        viewModelScope.launch {
            if (visitId == 0L) {
                if (settings.flow.value.activeUserId == 0L) missing = true
            } else {
                val current = visits.get(visitId)
                if (current == null) missing = true else apply(current)
            }
            ready = true
        }
    }

    private fun apply(visit: VisitEntity) {
        island = visit.islandName
        priceText = visit.price?.toString().orEmpty()
        date = runCatching { LocalDate.parse(visit.date) }.getOrDefault(LocalDate.now())
        shots = listOf(visit.shot1, visit.shot2, visit.shot3, visit.shot4)
        originalShots = shots
    }

    fun setPrice(value: String) {
        priceText = value.filter(Char::isDigit).take(3)
    }

    fun addShots(uris: List<Uri>) {
        val next = shots.toMutableList()
        uris.forEach { uri ->
            val index = next.indexOfFirst { it == null }
            if (index == -1) return@forEach
            next[index] = images.import(uri, "visits")
        }
        shots = next
    }

    fun clearShot(index: Int) {
        images.dropIfNew(shots[index])
        shots = shots.toMutableList().also { it[index] = null }
    }

    fun save(onDone: () -> Unit) {
        if (saving) return
        saving = true
        viewModelScope.launch {
            try {
            val existing = if (visitId == 0L) null else visits.get(visitId)
            val ownerId = existing?.userId ?: settings.flow.value.activeUserId
            if (ownerId == 0L) {
                error = R.string.no_user_title
                return@launch
            }
            if (island.isBlank()) {
                error = R.string.need_island
                return@launch
            }
            if (!isValidBellInput(priceText) || parseBellInput(priceText) == null) {
                error = R.string.need_price
                return@launch
            }
            val packed = shots.filterNotNull() + List(4) { null }
            val entity = VisitEntity(
                id = visitId,
                userId = ownerId,
                date = date.toString(),
                islandName = island.trim(),
                price = parseBellInput(priceText),
                shot1 = packed[0],
                shot2 = packed[1],
                shot3 = packed[2],
                shot4 = packed[3],
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            )
            if (visitId == 0L) visits.insert(entity) else visits.update(entity)
            images.commit(originalShots, listOf(entity.shot1, entity.shot2, entity.shot3, entity.shot4))
            onDone()
            } finally {
                saving = false
            }
        }
    }

    override fun onCleared() {
        images.discard()
    }
}

class VisitDetailViewModel(private val container: AppContainer, private val visitId: Long) : ViewModel() {
    val state = container.database.visits().observe(visitId).map { visit ->
        if (visit == null) LoadState.Missing else LoadState.Ready(visit)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LoadState.Loading)

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            val visit = container.database.visits().get(visitId) ?: return@launch
            visit.shots().forEach { container.images.delete(it) }
            container.database.visits().delete(visit)
            onDone()
        }
    }
}

class GuideViewModel(private val container: AppContainer) : ViewModel() {
    val entries = container.database.guides().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var draft by mutableStateOf<GuideDraft?>(null)
    var error by mutableStateOf<Int?>(null)
    private var saving = false
    private val images = NewImages(container.images)
    private var originalImage: String? = null

    fun startCreate() {
        images.discard()
        draft = GuideDraft()
        originalImage = null
        error = null
    }

    fun startEdit(entry: GuideEntryEntity) {
        images.discard()
        draft = GuideDraft(
            id = entry.id,
            title = entry.title,
            note = entry.note,
            imagePath = entry.imagePath,
            youtube = entry.youtubeUrl,
        )
        originalImage = entry.imagePath
        error = null
    }

    fun dismiss() {
        images.discard()
        draft = null
        error = null
    }

    fun update(block: GuideDraft.() -> GuideDraft) {
        draft = draft?.block()
    }

    fun onImage(uri: Uri) {
        val current = draft ?: return
        images.dropIfNew(current.imagePath)
        draft = current.copy(imagePath = images.import(uri, "guides"))
    }

    fun clearImage() {
        val current = draft ?: return
        images.dropIfNew(current.imagePath)
        draft = current.copy(imagePath = null)
    }

    fun save() {
        if (saving) return
        val current = draft ?: return
        val title = current.title.trim()
        if (title.isEmpty()) {
            error = R.string.need_guide_title
            return
        }
        val url = normalizeHttpUrl(current.youtube)
        if (url == null) {
            error = R.string.invalid_url
            return
        }
        if (current.imagePath == null && url.isEmpty()) {
            error = R.string.need_guide_content
            return
        }
        saving = true
        viewModelScope.launch {
            try {
            val guides = container.database.guides()
            if (current.id == 0L) {
                guides.insert(
                    GuideEntryEntity(
                        title = title,
                        note = current.note.trim(),
                        imagePath = current.imagePath,
                        youtubeUrl = url,
                        sortOrder = guides.maxSort() + 1,
                    ),
                )
            } else {
                val existing = entries.value.firstOrNull { it.id == current.id }
                guides.update(
                    GuideEntryEntity(
                        id = current.id,
                        title = title,
                        note = current.note.trim(),
                        imagePath = current.imagePath,
                        youtubeUrl = url,
                        sortOrder = existing?.sortOrder ?: 0,
                    ),
                )
            }
            images.commit(listOf(originalImage), listOf(current.imagePath))
            draft = null
            error = null
            } finally {
                saving = false
            }
        }
    }

    fun delete(entry: GuideEntryEntity) {
        viewModelScope.launch {
            container.images.delete(entry.imagePath)
            container.database.guides().delete(entry)
        }
    }

    override fun onCleared() {
        images.discard()
    }
}

sealed interface IslandChoice {
    data object None : IslandChoice
    data class Registered(val id: Long) : IslandChoice
    data object Kept : IslandChoice
}

@OptIn(ExperimentalCoroutinesApi::class)
class NoteListViewModel(container: AppContainer) : ViewModel() {
    val notes = container.settings.flow.flatMapLatest { current ->
        if (current.activeUserId == 0L) flowOf(emptyList())
        else container.database.notes().observeByUser(current.activeUserId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val activeUserId = container.settings.flow
}

class NoteEditViewModel(container: AppContainer, private val noteId: Long) : ViewModel() {
    private val notes = container.database.notes()
    private val settings = container.settings

    var body by mutableStateOf("")
    var error by mutableStateOf<Int?>(null)
    var ready by mutableStateOf(noteId == 0L)
    var missing by mutableStateOf(false)
    private var saving = false

    init {
        if (noteId != 0L) {
            viewModelScope.launch {
                val note = notes.get(noteId)
                if (note == null) {
                    missing = true
                } else {
                    body = note.body
                }
                ready = true
            }
        }
    }

    fun save(onDone: () -> Unit) {
        if (saving) return
        val text = body.trim()
        if (text.isEmpty()) {
            error = R.string.need_note
            return
        }
        saving = true
        viewModelScope.launch {
            try {
                if (noteId == 0L) {
                    val userId = settings.flow.value.activeUserId
                    if (userId == 0L) {
                        error = R.string.no_user_title
                        return@launch
                    }
                    notes.insert(StalkNoteEntity(userId = userId, body = text))
                } else {
                    val existing = notes.get(noteId)
                    if (existing == null) {
                        missing = true
                        return@launch
                    }
                    notes.update(existing.copy(body = text, updatedAt = System.currentTimeMillis()))
                }
                onDone()
            } finally {
                saving = false
            }
        }
    }

    fun delete(onDone: () -> Unit) {
        if (saving || noteId == 0L) return
        saving = true
        viewModelScope.launch {
            try {
                val existing = notes.get(noteId) ?: return@launch
                notes.delete(existing)
                onDone()
            } finally {
                saving = false
            }
        }
    }
}

data class GuideDraft(
    val id: Long = 0,
    val title: String = "",
    val note: String = "",
    val imagePath: String? = null,
    val youtube: String = "",
)
