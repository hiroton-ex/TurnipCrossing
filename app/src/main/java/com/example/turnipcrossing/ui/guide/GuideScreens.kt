package com.example.turnipcrossing.ui.guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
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
import com.example.turnipcrossing.data.db.GuideEntryEntity
import com.example.turnipcrossing.ui.common.ConfirmDialog
import com.example.turnipcrossing.ui.common.ErrorText
import com.example.turnipcrossing.ui.common.TurnipScreen
import com.example.turnipcrossing.ui.common.ZoomableImage
import com.example.turnipcrossing.ui.common.rememberImagePicker
import com.example.turnipcrossing.ui.export.openLink
import com.example.turnipcrossing.ui.viewmodel.GuideViewModel
import com.example.turnipcrossing.ui.viewmodel.turnipViewModel
import java.io.File

@Composable
fun GuideScreen(onManage: () -> Unit) {
    val vm = turnipViewModel { GuideViewModel(it) }
    val entries by vm.entries.collectAsState()
    val context = LocalContext.current
    TurnipScreen(title = stringResource(R.string.nav_guide)) { padding ->
        LazyColumn(padding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(BuiltinGuides, key = { it.key }) { guide ->
                BuiltinGuideCard(guide)
            }
            items(entries, key = { it.id }) { entry ->
                GuideCard(entry) {
                    if (entry.youtubeUrl.isNotBlank()) openLink(context, entry.youtubeUrl)
                }
            }
            item {
                TextButton(
                    onClick = onManage,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) { Text(stringResource(R.string.manage_guide)) }
            }
        }
    }
}

@Composable
fun GuideManageScreen(onBack: () -> Unit) {
    val vm = turnipViewModel { GuideViewModel(it) }
    val entries by vm.entries.collectAsState()
    var pendingDelete by remember { mutableStateOf<GuideEntryEntity?>(null) }
    val pick = rememberImagePicker(vm::onImage)
    TurnipScreen(
        title = stringResource(R.string.manage_guide),
        onBack = onBack,
        floatingActionButton = {
            FloatingActionButton(onClick = vm::startCreate) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add))
            }
        },
    ) { padding ->
        LazyColumn(padding, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(BuiltinGuides, key = { it.key }) { guide ->
                Card(Modifier.padding(horizontal = 16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(guide.titleRes), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.guide_fixed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            items(entries, key = { it.id }) { entry ->
                Card(Modifier.padding(horizontal = 16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium)
                        if (entry.note.isNotBlank()) Text(entry.note)
                        RowActions(
                            onEdit = { vm.startEdit(entry) },
                            onDelete = { pendingDelete = entry },
                        )
                    }
                }
            }
        }
    }
    val draft = vm.draft
    if (draft != null) {
        AlertDialog(
            onDismissRequest = vm::dismiss,
            title = {
                Text(stringResource(if (draft.id == 0L) R.string.guide_add else R.string.guide_edit))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ErrorText(vm.error)
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { value -> vm.update { copy(title = value.take(60)) } },
                        label = { Text(stringResource(R.string.guide_name)) },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = draft.note,
                        onValueChange = { value -> vm.update { copy(note = value.take(200)) } },
                        label = { Text(stringResource(R.string.guide_note)) },
                    )
                    OutlinedTextField(
                        value = draft.youtube,
                        onValueChange = { value -> vm.update { copy(youtube = value.take(200)) } },
                        label = { Text(stringResource(R.string.youtube_url)) },
                        singleLine = true,
                    )
                    if (draft.imagePath != null) {
                        ZoomableImage(
                            model = File(draft.imagePath),
                            contentDescription = stringResource(R.string.guide_image),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OutlinedButton(onClick = pick) {
                        Text(stringResource(if (draft.imagePath == null) R.string.guide_image else R.string.change_image))
                    }
                    if (draft.imagePath != null) {
                        OutlinedButton(onClick = vm::clearImage) { Text(stringResource(R.string.remove)) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = vm::save) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = vm::dismiss) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    pendingDelete?.let { entry ->
        ConfirmDialog(
            text = stringResource(R.string.delete_guide_message),
            onConfirm = {
                vm.delete(entry)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun BuiltinGuideCard(guide: BuiltinGuide) {
    val context = LocalContext.current
    Card(Modifier.padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(guide.titleRes), style = MaterialTheme.typography.titleLarge)
            guide.images.forEach { asset ->
                ZoomableImage(
                    model = "file:///android_asset/$asset",
                    contentDescription = stringResource(guide.titleRes),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (guide.videoUrl != null) {
                Button(onClick = { openLink(context, guide.videoUrl) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.open_video))
                }
            }
            if (guide.linkUrl != null) {
                Button(onClick = { openLink(context, guide.linkUrl) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(guide.linkLabelRes))
                }
            }
        }
    }
}

@Composable
private fun GuideCard(entry: GuideEntryEntity, onOpen: () -> Unit) {
    Card(Modifier.padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(entry.title, style = MaterialTheme.typography.titleLarge)
            if (entry.imagePath != null) {
                ZoomableImage(
                    model = File(entry.imagePath),
                    contentDescription = entry.title,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (entry.note.isNotBlank()) Text(entry.note)
            if (entry.youtubeUrl.isNotBlank()) {
                Button(onClick = onOpen) { Text(stringResource(R.string.open_video)) }
            }
        }
    }
}

@Composable
private fun RowActions(onEdit: () -> Unit, onDelete: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
        OutlinedButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
    }
}
