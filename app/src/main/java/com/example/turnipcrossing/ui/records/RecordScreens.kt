package com.example.turnipcrossing.ui.records

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.turnipcrossing.R
import com.example.turnipcrossing.TurnipApplication
import com.example.turnipcrossing.data.db.highestPrice
import com.example.turnipcrossing.data.db.sellPrices
import com.example.turnipcrossing.domain.PriceRules
import com.example.turnipcrossing.domain.isValidBellInput
import com.example.turnipcrossing.domain.parseBellInput
import com.example.turnipcrossing.ui.common.ConfirmDialog
import com.example.turnipcrossing.ui.common.DateField
import com.example.turnipcrossing.ui.common.ErrorText
import com.example.turnipcrossing.ui.common.LabeledValue
import com.example.turnipcrossing.ui.common.PricePairRow
import com.example.turnipcrossing.ui.common.SectionLabel
import com.example.turnipcrossing.ui.common.TurnipScreen
import com.example.turnipcrossing.ui.common.ZoomableImage
import com.example.turnipcrossing.ui.common.rememberImagePicker
import com.example.turnipcrossing.ui.common.weekdayLabels
import com.example.turnipcrossing.ui.export.ExportOptionsDialog
import com.example.turnipcrossing.ui.export.renderStalkCard
import com.example.turnipcrossing.ui.export.sharePng
import com.example.turnipcrossing.ui.viewmodel.IslandChoice
import com.example.turnipcrossing.ui.viewmodel.LoadState
import com.example.turnipcrossing.ui.viewmodel.RecordListViewModel
import com.example.turnipcrossing.ui.viewmodel.StalkDetailViewModel
import com.example.turnipcrossing.ui.viewmodel.StalkEditViewModel
import com.example.turnipcrossing.ui.viewmodel.turnipViewModel
import com.example.turnipcrossing.util.formatIsoDate
import java.io.File
import java.util.Locale

