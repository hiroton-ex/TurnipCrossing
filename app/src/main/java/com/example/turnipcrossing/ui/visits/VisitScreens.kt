package com.example.turnipcrossing.ui.visits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.turnipcrossing.R
import com.example.turnipcrossing.TurnipApplication
import com.example.turnipcrossing.data.db.shots
import com.example.turnipcrossing.domain.isValidBellInput
import com.example.turnipcrossing.ui.common.ConfirmDialog
import com.example.turnipcrossing.ui.common.DateField
import com.example.turnipcrossing.ui.common.ErrorText
import com.example.turnipcrossing.ui.common.LabeledValue
import com.example.turnipcrossing.ui.common.TurnipScreen
import com.example.turnipcrossing.ui.common.ZoomableImage
import com.example.turnipcrossing.ui.common.rememberImagePicker
import com.example.turnipcrossing.ui.common.rememberMultiImagePicker
import com.example.turnipcrossing.ui.viewmodel.LoadState
import com.example.turnipcrossing.ui.viewmodel.VisitDetailViewModel
import com.example.turnipcrossing.ui.viewmodel.VisitEditViewModel
import com.example.turnipcrossing.ui.viewmodel.VisitListViewModel
import com.example.turnipcrossing.ui.viewmodel.turnipViewModel
import com.example.turnipcrossing.util.formatIsoDate
import java.io.File
import java.util.Locale

@Composable
fun VisitListScreen(onAdd: () -> Unit, onOpen: (Long) -> Unit, onNeedUser: () -> Unit) {
    val vm = turnipViewModel { VisitListViewModel(it) }
    val visits by vm.visits.collectAsState()
    val settings by vm.activeUserId.collectAsState()
    TurnipScreen(
        title = stringResource(R.string.nav_visits),
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (settings.activeUserId == 0L) onNeedUser() else onAdd()
            }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add))
            }
        },
    ) { padding ->
        if (visits.isEmpty()) {
            Column(padding.padding(16.dp)) { Text(stringResource(R.string.no_visits)) }
        } else {
            LazyColumn(padding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visits, key = { it.id }) { visit ->
                    Card(onClick = { onOpen(visit.id) }, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(formatIsoDate(visit.date, Locale.getDefault()))
                            Text(visit.islandName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                visit.price?.let { stringResource(R.string.bells_value, it) }
                                    ?: stringResource(R.string.not_entered),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VisitDetailScreen(visitId: Long, onBack: () -> Unit, onEdit: (Long) -> Unit) {
    val vm = turnipViewModel(key = "visit-detail-$visitId") { VisitDetailViewModel(it, visitId) }
    val state by vm.state.collectAsState()
    var confirm by remember { mutableStateOf(false) }
    TurnipScreen(
        title = stringResource(R.string.visit_detail),
        onBack = onBack,
        actions = {
            if (state is LoadState.Ready) {
                IconButton(onClick = { onEdit(visitId) }) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit))
                }
                IconButton(onClick = { confirm = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
                }
            }
        },
    ) { padding ->
        when (val current = state) {
            LoadState.Loading -> Column(padding) {}
            LoadState.Missing -> Column(padding.padding(16.dp)) { Text(stringResource(R.string.missing_record)) }
            is LoadState.Ready -> {
                val visit = current.value
                Column(
                    padding.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LabeledValue(stringResource(R.string.visit_date), formatIsoDate(visit.date, Locale.getDefault()))
                    LabeledValue(stringResource(R.string.visit_island), visit.islandName)
                    LabeledValue(
                        stringResource(R.string.visit_price),
                        visit.price?.let { stringResource(R.string.bells_value, it) }
                            ?: stringResource(R.string.not_entered),
                    )
                    visit.shots().forEach { path ->
                        ZoomableImage(
                            model = File(path),
                            contentDescription = stringResource(R.string.visit_shots),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
    if (confirm) {
        ConfirmDialog(
            text = stringResource(R.string.delete_visit_message),
            onConfirm = {
                confirm = false
                vm.delete(onBack)
            },
            onDismiss = { confirm = false },
        )
    }
}

@Composable
fun VisitEditScreen(visitId: Long, onBack: () -> Unit) {
    val vm = turnipViewModel(key = "visit-edit-$visitId") { VisitEditViewModel(it, visitId) }
    val context = LocalContext.current
    val settings by (context.applicationContext as TurnipApplication).container.settings.flow.collectAsState()
    val remaining = vm.shots.count { it == null }
    val pickOne = rememberImagePicker { vm.addShots(listOf(it)) }
    val pickMany = rememberMultiImagePicker(maxItems = remaining.coerceAtLeast(2)) { vm.addShots(it) }
    TurnipScreen(
        title = if (visitId == 0L) stringResource(R.string.add_visit) else stringResource(R.string.edit),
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
            DateField(stringResource(R.string.visit_date), vm.date, onChange = { vm.date = it })
            OutlinedTextField(
                value = vm.island,
                onValueChange = { vm.island = it.take(40) },
                label = { Text(stringResource(R.string.visit_island)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = vm.priceText,
                onValueChange = vm::setPrice,
                label = { Text(stringResource(R.string.visit_price)) },
                suffix = { Text(stringResource(R.string.bells_unit)) },
                isError = vm.priceText.isNotEmpty() && !isValidBellInput(vm.priceText),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            if (settings.showScreenshots) {
                Text(stringResource(R.string.visit_shots), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.shots_limit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                vm.shots.forEachIndexed { index, path ->
                    if (path != null) {
                        ZoomableImage(
                            model = File(path),
                            contentDescription = stringResource(R.string.visit_shots),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(onClick = { vm.clearShot(index) }) {
                            Text(stringResource(R.string.remove))
                        }
                    }
                }
                if (remaining > 0) {
                    Button(onClick = { if (remaining == 1) pickOne() else pickMany() }) {
                        Text(stringResource(R.string.add))
                    }
                }
            }
            Button(
                onClick = { vm.save(onBack) },
                enabled = vm.ready,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}
