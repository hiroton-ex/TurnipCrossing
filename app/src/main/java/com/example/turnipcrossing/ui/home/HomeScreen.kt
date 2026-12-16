package com.example.turnipcrossing.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.turnipcrossing.R
import com.example.turnipcrossing.data.db.highestPrice
import com.example.turnipcrossing.data.db.matchesSet
import com.example.turnipcrossing.domain.CountSpan
import com.example.turnipcrossing.domain.CountWindow
import com.example.turnipcrossing.domain.PriceRules
import com.example.turnipcrossing.domain.PriceStats
import com.example.turnipcrossing.domain.countWindow
import com.example.turnipcrossing.domain.isoDateInWindow
import com.example.turnipcrossing.ui.common.DateField
import com.example.turnipcrossing.ui.common.TurnipScreen
import com.example.turnipcrossing.ui.export.ExportOptionsDialog
import com.example.turnipcrossing.ui.export.renderStatsCard
import com.example.turnipcrossing.ui.export.sharePng
import com.example.turnipcrossing.ui.viewmodel.HomeViewModel
import com.example.turnipcrossing.ui.viewmodel.turnipViewModel
import com.example.turnipcrossing.util.formatIsoDate
import java.io.File
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    onRegister: () -> Unit,
    onEditUser: (Long) -> Unit,
    onOpenRecord: (Long) -> Unit,
    onOpenRecords: () -> Unit,
    onOpenNotes: () -> Unit,
) {
    val vm = turnipViewModel { HomeViewModel(it) }
    val users by vm.users.collectAsState()
    val records by vm.records.collectAsState()
    val islandSets by vm.islandSets.collectAsState()
    val settings by vm.settings.flow.collectAsState()
    val user = users.firstOrNull { it.id == settings.activeUserId }
    var switching by remember { mutableStateOf(false) }
    var exportOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary.toArgb()
    val window = countWindow(vm.countSpan, vm.countAnchor, vm.rangeStart, vm.rangeEnd)
    val counted = records.filter { isoDateInWindow(it.realDate, window) }
    val periodLabel = countPeriodLabel(vm.countSpan, window)

    TurnipScreen(title = stringResource(R.string.nav_home)) { padding ->
        Column(
            modifier = padding
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (user == null) {
                Text(stringResource(R.string.no_user_title), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.no_user_body))
                Button(onClick = onRegister) { Text(stringResource(R.string.register_user)) }
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (user.iconPath != null) {
                            AsyncImage(
                                model = File(user.iconPath),
                                contentDescription = stringResource(R.string.cd_icon),
                                modifier = Modifier.size(72.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            androidx.compose.material3.Icon(
                                Icons.Filled.Person,
                                contentDescription = stringResource(R.string.cd_icon),
                                modifier = Modifier.clip(CircleShape),
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(user.nickname, style = MaterialTheme.typography.titleLarge)
                            islandSets.forEach { set ->
                                val line = listOf(set.islandName, set.playerName)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" / ")
                                if (line.isNotBlank()) Text(line)
                            }
                            if (settings.showX && user.xUsername.isNotBlank()) Text("@${user.xUsername}")
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onEditUser(user.id) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.edit_profile))
                    }
                    OutlinedButton(onClick = { switching = true }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.switch_user))
                    }
                }
                val stats = PriceRules.stats(counted.map { it.highestPrice() })
                val withPrice = counted.count { it.highestPrice() != null }
                Text(stringResource(R.string.counts_title), style = MaterialTheme.typography.titleMedium)
                CountPeriodBar(vm)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard(Modifier.weight(1f), stringResource(R.string.stat_500), stats.atLeast500)
                    StatCard(Modifier.weight(1f), stringResource(R.string.stat_600), stats.atLeast600)
                    StatCard(Modifier.weight(1f), stringResource(R.string.stat_mid), stats.from500to599)
                }
                Text(
                    stringResource(R.string.stats_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    stringResource(R.string.stats_caption, withPrice, counted.size),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (islandSets.isNotEmpty()) {
                    Text(stringResource(R.string.counts_by_set), style = MaterialTheme.typography.titleMedium)
                    islandSets.forEach { set ->
                        val line = listOf(set.islandName, set.playerName)
                            .filter { it.isNotBlank() }
                            .joinToString(" / ")
                        if (line.isBlank()) return@forEach
                        val setStats = PriceRules.stats(
                            counted.filter { it.matchesSet(set) }.map { it.highestPrice() },
                        )
                        SetCountCard(line, setStats)
                    }
                    val other = counted.filter { record -> islandSets.none { record.matchesSet(it) } }
                    if (other.isNotEmpty()) {
                        SetCountCard(
                            stringResource(R.string.counts_other),
                            PriceRules.stats(other.map { it.highestPrice() }),
                        )
                    }
                }
                Button(
                    onClick = { exportOpen = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.export_stats)) }
                OutlinedButton(onClick = onOpenNotes, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.stalk_notes))
                }

                Text(stringResource(R.string.recent_records), style = MaterialTheme.typography.titleMedium)
                if (records.isEmpty()) {
                    Text(stringResource(R.string.no_records))
                } else {
                    records.take(3).forEach { record ->
                        val highest = record.highestPrice()
                        Card(
                            onClick = { onOpenRecord(record.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(formatIsoDate(record.realDate, Locale.getDefault()))
                                Text(
                                    highest?.let { stringResource(R.string.bells_value, it) }
                                        ?: stringResource(R.string.not_entered),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when {
                                        highest != null && highest >= 600 -> MaterialTheme.colorScheme.tertiary
                                        highest != null && highest >= 500 -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                    TextButton(onClick = onOpenRecords) { Text(stringResource(R.string.nav_records)) }
                }
            }
        }
    }

    if (exportOpen && user != null) {
        ExportOptionsDialog(
            onDismiss = { exportOpen = false },
            onConfirm = { style ->
                exportOpen = false
                val bitmap = renderStatsCard(
                    context,
                    user,
                    counted,
                    accent,
                    settings.showX,
                    islandSets,
                    style,
                    periodLabel,
                )
                sharePng(context, bitmap, "turnip-stats.png")
            },
        )
    }

    if (switching) {
        AlertDialog(
            onDismissRequest = { switching = false },
            title = { Text(stringResource(R.string.switch_user)) },
            text = {
                Column {
                    users.forEach { candidate ->
                        TextButton(onClick = {
                            vm.selectUser(candidate.id)
                            switching = false
                        }) { Text(candidate.nickname) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    switching = false
                    onRegister()
                }) { Text(stringResource(R.string.add_user)) }
            },
            dismissButton = {
                TextButton(onClick = { switching = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CountPeriodBar(vm: HomeViewModel) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PeriodChip(vm.countSpan == CountSpan.ALL, R.string.period_all) { vm.countSpan = CountSpan.ALL }
        PeriodChip(vm.countSpan == CountSpan.YEAR, R.string.period_year) { vm.countSpan = CountSpan.YEAR }
        PeriodChip(vm.countSpan == CountSpan.MONTH, R.string.period_month) { vm.countSpan = CountSpan.MONTH }
        PeriodChip(vm.countSpan == CountSpan.WEEK, R.string.period_week) { vm.countSpan = CountSpan.WEEK }
        PeriodChip(vm.countSpan == CountSpan.RANGE, R.string.period_custom) { vm.countSpan = CountSpan.RANGE }
    }
    when (vm.countSpan) {
        CountSpan.ALL -> Unit
        CountSpan.RANGE -> {
            DateField(stringResource(R.string.period_start), vm.rangeStart, onChange = { vm.rangeStart = it })
            DateField(stringResource(R.string.period_end), vm.rangeEnd, onChange = { vm.rangeEnd = it })
        }
        CountSpan.YEAR, CountSpan.MONTH, CountSpan.WEEK -> {
            val window = countWindow(vm.countSpan, vm.countAnchor, vm.rangeStart, vm.rangeEnd)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { vm.shiftCountAnchor(-1) }) {
                    Text(stringResource(R.string.period_prev))
                }
                Text(
                    countPeriodLabel(vm.countSpan, window).orEmpty(),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleSmall,
                )
                TextButton(onClick = { vm.shiftCountAnchor(1) }) {
                    Text(stringResource(R.string.period_next))
                }
            }
            if (vm.countSpan == CountSpan.WEEK) {
                Text(
                    stringResource(R.string.period_week_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PeriodChip(selected: Boolean, label: Int, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(stringResource(label)) })
}

@Composable
private fun countPeriodLabel(span: CountSpan, window: CountWindow?): String? {
    if (span == CountSpan.ALL || window == null) return null
    val locale = Locale.getDefault()
    return when (span) {
        CountSpan.YEAR -> window.start.year.toString()
        CountSpan.MONTH -> window.start.format(
            DateTimeFormatter.ofPattern("uuuu MMM").withLocale(locale),
        )
        CountSpan.ALL -> null
        CountSpan.WEEK, CountSpan.RANGE -> stringResource(
            R.string.period_range,
            formatIsoDate(window.start.toString(), locale),
            formatIsoDate(window.endInclusive.toString(), locale),
        )
    }
}

@Composable
private fun SetCountCard(label: String, stats: PriceStats) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            val atLeast500 = stringResource(R.string.times, stats.atLeast500)
            val atLeast600 = stringResource(R.string.times, stats.atLeast600)
            val mid = stringResource(R.string.times, stats.from500to599)
            val summary = listOf(
                stringResource(R.string.stat_500) to atLeast500,
                stringResource(R.string.stat_600) to atLeast600,
                stringResource(R.string.stat_mid) to mid,
            ).joinToString(" · ") { (name, count) -> "$name $count" }
            Text(summary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun StatCard(modifier: Modifier, label: String, count: Int) {
    Card(modifier) {
        Column(
            Modifier.padding(8.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.times, count),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}