@Composable
fun RecordListScreen(onAdd: () -> Unit, onOpen: (Long) -> Unit, onNeedUser: () -> Unit) {
    val vm = turnipViewModel { RecordListViewModel(it) }
    val records by vm.records.collectAsState()
    val settings by vm.activeUserId.collectAsState()
    TurnipScreen(
        title = stringResource(R.string.nav_records),
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (settings.activeUserId == 0L) onNeedUser() else onAdd()
            }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add))
            }
        },
    ) { padding ->
        if (records.isEmpty()) {
            Column(padding.padding(16.dp)) { Text(stringResource(R.string.no_records)) }
        } else {
            LazyColumn(padding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(records, key = { it.id }) { record ->
                    val highest = record.highestPrice()
                    Card(onClick = { onOpen(record.id) }, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(formatIsoDate(record.realDate, Locale.getDefault()))
                            if (record.islandName.isNotBlank()) Text(record.islandName)
                            Text(
                                text = highest?.let { stringResource(R.string.bells_value, it) }
                                    ?: stringResource(R.string.not_entered),
                                style = MaterialTheme.typography.titleLarge,
                                color = when {
                                    highest != null && highest >= 600 -> MaterialTheme.colorScheme.tertiary
                                    highest != null && highest >= 500 -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecordDetailScreen(recordId: Long, onBack: () -> Unit, onEdit: (Long) -> Unit) {
    val vm = turnipViewModel(key = "stalk-detail-$recordId") { StalkDetailViewModel(it, recordId) }
    val state by vm.state.collectAsState()
    var confirm by remember { mutableStateOf(false) }
    var exportOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary.toArgb()
    val locale = Locale.getDefault()
    val days = weekdayLabels()
    val ready = state as? LoadState.Ready
    TurnipScreen(
        title = stringResource(R.string.record_detail),
        onBack = onBack,
        actions = {
            if (ready != null) {
                IconButton(onClick = { exportOpen = true }) {
                    Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share))
                }
                IconButton(onClick = { onEdit(recordId) }) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit))
                }
                IconButton(onClick = { confirm = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
                }
            }
        },
    ) { padding ->
        when (val current = state) {
            LoadState.Loading -> Column(padding.padding(16.dp)) {}
            LoadState.Missing -> Column(padding.padding(16.dp)) {
                Text(stringResource(R.string.missing_record))
            }
            is LoadState.Ready -> {
                val record = current.value.first
                val highest = record.highestPrice()
                val prices = record.sellPrices()
                Column(
                    padding.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LabeledValue(stringResource(R.string.real_date), formatIsoDate(record.realDate, locale))
                    if (record.gameDate.isNotBlank()) {
                        LabeledValue(stringResource(R.string.game_date), formatIsoDate(record.gameDate, locale))
                    }
                    if (record.islandName.isNotBlank()) LabeledValue(stringResource(R.string.island_name), record.islandName)
                    if (record.playerName.isNotBlank()) LabeledValue(stringResource(R.string.player_name), record.playerName)
                    if (record.location.isNotBlank()) LabeledValue(stringResource(R.string.location), record.location)
                    if (record.memo.isNotBlank()) LabeledValue(stringResource(R.string.memo), record.memo)
                    LabeledValue(
                        stringResource(R.string.buy_price),
                        record.buyPrice?.let { stringResource(R.string.bells_value, it) }
                            ?: stringResource(R.string.not_entered),
                    )
                    SectionLabel(stringResource(R.string.price_pattern))
                    days.forEachIndexed { index, day ->
                        val morning = prices[index * 2]
                        val evening = prices[index * 2 + 1]
                        Text(
                            "$day  ${stringResource(R.string.am)} ${morning ?: "—"}   ${stringResource(R.string.pm)} ${evening ?: "—"}",
                        )
                    }
                    LabeledValue(
                        stringResource(R.string.highest_price),
                        highest?.let { stringResource(R.string.bells_value, it) }
                            ?: stringResource(R.string.not_entered),
                    )
                    Text(
                        stringResource(R.string.derived_highest),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Shot(stringResource(R.string.shop_screenshot), record.shopShotPath)
                    Shot(stringResource(R.string.portal_screenshot), record.portalShotPath)
                    Button(
                        onClick = { exportOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.export_record)) }
                }
            }
        }
    }
    if (exportOpen && ready != null) {
        val (record, owner) = ready.value
        ExportOptionsDialog(
            onDismiss = { exportOpen = false },
            onConfirm = { style ->
                exportOpen = false
                sharePng(
                    context,
                    renderStalkCard(context, owner, record, accent, style),
                    "turnip-${record.realDate}.png",
                )
            },
        )
    }
    if (confirm) {
        ConfirmDialog(
            text = stringResource(R.string.delete_record_message),
            onConfirm = {
                confirm = false
                vm.delete(onBack)
            },
            onDismiss = { confirm = false },
        )
    }
}

@Composable
private fun Shot(label: String, path: String?) {
    if (path.isNullOrBlank()) return
    Text(label, style = MaterialTheme.typography.labelLarge)
    ZoomableImage(
        model = File(path),
        contentDescription = label,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun RecordEditScreen(recordId: Long, onBack: () -> Unit) {
    val vm = turnipViewModel(key = "stalk-edit-$recordId") { StalkEditViewModel(it, recordId) }
    val context = LocalContext.current
    val settings by (context.applicationContext as TurnipApplication).container.settings.flow.collectAsState()
    val days = weekdayLabels()
    val pickShop = rememberImagePicker(vm::onShop)
    val pickPortal = rememberImagePicker(vm::onPortal)
    val pickLog = rememberImagePicker(vm::readLog)
    val liveMax = PriceRules.maxOf(vm.prices.map { parseBellInput(it) })
    TurnipScreen(
        title = if (recordId == 0L) stringResource(R.string.add_record) else stringResource(R.string.edit),
        onBack = onBack,
    ) { padding ->
        if (vm.missing) {
            Column(padding.padding(16.dp)) { Text(stringResource(R.string.no_user_body)) }
            return@TurnipScreen
        }
        Column(
            padding.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ErrorText(vm.error)
            DateField(stringResource(R.string.real_date), vm.realDate, onChange = { vm.realDate = it })
            if (settings.showGameDate) {
                DateField(
                    label = stringResource(R.string.game_date),
                    value = vm.gameDate,
                    onChange = { vm.gameDate = it },
                    onClear = { vm.gameDate = null },
                )
            }
            OutlinedTextField(
                value = vm.buyText,
                onValueChange = vm::setBuy,
                label = { Text(stringResource(R.string.buy_price)) },
                suffix = { Text(stringResource(R.string.bells_unit)) },
                isError = !isValidBellInput(vm.buyText),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            SectionLabel(stringResource(R.string.price_pattern))
            Text(
                stringResource(R.string.price_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            androidx.compose.material3.OutlinedButton(
                onClick = pickLog,
                enabled = !vm.readingLog,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (vm.readingLog) R.string.reading_log else R.string.read_log))
            }
            if (vm.portalShot != null) {
                androidx.compose.material3.TextButton(
                    onClick = vm::readAttachedLog,
                    enabled = !vm.readingLog,
                ) { Text(stringResource(R.string.read_log_again)) }
            }
            vm.readLogNote?.let { note ->
                Text(
                    if (note == R.string.read_log_done) {
                        stringResource(note, vm.readLogCount)
                    } else {
                        stringResource(note)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (note == R.string.read_log_failed) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            days.forEachIndexed { index, day ->
                PricePairRow(
                    day = day,
                    am = vm.prices[index * 2],
                    pm = vm.prices[index * 2 + 1],
                    onAm = { vm.setPrice(index * 2, it) },
                    onPm = { vm.setPrice(index * 2 + 1, it) },
                )
            }
            LabeledValue(
                stringResource(R.string.highest_price),
                liveMax?.let { stringResource(R.string.bells_value, it) } ?: stringResource(R.string.not_entered),
            )
            Text(
                stringResource(R.string.derived_highest),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (settings.showMemo) {
                OutlinedTextField(
                    value = vm.memo,
                    onValueChange = { vm.memo = it.take(500) },
                    label = { Text(stringResource(R.string.memo)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                )
            }
            if (settings.showLocation) {
                OutlinedTextField(
                    value = vm.location,
                    onValueChange = { vm.location = it.take(80) },
                    label = { Text(stringResource(R.string.location)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
            }
            if (settings.showIslandPlayer) {
                IslandSetPicker(vm)
            }
            if (settings.showScreenshots) {
                ImageSlot(stringResource(R.string.shop_screenshot), vm.shopShot, pickShop, vm::clearShop)
                ImageSlot(stringResource(R.string.portal_screenshot), vm.portalShot, pickPortal, vm::clearPortal)
            }
            Button(
                onClick = { vm.save(onBack) },
                enabled = vm.ready,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IslandSetPicker(vm: com.example.turnipcrossing.ui.viewmodel.StalkEditViewModel) {
    Text(stringResource(R.string.island_set), style = MaterialTheme.typography.titleSmall)
    if (vm.islandSets.isEmpty() && vm.choice != IslandChoice.Kept) {
        Text(
            stringResource(R.string.no_island_sets),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = vm.choice == IslandChoice.None,
            onClick = vm::chooseNone,
            label = { Text(stringResource(R.string.island_set_none)) },
        )
        if (vm.choice == IslandChoice.Kept) {
            val line = listOf(vm.island, vm.player).filter { it.isNotBlank() }.joinToString(" / ")
            FilterChip(
                selected = true,
                onClick = {},
                label = { Text(line.ifBlank { stringResource(R.string.island_set_current) }) },
            )
        }
        vm.islandSets.forEach { set ->
            val line = listOf(set.islandName, set.playerName).filter { it.isNotBlank() }.joinToString(" / ")
            FilterChip(
                selected = vm.choice == IslandChoice.Registered(set.id),
                onClick = { vm.chooseSet(set) },
                label = { Text(line) },
            )
        }
    }
}

@Composable
private fun ImageSlot(label: String, path: String?, onPick: () -> Unit, onClear: () -> Unit) {
    Text(label, style = MaterialTheme.typography.titleSmall)
    if (path != null) {
        ZoomableImage(
            model = File(path),
            contentDescription = label,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        androidx.compose.material3.OutlinedButton(onClick = onPick) {
            Text(stringResource(if (path == null) R.string.add else R.string.change_image))
        }
        if (path != null) {
            androidx.compose.material3.OutlinedButton(onClick = onClear) {
                Text(stringResource(R.string.remove))
            }
        }
    }
}
