package com.example.turnipcrossing.ui.common

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.turnipcrossing.R
import com.example.turnipcrossing.util.formatIsoDate
import com.example.turnipcrossing.util.pickerMillisToLocalDate
import com.example.turnipcrossing.util.toPickerMillis
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurnipScreen(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            CenterAlignedTopAppBar(
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                ),
                title = { Text(title) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                            )
                        }
                    }
                },
                actions = { actions() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
        floatingActionButton = floatingActionButton,
    ) { padding ->
        content(Modifier.padding(padding))
    }
}

@Composable
fun ErrorText(message: Int?) {
    if (message != null) {
        Text(
            text = stringResource(message),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    value: LocalDate?,
    onChange: (LocalDate) -> Unit,
    onClear: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val locale = Locale.getDefault()
    val shown = value?.toString()?.let { formatIsoDate(it, locale) }.orEmpty()
    Column(modifier) {
        Box {
            OutlinedTextField(
                value = shown,
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                modifier = Modifier.fillMaxWidth(),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .clickable { open = true },
            )
        }
        if (onClear != null && value != null) {
            TextButton(onClick = onClear) { Text(stringResource(R.string.clear_date)) }
        }
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = value?.toPickerMillis())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(pickerMillisToLocalDate(it)) }
                    open = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(state = state) }
    }
}

@Composable
fun rememberImagePicker(onPicked: (Uri) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) onPicked(uri)
    }
    return {
        launcher.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
    }
}

@Composable
fun rememberMultiImagePicker(maxItems: Int, onPicked: (List<Uri>) -> Unit): () -> Unit {
    val capped = maxItems.coerceIn(2, 4)
    val launcher = rememberLauncherForActivityResult(PickMultipleVisualMedia(capped)) { uris ->
        if (uris.isNotEmpty()) onPicked(uris)
    }
    return {
        launcher.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
    }
}

@Composable
fun ConfirmDialog(
    text: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
fun weekdayLabels(): List<String> = listOf(
    stringResource(R.string.monday),
    stringResource(R.string.tuesday),
    stringResource(R.string.wednesday),
    stringResource(R.string.thursday),
    stringResource(R.string.friday),
    stringResource(R.string.saturday),
)

@Composable
fun LabeledValue(label: String, value: String) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun PricePairRow(
    day: String,
    am: String,
    pm: String,
    onAm: (String) -> Unit,
    onPm: (String) -> Unit,
) {
    Row(Modifier.fillMaxWidth()) {
        Text(day, modifier = Modifier.weight(0.7f).padding(top = 16.dp))
        OutlinedTextField(
            value = am,
            onValueChange = onAm,
            label = { Text(stringResource(R.string.am)) },
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            singleLine = true,
            isError = am.isNotEmpty() && am.toIntOrNull() == null,
        )
        OutlinedTextField(
            value = pm,
            onValueChange = onPm,
            label = { Text(stringResource(R.string.pm)) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            isError = pm.isNotEmpty() && pm.toIntOrNull() == null,
        )
    }
}
