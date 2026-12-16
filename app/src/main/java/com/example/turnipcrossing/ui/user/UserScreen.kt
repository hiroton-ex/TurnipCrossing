package com.example.turnipcrossing.ui.user

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.turnipcrossing.R
import com.example.turnipcrossing.ui.common.ConfirmDialog
import com.example.turnipcrossing.ui.common.ErrorText
import com.example.turnipcrossing.ui.common.TurnipScreen
import com.example.turnipcrossing.ui.common.rememberImagePicker
import com.example.turnipcrossing.ui.viewmodel.HomeViewModel
import com.example.turnipcrossing.ui.viewmodel.UserEditViewModel
import com.example.turnipcrossing.ui.viewmodel.turnipViewModel
import java.io.File

@Composable
fun UserEditScreen(userId: Long, onBack: () -> Unit) {
    val vm = turnipViewModel(key = "user-$userId") { UserEditViewModel(it, userId) }
    val home = turnipViewModel { HomeViewModel(it) }
    val users by home.users.collectAsState()
    val existing = users.firstOrNull { it.id == userId }
    var confirmDelete by remember { mutableStateOf(false) }
    val pickIcon = rememberImagePicker(vm::onIcon)
    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackup(uri, onBack)
    }
    val title = if (userId == 0L) stringResource(R.string.register_user) else stringResource(R.string.edit_profile)

    TurnipScreen(title = title, onBack = onBack) { padding ->
        Column(
            modifier = padding
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ErrorText(vm.error)
            if (userId == 0L) {
                Text(
                    stringResource(R.string.import_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = { pickBackup.launch(arrayOf("application/zip", "application/octet-stream")) },
                    enabled = vm.ready,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.import_backup)) }
            }
            if (vm.iconPath != null) {
                AsyncImage(
                    model = File(vm.iconPath!!),
                    contentDescription = stringResource(R.string.cd_icon),
                    modifier = Modifier.size(96.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            }
            RowButtons(
                primary = stringResource(if (vm.iconPath == null) R.string.icon else R.string.change_image),
                onPrimary = pickIcon,
                secondary = if (vm.iconPath != null) stringResource(R.string.remove) else null,
                onSecondary = vm::clearIcon,
            )
            OutlinedTextField(
                value = vm.nickname,
                onValueChange = { vm.nickname = it.take(30) },
                label = { Text(stringResource(R.string.nickname)) },
                supportingText = { Text(stringResource(R.string.required_field)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Text(stringResource(R.string.island_sets), style = MaterialTheme.typography.titleMedium)
            vm.drafts.forEach { draft ->
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = draft.island,
                            onValueChange = { vm.editIsland(draft.key, it) },
                            label = { Text(stringResource(R.string.island_name)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        OutlinedTextField(
                            value = draft.player,
                            onValueChange = { vm.editPlayer(draft.key, it) },
                            label = { Text(stringResource(R.string.player_name)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        if (vm.drafts.size > 1) {
                            TextButton(onClick = { vm.removeSet(draft.key) }) {
                                Text(stringResource(R.string.remove))
                            }
                        }
                    }
                }
            }
            OutlinedButton(onClick = vm::addSet, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.add_island_set))
            }
            OutlinedTextField(
                value = vm.xName,
                onValueChange = { vm.xName = it.take(40) },
                label = { Text(stringResource(R.string.x_username)) },
                supportingText = { Text(stringResource(R.string.x_hint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Button(
                onClick = { vm.save(onBack) },
                enabled = vm.ready,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
            if (existing != null) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.delete_user)) }
            }
        }
    }

    if (confirmDelete && existing != null) {
        ConfirmDialog(
            text = stringResource(R.string.delete_user_message),
            onConfirm = {
                confirmDelete = false
                home.deleteUser(existing, onBack)
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun RowButtons(
    primary: String,
    onPrimary: () -> Unit,
    secondary: String?,
    onSecondary: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(onClick = onPrimary) { Text(primary) }
        if (secondary != null) OutlinedButton(onClick = onSecondary) { Text(secondary) }
    }
}
