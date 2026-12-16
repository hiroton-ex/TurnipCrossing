package com.example.turnipcrossing.ui.notes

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.turnipcrossing.R
import com.example.turnipcrossing.ui.common.ConfirmDialog
import com.example.turnipcrossing.ui.common.ErrorText
import com.example.turnipcrossing.ui.common.TurnipScreen
import com.example.turnipcrossing.ui.viewmodel.NoteEditViewModel
import com.example.turnipcrossing.ui.viewmodel.NoteListViewModel
import com.example.turnipcrossing.ui.viewmodel.turnipViewModel
import com.example.turnipcrossing.util.formatIsoDate
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

@Composable
fun NoteListScreen(onAdd: () -> Unit, onOpen: (Long) -> Unit, onNeedUser: () -> Unit, onBack: () -> Unit) {
    val vm = turnipViewModel { NoteListViewModel(it) }
    val notes by vm.notes.collectAsState()
    val settings by vm.activeUserId.collectAsState()
    TurnipScreen(
        title = stringResource(R.string.stalk_notes),
        onBack = onBack,
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (settings.activeUserId == 0L) onNeedUser() else onAdd()
            }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add))
            }
        },
    ) { padding ->
        if (notes.isEmpty()) {
            Column(padding.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.no_notes))
                Text(
                    stringResource(R.string.note_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(padding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(notes, key = { it.id }) { note ->
                    Card(onClick = { onOpen(note.id) }, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                formatIsoDate(
                                    Instant.ofEpochMilli(note.updatedAt)
                                        .atZone(ZoneId.systemDefault())
                                        .toLocalDate()
                                        .toString(),
                                    Locale.getDefault(),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                note.body.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty(),
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 3,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NoteEditScreen(noteId: Long, onBack: () -> Unit) {
    val vm = turnipViewModel(key = "note-$noteId") { NoteEditViewModel(it, noteId) }
    var confirm by remember { mutableStateOf(false) }
    TurnipScreen(
        title = if (noteId == 0L) stringResource(R.string.add_note) else stringResource(R.string.stalk_notes),
        onBack = onBack,
    ) { padding ->
        if (vm.missing) {
            Column(padding.padding(16.dp)) { Text(stringResource(R.string.missing_record)) }
            return@TurnipScreen
        }
        Column(
            padding.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ErrorText(vm.error)
            Text(
                stringResource(R.string.note_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = vm.body,
                onValueChange = { vm.body = it.take(4000) },
                label = { Text(stringResource(R.string.stalk_notes)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 8,
            )
            Button(
                onClick = { vm.save(onBack) },
                enabled = vm.ready,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
            if (noteId != 0L) {
                OutlinedButton(
                    onClick = { confirm = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.delete)) }
            }
        }
    }
    if (confirm) {
        ConfirmDialog(
            text = stringResource(R.string.delete_note_message),
            onConfirm = {
                confirm = false
                vm.delete(onBack)
            },
            onDismiss = { confirm = false },
        )
    }
}
